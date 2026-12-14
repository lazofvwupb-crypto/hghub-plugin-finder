package com.hghub.pluginfinder.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 本地存储：清单源地址、上次成功时间、离线缓存、已下载插件记录。
 * 全部基于 SharedPreferences + 应用私有目录，不依赖数据库框架。
 */
class PluginStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val cacheFile = File(context.filesDir, "plugin_cache.json")
    private val outcomesFile = File(context.filesDir, "source_outcomes.json")
    private val pluginDir = File(context.filesDir, "plugins").apply { mkdirs() }

    init {
        // 1.1 时代「恢复默认」会把两条旧默认源写进偏好，这里升级成新的一批默认源，
        // 否则老用户升级后仍只看到原来那一个库。
        val raw = prefs.getString(KEY_SOURCES, null)
        if (raw != null) {
            val list = raw.split('\n').map(String::trim).filter { it.isNotEmpty() }
            if (list == LEGACY_DEFAULT_SOURCES) {
                prefs.edit().remove(KEY_SOURCES).apply()
            }
        }
    }

    /** 用户配置的清单源；为空则使用内置默认源。 */
    fun sources(): List<String> {
        val raw = prefs.getString(KEY_SOURCES, null) ?: return DEFAULT_SOURCES
        val list = raw.split('\n').map(String::trim).filter { it.isNotEmpty() }
        return list.ifEmpty { DEFAULT_SOURCES }
    }

    fun setSources(sources: List<String>) {
        val clean = sources.map(String::trim).filter { it.isNotEmpty() }.distinct()
        prefs.edit().putString(KEY_SOURCES, clean.joinToString("\n")).apply()
    }

    fun resetSources() {
        prefs.edit().remove(KEY_SOURCES).apply()
    }

    /** 内置默认清单源，供设置页展示与恢复。 */
    fun defaultSources(): List<String> = DEFAULT_SOURCES

    /** 清除清单缓存与已下载插件，返回清除的文件数。 */
    fun clearCache(): Int {
        var removed = 0
        runCatching { if (cacheFile.exists() && cacheFile.delete()) removed++ }
        runCatching { if (outcomesFile.exists() && outcomesFile.delete()) removed++ }
        runCatching {
            pluginDir.listFiles()?.forEach { file -> if (file.delete()) removed++ }
        }
        prefs.edit().remove(KEY_LAST_FETCH).apply()
        return removed
    }

    fun lastFetchAt(): Long = prefs.getLong(KEY_LAST_FETCH, 0L)

    fun markFetched() {
        prefs.edit().putLong(KEY_LAST_FETCH, System.currentTimeMillis()).apply()
    }

    /** 「新发现」栏目的 id 集合（最后一次刷新相比上次缓存新增的插件）。 */
    fun saveFreshIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_FRESH_IDS, ids.toSet()).apply()
    }

    fun loadFreshIds(): Set<String> = prefs.getStringSet(KEY_FRESH_IDS, emptySet())?.toSet() ?: emptySet()

    fun saveCache(items: List<PluginItem>) {
        runCatching {
            val array = JSONArray()
            items.forEach { item ->
                array.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("version", item.version)
                        put("url", item.url)
                        put("description", item.description ?: "")
                        put("author", item.author ?: "")
                        put("homepage", item.homepage ?: "")
                        put("sourceManifest", item.sourceManifest ?: "")
                        // v2.0 字段：老版本读缓存时忽略未知字段，新版本没有这些字段时走默认值
                        put("category", item.category)
                        put("tags", JSONArray(item.tags))
                        put("listedBy", item.listedBy)
                        put("featured", item.featured)
                        put("adapterId", item.adapterId)
                    }
                )
            }
            cacheFile.writeText(array.toString())
        }
    }

    fun loadCache(): List<PluginItem> {
        if (!cacheFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(cacheFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val name = o.optString("name", id)
                    val url = o.optString("url")
                    if (id.isEmpty() || url.isEmpty()) continue
                    val tagsArray = o.optJSONArray("tags")
                    val tags = if (tagsArray != null) (0 until tagsArray.length()).mapNotNull { tagsArray.optString(it).takeIf { t -> t.isNotBlank() } } else emptyList()
                    add(
                        PluginItem(
                            id = id,
                            name = name,
                            version = o.optString("version", "-"),
                            url = url,
                            description = o.optString("description").ifEmpty { null },
                            author = o.optString("author").ifEmpty { null },
                            homepage = o.optString("homepage").ifEmpty { null },
                            sourceManifest = o.optString("sourceManifest").ifEmpty { null },
                            category = o.optString("category"),
                            tags = tags,
                            listedBy = o.optInt("listedBy", 1).coerceAtLeast(1),
                            featured = o.optBoolean("featured", false),
                            adapterId = o.optString("adapterId")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    // ---- 每个源最近一次的适配/拉取结果（源管理页离线时也能看到适配器与数量） ----

    fun saveOutcomes(outcomes: List<SourceOutcome>) {
        runCatching {
            val array = JSONArray()
            outcomes.forEach { o ->
                array.put(
                    JSONObject().apply {
                        put("url", o.url)
                        put("ok", o.ok)
                        put("count", o.count)
                        put("adapterId", o.adapterId)
                        put("adapterLabel", o.adapterLabel)
                        put("fromCache", o.fromCache)
                        put("error", o.error ?: "")
                        put("at", o.at)
                    }
                )
            }
            outcomesFile.writeText(array.toString())
        }
    }

    fun loadOutcomes(): List<SourceOutcome> {
        if (!outcomesFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(outcomesFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.optJSONObject(i) ?: continue
                    val url = o.optString("url")
                    if (url.isEmpty()) continue
                    add(
                        SourceOutcome(
                            url = url,
                            ok = o.optBoolean("ok", false),
                            count = o.optInt("count", 0),
                            adapterId = o.optString("adapterId"),
                            adapterLabel = o.optString("adapterLabel"),
                            fromCache = o.optBoolean("fromCache", false),
                            error = o.optString("error").ifEmpty { null },
                            at = o.optLong("at", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    // ---- 已下载到手机的插件 ----

    fun isDownloaded(pluginId: String): Boolean = pluginFile(pluginId)?.exists() == true

    fun pluginFile(pluginId: String): File? {
        val safe = pluginId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        if (safe.isEmpty()) return null
        return File(pluginDir, "$safe.js")
    }

    fun savePlugin(pluginId: String, js: String): File? {
        val file = pluginFile(pluginId) ?: return null
        return runCatching { file.writeText(js); file }.getOrNull()
    }

    fun installedItems(): List<PluginItem> = emptyList()

    companion object {
        private const val PREFS = "hghub_plugin_finder"
        private const val KEY_SOURCES = "manifest_sources"
        private const val KEY_LAST_FETCH = "last_fetch_at"
        private const val KEY_FRESH_IDS = "fresh_ids"

        /**
         * 默认清单源：v2.0 起统一由 [SourceCatalog] 维护（9 个清单、5 个分组）。
         * 顺序即优先级：同名插件先出现的清单胜出。
         */
        val DEFAULT_SOURCES: List<String> = SourceCatalog.DEFAULT_ORDER

        /** 1.1 的旧默认源，仅用于升级时识别并清理。 */
        private val LEGACY_DEFAULT_SOURCES: List<String> = listOf(
            "https://raw.githubusercontent.com/CoderL98/hghub-plugins/main/manifest.json",
            "https://cdn.jsdelivr.net/gh/CoderL98/hghub-plugins@main/manifest.json"
        )
    }
}
