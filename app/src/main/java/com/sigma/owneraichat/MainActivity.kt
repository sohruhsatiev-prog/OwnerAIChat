package com.sigma.owneraichat

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val syncExecutor = Executors.newSingleThreadExecutor()
    private val messages = mutableListOf<ChatMessage>()

    private lateinit var adapter: ChatAdapter
    private lateinit var mainContent: View
    private lateinit var ivHeaderAvatar: ImageView
    private lateinit var ivWelcomeAvatar: ImageView
    private lateinit var tvAppTitle: TextView
    private lateinit var tvWelcomeTitle: TextView
    private lateinit var tvModelSubtitle: TextView
    private lateinit var tvSyncCardSub: TextView
    private lateinit var tvHomeCode: TextView
    private lateinit var tvStatus: TextView
    private lateinit var emptyState: ScrollView
    private lateinit var lvChat: ListView
    private lateinit var etPrompt: EditText
    private lateinit var btnSend: Button
    private lateinit var btnClear: TextView
    private lateinit var btnModels: TextView
    private lateinit var btnNewChatPlus: TextView
    private lateinit var snowfallView: SnowfallView

    private val sampleHomeCode = """
        fun askKitsune(prompt: String): String {
            val rules = config.systemRules
            return client.complete(rules, prompt)
        }
    """.trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        setContentView(R.layout.activity_main)

        mainContent = findViewById(R.id.mainContent)
        ViewCompat.setOnApplyWindowInsetsListener(mainContent) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        ivHeaderAvatar = findViewById(R.id.ivHeaderAvatar)
        ivWelcomeAvatar = findViewById(R.id.ivWelcomeAvatar)
        tvAppTitle = findViewById(R.id.tvAppTitle)
        tvWelcomeTitle = findViewById(R.id.tvWelcomeTitle)
        tvModelSubtitle = findViewById(R.id.tvModelSubtitle)
        tvSyncCardSub = findViewById(R.id.tvSyncCardSub)
        tvHomeCode = findViewById(R.id.tvHomeCode)
        tvStatus = findViewById(R.id.tvStatus)
        emptyState = findViewById(R.id.emptyState)
        lvChat = findViewById(R.id.lvChat)
        etPrompt = findViewById(R.id.etPrompt)
        btnSend = findViewById(R.id.btnSend)
        btnClear = findViewById(R.id.btnClear)
        btnModels = findViewById(R.id.btnModels)
        btnNewChatPlus = findViewById(R.id.btnNewChatPlus)
        snowfallView = findViewById(R.id.snowfallView)

        tvHomeCode.text = highlightSampleCode(sampleHomeCode)
        findViewById<TextView>(R.id.btnCopyHomeCode).setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("code", sampleHomeCode))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }

        findViewById<View>(R.id.cardSyncConfig).setOnClickListener { syncFromSite(showToast = true) }
        findViewById<View>(R.id.cardQuickPrompt).setOnClickListener {
            etPrompt.setText("Write a clean Kotlin helper with error handling")
            etPrompt.setSelection(etPrompt.text.length)
            etPrompt.requestFocus()
        }

        val config = ConfigStore.load(this)
        val avatar = AvatarHelper.loadCircularAvatar(this, 192)
        adapter = ChatAdapter(this, messages, config.assistantName, avatar)
        lvChat.adapter = adapter

        applyConfig(config)
        updateEmptyState()

        btnSend.setOnClickListener { sendMessage() }
        val clearAction = View.OnClickListener {
            messages.clear()
            adapter.notifyDataSetChanged()
            updateEmptyState()
        }
        btnClear.setOnClickListener(clearAction)
        btnNewChatPlus.setOnClickListener(clearAction)
        btnModels.setOnClickListener { showModelSwitcher() }
        tvModelSubtitle.setOnClickListener { showModelSwitcher() }
        ivHeaderAvatar.setOnLongClickListener {
            promptOwnerPin()
            true
        }

        syncFromSite(showToast = false)
    }

    override fun onResume() {
        super.onResume()
        applyConfig(ConfigStore.load(this))
        syncFromSite(showToast = false)
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
        syncExecutor.shutdownNow()
    }

    private fun syncFromSite(showToast: Boolean) {
        syncExecutor.execute {
            val updated = RemoteConfigSync.fetchAndApply(this)
            runOnUiThread {
                if (updated != null) {
                    applyConfig(updated)
                    if (showToast) {
                        Toast.makeText(this, "Synced latest settings", Toast.LENGTH_SHORT).show()
                    }
                } else if (showToast) {
                    Toast.makeText(this, "Sync failed (offline)", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun applyConfig(config: OwnerConfig) {
        val avatar = AvatarHelper.loadCircularAvatar(this, 192)
        ivHeaderAvatar.setImageBitmap(avatar)
        ivWelcomeAvatar.setImageBitmap(avatar)
        tvAppTitle.text = config.assistantName
        tvWelcomeTitle.text = config.assistantName
        val modeLabel = if (config.apiKey.isBlank()) "Free • ${config.model}" else config.model.ifBlank { "Ready" }
        tvModelSubtitle.text = "${config.subtitle} • $modeLabel ▾"
        tvSyncCardSub.text = "Active model: ${config.model} • Tap to sync from Owner site"
        adapter.updateAssistant(config.assistantName, avatar)
        snowfallView.visibility = if (config.snowEnabled) View.VISIBLE else View.GONE
        if (config.snowEnabled) snowfallView.postInvalidateOnAnimation()
    }

    private fun showModelSwitcher() {
        val models = arrayOf(
            "openai (Free No-Key)",
            "mistral (Free No-Key)",
            "llama (Free No-Key)",
            "qwen-coder (Free No-Key)",
            "deepseek (Free No-Key)",
            "Custom model..."
        )
        val modelIds = arrayOf("openai", "mistral", "llama", "qwen-coder", "deepseek")
        AlertDialog.Builder(this)
            .setTitle("Choose AI Model")
            .setItems(models) { _, which ->
                val cfg = ConfigStore.load(this)
                if (which < modelIds.size) {
                    val updated = cfg.copy(
                        endpointUrl = if (cfg.apiKey.isBlank()) ConfigStore.DEFAULT_ENDPOINT_URL else cfg.endpointUrl,
                        model = modelIds[which]
                    )
                    ConfigStore.save(this, updated)
                    applyConfig(updated)
                    Toast.makeText(this, "Model: ${modelIds[which]}", Toast.LENGTH_SHORT).show()
                } else {
                    val input = EditText(this).apply {
                        setText(cfg.model)
                        hint = "Enter model ID"
                    }
                    AlertDialog.Builder(this)
                        .setTitle("Custom Model")
                        .setView(input)
                        .setPositiveButton("Set") { _, _ ->
                            val custom = input.text.toString().trim()
                            if (custom.isNotEmpty()) {
                                val updated = cfg.copy(model = custom)
                                ConfigStore.save(this, updated)
                                applyConfig(updated)
                            }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            .show()
    }

    private fun highlightSampleCode(code: String): SpannableString {
        val span = SpannableString(code)
        val keywords = listOf("fun ", "val ", "return ")
        for (kw in keywords) {
            var idx = code.indexOf(kw)
            while (idx >= 0) {
                span.setSpan(
                    ForegroundColorSpan(Color.parseColor("#38BDF8")),
                    idx,
                    idx + kw.trim().length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                idx = code.indexOf(kw, idx + kw.length)
            }
        }
        val types = listOf("String")
        for (t in types) {
            var idx = code.indexOf(t)
            while (idx >= 0) {
                span.setSpan(
                    ForegroundColorSpan(Color.parseColor("#7EE787")),
                    idx,
                    idx + t.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                idx = code.indexOf(t, idx + t.length)
            }
        }
        return span
    }

    private fun updateEmptyState() {
        emptyState.visibility = if (messages.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun promptOwnerPin() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Enter Owner PIN"
        }

        AlertDialog.Builder(this)
            .setTitle("Owner Access")
            .setMessage("Enter PIN for local override:")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->
                val entered = input.text.toString()
                val expected = ConfigStore.load(this).ownerPin
                if (entered == expected) {
                    startActivity(Intent(this, OwnerSettingsActivity::class.java))
                } else {
                    Toast.makeText(this, "Invalid PIN", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun sendMessage() {
        val text = etPrompt.text.toString().trim()
        if (text.isEmpty()) return

        val config = ConfigStore.load(this)
        etPrompt.setText("")
        messages.add(ChatMessage("user", text))
        adapter.notifyDataSetChanged()
        updateEmptyState()
        lvChat.setSelection(adapter.count - 1)

        setBusy(true, "Thinking...")
        val snapshot = messages.toList()

        executor.execute {
            val result = ChatApiClient.sendChat(config, snapshot) { statusMsg ->
                runOnUiThread { setBusy(true, statusMsg) }
            }
            runOnUiThread {
                setBusy(false, null)
                result.onSuccess { reply ->
                    messages.add(ChatMessage("assistant", reply))
                    adapter.notifyDataSetChanged()
                    lvChat.setSelection(adapter.count - 1)
                }.onFailure { err ->
                    messages.add(ChatMessage("assistant", err.message ?: "Unknown error"))
                    adapter.notifyDataSetChanged()
                    lvChat.setSelection(adapter.count - 1)
                }
            }
        }
    }

    private fun setBusy(busy: Boolean, statusText: String?) {
        btnSend.isEnabled = !busy
        etPrompt.isEnabled = !busy
        if (statusText != null) {
            tvStatus.text = statusText
            tvStatus.visibility = View.VISIBLE
        } else {
            tvStatus.visibility = View.GONE
        }
    }
}
