package com.hghub.pluginfinder.data

import org.json.JSONObject
import java.net.URLDecoder
import java.util.Locale

/**
 * 适配器类型：v2.0 的「万能适配」核心。
 *
 * 用户不再只能粘贴标准 manifest.json —— 以下六种源都能被自动识别并转成插件列表：
 * 1. [JSON]      标准 HGhub/HPP 清单（数组 / 对象包裹 / id→对象映射 / 单对象），同 v1.x；
 * 2. [MARKDOWN]  Markdown 文档里的 `[名字](https://.../xxx.js)` 链接列表；
 * 3. [HTML]      网页里的 `<a href="https://.../xxx.js">名字</a>` 链接；
 * 4. [URL_LIST]  纯文本，每行一个 `.../xxx.js`（可带 `名字 | 地址`）；
 * 5. [REPO_SCAN] GitHub 仓库地址：扫描仓库里的插件 JS 并读取 `export const meta`；
 * 6. [SINGLE_JS] 直接粘贴一个插件 JS 的地址，读取其中的 meta 生成单个插件。
 *
 * 纯 Kotlin（仅 org.json），不碰网络与文件，便于单元测试。
 */
enum class AdapterKind(val id: String, val label: String) {
    JSON("json", "JSON 清单"),
    MARKDOWN("markdown", "Markdown 列表"),
    HTML("html", "网页链接"),
    URL_LIST("url_list", "链接列表"),
    REPO_SCAN("repo_scan", "仓库扫描"),
    SINGLE_JS("single_js", "单个 JS 插件");

    companion object {
        fun fromId(id: String?): AdapterKind? = values().firstOrNull { it.id == id }
        fun labelOf(id: String?): String = fromId(id)?.label ?: ""
    }
}

/** 适配失败时抛出，message 直接面向用户展示。 */
class AdapterException(message: String) : Exception(message)

/** 一次适配的结果：解析出的插件 + 命中的适配器类型。 */
data class AdapterOutcome(
    val items: List<PluginItem>,
    val adapter: AdapterKind
)

/** 从一个插件 JS 的 `export const meta = {...}` 中提取 id / name / version / description 等字段。 */
object JsMetaParser {

    private val META_HEAD = Regex("""(?:export\s+)?(?:const|let|var)?\s*meta\s*(?::[^=]+)?=\s*\{""")
    private val KV = Regex(
        """["']?([A-Za-z_$][\w$]*)["']?\s*:\s*(?:"((?:[^"\\]|\\.)*)"|'((?:[^'\\]|\\.)*)'|`((?:[^`\\]|\\.)*)`|(true|false|-?\d+(?:\.\d+)?))"""
    )

    /** 解析插件 JS 里的 meta 对象；找不到返回空 Map。 */
    fun parse(js: String): Map<String, String> {
        val head = META_HEAD.find(js) ?: return emptyMap()
        val body = extractObject(js, head.range.last) ?: return emptyMap()
        val out = LinkedHashMap<String, String>()
        KV.findAll(body).forEach { m ->
            val key = m.groupValues[1]
            val value = listOf(m.groupValues[2], m.groupValues[3], m.groupValues[4], m.groupValues[5])
                .firstOrNull { it.isNotEmpty() } ?: ""
            if (!out.containsKey(key)) out[key] = unescape(value)
        }
        return out
    }

    /** 判断一段文本是否像插件 JS（含 meta 和导出语句）。 */
    fun looksLikePluginJs(text: String): Boolean {
        val hasMeta = META_HEAD.containsMatchIn(text)
        val hasExport = text.contains("export default") || text.contains("module.exports") || text.contains("export function") || text.contains("export async function")
        return hasMeta && hasExport
    }

    /** 把 meta 转成一个 [PluginItem]。 */
    fun toItem(meta: Map<String, String>, sourceUrl: String, fetchedUrl: String, adapter: AdapterKind): PluginItem {
        val fallbackId = fetchedUrl.substringAfterLast('/').substringBefore('?').substringBeforeLast('.').ifBlank { fetchedUrl }
        val id = meta["id"]?.takeIf { it.isNotBlank() } ?: fallbackId
        val name = meta["name"]?.takeIf { it.isNotBlank() } ?: meta["title"]?.takeIf { it.isNotBlank() } ?: id
        return PluginItem(
            id = id,
            name = name,
            version = meta["version"]?.takeIf { it.isNotBlank() } ?: "-",
            url = fetchedUrl,
            description = meta["description"]?.takeIf { it.isNotBlank() } ?: meta["desc"]?.takeIf { it.isNotBlank() },
            author = meta["author"]?.takeIf { it.isNotBlank() },
            homepage = meta["homepage"]?.takeIf { it.isNotBlank() },
            sourceManifest = sourceUrl,
            adapterId = adapter.id
        )
    }

    private fun extractObject(js: String, start: Int): String? {
        var depth = 0
        var quote: Char? = null
        var esc = false
        var i = start
        while (i < js.length) {
            val c = js[i]
            if (quote != null) {
                if (esc) esc = false
                else if (c == '\\') esc = true
                else if (c == quote) quote = null
            } else {
                when (c) {
                    '"', '\'', '`' -> quote = c
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return js.substring(start, i + 1)
                    }
                }
            }
            i++
        }
        return null
    }

    private fun unescape(v: String): String = v
        .replace("\\n", "\n").replace("\\t", "\t").replace("\\\"", "\"").replace("\\'", "'").replace("\\\\", "\\")
}

/**
 * 适配器链：按「JSON → 单 JS → HTML → Markdown → URL 列表」的顺序尝试解析一段响应体。
 * 任何一步解析出 ≥1 个插件即返回；全部失败时抛出带原因的 [AdapterException]。
 */
object AdapterPipeline {

    private val MD_LINK = Regex("""\[([^\]]+)\]\((https?://[^)\s]+)\)""")
    private val HTML_ANCHOR = Regex("""(?is)<a\b[^>]*?href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""")
    private val BARE_URL = Regex("""https?://[^\s"'<>()\[\]]+""")

    fun parse(body: String, sourceUrl: String, fetchedUrl: String, contentType: String? = null): AdapterOutcome {
        val text = body.trim()
        if (text.isEmpty()) throw AdapterException("响应为空")

        // 1) JSON 清单（兼容 v1 的全部宽松格式）
        if (text.startsWith("[") || text.startsWith("{")) {
            val viaJson = runCatching {
                ManifestParser.parse(text, fetchedUrl).map { it.copy(sourceManifest = sourceUrl, adapterId = AdapterKind.JSON.id) }
            }.getOrNull()
            if (!viaJson.isNullOrEmpty()) return AdapterOutcome(viaJson, AdapterKind.JSON)
        }

        // 2) 单个插件 JS
        if (JsMetaParser.looksLikePluginJs(text)) {
            val meta = JsMetaParser.parse(text)
            if (meta.isNotEmpty()) {
                return AdapterOutcome(listOf(JsMetaParser.toItem(meta, sourceUrl, fetchedUrl, AdapterKind.SINGLE_JS)), AdapterKind.SINGLE_JS)
            }
        }

        // 3) HTML 网页：<a href="...js">名字</a>
        if (looksLikeHtml(text, contentType)) {
            val items = parseHtml(text, sourceUrl, fetchedUrl)
            if (items.isNotEmpty()) return AdapterOutcome(items, AdapterKind.HTML)
        }

        // 4) Markdown 链接列表
        if (text.contains("](") || text.contains(".md") || contentType?.contains("markdown", true) == true || text.startsWith("#")) {
            val items = parseMarkdown(text, sourceUrl, fetchedUrl)
            if (items.isNotEmpty()) return AdapterOutcome(items, AdapterKind.MARKDOWN)
        }

        // 5) 纯文本链接列表
        val listed = parseUrlList(text, sourceUrl, fetchedUrl)
        if (listed.isNotEmpty()) return AdapterOutcome(listed, AdapterKind.URL_LIST)

        if (text.startsWith("[") || text.startsWith("{")) {
            throw AdapterException("JSON 清单里没有可用的插件条目（缺 id / js 地址）")
        }
        throw AdapterException("无法识别该地址的内容格式（不是 JSON / Markdown / HTML 链接页 / 插件 JS）")
    }

    /** 只看一个插件 JS：给「添加单个插件」或 SINGLE_JS 用。 */
    fun parseSingleJs(js: String, sourceUrl: String, fetchedUrl: String): AdapterOutcome {
        val meta = JsMetaParser.parse(js)
        if (meta.isEmpty()) throw AdapterException("JS 里没有找到 meta 信息")
        return AdapterOutcome(listOf(JsMetaParser.toItem(meta, sourceUrl, fetchedUrl, AdapterKind.SINGLE_JS)), AdapterKind.SINGLE_JS)
    }

    fun parseMarkdown(body: String, sourceUrl: String, fetchedUrl: String): List<PluginItem> {
        val links = LinkedHashMap<String, String>()
        MD_LINK.findAll(body).forEach { m ->
            val label = m.groupValues[1].trim().ifBlank { "未命名" }
            val url = m.groupValues[2].trim().trimEnd('.', ',', ';')
            if (isPluginLink(url)) links.putIfAbsent(url, label)
        }
        return links.map { (url, label) -> itemFromLink(label, url, sourceUrl, fetchedUrl, AdapterKind.MARKDOWN) }
    }

    fun parseHtml(body: String, sourceUrl: String, fetchedUrl: String): List<PluginItem> {
        val links = LinkedHashMap<String, String>()
        HTML_ANCHOR.findAll(body).forEach { m ->
            val url = m.groupValues[1].trim()
            val label = stripTags(m.groupValues[2]).trim().ifBlank { "未命名" }
            if (isPluginLink(url)) links.putIfAbsent(url, label)
        }
        return links.map { (url, label) -> itemFromLink(label, url, sourceUrl, fetchedUrl, AdapterKind.HTML) }
    }

    /** 纯文本：每行一个链接，支持 `名字 | 地址`、`名字 地址`、`- 地址`。 */
    fun parseUrlList(body: String, sourceUrl: String, fetchedUrl: String): List<PluginItem> {
        val items = mutableListOf<PluginItem>()
        body.lines().forEach { rawLine ->
            val line = rawLine.trim().trimStart('-', '*', '•', '·', ' ').trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEach
            val m = BARE_URL.find(line) ?: return@forEach
            val url = m.value.trimEnd('.', ',', ';', ')', ']', '>', '"', '\'')
            if (!isPluginLink(url)) return@forEach
            val prefix = line.substring(0, m.range.first).trim().trim('|', '-', ':', '：', ' ').trim()
            val label = prefix.ifBlank { url.substringAfterLast('/').substringBeforeLast('.').ifBlank { url } }
            items += itemFromLink(label, url, sourceUrl, fetchedUrl, AdapterKind.URL_LIST)
        }
        return items
    }

    /** 链接是否指向一个片源插件 JS（而不是普通页面）。 */
    fun isPluginLink(url: String): Boolean {
        val clean = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) return false
        return clean.endsWith(".js") || clean.endsWith(".mjs")
    }

    private fun itemFromLink(label: String, url: String, sourceUrl: String, fetchedUrl: String, adapter: AdapterKind): PluginItem {
        val resolved = if (url.startsWith("http://") || url.startsWith("https://")) url else ManifestParser.resolveUrl(url, fetchedUrl)
        val decodedName = runCatching { URLDecoder.decode(label, "UTF-8") }.getOrDefault(label)
        val fallbackId = resolved.substringAfterLast('/').substringBefore('?').substringBeforeLast('.').ifBlank { resolved }
        return PluginItem(
            id = fallbackId,
            name = decodedName.ifBlank { fallbackId },
            version = "-",
            url = resolved,
            sourceManifest = sourceUrl,
            adapterId = adapter.id
        )
    }

    private fun looksLikeHtml(text: String, contentType: String?): Boolean {
        if (contentType?.contains("html", true) == true) return true
        val head = text.take(600).lowercase(Locale.ROOT)
        return head.contains("<!doctype") || head.contains("<html") || head.contains("<body") || head.contains("<a ")
    }

    private fun stripTags(html: String): String = html
        .replace(Regex("(?s)<[^>]+>"), " ")
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")
        .replace(Regex("\\s+"), " ")
}

/**
 * GitHub 仓库扫描适配器：不要求仓库提供 manifest.json。
 *
 * 流程（纯解析部分在这里，网络请求在 [PluginRepository]）：
 * 1. 从仓库地址/raw 地址解析出 owner / repo / branch；
 * 2. 请求 jsDelivr 的仓库文件清单 API（data.jsdelivr.com，比 GitHub API 更稳且不限流）；
 * 3. 过滤出插件 JS 候选（优先 plugins/ 目录）；
 * 4. 逐个下载 JS，用 [JsMetaParser] 读 meta 生成插件。
 */
object RepoScan {

    data class RepoRef(val owner: String, val repo: String, val branch: String = "main")

    /** 识别仓库引用：支持 github.com/owner/repo、/tree/branch、raw.githubusercontent 与 jsDelivr 地址。 */
    fun parseRef(input: String?): RepoRef? {
        val text = input?.trim().orEmpty()
        if (text.isEmpty()) return null
        Regex("""^https?://(?:www\.)?github\.com/([^/]+)/([^/?#]+)(?:/tree/([^/?#]+))?""").find(text)?.let { m ->
            val repo = m.groupValues[2].removeSuffix(".git")
            return RepoRef(m.groupValues[1], repo, m.groupValues[3].ifBlank { "main" })
        }
        Regex("""^https?://raw\.githubusercontent\.com/([^/]+)/([^/]+)/([^/]+)/""").find(text)?.let { m ->
            return RepoRef(m.groupValues[1], m.groupValues[2], m.groupValues[3])
        }
        Regex("""^https?://cdn\.jsdelivr\.net/gh/([^/@]+)/([^/@]+)@([^/]+)/""").find(text)?.let { m ->
            return RepoRef(m.groupValues[1], m.groupValues[2], m.groupValues[3])
        }
        return null
    }

    fun flatApiUrl(ref: RepoRef): String =
        "https://data.jsdelivr.com/v1/package/gh/${ref.owner}/${ref.repo}@${ref.branch}/flat"

    fun cdnUrl(ref: RepoRef, path: String): String {
        val p = if (path.startsWith("/")) path else "/$path"
        return "https://cdn.jsdelivr.net/gh/${ref.owner}/${ref.repo}@${ref.branch}$p"
    }

    /** 从 jsDelivr flat API 的响应里挑出插件 JS 候选路径（以 / 开头的仓库内路径）。 */
    fun jsCandidates(flatJson: String, max: Int = 40): List<String> {
        val files = runCatching { JSONObject(flatJson).optJSONArray("files") }.getOrNull() ?: return emptyList()
        val all = (0 until files.length()).mapNotNull { files.optJSONObject(it)?.optString("name") }
            .filter { it.isNotBlank() }
        val pluginDirs = all.filter { p ->
            val lower = p.lowercase(Locale.ROOT)
            lower.endsWith(".js") && !lower.contains("node_modules") &&
                (lower.startsWith("/plugins/") || lower.startsWith("/plugin/") || lower.contains("/plugins/"))
        }
        if (pluginDirs.isNotEmpty()) return pluginDirs.sorted().take(max)

        val rootOrSrc = all.filter { p ->
            val lower = p.lowercase(Locale.ROOT)
            if (!lower.endsWith(".js") || lower.contains("node_modules")) return@filter false
            val depth = lower.count { it == '/' }
            val base = lower.substringAfterLast('/')
            if (depth <= 1) {
                // 根目录下的 .js：排除构建配置与打包产物
                !base.contains(".config.") && base != "index.js" && base != "main.js" && base != "app.js" && base != "bundle.js" && base != "vite.config.js"
            } else {
                depth <= 3 && (lower.contains("/src/") || lower.contains("/dist/") || lower.contains("/scripts/"))
            }
        }
        return rootOrSrc.sorted().take(max)
    }

    /** 仓库里根本没插件时可读的错误提示。 */
    fun emptyMessage(ref: RepoRef): String =
        "仓库 ${ref.owner}/${ref.repo}@${ref.branch} 里没找到可解析的插件 JS（需要 plugins/*.js 或根目录 JS，且含 export const meta）"
}
