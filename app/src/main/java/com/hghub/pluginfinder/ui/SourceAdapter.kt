package com.hghub.pluginfinder.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.hghub.pluginfinder.R
import com.hghub.pluginfinder.data.AdapterKind
import com.hghub.pluginfinder.data.ManifestUrls
import com.hghub.pluginfinder.data.SourceCatalog
import com.hghub.pluginfinder.data.SourceDef
import com.hghub.pluginfinder.data.SourceOutcome
import com.hghub.pluginfinder.databinding.ItemSourceHeaderBinding
import com.hghub.pluginfinder.databinding.ItemSourceRowBinding

/** 插件源页的一行：分组标题 或 一个源。 */
sealed class SourceRow {
    data class Header(val group: String, val hint: String) : SourceRow()
    data class Row(val url: String, val def: SourceDef?, val outcome: SourceOutcome?) : SourceRow()
}

class SourceAdapter(
    private val onClick: (String) -> Unit,
    private val onRemove: (String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val rows = mutableListOf<SourceRow>()

    fun submit(list: List<SourceRow>) {
        rows.clear()
        rows.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int =
        if (rows[position] is SourceRow.Header) TYPE_HEADER else TYPE_ROW

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemSourceHeaderBinding.inflate(inflater, parent, false))
        } else {
            RowHolder(ItemSourceRowBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is SourceRow.Header -> (holder as HeaderHolder).bind(row)
            is SourceRow.Row -> (holder as RowHolder).bind(row, onClick, onRemove)
        }
    }

    override fun getItemCount(): Int = rows.size

    class HeaderHolder(private val binding: ItemSourceHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: SourceRow.Header) {
            binding.sourceGroupTitle.text = row.group
            binding.sourceGroupHint.text = row.hint
        }
    }

    class RowHolder(private val binding: ItemSourceRowBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: SourceRow.Row, onClick: (String) -> Unit, onRemove: (String) -> Unit) {
            val ctx = binding.root.context
            val def = row.def
            val outcome = row.outcome

            binding.sourceName.text = SourceCatalog.displayName(row.url)
            binding.sourceBadge.text = when {
                def?.badge?.isNotBlank() == true -> def!!.badge
                def != null -> ctx.getString(R.string.source_builtin_badge)
                else -> ctx.getString(R.string.source_custom_badge)
            }
            binding.sourceRepo.text = ManifestUrls.repoLabel(row.url) ?: row.url
            binding.sourceDesc.text = def?.desc ?: ctx.getString(R.string.source_custom_desc)

            binding.sourceAdapter.text = when {
                outcome == null || outcome.adapterLabel.isBlank() -> ctx.getString(R.string.adapter_pending)
                outcome.adapterId == AdapterKind.REPO_SCAN.id -> outcome.adapterLabel
                else -> outcome.adapterLabel
            }

            val status = when {
                outcome == null -> ctx.getString(R.string.status_not_fetched)
                !outcome.ok -> ctx.getString(R.string.status_failed) + "：" + (outcome.error ?: "")
                outcome.fromCache -> ctx.getString(R.string.status_cache_fallback) + " · " + ctx.getString(R.string.count_format, outcome.count)
                else -> ctx.getString(R.string.count_format, outcome.count) + " · " + Formats.clock(outcome.at)
            }
            binding.sourceStatus.text = status

            binding.sourceRemove.visibility = if (def == null) View.VISIBLE else View.GONE
            binding.sourceRemove.setOnClickListener { onRemove(row.url) }
            binding.sourceCard.setOnClickListener { onClick(row.url) }
        }
    }

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ROW = 1
    }
}
