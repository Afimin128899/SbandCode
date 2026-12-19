package app.sbandcode.android.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.content.ComponentCallbacks2
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.lifecycleScope
import app.sbandcode.android.Brain
import app.sbandcode.android.engine.ChatNotifications
import app.sbandcode.android.tr
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val brain: Brain by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) take(intent)
        setContent {
            SbandTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { Root(brain) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        brain.foreground = true
        brain.checkFiles()
    }

    override fun onPause() {
        brain.foreground = false
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) PhotoThumbnails.trim()
    }

    private fun take(intent: Intent?) {
        if (intent?.action == ChatNotifications.OPEN_CHAT) {
            val id = intent.data?.lastPathSegment?.takeIf { it.matches(Regex("ses_[a-zA-Z0-9_-]+")) } ?: return
            brain.screens.clear()
            brain.openSession(id)
            return
        }
        if (intent?.action != Intent.ACTION_SEND) return
        val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
        val uri = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
        lifecycleScope.launch {
            val attachment = uri?.takeIf { it.scheme == "content" }?.let {
                if (intent.type?.startsWith("image/") == true) brain.importPicture(it)
                else brain.importSharedFile(it)
            }
            if (text.isNotBlank() || attachment != null) brain.incomingShare = text to listOfNotNull(attachment)
            else if (uri != null) {
                brain.screens.clear()
                brain.notice = tr("Не удалось открыть вложение", "Could not open attachment")
            }
        }
    }
}

@Composable
private fun Root(brain: Brain) {
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val top = brain.screens.lastOrNull()
    val historyVisible = drawer.currentValue == DrawerValue.Open || drawer.targetValue == DrawerValue.Open
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    BackHandler(top != null && !historyVisible) { brain.screens.removeAt(brain.screens.lastIndex) }
    BackHandler(historyVisible) { scope.launch { drawer.close() } }
    LaunchedEffect(drawer.targetValue) {
        if (drawer.targetValue == DrawerValue.Open) {
            focus.clearFocus()
            keyboard?.hide()
        }
    }
    val saved = rememberSaveableStateHolder()
    val showTabs = (top == null || top == "workspace" || top == "settings") &&
        WindowInsets.ime.getBottom(LocalDensity.current) == 0
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = top == null || historyVisible,
        drawerContent = { Drawer(brain) { scope.launch { drawer.close() } } },
    ) {
        Column(Modifier.fillMaxSize().imePadding().softBackdrop(historyVisible)) {
            Box(Modifier.weight(1f).then(
                if (showTabs) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier,
            )) {
                AnimatedContent(top, transitionSpec = {
                    val tabs = listOf(null, "workspace", "settings")
                    val from = tabs.indexOf(initialState)
                    val to = tabs.indexOf(targetState)
                    val direction = if (to in 0 until from || (to >= 0 && from < 0)) -1 else 1
                    (fadeIn(tween(210)) + slideInHorizontally(tween(240)) { direction * it / 12 }) togetherWith
                        (fadeOut(tween(125)) + slideOutHorizontally(tween(190)) { -direction * it / 16 })
                }, label = "screen") { screen ->
                    val back = { if (brain.screens.isNotEmpty()) brain.screens.removeAt(brain.screens.lastIndex) }
                    when {
                        screen == null -> saved.SaveableStateProvider("chat") {
                            ChatScreen(brain, openDrawer = { scope.launch { drawer.open() } })
                        }
                        screen == "voice" -> VoiceCall(brain, back)
                        screen == "workspace" -> WorkspaceScreen(brain, back)
                        screen == "planner" -> PlannerScreen(brain, back)
                        screen == "custom-api" -> CustomApiScreen(brain, back)
                        screen == "providers" -> ProvidersScreen(brain, back)
                        screen.startsWith("provider:") -> ProviderScreen(brain, screen.removePrefix("provider:"), back)
                        screen == "config" -> ConfigScreen(brain, back)
                        screen == "settings" -> SettingsScreen(brain, back)
                        screen == "limits" -> LimitsScreen(brain, back)
                        screen == "tools" -> ToolsScreen(brain, back)
                        screen == "linux" -> LinuxScreen(brain, back)
                        screen == "local" -> LocalScreen(brain, back)
                        screen == "search" -> ChatSearchScreen(brain, back)
                        screen == "profiles" -> ProfilesScreen(brain, back)
                        screen == "preview" -> PreviewScreen(brain, back)
                        screen == "git" -> GitScreen(brain, back)
                        screen == "github" -> GitHubScreen(brain, back)
                        screen == "changes" -> ChangesScreen(brain, back)
                    }
                }
            }
            if (showTabs) BottomTabs(top, historyVisible) { route ->
                brain.screens.clear()
                if (route != null) brain.screens.add(route)
            }
        }
    }
    if (brain.incomingShare != null) AlertDialog(
        onDismissRequest = { brain.incomingShare = null },
        title = { Text(tr("Поделиться в SbandCode", "Share to SbandCode")) },
        text = { Text(tr("Куда добавить текст или вложение?", "Where should the shared content go?")) },
        confirmButton = { TextButton({ brain.acceptShare(true) }) { Text(tr("Новый чат", "New chat")) } },
        dismissButton = {
            if (brain.open != null) TextButton({ brain.acceptShare(false) }) { Text(tr("Текущий чат", "Current chat")) }
            else TextButton({ brain.incomingShare = null }) { Text(tr("Отмена", "Cancel")) }
        },
    )
}

@Composable
private fun BottomTabs(top: String?, historyVisible: Boolean, navigate: (String?) -> Unit) {
    val destinations = listOf(
        Triple(null, tr("Главная", "Home"), Icons.Filled.Home),
        Triple("workspace", tr("Ещё", "More"), Icons.Filled.GridView),
        Triple("settings", tr("Настройки", "Settings"), Icons.Filled.Settings),
    )
    Surface(
        modifier = Modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 7.dp)
            .fillMaxWidth().alpha(if (historyVisible) 0f else 1f),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((route, label, icon) in destinations) {
                BottomTab(
                    modifier = Modifier.weight(1f),
                    label = label,
                    icon = icon,
                    selected = top == route,
                    enabled = !historyVisible,
                    onClick = { if (top != route) navigate(route) },
                )
            }
        }
    }
}

@Composable
private fun BottomTab(
    modifier: Modifier,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(140), label = "tab press")
    val background by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
        tween(180), label = "tab background",
    )
    val foreground by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(180), label = "tab color",
    )
    Column(
        modifier.height(58.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(32.dp))
            .background(background)
            .selectable(selected = selected, enabled = enabled, role = Role.Tab,
                interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, label, Modifier.size(26.dp), tint = foreground)
    }
}
