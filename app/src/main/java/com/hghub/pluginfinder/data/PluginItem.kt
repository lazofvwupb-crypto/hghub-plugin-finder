package com.hghub.pluginfinder.data

/**
 * 插件清单中的一条片源插件。
 *
 * HGhub / HPP 插件生态里的清单字段并不完全统一，这里做成宽松模型：
 * 只要清单里能拿到 id（或名称）和一个可下载的 JS 地址，就当作可用插件。
 *
 * v2.0 新增：分类（category）、标签（tags）、收录数（listedBy）、是否编辑精选（featured）、
 * 适配器标识（adapterId）。旧字段保持兼容，老缓存读进来后仍可用。
 */
data class PluginItem(
    val id: String,
    val name: String,
    val version: String,
    val url: String,
    val description: String? = null,
    val author: String? = null,
    val homepage: String? = null,
    val sourceManifest: String? = null,
    /** 主分类，取值见 [Categories.DISPLAY]；空串表示尚未分类。 */
    val category: String = "",
    /** 二级标签：次要分类 + 特性标签（HLS / 直链 / 多线路 / 采集接口 等）。 */
    val tags: List<String> = emptyList(),
    /** 有几个清单收录了这个站点（按名称去重后累计，≥2 表示社区多个仓库都收录）。 */
    val listedBy: Int = 1,
    /** 编辑精选（内置白名单，见 [PluginMerge.FEATURED_NAMES]）。 */
    val featured: Boolean = false,
    /** 适配器标识，见 [AdapterKind.id]。 */
    val adapterId: String = ""
) {
    /** 供搜索/过滤使用的合并索引文本。 */
    val searchIndex: String by lazy {
        listOf(
            id, name, version, description.orEmpty(), author.orEmpty(),
            category, tags.joinToString(" ")
        )
            .joinToString(" ")
            .lowercase()
    }

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return searchIndex.contains(q)
    }

    /** 实际展示用的分类名（老数据没有分类时归到「其他」）。 */
    val displayCategory: String
        get() = category.ifBlank { Categories.OTHER }

    /** 来源仓库短标签，如 CoderL98/hghub-plugins。 */
    val repoLabel: String?
        get() = ManifestUrls.repoLabel(sourceManifest)
}

/** 一次拉取的结果，带上失败来源信息，便于在界面上说明。 */
data class FetchResult(
    val items: List<PluginItem>,
    val errors: List<String> = emptyList(),
    val fromCache: Boolean = false,
    val manifestSuccess: Int = 0,
    val manifestTotal: Int = 0,
    /** 每个源本次的适配/拉取结果（源管理页展示用）。 */
    val outcomes: List<SourceOutcome> = emptyList(),
    /** 相比上次缓存新出现的插件 id（首次安装时为空集，避免把全部条目当「新发现」）。 */
    val freshIds: Set<String> = emptySet()
)

/** 单个清单源的拉取 + 适配结果。 */
data class SourceOutcome(
    val url: String,
    val ok: Boolean,
    val count: Int = 0,
    /** 适配器 id，见 [AdapterKind.id]。 */
    val adapterId: String = "",
    val adapterLabel: String = "",
    /** 本次是否用了旧缓存兜底。 */
    val fromCache: Boolean = false,
    val error: String? = null,
    val at: Long = 0L
)
