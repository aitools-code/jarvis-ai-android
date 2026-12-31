package com.jarvis.assistant.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jarvis.assistant.automation.JarvisAccessibilityService
import com.jarvis.assistant.data.model.AiProvider
import com.jarvis.assistant.data.model.AppSettings
import com.jarvis.assistant.ui.theme.JarvisColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSaveSettings: (AppSettings) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestAudioPermission: () -> Unit
) {
    val context = LocalContext.current
    var geminiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var groqKey by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var openaiKey by remember(settings.openaiApiKey) { mutableStateOf(settings.openaiApiKey) }
    var showKeys by remember { mutableStateOf(false) }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val accessibilityEnabled = JarvisAccessibilityService.isEnabled()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisColors.Background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Brain & Settings",
                color = JarvisColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Section 1: AI Model Engine
        item {
            Text(
                text = "AI Model Engine",
                color = JarvisColors.CyanPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        AiProvider.entries.forEach { provider ->
            item(key = provider.name) {
                val selected = settings.activeProvider == provider
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = JarvisColors.SurfaceGlass,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) JarvisColors.CyanPrimary else JarvisColors.SurfaceBorder
                    ),
                    onClick = { onSaveSettings(settings.copy(activeProvider = provider)) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (provider) {
                                AiProvider.GEMINI -> Icons.Rounded.AutoAwesome
                                AiProvider.GROQ -> Icons.Rounded.Bolt
                                AiProvider.OPENAI -> Icons.Rounded.Psychology
                            },
                            contentDescription = null,
                            tint = if (selected) JarvisColors.CyanPrimary else JarvisColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = provider.displayName,
                                color = JarvisColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = provider.subtitle,
                                color = JarvisColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        RadioButton(
                            selected = selected,
                            onClick = { onSaveSettings(settings.copy(activeProvider = provider)) },
                            colors = RadioButtonDefaults.colors(selectedColor = JarvisColors.CyanPrimary)
                        )
                    }
                }
            }
        }

        // Section 2: API Keys
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "API Keys (Encrypted on Device)",
                    color = JarvisColors.CyanPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = { showKeys = !showKeys }) {
                    Text(if (showKeys) "Hide" else "Show", color = JarvisColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = JarvisColors.SurfaceGlass,
                border = BorderStroke(1.dp, JarvisColors.SurfaceBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val transformation = if (showKeys) VisualTransformation.None else PasswordVisualTransformation()

                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { geminiKey = it },
                        label = { Text("Google Gemini API Key") },
                        visualTransformation = transformation,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groqKey,
                        onValueChange = { groqKey = it },
                        label = { Text("Groq API Key") },
                        visualTransformation = transformation,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = openaiKey,
                        onValueChange = { openaiKey = it },
                        label = { Text("OpenAI API Key") },
                        visualTransformation = transformation,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    geminiApiKey = geminiKey,
                                    groqApiKey = groqKey,
                                    openaiApiKey = openaiKey
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisColors.CyanPrimary,
                            contentColor = JarvisColors.Background
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("Save API Keys", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Section 3: Voice & Wake Word
        item {
            Text(
                text = "Voice & Wake Word",
                color = JarvisColors.CyanPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = JarvisColors.SurfaceGlass,
                border = BorderStroke(1.dp, JarvisColors.SurfaceBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Hey Jarvis Wake Word", color = JarvisColors.TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = settings.wakeWordEnabled,
                            onCheckedChange = { onSaveSettings(settings.copy(wakeWordEnabled = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = JarvisColors.CyanPrimary)
                        )
                    }
                    HorizontalDivider(color = JarvisColors.SurfaceBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Auto-Speak Replies", color = JarvisColors.TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = { onSaveSettings(settings.copy(autoSpeakReplies = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = JarvisColors.CyanPrimary)
                        )
                    }
                }
            }
        }

        // Section 4: System Permissions
        item {
            Text(
                text = "System Permissions",
                color = JarvisColors.CyanPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionBadge("Microphone", micGranted, Modifier.weight(1f), onRequestAudioPermission)
                PermissionBadge("Accessibility", accessibilityEnabled, Modifier.weight(1f), onOpenAccessibilitySettings)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionBadge("Camera Vision", camGranted, Modifier.weight(1f)) {}
                PermissionBadge("Intents & Apps", true, Modifier.weight(1f)) {}
            }
        }
    }
}

@Composable
private fun PermissionBadge(
    label: String,
    granted: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = JarvisColors.SurfaceGlass,
        border = BorderStroke(1.dp, if (granted) JarvisColors.EmeraldSuccess.copy(alpha = 0.5f) else JarvisColors.AmberWarning.copy(alpha = 0.5f)),
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = JarvisColors.TextPrimary, fontSize = 12.sp)
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (granted) JarvisColors.EmeraldSuccess else JarvisColors.AmberWarning,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
