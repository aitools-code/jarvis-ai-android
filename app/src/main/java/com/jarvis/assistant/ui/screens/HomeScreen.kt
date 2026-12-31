package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.data.model.AppSettings
import com.jarvis.assistant.ui.components.AudioWaveform
import com.jarvis.assistant.ui.components.JarvisOrb
import com.jarvis.assistant.ui.theme.JarvisColors

@Composable
fun HomeScreen(
    settings: AppSettings,
    isListening: Boolean,
    isThinking: Boolean,
    audioLevel: Float,
    partialText: String,
    onMicClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    onVisionClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onQuickChipClick: (String, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(JarvisColors.Background, Color(0xFF0A1122), JarvisColors.Background)
                )
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Settings",
                    tint = JarvisColors.TextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "JARVIS ",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = JarvisColors.TextPrimary
                )
                Text(
                    text = "AI",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = JarvisColors.CyanPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(JarvisColors.EmeraldSuccess)
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = JarvisColors.SurfaceGlass,
                border = BorderStroke(1.dp, JarvisColors.SurfaceBorder),
                onClick = onSettingsClick
            ) {
                Text(
                    text = settings.activeProvider.badge,
                    color = JarvisColors.CyanPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Central Holographic Orb
        JarvisOrb(
            isListening = isListening,
            isThinking = isThinking,
            audioLevel = audioLevel,
            orbSize = 250.dp,
            onClick = onMicClick
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = when {
                isListening && partialText.isNotBlank() -> "\"$partialText\""
                isListening -> "Listening..."
                isThinking -> "Processing your request..."
                else -> "Tap orb or say \"Hey Jarvis...\""
            },
            color = if (isListening) JarvisColors.CyanPrimary else JarvisColors.TextSecondary,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.weight(1f))

        // Quick-Action Glassmorphism Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickChip(Icons.Rounded.Chat, "Send WhatsApp") {
                onQuickChipClick("Draft a WhatsApp message to Ali saying I'm on my way", false)
            }
            QuickChip(Icons.Rounded.Alarm, "Set Alarm") {
                onQuickChipClick("Set an alarm for 7:00 AM tomorrow", false)
            }
            QuickChip(Icons.Rounded.ScreenshotMonitor, "Summarize Screen") {
                onQuickChipClick("Summarize what is currently on my screen", true)
            }
            QuickChip(Icons.Rounded.Search, "Web Search") {
                onQuickChipClick("Search the latest tech news today", false)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Live Audio Waveform
        AudioWaveform(
            isActive = isListening || isThinking,
            audioLevel = audioLevel
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Bottom Voice Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = JarvisColors.SurfaceGlass,
                border = BorderStroke(1.dp, JarvisColors.SurfaceBorder),
                modifier = Modifier.size(52.dp),
                onClick = onKeyboardClick
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = "Type Chat",
                        tint = JarvisColors.CyanGlow
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (isListening) JarvisColors.CyanPrimary else JarvisColors.SurfaceGlass,
                border = BorderStroke(2.dp, JarvisColors.CyanPrimary),
                modifier = Modifier.size(72.dp),
                onClick = onMicClick
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                        contentDescription = "Voice Input",
                        tint = if (isListening) JarvisColors.Background else JarvisColors.CyanPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = JarvisColors.SurfaceGlass,
                border = BorderStroke(1.dp, JarvisColors.SurfaceBorder),
                modifier = Modifier.size(52.dp),
                onClick = onVisionClick
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = "Live Vision",
                        tint = JarvisColors.CyanGlow
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun QuickChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = JarvisColors.SurfaceGlass,
        border = BorderStroke(1.dp, JarvisColors.SurfaceBorder),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = JarvisColors.CyanPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = JarvisColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
