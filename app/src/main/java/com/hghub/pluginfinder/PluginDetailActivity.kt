package com.hghub.pluginfinder

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.hghub.pluginfinder.data.Categories
import com.hghub.pluginfinder.data.PluginItem
import com.hghub.pluginfinder.databinding.ActivityDetailBinding
import kotlinx.coroutines.launch

class PluginDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailBinding
    private lateinit var item: PluginItem

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        item = fromIntent(intent)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.detailName.text = item.name
        val subtitle = buildList {
            add(getString(R.string.plugin_version) + " " + item.version)
            item.author?.takeIf { it.isNotBlank() }?.let { add(getString(R.string.plugin_author) + " " + it) }
        }.joinToString("  ·  ")
        binding.detailSubtitle.text = subtitle

        val badges = buildList {
            val cat = item.displayCategory
            if (cat != Categories.OTHER) add(if (cat == Categories.ADULT) "🔞 " + cat else cat)
            item.tags.filter { it != Categories.ADULT && it != cat }.forEach { add(it) }
            if (item.listedBy > 1) add(getString(R.string.detail_listed_format, item.listedBy))
        }
        if (badges.isEmpty()) {
            binding.detailBadges.visibility = android.view.View.GONE
        } else {
            binding.detailBadges.visibility = android.view.View.VISIBLE
            binding.detailBadges.text = badges.joinToString("  ·  ")
        }

        val desc = item.description?.takeIf { it.isNotBlank() }
        binding.detailDescription.text = desc ?: getString(R.string.plugin_description) + "：" + getString(R.string.unknown)
        binding.detailDescription.visibility = if (desc == null) android.view.View.GONE else android.view.View.VISIBLE

        binding.detailUrl.text = item.url
        binding.detailSource.text = item.sourceManifest?.let { getString(R.string.plugin_source) + ": " + it }.orEmpty()

        binding.btnCopy.setOnClickListener { copyUrl() }
        binding.btnBrowser.setOnClickListener { openInBrowser() }
        binding.btnDownload.setOnClickListener { downloadJs() }
    }

    private fun copyUrl() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("hghub-plugin-url", item.url))
        toast(getString(R.string.copied_to_clipboard))
    }

    private fun openInBrowser() {
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
        }.onFailure { toast(getString(R.string.error_loading) + "：" + it.message) }
    }

    private fun downloadJs() {
        binding.btnDownload.isEnabled = false
        binding.btnDownload.text = getString(R.string.loading)
        lifecycleScope.launch {
            val result = AppGraph.repository(this@PluginDetailActivity).downloadPluginJs(item)
            binding.btnDownload.isEnabled = true
            result.onSuccess { js ->
                toast(getString(R.string.download_ok, js.length))
                binding.btnDownload.text = getString(R.string.downloaded)
            }.onFailure { e ->
                binding.btnDownload.text = getString(R.string.download_js)
                toast(getString(R.string.download_failed, e.message ?: e.javaClass.simpleName))
            }
        }
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_NAME = "name"
        private const val EXTRA_VERSION = "version"
        private const val EXTRA_URL = "url"
        private const val EXTRA_DESC = "description"
        private const val EXTRA_AUTHOR = "author"
        private const val EXTRA_SOURCE = "source"
        private const val EXTRA_CATEGORY = "category"
        private const val EXTRA_TAGS = "tags"
        private const val EXTRA_LISTED = "listed"

        fun intent(context: Context, item: PluginItem): Intent =
            Intent(context, PluginDetailActivity::class.java).apply {
                putExtra(EXTRA_ID, item.id)
                putExtra(EXTRA_NAME, item.name)
                putExtra(EXTRA_VERSION, item.version)
                putExtra(EXTRA_URL, item.url)
                putExtra(EXTRA_DESC, item.description)
                putExtra(EXTRA_AUTHOR, item.author)
                putExtra(EXTRA_SOURCE, item.sourceManifest)
                putExtra(EXTRA_CATEGORY, item.category)
                putExtra(EXTRA_TAGS, item.tags.toTypedArray())
                putExtra(EXTRA_LISTED, item.listedBy)
            }

        private fun fromIntent(intent: Intent): PluginItem = PluginItem(
            id = intent.getStringExtra(EXTRA_ID).orEmpty(),
            name = intent.getStringExtra(EXTRA_NAME) ?: intent.getStringExtra(EXTRA_ID).orEmpty(),
            version = intent.getStringExtra(EXTRA_VERSION) ?: "-",
            url = intent.getStringExtra(EXTRA_URL).orEmpty(),
            description = intent.getStringExtra(EXTRA_DESC),
            author = intent.getStringExtra(EXTRA_AUTHOR),
            homepage = null,
            sourceManifest = intent.getStringExtra(EXTRA_SOURCE),
            category = intent.getStringExtra(EXTRA_CATEGORY).orEmpty(),
            tags = intent.getStringArrayExtra(EXTRA_TAGS)?.toList() ?: emptyList(),
            listedBy = intent.getIntExtra(EXTRA_LISTED, 1)
        )
    }
}
