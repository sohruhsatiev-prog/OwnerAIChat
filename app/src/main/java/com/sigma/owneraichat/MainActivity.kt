package com.sigma.owneraichat

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val messages = mutableListOf<ChatMessage>()

    private lateinit var adapter: ChatAdapter
    private lateinit var mainContent: View
    private lateinit var ivHeaderAvatar: ImageView
    private lateinit var ivWelcomeAvatar: ImageView
    private lateinit var tvAppTitle: TextView
    private lateinit var tvWelcomeTitle: TextView
    private lateinit var tvModelSubtitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var emptyState: LinearLayout
    private lateinit var lvChat: ListView
    private lateinit var etPrompt: EditText
    private lateinit var btnSend: Button
    private lateinit var btnClear: Button
    private lateinit var btnOwner: Button
    private lateinit var snowfallView: SnowfallView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#161B22")
        window.navigationBarColor = Color.parseColor("#161B22")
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
        tvStatus = findViewById(R.id.tvStatus)
        emptyState = findViewById(R.id.emptyState)
        lvChat = findViewById(R.id.lvChat)
        etPrompt = findViewById(R.id.etPrompt)
        btnSend = findViewById(R.id.btnSend)
        btnClear = findViewById(R.id.btnClear)
        btnOwner = findViewById(R.id.btnOwner)
        snowfallView = findViewById(R.id.snowfallView)

        val config = ConfigStore.load(this)
        val avatar = AvatarHelper.loadCircularAvatar(this, 192)
        adapter = ChatAdapter(this, messages, config.assistantName, avatar)
        lvChat.adapter = adapter

        applyConfig(config)
        updateEmptyState()

        btnSend.setOnClickListener { sendMessage() }
        btnClear.setOnClickListener {
            messages.clear()
            adapter.notifyDataSetChanged()
            updateEmptyState()
        }
        btnOwner.setOnClickListener { promptOwnerPin() }
    }

    override fun onResume() {
        super.onResume()
        applyConfig(ConfigStore.load(this))
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
    }

    private fun applyConfig(config: OwnerConfig) {
        val avatar = AvatarHelper.loadCircularAvatar(this, 192)
        ivHeaderAvatar.setImageBitmap(avatar)
        ivWelcomeAvatar.setImageBitmap(avatar)
        tvAppTitle.text = config.assistantName
        tvWelcomeTitle.text = config.assistantName
        tvModelSubtitle.text = config.model.ifBlank { "Not configured" }
        adapter.updateAssistant(config.assistantName, avatar)
        snowfallView.visibility = if (config.snowEnabled) View.VISIBLE else View.GONE
        if (config.snowEnabled) snowfallView.postInvalidateOnAnimation()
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
            .setMessage("Enter PIN to edit AI rules, PFP, and settings:")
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
            val result = ChatApiClient.sendChat(config, snapshot)
            runOnUiThread {
                setBusy(false, null)
                result.onSuccess { reply ->
                    messages.add(ChatMessage("assistant", reply))
                    adapter.notifyDataSetChanged()
                    lvChat.setSelection(adapter.count - 1)
                }.onFailure { err ->
                    messages.add(ChatMessage("assistant", "Error: ${err.message ?: "Unknown error"}"))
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
