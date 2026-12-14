package com.hghub.pluginfinder.data

/** 内置清单源的元信息（名称、分组、说明）。 */
data class SourceDef(
    val id: String,
    /** 展示名，如「CoderL98 主库」。 */
    val name: String,
    /** owner/repo 短标签。 */
    val repo: String,
    /** 用户配置里保存的清单地址（即拉取时的源标识）。 */
    val url: String,
    /** 源分类，见 [SourceCatalog.GROUPS]。 */
    val group: String,
    val desc: String,
    val badge: String = ""
)

/**
 * 内置源目录：把 9 个默认清单按「默认源 / 社区综合 / 精品精选 / 短剧专题 / 工具搜索」细分，
 * 并负责判断任意源地址属于哪个分组（非内置即「我的自定义」）。
 */
object SourceCatalog {

    const val GROUP_DEFAULT = "默认源"
    const val GROUP_COMMUNITY = "社区综合"
    const val GROUP_CURATED = "精品精选"
    const val GROUP_SHORT = "短剧专题"
    const val GROUP_TOOL = "工具搜索"
    const val GROUP_CUSTOM = "我的自定义"

    val GROUPS: List<String> = listOf(
        GROUP_DEFAULT, GROUP_COMMUNITY, GROUP_CURATED, GROUP_SHORT, GROUP_TOOL, GROUP_CUSTOM
    )

    val GROUP_HINTS: Map<String, String> = mapOf(
        GROUP_DEFAULT to "官方风格主清单，更新最勤，优先收录",
        GROUP_COMMUNITY to "社区成员维护的综合清单，覆盖面广",
        GROUP_CURATED to "社区高星精选库，质量优先",
        GROUP_SHORT to "短剧 / 漫剧专题清单",
        GROUP_TOOL to "搜片工具、搜索引擎类插件",
        GROUP_CUSTOM to "你自己添加的清单 / 仓库 / 插件 JS（自动适配）"
    )

    val BUILTIN: List<SourceDef> = listOf(
        SourceDef(
            id = "coderl98",
            name = "CoderL98 主库",
            repo = "CoderL98/hghub-plugins",
            url = "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json",
            group = GROUP_DEFAULT,
            desc = "默认主清单：综合影视 + 短剧 + 动漫，维护最勤。",
            badge = "默认"
        ),
        SourceDef(
            id = "lionlee0724",
            name = "lionlee0724 综合库",
            repo = "lionlee0724/hghub-plugin",
            url = "https://raw.githubusercontent.com/lionlee0724/hghub-plugin/main/manifest.json",
            group = GROUP_COMMUNITY,
            desc = "社区最大清单：综合影视 + 成人 + 吃瓜资讯，收录最全。"
        ),
        SourceDef(
            id = "leohenshuai",
            name = "leohenshuai 社区库",
            repo = "leohenshuai/hghub-plugins",
            url = "https://raw.githubusercontent.com/leohenshuai/hghub-plugins/main/manifest.json",
            group = GROUP_COMMUNITY,
            desc = "综合社区清单：短剧、影视与成人向插件。"
        ),
        SourceDef(
            id = "skfunghk",
            name = "skfunghk 社区库",
            repo = "skfunghk/hghub-plugins",
            url = "https://raw.githubusercontent.com/skfunghk/hghub-plugins/main/manifest.json",
            group = GROUP_COMMUNITY,
            desc = "社区清单：动漫、影视与短剧。"
        ),
        SourceDef(
            id = "rensr0",
            name = "Rensr0 社区库",
            repo = "Rensr0/hghub-plugins",
            url = "https://raw.githubusercontent.com/Rensr0/hghub-plugins/main/manifest.json",
            group = GROUP_COMMUNITY,
            desc = "社区清单：影视与短剧。"
        ),
        SourceDef(
            id = "poisonhs",
            name = "poisonhs 精品库",
            repo = "poisonhs/HGhub-Plugin",
            url = "https://raw.githubusercontent.com/poisonhs/HGhub-Plugin/main/manifest/manifest.json",
            group = GROUP_CURATED,
            desc = "社区高星精选库（649★），含多个资源采集接口；清单在子目录。",
            badge = "649★"
        ),
        SourceDef(
            id = "davncl",
            name = "davncl 短剧专题库",
            repo = "davncl-star/hghub-hongguo-plugins",
            url = "https://raw.githubusercontent.com/davncl-star/hghub-hongguo-plugins/main/dist/manifest.json",
            group = GROUP_SHORT,
            desc = "短剧 / 漫剧为主，含 x果短剧系列；清单在 dist 子目录。"
        ),
        SourceDef(
            id = "brady2037",
            name = "brady2037 短剧库",
            repo = "brady2037/hghub-plugin",
            url = "https://raw.githubusercontent.com/brady2037/hghub-plugin/main/manifest.json",
            group = GROUP_SHORT,
            desc = "短剧合集清单。"
        ),
        SourceDef(
            id = "beihaisir",
            name = "Beihaisir 工具库",
            repo = "Beihaisir/HGhub-plugins",
            url = "https://raw.githubusercontent.com/Beihaisir/HGhub-plugins/main/manifest.json",
            group = GROUP_TOOL,
            desc = "搜片工具：俄网搜索（Yandex 网页搜索 + Bing 回落）。"
        )
    )

    /** 默认源地址（顺序即合并优先级，见 [PluginMerge]）。 */
    val DEFAULT_ORDER: List<String> = BUILTIN.map { it.url }

    private val byUrl: Map<String, SourceDef> = BUILTIN.associateBy { it.url }

    fun find(url: String?): SourceDef? = url?.let { byUrl[it.trim()] }

    fun isBuiltin(url: String?): Boolean = find(url) != null

    /** 源分组；内置源按目录分组，其余归「我的自定义」。 */
    fun groupOf(url: String?): String = find(url)?.group ?: GROUP_CUSTOM

    /** 源展示名；内置用目录名，自定义用 owner/repo 标签或主机名。 */
    fun displayName(url: String?): String {
        val text = url?.trim().orEmpty()
        if (text.isEmpty()) return "未知来源"
        find(text)?.let { return it.name }
        return ManifestUrls.repoLabel(text) ?: text
    }
}
