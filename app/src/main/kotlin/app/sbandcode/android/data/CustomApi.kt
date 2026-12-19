package app.sbandcode.android.data

import app.sbandcode.android.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI

data class CustomApi(val name: String = "", val address: String = "", val key: String = "", val models: List<String> = emptyList(),
    val context: Int = 32768, val output: Int = 4096, val tools: Boolean = false, val images: Boolean = false,
    val responses: Boolean = false, val anthropic: Boolean = false) {
    fun endpoint(): String {
        val uri = runCatching { URI(address.trim()) }.getOrNull()
        require(uri != null && uri.scheme in setOf("http", "https") && uri.host != null &&
            uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null) {
            tr("Укажите базовый HTTP(S)-адрес API, например https://example.com/v1.",
                "Enter an HTTP(S) API base URL, for example https://example.com/v1.")
        }
        return uri.toASCIIString().trimEnd('/')
    }

    fun config(previous: JSONObject?): JSONObject {
        require(context >= 1024 && output > 0 && output <= context) { tr("Проверьте лимиты контекста и ответа", "Check context and output limits") }
        require(models.isNotEmpty() && models.all { it.isNotBlank() && '#' !in it && it.none(Char::isWhitespace) }) {
            tr("Укажите ID моделей, по одному на строку.", "Enter model IDs, one per line.")
        }
        val provider = previous ?: JSONObject()
        val settings = provider.optJSONObject("settings") ?: JSONObject()
        settings.put("baseURL", endpoint())
        settings.put("apiKey", key.trim().ifBlank { "local" })
        val before = provider.optJSONObject("models")
        val catalog = JSONObject()
        for (id in models.distinct()) {
            val entry = before?.optJSONObject(id) ?: jsonOf(
                "name" to id,
                "limit" to jsonOf("context" to 32768, "output" to 4096),
                "capabilities" to jsonOf("tools" to false, "input" to JSONArray().put("text"), "output" to JSONArray().put("text")),
            )
            entry.put("limit", jsonOf("context" to context, "output" to output))
            entry.put("capabilities", jsonOf("tools" to tools,
                "input" to JSONArray().put("text").also { if (images) it.put("image") }, "output" to JSONArray().put("text")))
            catalog.put(id, entry)
        }
        return provider.put("name", name.trim().ifBlank { tr("Свой API", "Custom API") })
            .put("package", when {
                anthropic -> "@opencode/ai/providers/anthropic"
                responses -> "@opencode/ai/providers/openai-compatible/responses"
                else -> "@opencode/ai/providers/openai-compatible"
            })
            .put("settings", settings).put("models", catalog)
    }

    suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        val connection = URI(endpoint() + "/models").toURL().openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 8_000
        connection.readTimeout = 15_000
        if (anthropic) {
            if (key.isNotBlank()) connection.setRequestProperty("x-api-key", key.trim())
            connection.setRequestProperty("anthropic-version", "2023-06-01")
        } else if (key.isNotBlank()) connection.setRequestProperty("Authorization", "Bearer ${key.trim()}")
        try {
            val code = connection.responseCode
            check(code in 200..299) { tr("Список моделей недоступен (HTTP $code).", "Model list unavailable (HTTP $code).") }
            val data = connection.inputStream.bufferedReader().use {
                val buffer = CharArray(4_096)
                val text = StringBuilder()
                while (true) {
                    val count = it.read(buffer)
                    if (count < 0) break
                    check(text.length + count <= 2_000_000) { tr("Список моделей слишком большой.", "The model list is too large.") }
                    text.append(buffer, 0, count)
                }
                JSONObject(text.toString()).optJSONArray("data")
            }
            data.objects().mapNotNull { it.str("id") }.filter { '#' !in it && it.none(Char::isWhitespace) }.distinct().sorted()
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val ID = "sbandcode-custom"
        fun slotId(slot: Int): String {
            require(slot in 0..9)
            return if (slot == 0) ID else "$ID-${slot + 1}"
        }

        fun from(provider: JSONObject?): CustomApi {
            val settings = provider?.optJSONObject("settings")
            val first = provider?.optJSONObject("models")?.let { m -> m.keys().asSequence().firstOrNull()?.let { m.optJSONObject(it) } }
            return CustomApi(provider?.str("name").orEmpty(), settings?.str("baseURL").orEmpty(),
                settings?.str("apiKey")?.takeUnless { it == "local" }.orEmpty(),
                provider?.optJSONObject("models")?.keys()?.asSequence()?.toList().orEmpty(),
                first?.optJSONObject("limit")?.optInt("context", 32768) ?: 32768,
                first?.optJSONObject("limit")?.optInt("output", 4096) ?: 4096,
                first?.optJSONObject("capabilities")?.optBoolean("tools") ?: false,
                "image" in first?.optJSONObject("capabilities")?.optJSONArray("input").strings(),
                provider?.str("package") == "@opencode/ai/providers/openai-compatible/responses",
                provider?.str("package") == "@opencode/ai/providers/anthropic")
        }
    }
}
