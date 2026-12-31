package com.jarvis.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.data.model.CompletedTaskLog
import com.jarvis.assistant.data.model.RoutineItem
import com.jarvis.assistant.ui.theme.JarvisColors

@Composable
fun TasksScreen(
    routines: List<RoutineItem>,
    completedTasks: List<CompletedTaskLog>,
    onToggleRoutine: (String) -> Unit,
    onRunRoutine: (RoutineItem) -> Unit,
    onAddRoutine: (String, String, String) -> Unit,
    onOpenDevicePanel: (String) -> Unit
) {
    var showNewDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisColors.Background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI AUTOMATION HUB",
                        color = JarvisColors.TextMuted,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Command Center",
                        color = JarvisColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { showNewDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisColors.CyanPrimary,
                        contentColor = JarvisColors.Background
                    ),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Routine", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Device & Quick Controls
        item {
            Text(
                text = "Device & Quick Controls",
                color = JarvisColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlCard(
                    icon = Icons.Rounded.Wifi,
                    title = "Wi-Fi",
                    subtitle = "Network Settings",
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDevicePanel("wifi") }
                )
                ControlCard(
                    icon = Icons.Rounded.Bluetooth,
                    title = "Bluetooth",
                    subtitle = "Paired Devices",
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDevicePanel("bluetooth") }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ControlCard(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "DND Mode",
                    subtitle = "Focus Access",
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDevicePanel("dnd") }
                )
                ControlCard(
                    icon = Icons.Rounded.Settings,
                    title = "System",
                    subtitle = "All Controls",
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDevicePanel("settings") }
                )
            }
        }

        // Active AI Routines
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Active AI Routines",
                    color = JarvisColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = JarvisColors.SurfaceGlass,
                    border = BorderStroke(1.dp, JarvisColors.SurfaceBorder)
                ) {
                    Text(
                        text = "${routines.count { it.enabled }} ACTIVE",
                        color = JarvisColors.CyanPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        items(routines, key = { it.id }) { routine ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = JarvisColors.SurfaceGlass,
                border = BorderStroke(
                    1.dp,
                    if (routine.enabled) JarvisColors.CyanPrimary.copy(alpha = 0.45f) else JarvisColors.SurfaceBorder
                ),
                onClick = { onRunRoutine(routine) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = routine.title,
                            color = JarvisColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = routine.schedule,
                            color = JarvisColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = routine.enabled,
                        onCheckedChange = { onToggleRoutine(routine.id) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = JarvisColors.TextPrimary,
                            checkedTrackColor = JarvisColors.CyanPrimary
                        )
                    )
                }
            }
        }

        // Recent Completed Tasks
        item {
            Text(
                text = "Recent Completed Tasks",
                color = JarvisColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(completedTasks.take(6), key = { it.id }) { log ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = JarvisColors.EmeraldSuccess,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = log.title,
                    color = JarvisColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = log.timeAgo,
                    color = JarvisColors.TextMuted,
                    fontSize = 11.sp
                )
            }
        }
    }

    if (showNewDialog) {
        NewRoutineDialog(
            onDismiss = { showNewDialog = false },
            onSave = { title, schedule, prompt ->
                onAddRoutine(title, schedule, prompt)
                showNewDialog = false
            }
        )
    }
}

@Composable
private fun ControlCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = JarvisColors.SurfaceGlass,
        border = BorderStroke(1.dp, JarvisColors.SurfaceBorder),
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = JarvisColors.CyanPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, color = JarvisColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, color = JarvisColors.TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun NewRoutineDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = JarvisColors.Surface,
        title = { Text("Create AI Routine", color = JarvisColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Routine Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = schedule,
                    onValueChange = { schedule = it },
                    label = { Text("Trigger / Time (e.g. 8:00 AM)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Jarvis Command") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && prompt.isNotBlank()) {
                        onSave(title, schedule.ifBlank { "Manual Trigger" }, prompt)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = JarvisColors.CyanPrimary, contentColor = JarvisColors.Background)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = JarvisColors.TextSecondary)
            }
        }
    )
}
