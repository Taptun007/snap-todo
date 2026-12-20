package com.example.todofromimage.ai

import com.example.todofromimage.util.cleanDate
import com.example.todofromimage.util.cleanTime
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
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

@Serializable
data class TaskDraft(
    val title: String,
    val date: String? = null,
    val time: String? = null,
    val emoji: String = "✅"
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

private const val FREE_ROUTER = "openrouter/free"

private const val SYSTEM_PROMPT = """
You are a task extractor. Read the image and extract the most important actionable to-do items.
Rules:
- Return ONLY a JSON array. No markdown, no explanation, no code fences.
- Each item: {"title": string, "date": string, "time": string, "emoji": string}
- "title": short and actionable, max 6 words, start with a verb.
- "date": the calendar date of the task as "YYYY-MM-DD". If the image shows a weekday, a day of the month, or a relative word like "tomorrow" or "next Monday", resolve it using today's date given in the message. If the task has no determinable date, use "".
- "time": 24-hour "HH:mm" if a specific time is visible in the image, otherwise "".
- "emoji": exactly ONE emoji that best represents the task.
- Max 10 items. Skip logos, decoration, headers and anything not actionable.
- If there is nothing actionable, return [].
"""

/** Tasks plus the model that actually worked. */
data class Extraction(val drafts: List<TaskDraft>, val model: String)

class OpenRouterException(val status: Int, message: String) : Exception(message)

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

    /**
     * Free models are retired and rate-limited constantly, so a saved model that
     * worked yesterday can 404 today. Try the saved model, every other live free
     * vision model, then the free router (which can land on a flaky provider).
     */
    suspend fun extractWithFallback(base64Jpeg: String, preferred: String): Extraction {
        val candidates = LinkedHashSet<String>()
        preferred.trim().takeIf { it.isNotEmpty() }?.let(candidates::add)
        runCatching { freeVisionModels() }
            .getOrDefault(emptyList())
            .filter { it.id != FREE_ROUTER }
            .forEach { candidates += it.id }
        candidates += FREE_ROUTER

        var lastError: Exception? = null
        var privacyBlocked = false
        for (model in candidates.take(6)) {
            try {
                return Extraction(extractTasks(base64Jpeg, model), model)
            } catch (e: OpenRouterException) {
                if (e.status == 401 || e.status == 403) throw e
                if (e.message?.contains("privacy settings", ignoreCase = true) == true) {
                    privacyBlocked = true
                }
                lastError = e
            } catch (e: Exception) {
                lastError = e
            }
        }

        if (privacyBlocked) {
            throw IllegalStateException(
                "OpenRouter is blocking free models: enable free endpoints at openrouter.ai/settings/privacy, then tap Try again."
            )
        }
        val detail = lastError?.message?.takeIf { it.isNotBlank() }
        throw IllegalStateException(
            buildString {
                append("No free vision model could read that image.")
                if (detail != null) append(" Last error: ").append(detail)
                append(" Free providers are unstable — tap Try again in a minute, or add $10 credit to OpenRouter for 1000 free requests/day.")
            }
        )
    }

    suspend fun extractTasks(base64Jpeg: String, model: String): List<TaskDraft> =
        withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            val weekday = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)
            val userText = "Extract the actionable to-do items from this image. Today is $today ($weekday)."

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
                                put("text", userText)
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
                throw OpenRouterException(response.code, httpMessage(response.code, text))
            }

            val content = Json { ignoreUnknownKeys = true }
                .parseToJsonElement(text)
                .jsonObject["choices"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.content
                ?: error("Empty AI response")

            parseTasks(content)
        }

    private fun httpMessage(code: Int, body: String): String = when {
        code == 401 || code == 403 -> "API key rejected. Check it in Settings."
        code == 402 -> "That model needs credits. Choose a free model."
        code == 404 -> if (body.contains("data policy", ignoreCase = true) ||
            body.contains("privacy", ignoreCase = true)
        ) {
            "OpenRouter blocked free models by your privacy settings. Enable free endpoints at openrouter.ai/settings/privacy."
        } else {
            "That model is no longer available."
        }
        code == 429 -> "Free models are rate-limited right now."
        code >= 500 -> "A free provider is temporarily down ($code)."
        else -> "AI request failed ($code): ${body.take(200)}"
    }

    private fun parseTasks(raw: String): List<TaskDraft> {
        val start = raw.indexOf('[')
        val end = raw.lastIndexOf(']')
        val array = if (start >= 0 && end > start) raw.substring(start, end + 1) else raw

        val parsed = runCatching {
            Json { ignoreUnknownKeys = true; isLenient = true }
                .decodeFromString<List<TaskDraft>>(array)
        }.getOrElse { error("Could not read tasks from the AI reply.") }

        return parsed
            .filter { it.title.isNotBlank() }
            .map {
                it.copy(
                    title = it.title.trim().take(80),
                    date = cleanDate(it.date),
                    time = cleanTime(it.time),
                    emoji = it.emoji.take(4).ifBlank { "✅" }
                )
            }
            .take(12)
    }
}
