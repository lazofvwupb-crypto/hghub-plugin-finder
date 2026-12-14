package com.hghub.pluginfinder.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/**
 * 清单解析器：把各家插件清单的 JSON 归一成 [PluginItem]。
 *
 * 故意做得宽松——HGhub / HPP 生态里清单格式不统一，常见的几种都要能吃下：
 * 1. 顶层数组：[ {...}, {...} ]
 * 2. 对象包裹：{ "plugins": [...] }（也支持 sources / data / list / items / extensions / entries）
 * 3. id 到对象的映射：{ "4kav": { "url": ... } }
 * 4. 单个对象：{ "id": ..., "url": ... }
 *
 * 不依赖 Android 上下文，纯函数式，便于单测。
 */
object ManifestParser {

    /** 解析整份清单，返回可用的插件列表（拿不到 JS 地址的条目会被丢弃）。 */
    fun parse(body: String, manifestUrl: String): List<PluginItem> {
        val text = body.trim()
        if (text.isEmpty()) return emptyList()
        return parseEntries(text).mapNotNull { entry -> normalize(entry, manifestUrl) }
    }

    fun parseEntries(body: String): List<JSONObject> {
        val text = body.trim()
        if (text.isEmpty()) return emptyList()

        if (text.startsWith("[")) {
            val array = JSONArray(text)
            return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
        }

        if (text.startsWith("{")) {
            val obj = JSONObject(text)
            val wrappedKeys = listOf("plugins", "sources", "data", "list", "items", "extensions", "entries")
            for (key in wrappedKeys) {
                val array = obj.optJSONArray(key) ?: continue
                return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
            }
            // 也接受 { "id": { ... } } 这种以 id 为键的映射
            val mapped = obj.keys().asSequence()
                .mapNotNull { k -> obj.optJSONObject(k) }
                .filter { it.has("url") || it.has("js") || it.has("downloadUrl") }
                .toList()
            if (mapped.isNotEmpty()) return mapped

            return listOf(obj)
        }

        return emptyList()
    }

    fun normalize(entry: JSONObject, manifestUrl: String): PluginItem? {
        val url = firstString(entry, "url", "js", "downloadUrl", "download_url", "file", "script", "path", "src")
            ?: return null
        if (url.isBlank()) return null

        val resolvedUrl = resolveUrl(url, manifestUrl)
        val id = firstString(entry, "id", "pluginId", "plugin_id", "slug", "key", "code")
            ?: resolvedUrl.substringAfterLast('/').substringBeforeLast('.').ifBlank { resolvedUrl }
        val name = firstString(entry, "name", "title", "label", "displayName") ?: id

        return PluginItem(
            id = id,
            name = name,
            version = firstString(entry, "version", "ver", "v", "tag") ?: "-",
            url = resolvedUrl,
            description = firstString(entry, "description", "desc", "intro", "summary"),
            author = firstString(entry, "author", "owner", "by"),
            homepage = firstString(entry, "homepage", "home", "site", "repo", "repository", "html_url")
        )
    }

    /** 相对地址按清单 URL 解析成绝对地址。 */
    fun resolveUrl(url: String, baseUrl: String): String {
        if (url.startsWith("http://") || url.startsWith("https://")) return url
        return runCatching { URI(baseUrl).resolve(url).toString() }.getOrDefault(url)
    }

    private fun firstString(obj: JSONObject, vararg keys: String): String? {
        for (key in keys) {
            if (!obj.has(key) || obj.isNull(key)) continue
            val value = obj.opt(key)
            if (value is String && value.isNotBlank()) return value
        }
        return null
    }
}
