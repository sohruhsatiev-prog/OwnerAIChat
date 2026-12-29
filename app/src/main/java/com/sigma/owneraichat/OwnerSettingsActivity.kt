package com.sigma.owneraichat

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class OwnerSettingsActivity : AppCompatActivity() {

    private lateinit var etAssistantName: EditText
    private lateinit var etSystemRules: EditText
    private lateinit var etEndpointUrl: EditText
    private lateinit var etApiKey: EditText
    private lateinit var etModel: EditText
    private lateinit var etTemperature: EditText
    private lateinit var etMaxTokens: EditText
    private lateinit var etOwnerPin: EditText
    private lateinit var swSnowEnabled: SwitchCompat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_owner_settings)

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

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveFields() }
        findViewById<Button>(R.id.btnReset).setOnClickListener {
            ConfigStore.reset(this)
            loadFields()
            Toast.makeText(this, "Reset to defaults", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadFields() {
        val cfg = ConfigStore.load(this)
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

        ConfigStore.save(
            this,
            OwnerConfig(
                assistantName = name,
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
