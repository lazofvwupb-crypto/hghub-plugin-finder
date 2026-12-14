package com.hghub.pluginfinder.data

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

/**
 * 联网集成校验：真实拉取默认清单并解析，确认线上数据仍能被 App 吃下。
 *
 * 断网/被墙时自动跳过（assumeTrue），不会让离线构建失败。
 */
class LiveManifestIntegrationTest {

    private val manifestUrl = "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json"

    private fun get(url: String): String? = runCatching {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", "HGhubPluginFinder/1.1 (JVM test)")
        conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
    }.getOrNull()

    @Test
    fun liveManifestParsesIntoPlayablePlugins() {
        val body = get(manifestUrl)
        assumeTrue("清单不可达，跳过联网校验", body != null && body.isNotBlank())

        val items = ManifestParser.parse(body!!, manifestUrl)
        assertTrue("应至少解析出 1 个插件", items.isNotEmpty())
        assertTrue("每个插件都必须有可下载的 JS 绝对地址",
            items.all { it.url.startsWith("https://") })
        assertTrue("插件 id 不应重复", items.map { it.id }.distinct().size == items.size)

        // 抽查一个插件的 JS 是否真的能下载
        val sample = items.first()
        val js = get(sample.url)
        assumeTrue("样本 JS 不可达，跳过该断言", js != null)
        assertTrue("插件 JS 内容过短，疑似 404 页面", (js!!.length) > 500)
        assertTrue("插件 JS 里应含 HPP 相关实现（hpp/plugin 关键字之一）",
            js.contains("hpp", ignoreCase = true) || js.contains("plugin", ignoreCase = true))

        println("在线清单解析成功：${items.size} 个插件；样本 ${sample.id} JS ${js.length} 字符")
    }

    /** 子目录清单（manifest 不在仓库根、url 用 ../ 或同目录相对路径）也要能解析出绝对地址。 */
    @Test
    fun liveNestedManifestsResolveRelativePaths() {
        val cases = listOf(
            "https://raw.githubusercontent.com/poisonhs/HGhub-Plugin/main/manifest/manifest.json" to 10,
            "https://raw.githubusercontent.com/davncl-star/hghub-hongguo-plugins/main/dist/manifest.json" to 20
        )
        var checked = 0
        cases.forEach { (url, minCount) ->
            val body = get(url)
            if (body.isNullOrBlank()) return@forEach
            val items = ManifestParser.parse(body, url)
            assertTrue("$url 应至少解析出 $minCount 个插件，实际 ${items.size}", items.size >= minCount)
            assertTrue("$url 的 JS 地址必须是绝对地址", items.all { it.url.startsWith("https://") })
            assertTrue("$url 的 JS 地址不应残留 ../", items.none { it.url.contains("/../") })
            println("子目录清单 $url 解析出 ${items.size} 个插件，样本 ${items.first().url}")
            checked++
        }
        assumeTrue("子目录清单均不可达，跳过联网校验", checked > 0)
    }
}
