package com.jarvis.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jarvis.assistant.data.model.ScreenRoute
import com.jarvis.assistant.ui.JarvisViewModel
import com.jarvis.assistant.ui.screens.*
import com.jarvis.assistant.ui.theme.JarvisColors
import com.jarvis.assistant.ui.theme.JarvisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JarvisTheme {
                JarvisAppRoot()
            }
        }
    }
}

@Composable
fun JarvisAppRoot(vm: JarvisViewModel = viewModel()) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by vm.settings.collectAsState()
    val messages by vm.messages.collectAsState()
    val isThinking by vm.isThinking.collectAsState()
    val statusBanner by vm.statusBanner.collectAsState()
    val visionResult by vm.visionResult.collectAsState()
    val routines by vm.routines.collectAsState()
    val completedTasks by vm.completedTasks.collectAsState()

    val isListening by vm.voiceManager.isListening.collectAsState()
    val audioLevel by vm.voiceManager.audioLevel.collectAsState()
    val partialText by vm.voiceManager.partialText.collectAsState()

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearBanner()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.voiceManager.startListening(
                onResult = { spoken ->
                    vm.sendPrompt(spoken)
                    navController.navigate(ScreenRoute.Chat.route) { launchSingleTop = true }
                },
                onError = {}
            )
        }
    }

    fun triggerVoiceInput() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (isListening) {
            vm.voiceManager.stopListening()
        } else {
            vm.voiceManager.startListening(
                onResult = { spoken ->
                    vm.sendPrompt(spoken)
                    navController.navigate(ScreenRoute.Chat.route) { launchSingleTop = true }
                },
                onError = {}
            )
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ScreenRoute.Home.route

    Scaffold(
        containerColor = JarvisColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (currentRoute != ScreenRoute.Vision.route) {
                NavigationBar(containerColor = JarvisColors.Surface) {
                    val items = listOf(
                        Triple(ScreenRoute.Home, Icons.Rounded.GraphicEq, "Home"),
                        Triple(ScreenRoute.Chat, Icons.Rounded.ChatBubbleOutline, "Chat"),
                        Triple(ScreenRoute.Tasks, Icons.Rounded.TaskAlt, "Tasks"),
                        Triple(ScreenRoute.Settings, Icons.Rounded.Settings, "Settings")
                    )
                    items.forEach { (route, icon, label) ->
                        val selected = currentRoute == route.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(route.route) {
                                    popUpTo(ScreenRoute.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = JarvisColors.CyanPrimary,
                                selectedTextColor = JarvisColors.CyanPrimary,
                                unselectedIconColor = JarvisColors.TextMuted,
                                unselectedTextColor = JarvisColors.TextMuted,
                                indicatorColor = JarvisColors.SurfaceGlass
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = ScreenRoute.Home.route
            ) {
                composable(ScreenRoute.Home.route) {
                    HomeScreen(
                        settings = settings,
                        isListening = isListening,
                        isThinking = isThinking,
                        audioLevel = audioLevel,
                        partialText = partialText,
                        onMicClick = { triggerVoiceInput() },
                        onKeyboardClick = { navController.navigate(ScreenRoute.Chat.route) },
                        onVisionClick = { navController.navigate(ScreenRoute.Vision.route) },
                        onSettingsClick = { navController.navigate(ScreenRoute.Settings.route) },
                        onQuickChipClick = { prompt, useScreen ->
                            vm.sendPrompt(prompt, includeScreenContext = useScreen)
                            navController.navigate(ScreenRoute.Chat.route)
                        }
                    )
                }

                composable(ScreenRoute.Chat.route) {
                    ChatScreen(
                        messages = messages,
                        isThinking = isThinking,
                        isListening = isListening,
                        onSendPrompt = { vm.sendPrompt(it) },
                        onMicClick = { triggerVoiceInput() },
                        onVisionClick = { navController.navigate(ScreenRoute.Vision.route) },
                        onExecuteCard = { msgId, card -> vm.executeCardAction(msgId, card) }
                    )
                }

                composable(ScreenRoute.Tasks.route) {
                    TasksScreen(
                        routines = routines,
                        completedTasks = completedTasks,
                        onToggleRoutine = { vm.toggleRoutine(it) },
                        onRunRoutine = { routine ->
                            vm.sendPrompt(routine.prompt)
                            navController.navigate(ScreenRoute.Chat.route)
                        },
                        onAddRoutine = { t, s, p -> vm.addRoutine(t, s, p) },
                        onOpenDevicePanel = { vm.actionExecutor.openPanel(it) }
                    )
                }

                composable(ScreenRoute.Vision.route) {
                    VisionScreen(
                        visionResult = visionResult,
                        isThinking = isThinking,
                        onAnalyzeImage = { bytes, prompt -> vm.analyzeImage(bytes, prompt) },
                        onClose = { navController.popBackStack() }
                    )
                }

                composable(ScreenRoute.Settings.route) {
                    SettingsScreen(
                        settings = settings,
                        onSaveSettings = { vm.updateSettings(it) },
                        onOpenAccessibilitySettings = { vm.actionExecutor.openAccessibilitySettings() },
                        onRequestAudioPermission = {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    )
                }
            }
        }
    }
}
