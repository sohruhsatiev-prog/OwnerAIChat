package com.sigma.owneraichat

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ChatMessage(
    val role: String, // "user" or "assistant"
    val content: String
)

object ChatApiClient {

    private val retrySecondsRegex = Regex("Retry after (\\d+)s", RegexOption.IGNORE_CASE)

    private fun isKeylessEndpoint(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("pollinations.ai") ||
            lower.contains("127.0.0.1") ||
            lower.contains("localhost") ||
            lower.contains("10.0.2.2") ||
            lower.contains("192.168.") ||
            lower.contains("10.0.")
    }

    private fun extractErrorMessage(status: Int, body: String): String {
        return try {
            val errObj = JSONObject(body).optJSONObject("error")
            val msg = errObj?.optString("message", "")?.trim().orEmpty()
            if (msg.isNotEmpty()) "API Error ($status): $msg" else "HTTP $status: $body"
        } catch (_: Exception) {
            "HTTP $status: $body"
        }
    }

    fun sendChat(
        config: OwnerConfig,
        history: List<ChatMessage>,
        onStatus: ((String) -> Unit)? = null
    ): Result<String> {
        val endpoint = config.endpointUrl.trim()
        if (endpoint.isBlank()) {
            return Result.failure(IllegalStateException("Endpoint URL is empty. Update config.json on your Owner site."))
        }
        if (config.model.isBlank()) {
            return Result.failure(IllegalStateException("Model name is empty. Update config.json on your Owner site."))
        }
        if (config.apiKey.isBlank() && !isKeylessEndpoint(endpoint)) {
            return Result.failure(IllegalStateException("API key is missing for $endpoint. Set it on your Owner site."))
        }

        val first = executeRequest(endpoint, config, history)
        val firstErr = first.exceptionOrNull()?.message ?: return first

        val match = retrySecondsRegex.find(firstErr)
        val waitSec = match?.groupValues?.get(1)?.toIntOrNull()
        if (waitSec != null && waitSec in 1..25) {
            for (sec in waitSec downTo 1) {
                onStatus?.invoke("Free limit cooldown: retrying in ${sec}s...")
                Thread.sleep(1000L)
            }
            onStatus?.invoke("Retrying...")
            return executeRequest(endpoint, config, history)
        }
        return first
    }

    private fun executeRequest(
        endpoint: String,
        config: OwnerConfig,
        history: List<ChatMessage>
    ): Result<String> {
        return try {
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                if (config.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
                }
            }

            val messagesArray = JSONArray()
            if (config.systemRules.isNotBlank()) {
                messagesArray.put(
                    JSONObject()
                        .put("role", "system")
                        .put("content", config.systemRules)
                )
            }
            for (msg in history) {
                messagesArray.put(
                    JSONObject()
                        .put("role", msg.role)
                        .put("content", msg.content)
                )
            }

            val payload = JSONObject()
                .put("model", config.model.trim())
                .put("messages", messagesArray)
                .put("temperature", config.temperature.coerceIn(0.0, 2.0))
                .put("max_tokens", config.maxTokens.coerceAtLeast(16))

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
            } ?: ""

            if (status !in 200..299) {
                return Result.failure(RuntimeException(extractErrorMessage(status, body)))
            }

            val json = JSONObject(body)
            val choices = json.optJSONArray("choices")
                ?: return Result.failure(RuntimeException("Missing 'choices' in response."))
            if (choices.length() == 0) {
                return Result.failure(RuntimeException("Empty 'choices' in response."))
            }
            val messageObj = choices.getJSONObject(0).optJSONObject("message")
                ?: return Result.failure(RuntimeException("Missing 'message' in choice."))
            val reply = messageObj.optString("content", "").trim()
            if (reply.isEmpty()) {
                return Result.failure(RuntimeException("Empty reply content from model."))
            }

            Result.success(reply)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
