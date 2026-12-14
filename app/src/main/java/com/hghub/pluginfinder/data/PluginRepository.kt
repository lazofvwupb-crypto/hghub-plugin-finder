package com.hghub.pluginfinder.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 插件源仓库：从多个清单地址拉取「片源插件」列表，经适配器链解析，合并去重并落到本地缓存。
 *
 * v2.0 起，每个源都会经过 [AdapterPipeline] 自动识别格式（JSON / Markdown / HTML / 链接列表 / 单个 JS），
 * 解析不了时若是 GitHub 仓库地址则退回 [RepoScan] 仓库扫描；每个源的适配结果写入 [SourceOutcome]。
 */
class PluginRepository(context: Context) {

    private val store = PluginStore(context.applicationContext)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    /**
     * 拉取全部源。
     *
     * 行为：
     * 1. 并行请求所有源，逐个走适配器链；
     * 2. 合并去重、累计 listedBy、分类与精选标记；
     * 3. 某个源这次失败时用上次缓存里同来源的插件兜底（标 fromCache），不让它名下插件凭空消失；
     * 4. 任意源成功即保存缓存；全部失败时整体回退到本地缓存。
     */
    suspend fun fetchPlugins(): FetchResult = withContext(Dispatchers.IO) {
        val sources = store.sources()
        val previous = runCatching { store.loadCache() }.getOrDefault(emptyList())
        val previousIds = previous.map { it.id }.toSet()

        val fetched = coroutineScope {
            sources.map { url -> async { url to runCatching { fetchFrom(url) } } }.awaitAll()
        }

        val succeeded = mutableListOf<Pair<String, List<PluginItem>>>()
        val errors = mutableListOf<String>()
        val outcomeMap = LinkedHashMap<String, SourceOutcome>()
        val now = System.currentTimeMillis()

        fetched.forEach { (sourceUrl, result) ->
            result.onSuccess { outcome ->
                succeeded += sourceUrl to outcome.items
                outcomeMap[sourceUrl] = SourceOutcome(
                    url = sourceUrl, ok = true, count = outcome.items.size,
                    adapterId = outcome.adapter.id, adapterLabel = outcome.adapter.label, at = now
                )
            }.onFailure { e ->
                val msg = e.message ?: e.javaClass.simpleName
                errors += "${SourceCatalog.displayName(sourceUrl)} → $msg"
                outcomeMap[sourceUrl] = SourceOutcome(url = sourceUrl, ok = false, error = msg, at = now)
                android.util.Log.w("HGhubFinder", "源拉取失败 $sourceUrl: $msg", e)
            }
        }

        // 失败源用旧缓存兜底
        val cachedBySource = previous.groupBy { it.sourceManifest }
        val failedSources = sources.filterNot { url -> succeeded.any { it.first == url } }
        val salvaged = failedSources.mapNotNull { url ->
            cachedBySource[url]?.takeIf { it.isNotEmpty() }?.let { url to it }
        }
        salvaged.forEach { (url, cachedItems) ->
            val old = outcomeMap[url]
            outcomeMap[url] = SourceOutcome(
                url = url, ok = true, count = cachedItems.size,
                adapterId = old?.adapterId?.ifBlank { cachedItems.firstOrNull()?.adapterId.orEmpty() } ?: cachedItems.firstOrNull()?.adapterId.orEmpty(),
                adapterLabel = old?.adapterLabel?.ifBlank { AdapterKind.labelOf(cachedItems.firstOrNull()?.adapterId) } ?: AdapterKind.labelOf(cachedItems.firstOrNull()?.adapterId),
                fromCache = true, error = old?.error, at = old?.at ?: now
            )
        }

        val merged = PluginMerge.merge(succeeded + salvaged)
        val outcomes = sources.mapNotNull { outcomeMap[it] } + outcomeMap.filterKeys { it !in sources }.values

        if (merged.isNotEmpty()) {
            store.saveCache(merged)
            store.saveOutcomes(outcomes)
            store.markFetched()
            val fresh = if (previous.isNotEmpty()) merged.filter { it.id !in previousIds }.map { it.id }.toSet() else emptySet()
            store.saveFreshIds(fresh)
            FetchResult(
                items = merged,
                errors = errors,
                fromCache = false,
                manifestSuccess = succeeded.size + salvaged.size,
                manifestTotal = sources.size,
                outcomes = outcomes,
                freshIds = fresh
            )
        } else {
            val cached = previous
            FetchResult(
                items = cached,
                errors = if (errors.isEmpty()) listOf("没有可用的清单源") else errors,
                fromCache = cached.isNotEmpty(),
                manifestSuccess = 0,
                manifestTotal = sources.size,
                outcomes = outcomes
            )
        }
    }

    /** 下载插件 JS 源码（用于“下载到手机”）。 */
    suspend fun downloadPluginJs(item: PluginItem): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = httpGet(item.url)
            store.savePlugin(item.id, body)
            body
        }
    }

    /**
     * 适配测试：不写入任何状态，只返回解析结果或异常信息（添加自定义源前使用）。
     * 支持：JSON 清单 / Markdown 列表 / HTML 网页 / 链接列表 / 单个 JS / GitHub 仓库地址。
     */
    suspend fun testSource(rawUrl: String): Result<AdapterOutcome> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return@withContext Result.failure(AdapterException("地址为空"))
        runCatching { fetchFrom(trimmed) }
    }

    /**
     * 适配一个源：
     * - 直接是 .js/.mjs 地址 → 单个 JS 适配；
     * - 其余：主地址 + jsDelivr 镜像轮流尝试，每次响应体交给 [AdapterPipeline] 自动识别；
     * - 都失败且能解析出 GitHub 仓库 → 仓库扫描（repo_scan）兜底。
     */
    private fun fetchFrom(manifestUrl: String): AdapterOutcome {
        val trimmed = manifestUrl.trim()
        val cleanLower = trimmed.substringBefore('?').substringBefore('#').lowercase()
        if (cleanLower.endsWith(".js") || cleanLower.endsWith(".mjs")) {
            val body = httpGet(trimmed)
            return AdapterPipeline.parseSingleJs(body, trimmed, trimmed)
        }

        val mirror = ManifestUrls.mirrorOf(trimmed)
        val attempts = buildList {
            add(trimmed)
            if (mirror != null) add(mirror)
            add(trimmed)
            if (mirror != null) add(mirror)
        }
        var lastError: String? = null
        attempts.forEach { url ->
            val body = runCatching { httpGet(url) }.getOrElse { e ->
                lastError = e.message ?: e.javaClass.simpleName
                return@forEach
            }
            val outcome = runCatching { AdapterPipeline.parse(body, trimmed, url) }.getOrElse { e ->
                lastError = e.message ?: e.javaClass.simpleName
                return@forEach
            }
            return outcome
        }

        // GitHub 仓库兜底：没有 manifest.json 也能扫出插件
        val ref = RepoScan.parseRef(trimmed)
        if (ref != null) {
            var scanned = runCatching { scanRepo(ref, trimmed) }.getOrElse { e ->
                lastError = e.message ?: lastError
                null
            }
            if ((scanned == null || scanned.items.isEmpty()) && ref.branch == "main") {
                // 老仓库默认分支可能是 master
                scanned = runCatching { scanRepo(ref.copy(branch = "master"), trimmed) }.getOrElse { e ->
                    lastError = e.message ?: lastError
                    null
                }
            }
            if (scanned != null && scanned.items.isNotEmpty()) return scanned
        }
        throw IllegalStateException(lastError ?: "清单不可达")
    }

    /**
     * 仓库扫描：jsDelivr 文件清单 API → 过滤插件 JS → 并发抓取 → 解析 export const meta。
     * 最多抓 [MAX_SCAN_FILES] 个候选，避免大仓库拖慢整体刷新。
     */
    private fun scanRepo(ref: RepoScan.RepoRef, sourceUrl: String): AdapterOutcome {
        val flat = httpGet(RepoScan.flatApiUrl(ref))
        val candidates = RepoScan.jsCandidates(flat, MAX_SCAN_FILES)
        if (candidates.isEmpty()) throw AdapterException(RepoScan.emptyMessage(ref))

        val items: List<PluginItem> = runBlocking {
            coroutineScope {
                candidates.map { path ->
                    async(Dispatchers.IO) {
                        runCatching {
                            val cdn = RepoScan.cdnUrl(ref, path)
                            val js = httpGet(cdn)
                            val meta = JsMetaParser.parse(js)
                            if (meta.isEmpty()) null else JsMetaParser.toItem(meta, sourceUrl, cdn, AdapterKind.REPO_SCAN)
                        }.getOrNull()
                    }
                }.awaitAll()
            }
        }.filterNotNull()

        if (items.isEmpty()) throw AdapterException(RepoScan.emptyMessage(ref))
        return AdapterOutcome(items, AdapterKind.REPO_SCAN)
    }

    private fun httpGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "HGhubPluginFinder/2.0 (Android)")
            .header("Accept", "application/json,text/plain,text/markdown,text/html,*/*")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            return response.body?.string() ?: throw IllegalStateException("响应为空")
        }
    }

    companion object {
        private const val MAX_SCAN_FILES = 40
    }
}
