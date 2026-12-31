package com.jarvis.assistant.automation

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import com.jarvis.assistant.data.model.TaskActionType
import com.jarvis.assistant.data.model.ToolActionCard
import java.util.Calendar

class DeviceActionExecutor(private val context: Context) {

    fun executeAction(card: ToolActionCard): Result<String> = runCatching {
        when (card.type) {
            TaskActionType.SET_ALARM -> triggerAlarm(card)
            TaskActionType.SEND_WHATSAPP -> triggerWhatsApp(card)
            TaskActionType.MAKE_CALL -> triggerDialer(card)
            TaskActionType.OPEN_APP -> triggerAppLaunch(card)
            TaskActionType.CREATE_CALENDAR -> triggerCalendar(card)
            TaskActionType.WEB_SEARCH -> triggerSearch(card.payload["query"].orEmpty())
            TaskActionType.SUMMARIZE_SCREEN -> {
                val screenText = JarvisAccessibilityService.instance?.captureScreenText()
                if (screenText.isNullOrBlank()) {
                    openAccessibilitySettings()
                    "Enable Accessibility Service to read screen"
                } else {
                    "Screen text captured"
                }
            }
            TaskActionType.TOGGLE_SETTING -> {
                openPanel(card.payload["setting"].orEmpty())
                "Opened settings panel"
            }
        }
    }

    private fun triggerAlarm(card: ToolActionCard): String {
        val hour = card.payload["hour"]?.toIntOrNull() ?: 7
        val minute = card.payload["minute"]?.toIntOrNull() ?: 0
        val label = card.payload["label"] ?: "Assistant Alarm"
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "Alarm set for $hour:${minute.toString().padStart(2, '0')}"
    }

    private fun triggerWhatsApp(card: ToolActionCard): String {
        val msg = card.payload["message"].orEmpty()
        val uri = Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(msg)}")
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        return "Opened WhatsApp draft"
    }

    private fun triggerDialer(card: ToolActionCard): String {
        val phone = card.payload["phone"].orEmpty()
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        return "Opened phone dialer"
    }

    private fun triggerAppLaunch(card: ToolActionCard): String {
        val name = card.payload["appName"].orEmpty().lowercase()
        val pkg = when {
            "whatsapp" in name -> "com.whatsapp"
            "youtube" in name -> "com.google.android.youtube"
            "spotify" in name -> "com.spotify.music"
            "maps" in name -> "com.google.android.apps.maps"
            "chrome" in name -> "com.android.chrome"
            else -> null
        }
        val intent = if (pkg != null) {
            context.packageManager.getLaunchIntentForPackage(pkg)
        } else if ("settings" in name) {
            Intent(Settings.ACTION_SETTINGS)
        } else {
            null
        }
        return if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            "Launched $name"
        } else {
            triggerSearch(name)
        }
    }

    private fun triggerCalendar(card: ToolActionCard): String {
        val title = card.payload["title"] ?: "Meeting"
        val desc = card.payload["description"].orEmpty()
        val hour = card.payload["hour"]?.toIntOrNull() ?: 10
        val minute = card.payload["minute"]?.toIntOrNull() ?: 0
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, desc)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, cal.timeInMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, cal.timeInMillis + 3600_000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "Calendar event ready"
    }

    private fun triggerSearch(query: String): String {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return "Searched web for $query"
    }

    fun openPanel(setting: String) {
        val action = when (setting.lowercase()) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "dnd" -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        context.startActivity(Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
    }

    fun openAccessibilitySettings() {
        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
