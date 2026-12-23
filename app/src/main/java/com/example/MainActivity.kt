package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FunChatStore
import com.example.model.LiveRoomConfig
import com.example.network.AppUpdateInfo
import com.example.network.AppUpdateManager
import com.example.ui.FunChatViewModel
import com.example.ui.canvas.VibeBombOverlay
import com.example.ui.canvas.funChatIllustratedWallpaper
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.MemoryWallScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.FunChatTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private enum class FunTab(val label: String, val icon: ImageVector, val testTag: String) {
    CHATS("Chats", Icons.Rounded.ChatBubble, "nav_chats"),
    MEMORIES("Memories", Icons.Rounded.Star, "nav_memories"),
    THEMES("Themes", Icons.Rounded.Palette, "nav_themes"),
    SETTINGS("Settings", Icons.Rounded.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Clean up any previously downloaded update APKs once on cold launch
        lifecycleScope.launch(Dispatchers.IO) {
            AppUpdateManager.cleanupOldUpdates(applicationContext)
        }
        // Fail-closed synchronous check BEFORE setContent so no chat frame ever flashes when locked
        val initialLocked = FunChatStore.isAppLockEnabledSync(this)
        enableEdgeToEdge()
        setContent {
            FunChatRoot(initialLocked = initialLocked)
        }
    }
}

@Composable
fun FunChatRoot(
    initialLocked: Boolean = false,
    vm: FunChatViewModel = viewModel()
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(FunTab.CHATS) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    // Silent update check once per app start (never blocks UI or spams errors offline)
    LaunchedEffect(Unit) {
        val update = AppUpdateManager.checkForNewerVersion(BuildConfig.VERSION_CODE)
        if (update != null) {
            availableUpdate = update
        }
    }

    // Trigger PIN lock immediately on backgrounding (ON_PAUSE and ON_STOP) and resume sync on ON_START
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.onAppForegrounded()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> vm.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.dismissBanner()
    }

    val showLockOverlay = state.isLocked || (initialLocked && !state.isLoaded)

    // Back handling: active Chat -> Chats List; secondary tab -> Chats List
    if (!showLockOverlay) {
        if (state.activeChatId != null) {
            BackHandler { vm.closeActiveChat() }
        } else if (currentTab != FunTab.CHATS) {
            BackHandler { currentTab = FunTab.CHATS }
        }
    }

    val isDarkTheme = state.settings.themeId.isDark
    val activity = androidx.activity.compose.LocalActivity.current as? ComponentActivity
    LaunchedEffect(isDarkTheme) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
        )
    }

    FunChatTheme(
        themeId = state.settings.themeId,
        bubbleStyle = state.settings.bubbleStyle
    ) {
        when {
            showLockOverlay -> {
                PinLockOverlay(
                    onVerifyPin = vm::verifyPin,
                    onUnlocked = vm::unlockApp
                )
            }

            !state.isLoaded -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .funChatIllustratedWallpaper(state.settings.wallpaperId),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                val insideChat = state.activeChat != null

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .funChatIllustratedWallpaper(state.settings.wallpaperId)
                ) {
                    val isWide = maxWidth >= 700.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isWide && !insideChat) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                FunTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Scaffold(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            contentWindowInsets = if (insideChat) {
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                            } else {
                                WindowInsets.safeDrawing
                            },
                            snackbarHost = {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = if (insideChat) {
                                        Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                                    } else {
                                        Modifier
                                    }
                                )
                            },
                            bottomBar = {
                                if (!isWide && !insideChat) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ) {
                                        FunTab.entries.forEach { tab ->
                                            NavigationBarItem(
                                                selected = currentTab == tab,
                                                onClick = { currentTab = tab },
                                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag(tab.testTag)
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
                                    .consumeWindowInsets(innerPadding),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val contentMod = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = if (isWide) 840.dp else 640.dp)

                                AnimatedContent(
                                    targetState = state.activeChatId,
                                    transitionSpec = {
                                        if (targetState != null) {
                                            (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                                                (slideOutHorizontally { -it / 4 } + fadeOut())
                                        } else {
                                            (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                                                (slideOutHorizontally { it / 3 } + fadeOut())
                                        }
                                    },
                                    label = "chat_transition"
                                ) { openChatId ->
                                    if (openChatId != null && state.activeChat != null) {
                                        ChatScreen(
                                            state = state,
                                            viewModel = vm,
                                            onBackToChats = vm::closeActiveChat,
                                            onOpenConnectSheet = {},
                                            modifier = contentMod
                                        )
                                    } else {
                                        when (currentTab) {
                                            FunTab.CHATS -> ChatsListScreen(
                                                state = state,
                                                onSearchChange = vm::updateSearchQuery,
                                                onOpenChat = vm::openChat,
                                                onOpenMemories = { currentTab = FunTab.MEMORIES },
                                                onOpenSettings = { currentTab = FunTab.SETTINGS },
                                                onTogglePinChat = vm::togglePinChat,
                                                onToggleMuteChat = vm::toggleMuteChat,
                                                onClearChat = vm::clearChatMessages,
                                                onDeleteChat = vm::deleteChat,
                                                onCreatePrivateRoom = { name, url, emo, colorIdx ->
                                                    vm.createPrivateRoom(name, url, emo, colorIdx)
                                                },
                                                onCreateGroupRoom = { name, url, emo, colorIdx ->
                                                    vm.createGroupRoom(name, url, emo, colorIdx)
                                                },
                                                onJoinRoom = { name, rId, pass, url, isGroup ->
                                                    vm.joinFriendRoom(name, rId, pass, url, isGroup)
                                                },
                                                onConnectByFriendId = { name, friendId, emo, colorIdx ->
                                                    vm.connectByFriendId(name, friendId, emo, colorIdx)
                                                },
                                                onUpdateAvatar = vm::updateChatAvatar,
                                                onUpdateVibeNote = vm::updateMyVibeNote,
                                                onReactVibeNote = vm::reactToVibeNote,
                                                modifier = contentMod
                                            )
                                            FunTab.MEMORIES -> MemoryWallScreen(
                                                entries = state.allPinnedMemories,
                                                onUnpin = vm::unpinInChat,
                                                modifier = contentMod
                                            )
                                            FunTab.THEMES -> ThemesScreen(
                                                currentTheme = state.settings.themeId,
                                                currentWallpaper = state.settings.wallpaperId,
                                                currentBubbleStyle = state.settings.bubbleStyle,
                                                onSelectTheme = vm::setTheme,
                                                onSelectWallpaper = vm::setWallpaper,
                                                onSelectBubbleStyle = vm::setBubbleStyle,
                                                modifier = contentMod
                                            )
                                            FunTab.SETTINGS -> SettingsScreen(
                                                settings = state.settings,
                                                activeRoomConfig = state.activeChat?.roomConfig ?: state.settings.roomConfig,
                                                syncStatus = state.activeSyncStatus,
                                                onOpenConnectSheet = {},
                                                onDisconnectRoom = {
                                                    val targetId = state.activeChatId
                                                        ?: state.chats.firstOrNull { it.isLiveRoom }?.id
                                                    if (targetId != null) vm.disconnectRoom(targetId)
                                                },
                                                onDeleteFirebaseRoom = vm::deleteActiveFirebaseRoom,
                                                onSaveDefaultFirebaseUrl = vm::setDefaultFirebaseUrl,
                                                onSaveDisplayName = vm::setMyDisplayName,
                                                onSelectAiProvider = vm::setAiProvider,
                                                onOfflineOnlyChanged = vm::setOfflineOnlyAi,
                                                onSaveGeminiKey = vm::setGeminiApiKey,
                                                onSaveGeminiModelId = vm::setGeminiModelId,
                                                onSaveGroqKey = vm::setGroqApiKey,
                                                onSaveGroqModelId = vm::setGroqModelId,
                                                onSoundEnabledChanged = vm::setSoundEnabled,
                                                onAutoClearChanged = vm::setAutoClear,
                                                onSelectScrollSmoothness = vm::setScrollSmoothness,
                                                onSetPin = vm::setPin,
                                                onDisablePin = vm::disablePin,
                                                onExportBackup = vm::createEncryptedBackupPayload,
                                                onRestoreBackup = vm::restoreFromEncryptedBackup,
                                                onWipeAllData = vm::wipeAllLocalData,
                                                onUpdateAvailable = { info -> availableUpdate = info },
                                                modifier = contentMod
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 60fps full-screen Vibe Bomb particle overlay above everything
                    VibeBombOverlay(
                        vibeType = state.activeVibe,
                        triggerKey = state.vibeTriggerKey,
                        onFinished = vm::clearVibeOverlay
                    )
                }

                val updateToShow = availableUpdate
                if (updateToShow != null) {
                    AppUpdateDialog(
                        updateInfo = updateToShow,
                        onDismiss = { availableUpdate = null }
                    )
                }
            }
        }
    }
}
