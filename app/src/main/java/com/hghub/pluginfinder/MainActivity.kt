package com.hghub.pluginfinder

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.hghub.pluginfinder.data.Categories
import com.hghub.pluginfinder.data.FetchResult
import com.hghub.pluginfinder.data.PluginItem
import com.hghub.pluginfinder.data.PluginRepository
import com.hghub.pluginfinder.data.PluginStore
import com.hghub.pluginfinder.data.RecommendRules
import com.hghub.pluginfinder.data.SourceCatalog
import com.hghub.pluginfinder.databinding.ActivityMainBinding
import com.hghub.pluginfinder.ui.AdultGate
import com.hghub.pluginfinder.ui.CategoryAdapter
import com.hghub.pluginfinder.ui.CategoryCard
import com.hghub.pluginfinder.ui.Formats
import com.hghub.pluginfinder.ui.HomeRow
import com.hghub.pluginfinder.ui.PluginAdapter
import com.hghub.pluginfinder.ui.RecommendAdapter
import com.hghub.pluginfinder.ui.SourceAdapter
import com.hghub.pluginfinder.ui.SourceRow
import kotlinx.coroutines.launch

/**
 * 首页（v2.0）：
 *  - 推荐：每日精选 / 多清单收录 / 新发现 / 工具 / 口碑好源
 *  - 分类：卡片式分类入口（成人分类需先确认）
 *  - 全部：搜索框 + 分类 Chip + 列表（原 v1 主界面）
 *  - 源：内置 9 个清单源（含适配器）/ 自定义源 / 拉取状态
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var pluginAdapter: PluginAdapter
    private lateinit var recAdapter: RecommendAdapter
    private lateinit var catAdapter: CategoryAdapter
    private lateinit var sourceAdapter: SourceAdapter

    private var allItems: List<PluginItem> = emptyList()
    private var currentCategory: String = Categories.ALL
    private var adultUnlocked: Boolean = false
    private var refreshing: Boolean = false
    private var lastFetchAt: Long = 0L
    private var lastFromCache: Boolean = false
    private var lastErrors: List<String> = emptyList()
    private var lastOutcomes: List<com.hghub.pluginfinder.data.SourceOutcome> = emptyList()
    private var freshIds: Set<String> = emptySet()
    private var sourcesSnapshot: List<String> = emptyList()

    private val addSourceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == RESULT_OK) {
            sourcesSnapshot = AppGraph.store(this).sources()
            refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        setupLists()
        setupTabs()
        setupSearch()
        setupSourceTab()
        setupRefresh()

        loadFromStore()
        binding.bottomNav.selectedItemId = R.id.nav_recommend
        showTab(R.id.nav_recommend)
        refresh()
    }

    private fun store(): PluginStore = AppGraph.store(this)
    private fun repository(): PluginRepository = AppGraph.repository(this)

    private fun setupLists() {
        pluginAdapter = PluginAdapter { item ->
            startActivity(PluginDetailActivity.intent(this, item))
        }
        binding.pluginList.layoutManager = LinearLayoutManager(this)
        binding.pluginList.adapter = pluginAdapter

        recAdapter = RecommendAdapter(
            onClick = { item -> startActivity(PluginDetailActivity.intent(this, item)) },
            onMore = { action -> openListFromAction(action) }
        )
        binding.recList.layoutManager = LinearLayoutManager(this)
        binding.recList.adapter = recAdapter

        catAdapter = CategoryAdapter { card -> onCategoryCardClick(card) }
        binding.catList.layoutManager = LinearLayoutManager(this)
        binding.catList.adapter = catAdapter

        sourceAdapter = SourceAdapter(
            onClick = { url -> openSourceList(url) },
            onRemove = { url -> confirmRemoveSource(url) }
        )
        binding.sourceList.layoutManager = LinearLayoutManager(this)
        binding.sourceList.adapter = sourceAdapter
    }

    private fun setupTabs() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }
    }

    private fun showTab(id: Int) {
        binding.tabRecommend.isVisible = id == R.id.nav_recommend
        binding.tabCategories.isVisible = id == R.id.nav_categories
        binding.tabAll.isVisible = id == R.id.nav_all
        binding.tabSources.isVisible = id == R.id.nav_sources
        if (id == R.id.nav_sources) {
            renderSources()
        }
    }

    private fun setupSearch() {
        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                applyFilters()
            }
        })
    }

    private fun setupSourceTab() {
        binding.btnAddSource.setOnClickListener {
            addSourceLauncher.launch(Intent(this, AddSourceActivity::class.java))
        }
        binding.btnRestoreDefaults.setOnClickListener { confirmRestoreDefaults() }
    }

    private fun setupRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary)
        binding.swipeRefresh.setOnRefreshListener {
            binding.swipeRefresh.isRefreshing = false
            refresh()
        }
        binding.recSwipe.setColorSchemeResources(R.color.brand_primary)
        binding.recSwipe.setOnRefreshListener {
            binding.recSwipe.isRefreshing = false
            refresh()
        }
        binding.sourceSwipe.setColorSchemeResources(R.color.brand_primary)
        binding.sourceSwipe.setOnRefreshListener {
            binding.sourceSwipe.isRefreshing = false
            refresh()
        }
    }

    // ===== 数据 =====

    private fun loadFromStore() {
        val s = store()
        lastFetchAt = s.lastFetchAt()
        lastFromCache = false
        lastOutcomes = s.loadOutcomes()
        freshIds = s.loadFreshIds()
        sourcesSnapshot = s.sources()
        val cached = s.loadCache()
        if (cached.isNotEmpty()) {
            allItems = cached
            renderContent()
        } else {
            allItems = emptyList()
            showEmpty(getString(R.string.loading_plugins), getString(R.string.recommend_empty_hint))
            binding.statusText.text = getString(R.string.loading_plugins)
            binding.statusText.isVisible = true
            binding.recEmptyView.isVisible = false
            binding.recList.isVisible = false
            renderSources()
        }
    }

    override fun onResume() {
        super.onResume()
        val latest = store().sources()
        val sourcesChanged = latest != sourcesSnapshot
        if (sourcesChanged) {
            sourcesSnapshot = latest
            renderSources()
        }
        val stale = System.currentTimeMillis() - store().lastFetchAt() > STALE_MS
        if (sourcesChanged || allItems.isEmpty() || stale) {
            refresh()
        }
    }

    private fun refresh() {
        if (refreshing) return
        refreshing = true
        binding.topProgress.isVisible = true
        if (allItems.isEmpty()) {
            binding.statusText.text = getString(R.string.loading_plugins)
        }
        lifecycleScope.launch {
            val result: FetchResult = runCatching { repository().fetchPlugins() }
                .getOrElse { e ->
                    FetchResult(
                        items = emptyList(),
                        errors = listOf(e.message ?: e.javaClass.simpleName),
                        fromCache = false,
                        outcomes = emptyList()
                    )
                }
            refreshing = false
            binding.topProgress.isVisible = false
            binding.swipeRefresh.isRefreshing = false
            binding.recSwipe.isRefreshing = false
            binding.sourceSwipe.isRefreshing = false

            lastErrors = result.errors
            lastFromCache = result.fromCache
            lastFetchAt = store().lastFetchAt()
            freshIds = result.freshIds
            lastOutcomes = result.outcomes
            sourcesSnapshot = store().sources()
            if (result.items.isNotEmpty()) {
                allItems = result.items
            }
            renderContent()

            if (result.errors.isNotEmpty() && result.items.isNotEmpty()) {
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.sources_partial_fail, result.errors.size),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // ===== 渲染 =====

    private fun renderContent() {
        rebuildChips()
        applyFilters()
        renderRecommend()
        renderCategories()
        renderSources()
    }

    private fun rebuildChips() {
        binding.chipGroup.removeAllViews()
        val counts = allItems.groupingBy { it.displayCategory }.eachCount()
        val cats = mutableListOf(Categories.ALL)
        Categories.DISPLAY.forEach { cat ->
            val n = counts[cat] ?: 0
            val show = when (cat) {
                Categories.ADULT -> true
                Categories.OTHER -> n > 0 || currentCategory == cat
                else -> n > 0 || currentCategory == cat
            }
            if (show) cats += cat
        }
        if (currentCategory !in cats) currentCategory = Categories.ALL
        cats.forEach { cat ->
            val chip = Chip(this)
            chip.text = if (cat == Categories.ADULT && !adultUnlocked) {
                getString(R.string.adult_chip_locked)
            } else {
                cat
            }
            chip.isCheckable = true
            chip.isChecked = cat == currentCategory
            chip.setOnClickListener { onChipClicked(cat) }
            binding.chipGroup.addView(chip)
        }
    }

    private fun onChipClicked(cat: String) {
        if (cat == Categories.ADULT && !adultUnlocked) {
            AdultGate.confirm(this) {
                adultUnlocked = true
                currentCategory = Categories.ADULT
                rebuildChips()
                applyFilters()
                renderRecommend()
            }
            rebuildChips()
            return
        }
        currentCategory = cat
        rebuildChips()
        applyFilters()
    }

    private fun passesAdult(item: PluginItem): Boolean =
        adultUnlocked || !Categories.isAdult(item)

    private fun applyFilters() {
        val q = binding.searchInput.text?.toString().orEmpty().trim()
        val pool = allItems.filter { passesAdult(it) }
        val visible = pool.filter { item ->
            (currentCategory == Categories.ALL || item.displayCategory == currentCategory) && item.matches(q)
        }
        pluginAdapter.submit(visible)
        binding.statusText.isVisible = true
        binding.statusText.text = buildStatus(visible.size, pool.size, q)
        when {
            allItems.isEmpty() -> showEmpty(
                if (refreshing) getString(R.string.loading_plugins) else getString(R.string.no_plugins_found),
                if (refreshing) getString(R.string.recommend_empty_hint) else getString(R.string.no_plugins_found_hint)
            )
            visible.isEmpty() -> showEmpty(
                getString(R.string.no_plugins_found),
                getString(R.string.search_no_result_hint)
            )
            else -> {
                binding.emptyView.isVisible = false
                binding.pluginList.isVisible = true
            }
        }
    }

    private fun showEmpty(title: String, hint: String) {
        binding.emptyTitle.text = title
        binding.emptyHint.text = hint
        binding.emptyView.isVisible = true
        binding.pluginList.isVisible = false
    }

    private fun buildStatus(visibleCount: Int, totalCount: Int, q: String): String {
        if (allItems.isEmpty() && refreshing) return getString(R.string.loading_plugins)
        val base = if (q.isNotEmpty() || currentCategory != Categories.ALL) {
            getString(R.string.count_filtered_format, visibleCount, totalCount)
        } else {
            getString(R.string.count_multi_format, visibleCount, countDistinctSources(allItems))
        }
        var s = base
        if (lastFetchAt > 0) s += " · " + getString(R.string.update_time_format, Formats.clock(lastFetchAt))
        if (lastFromCache) s += " · " + getString(R.string.cached_hint)
        return s
    }

    private fun countDistinctSources(items: List<PluginItem>): Int =
        items.mapNotNull { SourceCatalog.find(it.sourceManifest)?.repo ?: it.sourceManifest }.distinct().size

    private fun renderRecommend() {
        val visible = allItems.filter { passesAdult(it) }
        val day = Formats.dayIndex()
        val rows = mutableListOf<HomeRow>()
        fun section(title: String, sub: String, list: List<PluginItem>, action: String) {
            if (list.isEmpty()) return
            rows += HomeRow.Header(title, sub, action)
            list.forEach { rows += HomeRow.PluginRow(it) }
        }
        section(
            getString(R.string.section_daily), getString(R.string.section_daily_sub),
            RecommendRules.dailyPicks(visible, day), PluginListActivity.MODE_FEATURED
        )
        section(
            getString(R.string.section_multi), getString(R.string.section_multi_sub),
            RecommendRules.multiListed(visible), PluginListActivity.MODE_MULTI
        )
        section(
            getString(R.string.section_fresh), getString(R.string.section_fresh_sub),
            RecommendRules.freshItems(visible, freshIds), PluginListActivity.MODE_FRESH
        )
        section(
            getString(R.string.section_tools), getString(R.string.section_tools_sub),
            RecommendRules.toolItems(visible), PluginListActivity.MODE_TOOLS
        )
        section(
            getString(R.string.section_top), getString(R.string.section_top_sub),
            RecommendRules.topRated(visible), PluginListActivity.MODE_CURATED
        )
        recAdapter.submit(rows)
        binding.recEmptyView.isVisible = rows.isEmpty()
        binding.recList.isVisible = rows.isNotEmpty()
    }

    private fun renderCategories() {
        val counts = allItems.groupingBy { it.displayCategory }.eachCount()
        val cards = mutableListOf<CategoryCard>()
        Categories.DISPLAY.forEach { cat ->
            val n = counts[cat] ?: 0
            if (cat == Categories.OTHER && n == 0) return@forEach
            val locked = cat == Categories.ADULT && !adultUnlocked
            val samples = if (locked) {
                ""
            } else {
                allItems.filter { it.displayCategory == cat && passesAdult(it) }
                    .sortedByDescending { it.listedBy }
                    .take(3)
                    .joinToString(" · ") { it.name }
            }
            cards += CategoryCard(
                category = cat,
                count = n,
                desc = Categories.DESCRIPTIONS[cat].orEmpty(),
                samples = samples,
                locked = locked
            )
        }
        catAdapter.submit(cards)
    }

    private fun renderSources() {
        val srcs = sourcesSnapshot.ifEmpty { store().sources() }
        val byUrl = lastOutcomes.associateBy { it.url }
        val rows = mutableListOf<SourceRow>()
        for (g in SourceCatalog.GROUPS) {
            val urls = srcs.filter { SourceCatalog.groupOf(it) == g }
            if (urls.isEmpty()) continue
            rows += SourceRow.Header(g, SourceCatalog.GROUP_HINTS[g].orEmpty())
            urls.forEach { u ->
                rows += SourceRow.Row(u, SourceCatalog.find(u), byUrl[u])
            }
        }
        sourceAdapter.submit(rows)
        binding.sourceHint.text = getString(R.string.source_hint) + " · " +
            getString(R.string.source_fetch_tip, srcs.size)
    }

    // ===== 交互 =====

    private fun openListFromAction(action: String) {
        val (title, mode) = when (action) {
            PluginListActivity.MODE_FEATURED -> "每日精选" to PluginListActivity.MODE_FEATURED
            PluginListActivity.MODE_MULTI -> "多清单收录" to PluginListActivity.MODE_MULTI
            PluginListActivity.MODE_FRESH -> "新发现" to PluginListActivity.MODE_FRESH
            PluginListActivity.MODE_TOOLS -> "工具与搜索" to PluginListActivity.MODE_TOOLS
            else -> "口碑好源" to PluginListActivity.MODE_CURATED
        }
        startActivity(
            PluginListActivity.intent(
                this,
                mode = mode,
                title = title,
                adultUnlocked = adultUnlocked
            )
        )
    }

    private fun onCategoryCardClick(card: CategoryCard) {
        if (card.category == Categories.ADULT && !adultUnlocked) {
            AdultGate.confirm(this) {
                adultUnlocked = true
                rebuildChips()
                renderRecommend()
                renderCategories()
                applyFilters()
                startActivity(
                    PluginListActivity.intent(
                        this,
                        mode = PluginListActivity.MODE_CATEGORY,
                        category = Categories.ADULT,
                        title = Categories.ADULT,
                        adultUnlocked = true
                    )
                )
            }
            return
        }
        startActivity(
            PluginListActivity.intent(
                this,
                mode = PluginListActivity.MODE_CATEGORY,
                category = card.category,
                title = card.category,
                adultUnlocked = adultUnlocked
            )
        )
    }

    private fun openSourceList(url: String) {
        startActivity(
            PluginListActivity.intent(
                this,
                mode = PluginListActivity.MODE_SOURCE,
                title = SourceCatalog.displayName(url),
                adultUnlocked = adultUnlocked,
                sourceUrl = url
            )
        )
    }

    private fun confirmRemoveSource(url: String) {
        AlertDialog.Builder(this)
            .setTitle(R.string.remove_source_title)
            .setMessage(getString(R.string.remove_source_msg, SourceCatalog.displayName(url)))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.remove) { _, _ ->
                val s = store()
                s.setSources(s.sources() - url)
                sourcesSnapshot = s.sources()
                Toast.makeText(this, R.string.removed, Toast.LENGTH_SHORT).show()
                renderSources()
                refresh()
            }
            .show()
    }

    private fun confirmRestoreDefaults() {
        val current = store().sources()
        if (current == PluginStore.DEFAULT_SOURCES) {
            Toast.makeText(this, R.string.restored_defaults, Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.restore_default)
            .setMessage(R.string.restore_defaults_msg)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.restore_default) { _, _ ->
                store().resetSources()
                sourcesSnapshot = store().sources()
                Toast.makeText(this, R.string.restored_defaults, Toast.LENGTH_SHORT).show()
                renderSources()
                refresh()
            }
            .show()
    }

    // ===== 菜单 =====

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                refresh()
                true
            }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        private const val STALE_MS = 10 * 60 * 1000L
    }
}
