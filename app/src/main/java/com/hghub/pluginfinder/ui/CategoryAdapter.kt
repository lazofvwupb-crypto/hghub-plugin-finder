package com.hghub.pluginfinder.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hghub.pluginfinder.R
import com.hghub.pluginfinder.data.Categories
import com.hghub.pluginfinder.databinding.ItemCategoryCardBinding

/** 分类页的一张卡片：分类名、插件数、说明、代表插件。 */
data class CategoryCard(
    val category: String,
    val count: Int,
    val desc: String,
    val samples: String,
    val locked: Boolean
)

class CategoryAdapter(
    private val onClick: (CategoryCard) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.ViewHolder>() {

    private val items = mutableListOf<CategoryCard>()

    fun submit(list: List<CategoryCard>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemCategoryCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(items[position], onClick)

    override fun getItemCount(): Int = items.size

    class ViewHolder(private val binding: ItemCategoryCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(card: CategoryCard, onClick: (CategoryCard) -> Unit) {
            val ctx = binding.root.context
            binding.catName.text = if (card.locked && card.category == Categories.ADULT) {
                ctx.getString(R.string.adult_card_name)
            } else {
                card.category
            }
            binding.catCount.text = if (card.locked) {
                ctx.getString(R.string.adult_locked_count)
            } else {
                ctx.getString(R.string.category_card_count, card.count)
            }
            binding.catDesc.text = if (card.locked) ctx.getString(R.string.adult_locked_desc) else card.desc
            if (card.samples.isBlank()) {
                binding.catSamples.visibility = View.GONE
            } else {
                binding.catSamples.visibility = View.VISIBLE
                binding.catSamples.text = card.samples
            }
            binding.catCard.setOnClickListener { onClick(card) }
        }
    }
}
