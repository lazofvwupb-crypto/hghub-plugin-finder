package com.hghub.pluginfinder.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesTest {

    private fun item(id: String, name: String, desc: String = "") = PluginItem(
        id = id,
        name = name,
        version = "1.0.0",
        url = "https://cdn.example.com/plugins/$id.js",
        description = desc
    )

    @Test
    fun classifiesAnimeShortDramaMovieAndSearchTool() {
        assertEquals(Categories.ANIME, Categories.classify(item("aowu", "嗷呜动漫", "动漫源：列表、详情与播放")).first)
        assertEquals(Categories.SHORT, Categories.classify(item("duanjutt", "短剧天堂", "短剧合集")).first)
        assertEquals(Categories.MOVIE, Categories.classify(item("hdmoli", "hdmoli", "高清影视 电影 4K")).first)
        assertEquals(Categories.SEARCH, Categories.classify(item("yandex", "俄网搜索", "Yandex 网页搜索，搜索引擎")).first)
    }

    @Test
    fun adultDetectionAndExemptionFor4kAv() {
        assertTrue(Categories.isAdult(item("91porn", "91porn", "成人视频")))
        assertFalse(Categories.isAdult(item("4kav", "4k-av", "4kmp 影视源")))
        assertEquals(Categories.ADULT, Categories.classify(item("91porn", "91porn", "成人视频")).first)
    }

    @Test
    fun applyFillsCategoryAndFeatureTags() {
        val out = Categories.apply(item("aowu", "嗷呜动漫", "分类、搜索、多线路详情与 HLS 播放"))
        assertEquals(Categories.ANIME, out.category)
        assertTrue(out.tags.contains("HLS"))
        assertTrue(out.tags.contains("多线路"))
    }

    @Test
    fun filterValidation() {
        assertTrue(Categories.isValidFilter(null))
        assertTrue(Categories.isValidFilter(Categories.ALL))
        assertTrue(Categories.isValidFilter(Categories.ANIME))
        assertFalse(Categories.isValidFilter("不存在的分类"))
    }
}
