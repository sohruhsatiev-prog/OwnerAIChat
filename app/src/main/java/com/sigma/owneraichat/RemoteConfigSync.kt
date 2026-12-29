package com.sigma.owneraichat

import android.content.Context
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object RemoteConfigSync {
    const val CONFIG_URL = "https://raw.githubusercontent.com/sohruhsatiev-prog/OwnerAIChat/main/config.json"

    fun fetchAndApply(context: Context): OwnerConfig? {
        return try {
            val url = URL("$CONFIG_URL?t=${System.currentTimeMillis()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 10_000
            }
            if (conn.responseCode !in 200..299) return null

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val json = JSONObject(body)
            val current = ConfigStore.load(context)

            val avatarUrl = json.optString("avatarUrl", "").trim()
            if (avatarUrl.isNotEmpty()) {
                downloadAvatar(context, avatarUrl)
            } else {
                val remoteFile = File(context.filesDir, "remote_avatar.jpg")
                if (remoteFile.exists()) remoteFile.delete()
            }

            val updated = current.copy(
                assistantName = json.optString("assistantName", current.assistantName).ifBlank { current.assistantName },
                subtitle = json.optString("subtitle", current.subtitle).ifBlank { current.subtitle },
                avatarUrl = avatarUrl,
                systemRules = json.optString("systemRules", current.systemRules),
                endpointUrl = json.optString("endpointUrl", current.endpointUrl).ifBlank { current.endpointUrl },
                apiKey = json.optString("apiKey", current.apiKey),
                model = json.optString("model", current.model).ifBlank { current.model },
                temperature = json.optDouble("temperature", current.temperature),
                maxTokens = json.optInt("maxTokens", current.maxTokens),
                snowEnabled = json.optBoolean("snowEnabled", current.snowEnabled)
            )
            ConfigStore.save(context, updated)
            updated
        } catch (_: Exception) {
            null
        }
    }

    private fun downloadAvatar(context: Context, imageUrl: String) {
        try {
            val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
            }
            if (conn.responseCode in 200..299) {
                val outFile = File(context.filesDir, "remote_avatar.jpg")
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }
}
