package com.hghub.pluginfinder.data

import java.util.Locale

/**
 * 多清单合并：把若干「清单地址 -> 插件列表」合并成一份去重结果。
 *
 * v2.0 规则：
 * 1. 同一个插件 id（没有 id 时用 JS 地址兜底）只保留第一次出现的那个，来源按清单列表顺序决定优先级；
 * 2. 名称相同（忽略大小写与首尾空格）也视为同一个站点（不同仓库给同一站点起的 id 常带各自前缀）；
 * 3. 同名条目会被合并并累计 [PluginItem.listedBy]（被几个不同清单收录）；
 * 4. 合并后统一做内容分类（[Categories.apply]）与编辑精选标记；
 * 5. 排序：内容分类顺序（综合影视→电影→…→其他）→ 收录数降序 → 名称。
 * 6. 纯函数，不碰网络和文件，便于单元测试。
 */
object PluginMerge {

    /**
     * 编辑精选白名单（小写名称）：来自默认主库、实测稳定且在社区被多个仓库收录的口碑插件。
     * 推荐页的「编辑精选」栏目只展示这些；名单保持精简（约 10 个）。
     */
    val FEATURED_NAMES: Set<String> = setOf(
        "4k-av", "小苹果", "俄网搜索", "短剧天堂", "hdmoli", "片库", "豆花电影网", "独播库", "好好看", "奈飞工厂"
    )

    private val DISPLAY_ORDER: Map<String, Int> = Categories.DISPLAY.withIndex().associate { it.value to it.index }

    fun merge(results: List<Pair<String, List<PluginItem>>>): List<PluginItem> {
        class Acc(var item: PluginItem, val sources: MutableSet<String>)

        val byKey = LinkedHashMap<String, Acc>()
        val keyByName = HashMap<String, String>()

        results.forEach { (sourceUrl, list) ->
            val sourceKey = sourceUrl.ifBlank { list.firstOrNull()?.sourceManifest.orEmpty() }
            list.forEach { raw ->
                val nameKey = raw.name.trim().lowercase(Locale.ROOT)
                val idKey = raw.id.ifBlank { raw.url }
                if (idKey.isBlank()) return@forEach
                val canonical = keyByName[nameKey] ?: idKey
                val existing = byKey[canonical]
                if (existing == null) {
                    byKey[canonical] = Acc(raw.copy(sourceManifest = sourceKey.ifBlank { raw.sourceManifest }), mutableSetOf(sourceKey))
                    if (nameKey.isNotEmpty()) keyByName.putIfAbsent(nameKey, canonical)
                } else {
                    existing.sources += sourceKey
                    val cur = existing.item
                    existing.item = cur.copy(
                        description = cur.description ?: raw.description,
                        author = cur.author ?: raw.author,
                        homepage = cur.homepage ?: raw.homepage,
                        version = if (cur.version.isBlank() || cur.version == "-") raw.version else cur.version
                    )
                }
            }
        }

        return byKey.values
            .map { acc ->
                val withCount = acc.item.copy(listedBy = acc.sources.size.coerceAtLeast(1))
                val classified = Categories.apply(withCount)
                classified.copy(featured = classified.name.trim().lowercase(Locale.ROOT) in FEATURED_NAMES)
            }
            .sortedWith(
                compareBy<PluginItem>(
                    { DISPLAY_ORDER[it.displayCategory] ?: 99 },
                    { -it.listedBy },
                    { it.name.lowercase(Locale.ROOT) }
                )
            )
    }
}
