package com.jarvis.assistant.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.assistant.automation.DeviceActionExecutor
import com.jarvis.assistant.automation.JarvisAccessibilityService
import com.jarvis.assistant.data.api.AiClientManager
import com.jarvis.assistant.data.model.*
import com.jarvis.assistant.data.storage.SecureSettingsRepository
import com.jarvis.assistant.voice.VoiceManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SecureSettingsRepository(application)
    private val aiClient = AiClientManager()
    val actionExecutor = DeviceActionExecutor(application)
    val voiceManager = VoiceManager(application)

    private val _settings = MutableStateFlow(settingsRepo.loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                isUser = false,
                text = "Hello! I am JARVIS AI. Tap the orb or type a command to get started.",
                timestamp = currentTime(),
                providerUsed = _settings.value.activeProvider
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _visionResult = MutableStateFlow("Point your camera at any object, document, or screen and tap Analyze.")
    val visionResult: StateFlow<String> = _visionResult.asStateFlow()

    private val _routines = MutableStateFlow(
        listOf(
            RoutineItem("1", "Morning Briefing", "7:00 AM • Weather, News, Calendar", "Give me a quick morning briefing.", true),
            RoutineItem("2", "Driving Mode", "Auto-read messages & Maps", "Open Google Maps for navigation.", true),
            RoutineItem("3", "Night Focus", "Mute apps & Set 6 AM Alarm", "Set an alarm for 6:00 AM.", false)
        )
    )
    val routines: StateFlow<List<RoutineItem>> = _routines.asStateFlow()

    private val _completedTasks = MutableStateFlow(
        listOf(
            CompletedTaskLog(title = "Initialized multi-model AI engine", timeAgo = "Just now")
        )
    )
    val completedTasks: StateFlow<List<CompletedTaskLog>> = _completedTasks.asStateFlow()

    fun sendPrompt(prompt: String, includeScreenContext: Boolean = false) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return

        val userMsg = ChatMessage(
            isUser = true,
            text = trimmed,
            timestamp = currentTime()
        )
        _messages.value = _messages.value + userMsg
        _isThinking.value = true

        viewModelScope.launch {
            val screenText = if (includeScreenContext) {
                JarvisAccessibilityService.instance?.captureScreenText()
            } else null

            val result = aiClient.sendMessage(
                userPrompt = trimmed,
                settings = _settings.value,
                screenContext = screenText
            )

            val aiMsg = ChatMessage(
                isUser = false,
                text = result.replyText,
                timestamp = currentTime(),
                providerUsed = result.provider,
                actionCards = result.actions,
                isError = result.isError
            )
            _messages.value = _messages.value + aiMsg
            _isThinking.value = false

            if (!result.isError && _settings.value.autoSpeakReplies) {
                voiceManager.speak(result.replyText)
            }
        }
    }

    fun analyzeImage(imageBytes: ByteArray, prompt: String) {
        _isThinking.value = true
        _visionResult.value = "Analyzing visual input..."
        viewModelScope.launch {
            val result = aiClient.sendMessage(
                userPrompt = prompt,
                settings = _settings.value,
                imageBytes = imageBytes
            )
            _visionResult.value = result.replyText
            _isThinking.value = false
            if (!result.isError && _settings.value.autoSpeakReplies) {
                voiceManager.speak(result.replyText)
            }
        }
    }

    fun executeCardAction(messageId: String, card: ToolActionCard) {
        val result = actionExecutor.executeAction(card)
        result.onSuccess { status ->
            _statusBanner.value = status
            _completedTasks.value = listOf(CompletedTaskLog(title = "${card.title}: $status", timeAgo = "Just now")) + _completedTasks.value
            _messages.value = _messages.value.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(actionCards = msg.actionCards.map {
                        if (it.id == card.id) it.copy(executed = true) else it
                    })
                } else msg
            }
        }.onFailure { err ->
            _statusBanner.value = "Action failed: ${err.localizedMessage}"
        }
    }

    fun toggleRoutine(id: String) {
        _routines.value = _routines.value.map {
            if (it.id == id) it.copy(enabled = !it.enabled) else it
        }
    }

    fun addRoutine(title: String, schedule: String, prompt: String) {
        val newItem = RoutineItem(
            id = System.currentTimeMillis().toString(),
            title = title,
            schedule = schedule,
            prompt = prompt,
            enabled = true
        )
        _routines.value = listOf(newItem) + _routines.value
    }

    fun updateSettings(newSettings: AppSettings) {
        _settings.value = newSettings
        settingsRepo.saveSettings(newSettings)
        _statusBanner.value = "Settings saved (${newSettings.activeProvider.displayName})"
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun currentTime(): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
