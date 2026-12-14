package com.hghub.pluginfinder.data

/**
 * 推荐页的选品规则（纯函数，方便单测）。
 *
 * 五个栏目：
 * 1. [dailyPicks]  编辑精选：白名单插件按天轮换，每天 6 个，天天有新鲜感；
 * 2. [multiListed] 多库收录：被 ≥2 个清单同时收录的口碑插件；
 * 3. [toolItems]   工具 & 搜索：搜索工具、直播、吃瓜资讯等非影视类插件；
 * 4. [freshItems]  新发现：本次刷新相比上次缓存新出现的插件；
 * 5. [topRated]    高星推荐：社区高星仓库（649★）里的插件。
 */
object RecommendRules {

    const val MORE = "更多 ›"

    fun dailyPicks(items: List<PluginItem>, dayIndex: Long, count: Int = 6): List<PluginItem> {
        val featured = items.filter { it.featured }.sortedBy { it.name.lowercase() }
        if (featured.isEmpty()) return emptyList()
        val n = featured.size
        val start = ((dayIndex % n) + n).toInt() % n
        return (0 until minOf(count, n)).map { i -> featured[(start + i) % n] }
    }

    fun multiListed(items: List<PluginItem>, count: Int = 8): List<PluginItem> =
        items.filter { it.listedBy >= 2 }
            .sortedWith(compareByDescending<PluginItem> { it.listedBy }.thenBy { it.name.lowercase() })
            .take(count)

    fun toolItems(items: List<PluginItem>, count: Int = 8): List<PluginItem> =
        items.filter { it.displayCategory == Categories.SEARCH || it.displayCategory == Categories.LIVE || it.displayCategory == Categories.CHAT }
            .sortedBy { it.name.lowercase() }
            .take(count)

    fun freshItems(items: List<PluginItem>, freshIds: Set<String>, count: Int = 8): List<PluginItem> {
        if (freshIds.isEmpty()) return emptyList()
        return items.filter { it.id in freshIds }
            .sortedBy { it.name.lowercase() }
            .take(count)
    }

    fun topRated(items: List<PluginItem>, count: Int = 6): List<PluginItem> =
        items.filter { SourceCatalog.find(it.sourceManifest)?.group == SourceCatalog.GROUP_CURATED }
            .sortedBy { it.name.lowercase() }
            .take(count)
}
