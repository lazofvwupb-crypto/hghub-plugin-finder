package com.hghub.pluginfinder

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.hghub.pluginfinder.data.Categories
import com.hghub.pluginfinder.data.PluginItem
import com.hghub.pluginfinder.data.RecommendRules
import com.hghub.pluginfinder.data.SourceCatalog
import com.hghub.pluginfinder.databinding.ActivityPluginListBinding
import com.hghub.pluginfinder.ui.AdultGate
import com.hghub.pluginfinder.ui.Formats
import com.hghub.pluginfinder.ui.PluginAdapter
import kotlinx.coroutines.launch

/**
 * 二级列表页：推荐板块的「更多」、分类卡片、某个清单源里面的插件都从这里进入。
 * 支持搜索、分类 Chip（仅分类模式）、下拉刷新。
 */
class PluginListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPluginListBinding
    private lateinit var adapter: PluginAdapter

    private var baseItems: List<PluginItem> = emptyList()
    private var currentCategory: String = Categories.ALL
    private var adultUnlocked: Boolean = false
    private var mode: String = MODE_CATEGORY
    private var sourceUrl: String? = null

    private val launchDetail = { item: PluginItem ->
        startActivity(PluginDetailActivity.intent(this, item))
        Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPluginListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_CATEGORY
        adultUnlocked = intent.getBooleanExtra(EXTRA_ADULT, false)
        sourceUrl = intent.getStringExtra(EXTRA_SOURCE_URL)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.all_plugins_title)
        val initialQuery = intent.getStringExtra(EXTRA_QUERY).orEmpty()

        binding.toolbar.title = title
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = PluginAdapter { item -> launchDetail(item) }
        binding.pluginList.layoutManager = LinearLayoutManager(this)
        binding.pluginList.adapter = adapter

        binding.searchInput.setText(initialQuery)
        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilters()
        })

        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary)
        binding.swipeRefresh.setOnRefreshListener {
            binding.swipeRefresh.isRefreshing = false
            reload()
        }

        loadBase()
        rebuildChips()
        applyFilters()

        if (baseItems.isEmpty()) {
            reload()
        }
    }

    private fun loadBase() {
        val all = AppGraph.store(this).loadCache()
        baseItems = when (mode) {
            MODE_FEATURED -> all.filter { it.featured }
            MODE_MULTI -> all.filter { it.listedBy >= 2 }
            MODE_TOOLS -> all.filter { it.displayCategory in setOf(Categories.SEARCH, Categories.LIVE, Categories.CHAT) }
            MODE_FRESH -> {
                val fresh = AppGraph.store(this).loadFreshIds()
                all.filter { it.id in fresh }
            }
            MODE_CURATED -> all.filter { SourceCatalog.groupOf(it.sourceManifest) == SourceCatalog.GROUP_CURATED }
            MODE_SOURCE -> all.filter { it.sourceManifest == sourceUrl }
            MODE_CATEGORY -> {
                val cat = intent.getStringExtra(EXTRA_CATEGORY)
                if (cat.isNullOrBlank()) {
                    all
                } else {
                    currentCategory = cat
                    all.filter { it.displayCategory == cat }
                }
            }
            else -> all
        }
        // 分类模式下，榜单模式（精选/多库/工具/新发现/口碑）是跨分类的，Chip 只做过滤。
    }

    private fun reload() {
        binding.swipeRefresh.isRefreshing = true
        lifecycleScope.launch {
            val result = runCatching { AppGraph.repository(this@PluginListActivity).fetchPlugins() }
                .getOrNull()
            binding.swipeRefresh.isRefreshing = false
            if (result != null && result.items.isNotEmpty()) {
                loadBase()
                rebuildChips()
                applyFilters()
            }
        }
    }

    private fun rebuildChips() {
        val showChips = mode == MODE_CATEGORY || mode == MODE_FEATURED || mode == MODE_MULTI ||
            mode == MODE_TOOLS || mode == MODE_FRESH || mode == MODE_CURATED
        binding.chipGroup.isVisible = showChips
        if (!showChips) return
        binding.chipGroup.removeAllViews()
        val counts = baseItems.groupingBy { it.displayCategory }.eachCount()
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
        val pool = baseItems.filter { passesAdult(it) }
        val visible = pool.filter { item ->
            (currentCategory == Categories.ALL || item.displayCategory == currentCategory) &&
                item.matches(q)
        }
        adapter.submit(visible)
        binding.statusText.isVisible = true
        binding.statusText.text = buildStatus(visible.size, pool.size, q)
        when {
            baseItems.isEmpty() -> showEmpty(
                getString(R.string.no_plugins_found),
                when (mode) {
                    MODE_CATEGORY -> getString(R.string.category_empty_hint)
                    MODE_SOURCE -> getString(R.string.source_empty_hint)
                    else -> getString(R.string.no_plugins_found_hint)
                }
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
        val filtered = q.isNotEmpty() || currentCategory != Categories.ALL
        val base = if (filtered) {
            getString(R.string.count_filtered_format, visibleCount, totalCount)
        } else {
            getString(R.string.count_format, visibleCount)
        }
        val at = AppGraph.store(this).lastFetchAt()
        return if (at > 0) base + " · " + getString(R.string.update_time_format, Formats.clock(at)) else base
    }

    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_CATEGORY = "category"
        const val EXTRA_TITLE = "title"
        const val EXTRA_QUERY = "query"
        const val EXTRA_ADULT = "adult_unlocked"
        const val EXTRA_SOURCE_URL = "source_url"

        const val MODE_CATEGORY = "category"
        const val MODE_FEATURED = "featured"
        const val MODE_MULTI = "multi"
        const val MODE_TOOLS = "tools"
        const val MODE_FRESH = "fresh"
        const val MODE_CURATED = "curated"
        const val MODE_SOURCE = "source"

        fun intent(
            context: Context,
            mode: String = MODE_CATEGORY,
            category: String = Categories.ALL,
            title: String = "全部插件",
            query: String = "",
            adultUnlocked: Boolean = false,
            sourceUrl: String? = null
        ): Intent = Intent(context, PluginListActivity::class.java).apply {
            putExtra(EXTRA_MODE, mode)
            putExtra(EXTRA_CATEGORY, category)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_QUERY, query)
            putExtra(EXTRA_ADULT, adultUnlocked)
            if (sourceUrl != null) putExtra(EXTRA_SOURCE_URL, sourceUrl)
        }
    }
}
