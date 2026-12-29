package com.sigma.owneraichat

import android.content.Context
import android.content.SharedPreferences

data class OwnerConfig(
    val assistantName: String,
    val subtitle: String,
    val avatarUrl: String,
    val systemRules: String,
    val endpointUrl: String,
    val apiKey: String,
    val model: String,
    val temperature: Double,
    val maxTokens: Int,
    val ownerPin: String,
    val snowEnabled: Boolean
)

object ConfigStore {
    private const val PREFS_NAME = "owner_ai_config"

    private const val KEY_ASSISTANT_NAME = "assistant_name"
    private const val KEY_SUBTITLE = "subtitle"
    private const val KEY_AVATAR_URL = "avatar_url"
    private const val KEY_SYSTEM_RULES = "system_rules"
    private const val KEY_ENDPOINT_URL = "endpoint_url"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_MODEL = "model"
    private const val KEY_TEMPERATURE = "temperature"
    private const val KEY_MAX_TOKENS = "max_tokens"
    private const val KEY_OWNER_PIN = "owner_pin"
    private const val KEY_SNOW_ENABLED = "snow_enabled"

    const val DEFAULT_ASSISTANT_NAME = "Kitsune AI"
    const val DEFAULT_SUBTITLE = "Kitsune AI"
    const val DEFAULT_AVATAR_URL = ""
    const val DEFAULT_SYSTEM_RULES = "You are Kitsune AI, a direct, concise, and helpful assistant. Follow the owner's instructions accurately and format code in fenced blocks."
    const val DEFAULT_ENDPOINT_URL = "https://text.pollinations.ai/openai"
    const val DEFAULT_API_KEY = ""
    const val DEFAULT_MODEL = "openai"
    const val DEFAULT_TEMPERATURE = 0.7
    const val DEFAULT_MAX_TOKENS = 1024
    const val DEFAULT_OWNER_PIN = "1234"
    const val DEFAULT_SNOW_ENABLED = true

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): OwnerConfig {
        val p = prefs(context)
        val rawName = p.getString(KEY_ASSISTANT_NAME, DEFAULT_ASSISTANT_NAME) ?: DEFAULT_ASSISTANT_NAME
        val name = if (rawName == "Friend AI" || rawName == "Antigravity AI") DEFAULT_ASSISTANT_NAME else rawName
        val rawKey = p.getString(KEY_API_KEY, DEFAULT_API_KEY) ?: DEFAULT_API_KEY
        val rawEndpoint = p.getString(KEY_ENDPOINT_URL, DEFAULT_ENDPOINT_URL) ?: DEFAULT_ENDPOINT_URL
        val rawModel = p.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL

        val useFreeDefault = rawKey.isBlank() && rawEndpoint == "https://api.openai.com/v1/chat/completions"
        val endpoint = if (useFreeDefault) DEFAULT_ENDPOINT_URL else rawEndpoint
        val model = if (useFreeDefault && rawModel == "gpt-4o-mini") DEFAULT_MODEL else rawModel

        return OwnerConfig(
            assistantName = name,
            subtitle = p.getString(KEY_SUBTITLE, DEFAULT_SUBTITLE) ?: DEFAULT_SUBTITLE,
            avatarUrl = p.getString(KEY_AVATAR_URL, DEFAULT_AVATAR_URL) ?: DEFAULT_AVATAR_URL,
            systemRules = p.getString(KEY_SYSTEM_RULES, DEFAULT_SYSTEM_RULES) ?: DEFAULT_SYSTEM_RULES,
            endpointUrl = endpoint,
            apiKey = rawKey,
            model = model,
            temperature = p.getFloat(KEY_TEMPERATURE, DEFAULT_TEMPERATURE.toFloat()).toDouble(),
            maxTokens = p.getInt(KEY_MAX_TOKENS, DEFAULT_MAX_TOKENS),
            ownerPin = p.getString(KEY_OWNER_PIN, DEFAULT_OWNER_PIN) ?: DEFAULT_OWNER_PIN,
            snowEnabled = p.getBoolean(KEY_SNOW_ENABLED, DEFAULT_SNOW_ENABLED)
        )
    }

    fun save(context: Context, config: OwnerConfig) {
        prefs(context).edit()
            .putString(KEY_ASSISTANT_NAME, config.assistantName)
            .putString(KEY_SUBTITLE, config.subtitle)
            .putString(KEY_AVATAR_URL, config.avatarUrl)
            .putString(KEY_SYSTEM_RULES, config.systemRules)
            .putString(KEY_ENDPOINT_URL, config.endpointUrl)
            .putString(KEY_API_KEY, config.apiKey)
            .putString(KEY_MODEL, config.model)
            .putFloat(KEY_TEMPERATURE, config.temperature.toFloat())
            .putInt(KEY_MAX_TOKENS, config.maxTokens)
            .putString(KEY_OWNER_PIN, config.ownerPin)
            .putBoolean(KEY_SNOW_ENABLED, config.snowEnabled)
            .apply()
    }

    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
