package com.hghub.pluginfinder.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hghub.pluginfinder.data.PluginItem
import com.hghub.pluginfinder.data.RecommendRules
import com.hghub.pluginfinder.databinding.ItemPluginBinding
import com.hghub.pluginfinder.databinding.ItemSectionHeaderBinding

/** 推荐页的一行：栏目标题（带「更多 ›」）或一个插件卡片。 */
sealed class HomeRow {
    data class Header(val title: String, val subtitle: String, val action: String) : HomeRow()
    data class PluginRow(val item: PluginItem) : HomeRow()
}

/**
 * 首页「推荐」Tab 的多类型列表适配器。
 * 每个栏目 = 1 个 Header + 若干 PluginRow；Header 只能「更多」跳转到全部列表的对应筛选。
 */
class RecommendAdapter(
    private val onClick: (PluginItem) -> Unit,
    private val onMore: (String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val rows = mutableListOf<HomeRow>()

    fun submit(list: List<HomeRow>) {
        rows.clear()
        rows.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (rows[position] is HomeRow.Header) TYPE_HEADER else TYPE_PLUGIN

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemSectionHeaderBinding.inflate(inflater, parent, false))
        } else {
            PluginHolder(ItemPluginBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is HomeRow.Header -> (holder as HeaderHolder).bind(row, onMore)
            is HomeRow.PluginRow -> (holder as PluginHolder).bind(row.item, onClick)
        }
    }

    override fun getItemCount(): Int = rows.size

    class HeaderHolder(private val binding: ItemSectionHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: HomeRow.Header, onMore: (String) -> Unit) {
            binding.sectionTitle.text = row.title
            binding.sectionSub.text = row.subtitle
            binding.sectionMore.text = RecommendRules.MORE
            binding.sectionMore.setOnClickListener { onMore(row.action) }
        }
    }

    class PluginHolder(private val binding: ItemPluginBinding) : RecyclerView.ViewHolder(binding.root) {
        private val delegate = PluginAdapter.ViewHolder(binding)
        fun bind(item: PluginItem, onClick: (PluginItem) -> Unit) = delegate.bind(item, onClick)
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_PLUGIN = 1
    }
}
