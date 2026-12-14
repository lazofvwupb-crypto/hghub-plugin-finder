package com.hghub.pluginfinder

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.hghub.pluginfinder.data.ManifestUrls
import com.hghub.pluginfinder.data.PluginStore
import com.hghub.pluginfinder.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var store: PluginStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        store = AppGraph.store(this)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.sourceInput.setText(store.sources().joinToString("\n"))
        binding.defaultSourceText.text =
            getString(R.string.default_source_label) + "\n" + store.defaultSources().joinToString("\n")

        binding.btnSave.setOnClickListener {
            val lines = binding.sourceInput.text?.toString()
                .orEmpty()
                .split('\n', '\r', ',', ' ')
            val (sources, rejected) = ManifestUrls.normalizeAll(lines)
            if (sources.isEmpty()) {
                toast(getString(R.string.invalid_source))
                return@setOnClickListener
            }
            store.setSources(sources)
            binding.sourceInput.setText(sources.joinToString("\n"))
            toast(
                if (rejected.isEmpty()) getString(R.string.sources_saved)
                else getString(R.string.sources_saved_with_skipped, rejected.size)
            )
        }

        binding.btnRestore.setOnClickListener {
            store.resetSources()
            binding.sourceInput.setText(store.sources().joinToString("\n"))
            toast(getString(R.string.sources_restored))
        }

        binding.btnClearCache.setOnClickListener {
            val n = store.clearCache()
            toast(getString(R.string.cache_cleared, n))
        }
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }
}
