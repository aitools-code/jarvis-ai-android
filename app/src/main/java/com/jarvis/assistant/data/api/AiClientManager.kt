package com.jarvis.assistant.data.api

import android.util.Base64
import com.jarvis.assistant.data.model.AiProvider
import com.jarvis.assistant.data.model.AppSettings
import com.jarvis.assistant.data.model.TaskActionType
import com.jarvis.assistant.data.model.ToolActionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class AiResponse(
    val replyText: String,
    val actions: List<ToolActionCard> = emptyList(),
    val provider: AiProvider,
    val isError: Boolean = false
)

class AiClientManager {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val systemPrompt = """
        You are JARVIS, a hyper-intelligent, concise, helpful Android AI Assistant.
        You can answer any question in English, Urdu, or Roman Urdu matching the user's language.
        When the user asks you to perform a device task, include a JSON object at the end of your reply wrapped in <jarvis_actions>[...]</jarvis_actions>.
        Supported actions:
        1. {"type":"SET_ALARM","hour":7,"minute":30,"label":"Wake up"}
        2. {"type":"SEND_WHATSAPP","contact":"Ali","message":"I will be there"}
        3. {"type":"MAKE_CALL","phone":"03001234567","contact":"Mom"}
        4. {"type":"OPEN_APP","appName":"YouTube"}
        5. {"type":"CREATE_CALENDAR","title":"Meeting","description":"Team sync","hour":10,"minute":0}
        6. {"type":"WEB_SEARCH","query":"weather in Lahore"}
        7. {"type":"SUMMARIZE_SCREEN"}
        Keep your spoken reply crisp, natural, and under 3 sentences unless detail is requested.
    """.trimIndent()

    suspend fun sendMessage(
        userPrompt: String,
        settings: AppSettings,
        imageBytes: ByteArray? = null,
        screenContext: String? = null
    ): AiResponse = withContext(Dispatchers.IO) {
        val provider = settings.activeProvider
        val apiKey = when (provider) {
            AiProvider.GEMINI -> settings.geminiApiKey
            AiProvider.GROQ -> settings.groqApiKey
            AiProvider.OPENAI -> settings.openaiApiKey
        }

        if (apiKey.isBlank()) {
            return@withContext AiResponse(
                replyText = "Please add your ${provider.displayName} API key in Brain & Settings to activate live AI responses.",
                provider = provider,
                isError = true
            )
        }

        val fullPrompt = buildString {
            if (!screenContext.isNullOrBlank()) {
                append("Current Android screen text:\n$screenContext\n\n")
            }
            append(userPrompt)
        }

        return@withContext try {
            val rawText = when (provider) {
                AiProvider.GEMINI -> callGemini(apiKey, fullPrompt, imageBytes)
                AiProvider.GROQ -> callOpenAiCompatible(
                    url = "https://api.groq.com/openai/v1/chat/completions",
                    apiKey = apiKey,
                    model = provider.defaultModel,
                    prompt = fullPrompt,
                    imageBytes = null
                )
                AiProvider.OPENAI -> callOpenAiCompatible(
                    url = "https://api.openai.com/v1/chat/completions",
                    apiKey = apiKey,
                    model = provider.defaultModel,
                    prompt = fullPrompt,
                    imageBytes = imageBytes
                )
            }
            parseActionsFromResponse(rawText, provider)
        } catch (e: Exception) {
            AiResponse(
                replyText = "Connection issue with ${provider.displayName}: ${e.localizedMessage ?: "Unknown error"}",
                provider = provider,
                isError = true
            )
        }
    }

    private fun callGemini(apiKey: String, prompt: String, imageBytes: ByteArray?): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val parts = buildJsonArray {
            add(buildJsonObject { put("text", "$systemPrompt\n\nUser: $prompt") })
            if (imageBytes != null) {
                add(buildJsonObject {
                    putJsonObject("inline_data") {
                        put("mime_type", "image/jpeg")
                        put("data", Base64.encodeToString(imageBytes, Base64.NO_WRAP))
                    }
                })
            }
        }
        val bodyJson = buildJsonObject {
            putJsonArray("contents") {
                add(buildJsonObject { put("parts", parts) })
            }
        }

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val respBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${respBody.take(200)}")
            }
            val root = json.parseToJsonElement(respBody).jsonObject
            return root["candidates"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("content")?.jsonObject
                ?.get("parts")?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                ?: "No response from Gemini."
        }
    }

    private fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        prompt: String,
        imageBytes: ByteArray?
    ): String {
        val userContent: JsonElement = if (imageBytes != null) {
            val b64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            buildJsonArray {
                add(buildJsonObject {
                    put("type", "text")
                    put("text", prompt)
                })
                add(buildJsonObject {
                    put("type", "image_url")
                    putJsonObject("image_url") {
                        put("url", "data:image/jpeg;base64,$b64")
                    }
                })
            }
        } else {
            JsonPrimitive(prompt)
        }

        val bodyJson = buildJsonObject {
            put("model", model)
            putJsonArray("messages") {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", userContent)
                })
            }
            put("temperature", 0.6)
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val respBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}: ${respBody.take(200)}")
            }
            val root = json.parseToJsonElement(respBody).jsonObject
            return root["choices"]?.jsonArray?.firstOrNull()
                ?.jsonObject?.get("message")?.jsonObject
                ?.get("content")?.jsonPrimitive?.contentOrNull
                ?: "No response received."
        }
    }

    private fun parseActionsFromResponse(raw: String, provider: AiProvider): AiResponse {
        val regex = Regex("<jarvis_actions>(.*?)</jarvis_actions>", RegexOption.DOT_MATCHES_ALL)
        val match = regex.find(raw)
        val cleanText = raw.replace(regex, "").trim()
        val cards = mutableListOf<ToolActionCard>()

        if (match != null) {
            runCatching {
                val arr = json.parseToJsonElement(match.groupValues[1].trim()).jsonArray
                for (el in arr) {
                    val obj = el.jsonObject
                    val typeStr = obj["type"]?.jsonPrimitive?.contentOrNull ?: continue
                    val payload = obj.mapValues { it.value.jsonPrimitive.contentOrNull.orEmpty() }
                    when (typeStr) {
                        "SET_ALARM" -> cards.add(
                            ToolActionCard(
                                type = TaskActionType.SET_ALARM,
                                title = "Clock Alarm",
                                subtitle = "Set alarm for ${payload["hour"] ?: "7"}:${(payload["minute"] ?: "00").padStart(2, '0')}",
                                detail = payload["label"] ?: "Jarvis Alarm",
                                payload = payload
                            )
                        )
                        "SEND_WHATSAPP" -> cards.add(
                            ToolActionCard(
                                type = TaskActionType.SEND_WHATSAPP,
                                title = "WhatsApp Draft",
                                subtitle = "Ready to send to ${payload["contact"] ?: "Contact"}",
                                detail = "\"${payload["message"].orEmpty()}\"",
                                payload = payload
                            )
                        )
                        "MAKE_CALL" -> cards.add(
                            ToolActionCard(
                                type = TaskActionType.MAKE_CALL,
                                title = "Phone Call",
                                subtitle = "Call ${payload["contact"] ?: payload["phone"] ?: "Number"}",
                                detail = payload["phone"].orEmpty(),
                                payload = payload
                            )
                        )
                        "OPEN_APP" -> cards.add(
                            ToolActionCard(
                                type = TaskActionType.OPEN_APP,
                                title = "App Launcher",
                                subtitle = "Open ${payload["appName"] ?: "App"}",
                                detail = "Tap to launch",
                                payload = payload
                            )
                        )
                        "CREATE_CALENDAR" -> cards.add(
                            ToolActionCard(
                                type = TaskActionType.CREATE_CALENDAR,
                                title = "Google Calendar",
                                subtitle = payload["title"] ?: "New Event",
                                detail = "${payload["hour"] ?: "10"}:${(payload["minute"] ?: "00").padStart(2, '0')} • ${payload["description"].orEmpty()}",
                                payload = payload
                            )
                        )
                        "WEB_SEARCH" -> cards.add(
                            ToolActionCard(
                                type = TaskActionType.WEB_SEARCH,
                                title = "Web Search",
                                subtitle = "Search: ${payload["query"].orEmpty()}",
                                detail = "Open in browser",
                                payload = payload
                            )
                        )
                        "SUMMARIZE_SCREEN" -> cards.add(
                            ToolActionCard(
                                type = TaskActionType.SUMMARIZE_SCREEN,
                                title = "Screen Context",
                                subtitle = "Read active screen",
                                detail = "Requires Accessibility Service",
                                payload = payload
                            )
                        )
                    }
                }
            }
        }
        return AiResponse(replyText = cleanText, actions = cards, provider = provider)
    }
}
