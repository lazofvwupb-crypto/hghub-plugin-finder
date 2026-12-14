package com.hghub.pluginfinder.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PluginMergeTest {

    private fun item(id: String, name: String, url: String = "https://x/$id.js") =
        PluginItem(id = id, name = name, version = "1.0.1", url = url)

    private val repoA = "https://raw.githubusercontent.com/owner-a/repo-a/main/manifest.json"
    private val repoB = "https://raw.githubusercontent.com/owner-b/repo-b/main/manifest.json"

    @Test
    fun duplicateIdKeepsFirstManifest() {
        val merged = PluginMerge.merge(
            listOf(
                repoA to listOf(item("4kav", "4k-av", "https://a/4kav.js")),
                repoB to listOf(item("4kav", "4k-av-fixed", "https://b/4kav.js"))
            )
        )
        assertEquals(1, merged.size)
        assertEquals("4k-av", merged.first().name)
        assertEquals("https://a/4kav.js", merged.first().url)
        assertEquals(repoA, merged.first().sourceManifest)
    }

    @Test
    fun blankIdFallsBackToUrlAsKey() {
        val merged = PluginMerge.merge(
            listOf(
                repoA to listOf(item("", "无名一号", "https://a/one.js"), item("", "无名二号", "https://a/two.js"))
            )
        )
        assertEquals(2, merged.size)
    }

    @Test
    fun resultSortedByCategoryThenListedByThenName() {
        val merged = PluginMerge.merge(
            listOf(
                repoB to listOf(item("b2", "beta")),
                repoA to listOf(item("a2", "zeta"), item("a1", "alpha"))
            )
        )
        // v2.0：同分类（都是「其他」）→ 收录数都是 1 → 按名称排序
        assertEquals(listOf("alpha", "beta", "zeta"), merged.map { it.name })
        assertEquals(
            listOf("owner-a/repo-a", "owner-b/repo-b", "owner-a/repo-a"),
            merged.map { ManifestUrls.repoLabel(it.sourceManifest) }
        )
    }

    @Test
    fun sameSiteInTwoReposCountsListedByTwo() {
        val merged = PluginMerge.merge(
            listOf(
                repoA to listOf(item("4kav", "4k-av", "https://a/4kav.js"), item("aowu", "嗷呜动漫", "https://a/aowu.js")),
                repoB to listOf(item("zhenguojian.4kav", "4k-av", "https://b/4kav.js"))
            )
        )
        val fourK = merged.first { it.name == "4k-av" }
        assertEquals(2, fourK.listedBy)
        assertEquals(repoA, fourK.sourceManifest)
        assertEquals(1, merged.first { it.name == "嗷呜动漫" }.listedBy)
    }

    @Test
    fun featuredWhitelistIsApplied() {
        val merged = PluginMerge.merge(listOf(repoA to listOf(item("4kav", "4k-av"), item("aowu", "嗷呜动漫"))))
        assertEquals(true, merged.first { it.name == "4k-av" }.featured)
        assertEquals(false, merged.first { it.name == "嗷呜动漫" }.featured)
    }

    @Test
    fun emptyInputsProduceEmptyResult() {
        assertEquals(0, PluginMerge.merge(emptyList()).size)
        assertEquals(0, PluginMerge.merge(listOf(repoA to emptyList())).size)
    }

    /** 不同仓库给同一站点起了带前缀的 id（4kav / zhenguojian.4kav），按名称再兜一层去重。 */
    @Test
    fun sameNameWithDifferentPrefixedIdsCollapses() {
        val merged = PluginMerge.merge(
            listOf(
                repoA to listOf(item("4kav", "4kav", "https://a/4kav.js")),
                repoB to listOf(item("zhenguojian.4kav", " 4KAV ", "https://b/4kav.js"))
            )
        )
        assertEquals(1, merged.size)
        assertEquals("4kav", merged.first().id)
        assertEquals(repoA, merged.first().sourceManifest)
    }
}
