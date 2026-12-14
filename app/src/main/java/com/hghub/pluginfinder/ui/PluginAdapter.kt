package com.hghub.pluginfinder.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hghub.pluginfinder.data.Categories
import com.hghub.pluginfinder.data.ManifestUrls
import com.hghub.pluginfinder.data.PluginItem
import com.hghub.pluginfinder.databinding.ItemPluginBinding

/**
 * 插件列表适配器。所有过滤在内存里完成，输入即时生效（实时搜索）。
 *
 * v2.0：展示主分类 + 收录数（多库收录）+ 特性标签（HLS / 直链 / 多线路 …）。
 */
class PluginAdapter(
    private val onClick: (PluginItem) -> Unit
) : RecyclerView.Adapter<PluginAdapter.ViewHolder>() {

    private val items = mutableListOf<PluginItem>()

    fun submit(list: List<PluginItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPluginBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(private val binding: ItemPluginBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PluginItem, onClick: (PluginItem) -> Unit) {
            val ctx = binding.root.context
            binding.pluginName.text = item.name
            binding.pluginVersion.text = item.version

            val metaParts = buildList {
                add(item.id)
                item.author?.takeIf { it.isNotBlank() }?.let { add("by $it") }
            }
            binding.pluginMeta.text = metaParts.joinToString(" · ")

            val desc = item.description?.takeIf { it.isNotBlank() }
            binding.pluginDescription.text = desc ?: item.url
            binding.pluginDescription.maxLines = if (desc == null) 1 else 2

            // 分类 / 收录数 / 特性标签
            val badges = buildList {
                val cat = item.displayCategory
                if (cat != Categories.OTHER) {
                    add(if (cat == Categories.ADULT) "🔞 " + Categories.ADULT else cat)
                }
                val listed = item.listedBy
                if (listed > 1) add(ctx.getString(com.hghub.pluginfinder.R.string.listed_by_format, listed))
                item.tags.filter { it != Categories.ADULT }.forEach { add(it) }
            }
            if (badges.isEmpty()) {
                binding.pluginBadges.visibility = View.GONE
            } else {
                binding.pluginBadges.visibility = View.VISIBLE
                binding.pluginBadges.text = badges.joinToString("  ·  ")
            }

            val repo = ManifestUrls.repoLabel(item.sourceManifest)
            if (repo.isNullOrBlank()) {
                binding.pluginSource.visibility = View.GONE
            } else {
                binding.pluginSource.visibility = View.VISIBLE
                binding.pluginSource.text = repo
            }

            binding.card.setOnClickListener { onClick(item) }
        }
    }
}
