package com.jarvis.assistant.data.model

import java.util.UUID

enum class AiProvider(
    val displayName: String,
    val subtitle: String,
    val defaultModel: String,
    val badge: String
) {
    GEMINI(
        displayName = "Gemini 2.5 Flash",
        subtitle = "Fast & Multimodal",
        defaultModel = "gemini-2.5-flash",
        badge = "Gemini 2.5"
    ),
    GROQ(
        displayName = "Groq Llama 3.3",
        subtitle = "Ultra-Fast Voice",
        defaultModel = "llama-3.3-70b-versatile",
        badge = "Groq 70B"
    ),
    OPENAI(
        displayName = "OpenAI GPT-4o",
        subtitle = "Deep Reasoning",
        defaultModel = "gpt-4o",
        badge = "GPT-4o"
    )
}

enum class TaskActionType {
    SET_ALARM,
    SEND_WHATSAPP,
    MAKE_CALL,
    OPEN_APP,
    CREATE_CALENDAR,
    WEB_SEARCH,
    SUMMARIZE_SCREEN,
    TOGGLE_SETTING
}

data class ToolActionCard(
    val id: String = UUID.randomUUID().toString(),
    val type: TaskActionType,
    val title: String,
    val subtitle: String,
    val detail: String,
    val payload: Map<String, String> = emptyMap(),
    val executed: Boolean = false
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: String,
    val providerUsed: AiProvider? = null,
    val actionCards: List<ToolActionCard> = emptyList(),
    val isError: Boolean = false
)

data class RoutineItem(
    val id: String,
    val title: String,
    val schedule: String,
    val prompt: String,
    val enabled: Boolean
)

data class CompletedTaskLog(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val timeAgo: String
)

data class AppSettings(
    val activeProvider: AiProvider = AiProvider.GEMINI,
    val geminiApiKey: String = "",
    val groqApiKey: String = "",
    val openaiApiKey: String = "",
    val wakeWordEnabled: Boolean = true,
    val autoSpeakReplies: Boolean = true,
    val voiceStyle: String = "Jarvis Deep"
)

sealed class ScreenRoute(val route: String, val label: String) {
    data object Home : ScreenRoute("home", "Home")
    data object Chat : ScreenRoute("chat", "Chat")
    data object Tasks : ScreenRoute("tasks", "Tasks")
    data object Vision : ScreenRoute("vision", "Vision")
    data object Settings : ScreenRoute("settings", "Settings")
}
