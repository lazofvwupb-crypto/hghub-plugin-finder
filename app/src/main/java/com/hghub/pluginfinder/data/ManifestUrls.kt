package com.hghub.pluginfinder.data

    /**
     * 把用户随手粘贴的地址规整成可用的清单地址。
 *
 * 常见输入：
 * - https://github.com/CoderL98/hghub-plugins                -> raw.githubusercontent.com/.../main/manifest.json
 * - https://github.com/CoderL98/hghub-plugins/tree/main/xx  -> raw + /xx/manifest.json
 * - https://raw.githubusercontent.com/.../manifest.json     -> 原样
 * - 任意 https 地址                                          -> 原样（自己就是清单）
 */
object ManifestUrls {

    private const val RAW_HOST = "https://raw.githubusercontent.com"

    fun normalize(input: String): String? {
        val text = input.trim()
        if (text.isEmpty()) return null
        if (!text.startsWith("http://") && !text.startsWith("https://")) return null

        if (text.startsWith(RAW_HOST)) return text

        val github = Regex("""^https?://(?:www\.)?github\.com/([^/]+)/([^/?#]+)(?:/tree/([^/?#]+)(/[^?#]*)?)?/?$""")
            .find(text)
        if (github != null) {
            val (owner, repo, branchRaw, subPathRaw) = github.destructured
            val branch = branchRaw.ifBlank { "main" }
            val sub = subPathRaw.trim('/').takeIf { it.isNotEmpty() }?.plus("/") ?: ""
            return "$RAW_HOST/$owner/$repo/$branch/${sub}manifest.json"
        }

        val gitlab = Regex("""^https?://(?:www\.)?gitlab\.com/([^/]+)/([^/?#]+)/?$""").find(text)
        if (gitlab != null) {
            val (owner, repo) = gitlab.destructured
            return "https://gitlab.com/$owner/$repo/-/raw/main/manifest.json"
        }

        return text
    }

    /** 批量规整并去重，返回 (可用地址, 被丢弃的行)。 */
    fun normalizeAll(lines: List<String>): Pair<List<String>, List<String>> {
        val ok = mutableListOf<String>()
        val bad = mutableListOf<String>()
        lines.map(String::trim)
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val normalized = normalize(line)
                if (normalized == null) bad += line else if (!ok.contains(normalized)) ok += normalized
            }
        return ok to bad
    }

    /**
     * 从清单地址里取出「谁的清单」这种短标签，用于列表分组与来源展示：
     * - raw.githubusercontent.com/owner/repo/branch/...  -> owner/repo
     * - cdn.jsdelivr.net/gh/owner/repo@branch/...        -> owner/repo
     * - gitlab.com/owner/repo/-/raw/...                  -> owner/repo
     * - 其他地址                                          -> 主机名
     */
    fun repoLabel(sourceUrl: String?): String? {
        val text = sourceUrl?.trim().orEmpty()
        if (text.isEmpty()) return null

        val raw = Regex("""^https?://raw\.githubusercontent\.com/([^/]+)/([^/]+)/""").find(text)
        if (raw != null) return "${raw.groupValues[1]}/${raw.groupValues[2]}"

        val jsdelivr = Regex("""^https?://cdn\.jsdelivr\.net/gh/([^/@]+)/([^/@]+)@""").find(text)
        if (jsdelivr != null) return "${jsdelivr.groupValues[1]}/${jsdelivr.groupValues[2]}"

        val gitlab = Regex("""^https?://gitlab\.com/([^/]+)/([^/]+)/-/raw/""").find(text)
        if (gitlab != null) return "${gitlab.groupValues[1]}/${gitlab.groupValues[2]}"

        // v2.0：用户直接粘贴的 GitHub 仓库主页 / 子目录页
        val githubPage = Regex("""^https?://(?:www\.)?github\.com/([^/]+)/([^/?#]+)""").find(text)
        if (githubPage != null) return "${githubPage.groupValues[1]}/${githubPage.groupValues[2].removeSuffix(".git")}"

        return runCatching { java.net.URI(text).host }.getOrNull()?.removePrefix("www.")
    }

    /**
     * 给 GitHub raw 清单找一个 jsDelivr 镜像地址，用于主地址被墙/超时时的兜底：
     * raw.githubusercontent.com/owner/repo/branch/path -> cdn.jsdelivr.net/gh/owner/repo@branch/path
     * 非 raw 地址返回 null（没有通用镜像可用）。
     */
    fun mirrorOf(sourceUrl: String?): String? {
        val text = sourceUrl?.trim().orEmpty()
        if (text.isEmpty()) return null
        val raw = Regex("""^https?://raw\.githubusercontent\.com/([^/]+)/([^/]+)/([^/]+)/(.+)$""").find(text)
            ?: return null
        val (owner, repo, branch, path) = raw.destructured
        return "https://cdn.jsdelivr.net/gh/$owner/$repo@$branch/$path"
    }
}
