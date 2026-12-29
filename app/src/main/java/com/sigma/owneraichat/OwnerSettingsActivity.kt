package com.sigma.owneraichat

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class OwnerSettingsActivity : AppCompatActivity() {

    private lateinit var ivAvatarPreview: ImageView
    private lateinit var etAssistantName: EditText
    private lateinit var etSystemRules: EditText
    private lateinit var etEndpointUrl: EditText
    private lateinit var etApiKey: EditText
    private lateinit var etModel: EditText
    private lateinit var etTemperature: EditText
    private lateinit var etMaxTokens: EditText
    private lateinit var etOwnerPin: EditText
    private lateinit var swSnowEnabled: SwitchCompat

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && AvatarHelper.saveCustomAvatar(this, uri)) {
            ivAvatarPreview.setImageBitmap(AvatarHelper.loadCircularAvatar(this, 192))
            Toast.makeText(this, "Custom PFP updated", Toast.LENGTH_SHORT).show()
        } else if (uri != null) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0D1117")
        window.navigationBarColor = Color.parseColor("#0D1117")
        setContentView(R.layout.activity_owner_settings)

        val root = findViewById<View>(R.id.ownerScrollRoot)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        ivAvatarPreview = findViewById(R.id.ivOwnerAvatarPreview)
        etAssistantName = findViewById(R.id.etAssistantName)
        etSystemRules = findViewById(R.id.etSystemRules)
        etEndpointUrl = findViewById(R.id.etEndpointUrl)
        etApiKey = findViewById(R.id.etApiKey)
        etModel = findViewById(R.id.etModel)
        etTemperature = findViewById(R.id.etTemperature)
        etMaxTokens = findViewById(R.id.etMaxTokens)
        etOwnerPin = findViewById(R.id.etOwnerPin)
        swSnowEnabled = findViewById(R.id.swSnowEnabled)

        loadFields()

        findViewById<Button>(R.id.btnPickAvatar).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }
        findViewById<Button>(R.id.btnResetAvatar).setOnClickListener {
            AvatarHelper.clearCustomAvatar(this)
            ivAvatarPreview.setImageBitmap(AvatarHelper.loadCircularAvatar(this, 192))
            Toast.makeText(this, "Restored default PFP", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnPresetFree).setOnClickListener {
            etEndpointUrl.setText(ConfigStore.DEFAULT_ENDPOINT_URL)
            etApiKey.setText("")
            etModel.setText(ConfigStore.DEFAULT_MODEL)
        }
        findViewById<Button>(R.id.btnPresetOpenAI).setOnClickListener {
            etEndpointUrl.setText("https://api.openai.com/v1/chat/completions")
            etModel.setText("gpt-4o-mini")
        }
        findViewById<Button>(R.id.btnPresetGemini).setOnClickListener {
            etEndpointUrl.setText("https://generativelanguage.googleapis.com/v1beta/openai/chat/completions")
            etModel.setText("gemini-2.5-flash")
        }
        findViewById<Button>(R.id.btnPresetGroq).setOnClickListener {
            etEndpointUrl.setText("https://api.groq.com/openai/v1/chat/completions")
            etModel.setText("llama-3.3-70b-versatile")
        }
        findViewById<Button>(R.id.btnPresetOpenRouter).setOnClickListener {
            etEndpointUrl.setText("https://openrouter.ai/api/v1/chat/completions")
            etModel.setText("openai/gpt-4o-mini")
        }
        findViewById<Button>(R.id.btnPresetOllama).setOnClickListener {
            etEndpointUrl.setText("http://10.0.2.2:11434/v1/chat/completions")
            etModel.setText("llama3")
        }
        findViewById<Button>(R.id.btnSave).setOnClickListener { saveFields() }
        findViewById<Button>(R.id.btnReset).setOnClickListener {
            ConfigStore.reset(this)
            AvatarHelper.clearCustomAvatar(this)
            loadFields()
            Toast.makeText(this, "Reset to defaults", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadFields() {
        val cfg = ConfigStore.load(this)
        ivAvatarPreview.setImageBitmap(AvatarHelper.loadCircularAvatar(this, 192))
        etAssistantName.setText(cfg.assistantName)
        etSystemRules.setText(cfg.systemRules)
        etEndpointUrl.setText(cfg.endpointUrl)
        etApiKey.setText(cfg.apiKey)
        etModel.setText(cfg.model)
        etTemperature.setText(cfg.temperature.toString())
        etMaxTokens.setText(cfg.maxTokens.toString())
        etOwnerPin.setText(cfg.ownerPin)
        swSnowEnabled.isChecked = cfg.snowEnabled
    }

    private fun saveFields() {
        val name = etAssistantName.text.toString().trim().ifEmpty { ConfigStore.DEFAULT_ASSISTANT_NAME }
        val rules = etSystemRules.text.toString().trim()
        val endpoint = etEndpointUrl.text.toString().trim()
        val apiKey = etApiKey.text.toString().trim()
        val model = etModel.text.toString().trim()
        val temp = etTemperature.text.toString().toDoubleOrNull()?.coerceIn(0.0, 2.0) ?: ConfigStore.DEFAULT_TEMPERATURE
        val maxTokens = etMaxTokens.text.toString().toIntOrNull()?.coerceAtLeast(16) ?: ConfigStore.DEFAULT_MAX_TOKENS
        val pin = etOwnerPin.text.toString().trim().ifEmpty { ConfigStore.DEFAULT_OWNER_PIN }
        val snowEnabled = swSnowEnabled.isChecked

        val current = ConfigStore.load(this)
        ConfigStore.save(
            this,
            OwnerConfig(
                assistantName = name,
                subtitle = current.subtitle,
                avatarUrl = current.avatarUrl,
                systemRules = rules,
                endpointUrl = endpoint,
                apiKey = apiKey,
                model = model,
                temperature = temp,
                maxTokens = maxTokens,
                ownerPin = pin,
                snowEnabled = snowEnabled
            )
        )
        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        finish()
    }
}
