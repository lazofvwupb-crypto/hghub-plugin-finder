package com.hghub.pluginfinder.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptersTest {

    private val manifestUrl = "https://raw.githubusercontent.com/owner/repo/main/manifest.json"

    @Test
    fun parsesJsonManifestAsJsonAdapter() {
        val body = """{"name":"demo","plugins":[{"id":"x","name":"X 源","version":"2.0","url":"https://cdn.example.com/x.js"}]}"""
        val outcome = AdapterPipeline.parse(body, manifestUrl, manifestUrl)
        assertEquals(AdapterKind.JSON, outcome.adapter)
        assertEquals(1, outcome.items.size)
        assertEquals("X 源", outcome.items[0].name)
        assertEquals(manifestUrl, outcome.items[0].sourceManifest)
        assertEquals(AdapterKind.JSON.id, outcome.items[0].adapterId)
    }

    @Test
    fun parsesSinglePluginJs() {
        val js = """
            export const meta = {
              id: "demo",
              name: "演示插件",
              version: "1.0.0",
              description: "演示用插件"
            };
            export default { search() { return []; } };
        """.trimIndent()
        val outcome = AdapterPipeline.parse(js, "https://cdn.example.com/plugins/demo.js", "https://cdn.example.com/plugins/demo.js")
        assertEquals(AdapterKind.SINGLE_JS, outcome.adapter)
        assertEquals("demo", outcome.items[0].id)
        assertEquals("演示插件", outcome.items[0].name)
        assertEquals("1.0.0", outcome.items[0].version)
        assertEquals("演示用插件", outcome.items[0].description)
    }

    @Test
    fun parsesMarkdownLinkList() {
        val body = """
            # 我的插件
            - [示例插件](https://cdn.example.com/demo.js)
            - [另一个](https://cdn.example.com/other.mjs?raw=1)
            - [普通网页](https://example.com/about)
        """.trimIndent()
        val outcome = AdapterPipeline.parse(body, "https://raw.githubusercontent.com/owner/repo/main/README.md", "https://raw.githubusercontent.com/owner/repo/main/README.md")
        assertEquals(AdapterKind.MARKDOWN, outcome.adapter)
        assertEquals(2, outcome.items.size)
        assertEquals("示例插件", outcome.items[0].name)
    }

    @Test
    fun parsesHtmlLinkPage() {
        val body = """<html><body><h1>列表</h1><a href="https://cdn.example.com/demo.js">示例插件</a></body></html>"""
        val outcome = AdapterPipeline.parse(body, "https://example.com/list.html", "https://example.com/list.html", "text/html")
        assertEquals(AdapterKind.HTML, outcome.adapter)
        assertEquals(1, outcome.items.size)
        assertEquals("示例插件", outcome.items[0].name)
    }

    @Test
    fun parsesPlainUrlList() {
        val body = "示例插件 | https://cdn.example.com/demo.js\nhttps://cdn.example.com/demo2.js\n"
        val outcome = AdapterPipeline.parse(body, "https://example.com/urls.txt", "https://example.com/urls.txt")
        assertEquals(AdapterKind.URL_LIST, outcome.adapter)
        assertEquals(2, outcome.items.size)
    }

    @Test
    fun unrecognizedBodyThrowsAdapterException() {
        val error = runCatching {
            AdapterPipeline.parse("<p>这里没有任何插件链接</p>", "https://example.com/a", "https://example.com/a", "text/html")
        }.exceptionOrNull()
        assertTrue(error is AdapterException)
    }

    @Test
    fun repoScanParsesRefsAndCandidates() {
        assertEquals(
            RepoScan.RepoRef("owner", "repo", "dev"),
            RepoScan.parseRef("https://github.com/owner/repo/tree/dev")
        )
        assertEquals(
            RepoScan.RepoRef("owner", "repo", "main"),
            RepoScan.parseRef("https://raw.githubusercontent.com/owner/repo/main/manifest.json")
        )
        assertEquals(
            RepoScan.RepoRef("owner", "repo", "v2"),
            RepoScan.parseRef("https://cdn.jsdelivr.net/gh/owner/repo@v2/plugins/a.js")
        )
        assertEquals(null, RepoScan.parseRef("https://example.com/nothing"))

        val flat = """{"files":[{"name":"/README.md"},{"name":"/plugins/a.js"},{"name":"/plugins/b.js"},{"name":"/node_modules/x.js"},{"name":"/src/index.js"}]}"""
        assertEquals(listOf("/plugins/a.js", "/plugins/b.js"), RepoScan.jsCandidates(flat))

        val flatRoot = """{"files":[{"name":"/README.md"},{"name":"/demo.js"},{"name":"/vite.config.js"},{"name":"/package.json"}]}"""
        assertEquals(listOf("/demo.js"), RepoScan.jsCandidates(flatRoot))
    }
}
