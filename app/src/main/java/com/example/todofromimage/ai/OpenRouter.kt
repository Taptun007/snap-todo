package com.example.todofromimage.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class TaskDraft(
    val title: String,
    val time: String? = null,
    val emoji: String = "✅",
    val priority: Int = 1
)

@Serializable
data class ORModel(
    val id: String,
    val name: String = "",
    val architecture: ORArchitecture? = null,
    val pricing: ORPricing? = null
)

@Serializable
data class ORArchitecture(val input_modalities: List<String> = emptyList())

@Serializable
data class ORPricing(val prompt: String = "0", val completion: String = "0")

@Serializable
private data class ModelList(val data: List<ORModel> = emptyList())

private const val SYSTEM_PROMPT = """
You are a task extractor. Read the image and extract the most important actionable to-do items.
Rules:
- Return ONLY a JSON array. No markdown, no explanation, no code fences.
- Each item: {"title": string, "time": string, "emoji": string, "priority": number}
- "title": short and actionable, max 6 words, start with a verb.
- "time": 24-hour "HH:mm" if a specific time is visible in the image, otherwise "".
- "emoji": exactly ONE emoji that best represents the task.
- "priority": 1 = must do first / most important, 2 = important, 3 = nice to have.
- Max 10 items. Skip logos, decoration, headers and anything not actionable.
- If there is nothing actionable, return [].
"""

class OpenRouter(private val apiKey: String) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private fun request(url: String, body: String? = null): Request {
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $apiKey")
            .header("X-Title", "Snap Todo")
        if (body != null) builder.post(body.toRequestBody("application/json".toMediaType()))
        return builder.build()
    }

    /** Free + vision-capable models only. */
    suspend fun freeVisionModels(): List<ORModel> = withContext(Dispatchers.IO) {
        val response = client.newCall(request("https://openrouter.ai/api/v1/models")).execute()
        val text = response.body?.string().orEmpty()
        if (!response.isSuccessful) error("Models request failed (${response.code})")
        Json { ignoreUnknownKeys = true }
            .decodeFromString<ModelList>(text)
            .data
            .filter { model ->
                val p = model.pricing
                p != null &&
                    p.prompt.toDoubleOrNull() == 0.0 &&
                    p.completion.toDoubleOrNull() == 0.0 &&
                    model.architecture?.input_modalities?.contains("image") == true
            }
            .sortedBy { it.name.lowercase() }
    }

    suspend fun extractTasks(base64Jpeg: String, model: String): List<TaskDraft> =
        withContext(Dispatchers.IO) {
            val body = buildJsonObject {
                put("model", model)
                put("temperature", 0.2)
                putJsonArray("messages") {
                    addJsonObject {
                        put("role", "system")
                        put("content", SYSTEM_PROMPT)
                    }
                    addJsonObject {
                        put("role", "user")
                        putJsonArray("content") {
                            addJsonObject {
                                put("type", "text")
                                put("text", "Extract the actionable to-do items from this image.")
                            }
                            addJsonObject {
                                put("type", "image_url")
                                putJsonObject("image_url") {
                                    put("url", "data:image/jpeg;base64,$base64Jpeg")
                                }
                            }
                        }
                    }
                }
            }.toString()

            val response = client
                .newCall(request("https://openrouter.ai/api/v1/chat/completions", body))
                .execute()
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("AI request failed (${response.code}): ${text.take(300)}")
            }

            val content = Json { ignoreUnknownKeys = true }
                .parseToJsonElement(text)
                .jsonObject["choices"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
                ?: error("Empty AI response")

            parseTasks(content)
        }

    private fun parseTasks(raw: String): List<TaskDraft> {
        val start = raw.indexOf('[')
        val end = raw.lastIndexOf(']')
        val array = if (start >= 0 && end > start) raw.substring(start, end + 1) else raw

        val parsed = runCatching {
            Json { ignoreUnknownKeys = true; isLenient = true }
                .decodeFromString<List<TaskDraft>>(array)
        }.getOrElse { error("Could not read tasks from the AI reply. Try another model.") }

        return parsed
            .filter { it.title.isNotBlank() }
            .map {
                it.copy(
                    title = it.title.trim().take(80),
                    time = normalizeTime(it.time),
                    emoji = it.emoji.take(4).ifBlank { "✅" },
                    priority = it.priority.coerceIn(1, 3)
                )
            }
            .take(12)
    }

    private fun normalizeTime(raw: String?): String? {
        val value = raw?.trim()?.uppercase(Locale.US)?.replace(".", "").orEmpty()
        if (value.isEmpty()) return null
        for (pattern in listOf("h:mm a", "h a", "HH:mm", "H:mm")) {
            runCatching {
                val time = LocalTime.parse(value, DateTimeFormatter.ofPattern(pattern, Locale.US))
                return time.format(DateTimeFormatter.ofPattern("HH:mm"))
            }
        }
        return null
    }
}