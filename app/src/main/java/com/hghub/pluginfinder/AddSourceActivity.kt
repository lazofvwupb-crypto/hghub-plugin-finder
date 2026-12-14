package com.hghub.pluginfinder

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.hghub.pluginfinder.data.ManifestUrls
import com.hghub.pluginfinder.databinding.ActivityAddSourceBinding
import kotlinx.coroutines.launch

/**
 * 添加自定义清单源：输入任意清单 / 仓库页地址，「测试适配」会真的去拉一次并显示结果；
 * 「保存并刷新」写入源列表并让首页重新拉取。
 */
class AddSourceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddSourceBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddSourceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnTest.setOnClickListener { test() }
        binding.btnAdd.setOnClickListener { add() }
    }

    private fun trimmed(): String = binding.sourceInput.text?.toString().orEmpty().trim()

    private fun test() {
        val url = trimmed()
        if (url.isEmpty()) {
            Toast.makeText(this, R.string.source_url_empty, Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnTest.isEnabled = false
        binding.btnAdd.isEnabled = false
        binding.testProgress.isVisible = true
        binding.resultText.isVisible = false
        lifecycleScope.launch {
            val result = runCatching { AppGraph.repository(this@AddSourceActivity).testSource(url) }
                .getOrElse { e -> Result.failure(e) }
            binding.testProgress.isVisible = false
            binding.btnTest.isEnabled = true
            binding.btnAdd.isEnabled = true
            result.onSuccess { outcome ->
                val samples = outcome.items.take(5).joinToString("、") { it.name.ifBlank { it.id } }
                val text = getString(R.string.adapt_ok, outcome.adapter.label, outcome.items.size) +
                    if (samples.isNotEmpty()) "\n" + getString(R.string.adapt_samples, samples) else ""
                binding.resultText.text = text
                binding.resultText.isVisible = true
            }.onFailure { e ->
                binding.resultText.text = getString(R.string.adapt_failed, e.message ?: e.javaClass.simpleName)
                binding.resultText.isVisible = true
            }
        }
    }

    private fun add() {
        val raw = trimmed()
        if (raw.isEmpty()) {
            Toast.makeText(this, R.string.source_url_empty, Toast.LENGTH_SHORT).show()
            return
        }
        val url = ManifestUrls.normalize(raw) ?: raw
        val store = AppGraph.store(this)
        val current = store.sources()
        if (current.any { ManifestUrls.normalize(it) == url || it == raw }) {
            Toast.makeText(this, R.string.source_exists, Toast.LENGTH_SHORT).show()
            return
        }
        store.setSources(current + url)
        Toast.makeText(this, R.string.source_saved, Toast.LENGTH_SHORT).show()
        setResult(RESULT_OK)
        finish()
    }
}
