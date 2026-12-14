package com.hghub.pluginfinder.data

import java.util.Locale

/**
 * 插件内容分类器（v2.0 新增）。
 *
 * 设计原则：
 * 1. 纯关键词打分，离线、可解释、可单测；不依赖任何模型或网络；
 * 2. 成人内容单独判定且优先级最高（避免被误归到「动漫」「影视」）；
 * 3. 主分类之外再给最多 1 个次要分类 + 最多 2 个特性标签（HLS / 直链 / 多线路 / 采集接口 …）；
 * 4. 关键词同时覆盖简繁（動漫 / 动漫、影視 / 影视），对港台仓库更友好。
 */
object Categories {

    const val ALL = "全部"
    const val OTHER = "其他"
    const val ADULT = "成人"
    const val GENERAL = "综合影视"
    const val MOVIE = "电影"
    const val SERIES = "剧集"
    const val ANIME = "动漫"
    const val SHORT = "短剧"
    const val VARIETY = "综艺"
    const val DOC = "纪录片"
    const val SPORT = "体育"
    const val MUSIC = "音乐"
    const val LIVE = "直播"
    const val SEARCH = "搜索工具"
    const val CHAT = "吃瓜资讯"

    /** 展示顺序：影视在前，成人/其他放最后；同分时也按这个顺序取主分类。 */
    val DISPLAY: List<String> = listOf(
        GENERAL, MOVIE, SERIES, ANIME, SHORT, VARIETY, DOC, SPORT, MUSIC, LIVE, SEARCH, CHAT, ADULT, OTHER
    )

    val DESCRIPTIONS: Map<String, String> = mapOf(
        GENERAL to "影视资源站 / 采集接口 / 综合片源",
        MOVIE to "电影、大片、4K 片库",
        SERIES to "电视剧、韩剧、美剧、追剧站",
        ANIME to "动漫、番剧、Anime 站",
        SHORT to "短剧、漫剧、微短剧",
        VARIETY to "综艺、真人秀",
        DOC to "纪录片、探索",
        SPORT to "体育、赛事",
        MUSIC to "音乐、MV",
        LIVE to "直播、电视直播",
        SEARCH to "搜索工具、聚合搜索、网盘搜索",
        CHAT to "吃瓜、黑料、爆料资讯",
        ADULT to "成人向内容（默认需确认后显示）",
        OTHER to "尚未归类的插件"
    )

    private val KEYWORDS: Map<String, List<String>> = mapOf(
        SEARCH to listOf("搜索", "搜索引擎", "yandex", "bing", "google", "网盘", "磁力", "找片", "搜片", "资源搜索", "搜索聚合", "聚合搜索"),
        CHAT to listOf("吃瓜", "黑料", "爆料", "海角", "每日大赛", "热搜", "网红", "八卦"),
        SHORT to listOf("短剧", "短劇", "漫剧", "漫劇", "微短剧", "duanju", "爽剧", "剧场", "劇場"),
        ANIME to listOf("动漫", "動漫", "动画", "動畫", "番剧", "番劇", "anime", "hanime", "acg", "二次元", "girigiri", "agedm", "mfdm", "漫画", "漫畫"),
        VARIETY to listOf("综艺", "綜藝", "真人秀", "选秀", "脱口秀"),
        DOC to listOf("纪录", "紀錄", "记录片", "documentary", "探索", "纪实"),
        SPORT to listOf("体育", "體育", "足球", "篮球", "nba", "赛事", "球赛", "直播吧", "欧冠", "英超"),
        MUSIC to listOf("音乐", "音樂", "歌曲", "听歌", "music", "mv", "演唱会"),
        LIVE to listOf("直播", "live", "电视直播", "卫视", "衛視"),
        MOVIE to listOf("电影", "電影", "大片", "片库", "片庫", "影院", "蓝光", "高清影视", "movie", "film", "4k", "1080p"),
        SERIES to listOf("剧集", "劇集", "追剧", "追劇", "电视剧", "電視劇", "韩剧", "韓劇", "美剧", "美劇", "日剧", "日劇", "港剧", "港劇", "台剧", "连续剧", "連續劇"),
        GENERAL to listOf(
            "影视", "影視", "资源", "資源", "采集", "採集", "片源", "视频", "視頻", "点播", "點播",
            "vod", "m3u8", "hls", "直链", "直鏈", "直连", "直連", "在线观看", "在線觀看", "影音", "播放", "线路", "線路", "频道", "頻道"
        )
    )

    /** 命中即判定为成人向的强特征词（同时覆盖名称/id 与描述）。 */
    private val ADULT_STRONG = listOf(
        "avtoday", "91porn", "91porna", "91porny", "avjb", "pornhub", "xhamster", "javtiful", "manko", "ppp.porn", "supjav", "missav",
        "18porny", "18j.tv", "kkav", "rou video", "rouvideo", "麻豆", "玩偶姐姐", "糖心", "好色tv", "h動漫", "h动漫", "黄色仓库",
        "潮流av", "潮av", "av女优", "av在线", "av视频", "av片", "av综合", "av站", "av工厂", "av片源", "av天堂", "avbebe", "avmoo",
        "avple", "tokyomotion", "hanime", "91av", "918av", "国产av", "日韩av", "欧美av", "成人", "色情", "porn", "jav", "无码", "有码",
        "里番", "番号", "约炮", "約炮", "主播视频", "少妇", "探花", "蜜桃", "色花堂", "av直播", "av资源", "av影库", "av网站", "看av",
        "av网", "avapp", "av在线观看", "av视频在线", "av电影", "av影院", "av片库", "av大全", "avtv"
    )

    /** 名字里带 av 但并不是成人站的（如 4k-av 是 4K 综合影视源），先排除避免误标。 */
    private val NON_ADULT_IDS = setOf("4kav", "4k-av", "4k_av")
    private val AV_TOKEN = Regex("(?:^|[^a-z0-9])av(?:[^a-z0-9]|$)")

    private val FEATURE_RULES: List<Pair<String, List<String>>> = listOf(
        "HLS" to listOf("hls", "m3u8"),
        "直链" to listOf("直链", "直連", "直连"),
        "多线路" to listOf("多线路", "多線路", "多线"),
        "采集接口" to listOf("采集", "採集", "api.php", "资源采集", "資源採集"),
        "解析" to listOf("解析", "aes"),
        "需代理" to listOf("代理", "proxy", "需翻墙")
    )

    fun isAdult(item: PluginItem): Boolean {
        val id = item.id.lowercase(Locale.ROOT)
        if (id in NON_ADULT_IDS) return false
        val nameId = (item.name + " " + item.id).lowercase(Locale.ROOT)
        if (ADULT_STRONG.any { nameId.contains(it) }) return true
        if (AV_TOKEN.containsMatchIn(nameId)) return true
        val descUrl = ((item.description ?: "") + " " + item.url).lowercase(Locale.ROOT)
        return ADULT_STRONG.any { descUrl.contains(it) }
    }

    /**
     * 给插件打分类标签：返回 (主分类, 标签列表)。
     * 关键词命中 name/id 记 4 分，命中 description/url 记 1 分；同分按 [DISPLAY] 顺序。
     */
    fun classify(item: PluginItem): Pair<String, List<String>> {
        val nameId = (item.name + " " + item.id).lowercase(Locale.ROOT)
        val descUrl = ((item.description ?: "") + " " + item.url).lowercase(Locale.ROOT)

        val feature = featureTags(nameId, descUrl)

        if (isAdult(item)) {
            return ADULT to feature
        }

        val scores = LinkedHashMap<String, Int>()
        KEYWORDS.forEach { (cat, words) ->
            var s = 0
            words.forEach { w ->
                if (nameId.contains(w)) s += 4
                if (descUrl.contains(w)) s += 1
            }
            if (s > 0) scores[cat] = s
        }

        var primary = OTHER
        var best = 0
        DISPLAY.forEach { cat ->
            val s = scores[cat] ?: 0
            if (s > best) {
                best = s
                primary = cat
            }
        }
        if (primary == OTHER) {
            primary = fallbackCategory(nameId, descUrl)
        }

        val secondary = scores.entries
            .filter { it.key != primary && it.value >= 2 && it.key != OTHER }
            .sortedByDescending { it.value }
            .map { it.key }
            .take(1)

        return primary to (secondary + feature).take(3)
    }

    private fun featureTags(nameId: String, descUrl: String): List<String> =
        FEATURE_RULES
            .mapNotNull { (tag, words) -> if (words.any { nameId.contains(it) || descUrl.contains(it) }) tag else null }
            .take(2)

    private fun fallbackCategory(nameId: String, descUrl: String): String {
        val hint = nameId + " " + descUrl
        return if (listOf("m3u8", "vod", "api", "video", "play", "在线", "播放", "影视", "片源", "资源").any { hint.contains(it) }) {
            GENERAL
        } else {
            OTHER
        }
    }

    /** 便捷方法：返回带分类与标签的副本。 */
    fun apply(item: PluginItem): PluginItem {
        val (cat, tags) = classify(item)
        return item.copy(category = cat, tags = tags)
    }

    /** 搜索用的分类名是否有效（含「全部」）。 */
    fun isValidFilter(category: String?): Boolean = category == null || category == ALL || category in DISPLAY
}
