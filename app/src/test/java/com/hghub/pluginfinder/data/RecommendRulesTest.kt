package com.hghub.pluginfinder.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendRulesTest {

    private fun item(
        id: String,
        name: String,
        category: String = Categories.OTHER,
        listedBy: Int = 1,
        featured: Boolean = false,
        source: String? = null
    ) = PluginItem(
        id = id,
        name = name,
        version = "1.0.0",
        url = "https://cdn.example.com/plugins/$id.js",
        sourceManifest = source,
        category = category,
        listedBy = listedBy,
        featured = featured
    )

    private val curated = "https://raw.githubusercontent.com/poisonhs/HGhub-Plugin/main/manifest/manifest.json"
    private val main = "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json"

    @Test
    fun dailyPicksRotatesByDayAndFiltersFeatured() {
        val items = listOf(
            item("a", "alpha", featured = true),
            item("b", "beta", featured = true),
            item("c", "gamma", featured = true),
            item("d", "delta", featured = false)
        )
        val day0 = RecommendRules.dailyPicks(items, 0, count = 2)
        val day1 = RecommendRules.dailyPicks(items, 1, count = 2)
        assertEquals(listOf("alpha", "beta"), day0.map { it.name })
        assertEquals(listOf("beta", "gamma"), day1.map { it.name })
        assertTrue(RecommendRules.dailyPicks(items, 5, count = 6).size == 3)
        assertTrue(RecommendRules.dailyPicks(emptyList(), 0).isEmpty())
    }

    @Test
    fun multiListedSortsByCountThenNameAndFiltersBelowTwo() {
        val items = listOf(
            item("a", "a-one", listedBy = 1),
            item("b", "b-two", listedBy = 2),
            item("c", "c-three", listedBy = 3),
            item("d", "d-two", listedBy = 2)
        )
        val out = RecommendRules.multiListed(items)
        assertEquals(listOf("c-three", "b-two", "d-two"), out.map { it.name })
    }

    @Test
    fun toolItemsKeepsOnlySearchLiveChat() {
        val items = listOf(
            item("a", "a", category = Categories.SEARCH),
            item("b", "b", category = Categories.LIVE),
            item("c", "c", category = Categories.CHAT),
            item("d", "d", category = Categories.MOVIE)
        )
        assertEquals(listOf("a", "b", "c"), RecommendRules.toolItems(items).map { it.name })
    }

    @Test
    fun freshItemsOnlyThisRefresh() {
        val items = listOf(item("a", "a"), item("b", "b"), item("c", "c"))
        assertEquals(listOf("b", "c"), RecommendRules.freshItems(items, setOf("b", "c")).map { it.id })
        assertTrue(RecommendRules.freshItems(items, emptySet()).isEmpty())
    }

    @Test
    fun topRatedUsesCuratedGroupSources() {
        val items = listOf(
            item("a", "a", source = curated),
            item("b", "b", source = main),
            item("c", "c", source = curated)
        )
        assertEquals(listOf("a", "c"), RecommendRules.topRated(items).map { it.id })
    }
}
