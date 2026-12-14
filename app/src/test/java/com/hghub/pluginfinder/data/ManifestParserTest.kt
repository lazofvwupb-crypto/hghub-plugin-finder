package com.hghub.pluginfinder.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestParserTest {

    private val manifestUrl = "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json"

    /** 真实清单结构：{ name, description, plugins: [...] }，url 为相对路径。 */
    @Test
    fun parsesWrappedPluginsAndResolvesRelativeUrl() {
        val body = """
            {
              "name": "HGhub 插件集",
              "description": "HPP 1.0 单文件源合集。",
              "plugins": [
                {
                  "id": "4kav",
                  "name": "4k-av",
                  "version": "1.0.1",
                  "url": "plugins/4kav.js",
                  "description": "4kmp 影视源"
                },
                {
                  "id": "aowu",
                  "name": "嗷呜动漫",
                  "version": "1.0.1",
                  "url": "plugins/aowu.js"
                }
              ]
            }
        """.trimIndent()

        val items = ManifestParser.parse(body, manifestUrl)

        assertEquals(2, items.size)
        assertEquals("4kav", items[0].id)
        assertEquals("4k-av", items[0].name)
        assertEquals("1.0.1", items[0].version)
        assertEquals(
            "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/plugins/4kav.js",
            items[0].url
        )
        assertEquals("4kmp 影视源", items[0].description)
        assertEquals("1.0.1", items[1].version)
        assertEquals(null, items[1].description)
    }

    @Test
    fun parsesPlainArray() {
        val body = """[{"id":"x","name":"X","version":"2","url":"https://cdn.example.com/x.js"}]"""
        val items = ManifestParser.parse(body, manifestUrl)
        assertEquals(1, items.size)
        assertEquals("https://cdn.example.com/x.js", items[0].url)
    }

    @Test
    fun parsesIdKeyedMapping() {
        val body = """
            {
              "alpha": {"url": "a.js", "version": "1"},
              "beta": {"js": "https://e.com/b.js", "name": "Beta"}
            }
        """.trimIndent()
        val items = ManifestParser.parse(body, manifestUrl)
        assertEquals(2, items.size)
        assertTrue(items.any { it.url == "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/a.js" })
        assertTrue(items.any { it.name == "Beta" })
    }

    @Test
    fun acceptsAlternateFieldNames() {
        val entry = JSONObject(
            """{"pluginId":"p1","title":"标题","ver":"3","downloadUrl":"https://e.com/p1.js","intro":"简介","owner":"作者","repo":"https://github.com/x"}"""
        )
        val item = ManifestParser.normalize(entry, manifestUrl)!!
        assertEquals("p1", item.id)
        assertEquals("标题", item.name)
        assertEquals("3", item.version)
        assertEquals("简介", item.description)
        assertEquals("作者", item.author)
        assertEquals("https://github.com/x", item.homepage)
    }

    @Test
    fun dropsEntriesWithoutJsUrl() {
        val body = """{"plugins":[{"id":"broken","name":"Broken"},{"id":"ok","name":"OK","url":"ok.js"}]}"""
        val items = ManifestParser.parse(body, manifestUrl)
        assertEquals(1, items.size)
        assertEquals("ok", items[0].id)
    }

    @Test
    fun searchMatchesNameIdAndDescription() {
        val item = PluginItem(
            id = "aowu",
            name = "嗷呜动漫",
            version = "1.0.1",
            url = "https://e.com/aowu.js",
            description = "AES 播放解析",
            author = "someone"
        )
        assertTrue(item.matches("AOWU"))
        assertTrue(item.matches("嗷呜"))
        assertTrue(item.matches("aes"))
        assertTrue(item.matches("some"))
        assertTrue(!item.matches("4kav"))
    }

    @Test
    fun garbageInputYieldsEmptyList() {
        assertEquals(0, ManifestParser.parse("not json", manifestUrl).size)
        assertEquals(0, ManifestParser.parse("", manifestUrl).size)
        assertEquals(0, ManifestParser.parse("42", manifestUrl).size)
    }

    /** 清单放在子目录里时，url 可能是 "../plugins/x.js" 或同目录的 "x.js"，都要解析成绝对地址。 */
    @Test
    fun resolvesNestedRelativePaths() {
        val parent = ManifestParser.resolveUrl(
            "../plugins/bfzy.source.js",
            "https://raw.githubusercontent.com/poisonhs/HGhub-Plugin/main/manifest/manifest.json"
        )
        assertEquals("https://raw.githubusercontent.com/poisonhs/HGhub-Plugin/main/plugins/bfzy.source.js", parent)

        val sibling = ManifestParser.resolveUrl(
            "hongguo.js",
            "https://raw.githubusercontent.com/davncl-star/hghub-hongguo-plugins/main/dist/manifest.json"
        )
        assertEquals("https://raw.githubusercontent.com/davncl-star/hghub-hongguo-plugins/main/dist/hongguo.js", sibling)
    }
}
