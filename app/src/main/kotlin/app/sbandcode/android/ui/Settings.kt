package app.sbandcode.android.ui

import android.Manifest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import app.sbandcode.android.BuildConfig
import app.sbandcode.android.Brain
import kotlinx.coroutines.CancellationException
import app.sbandcode.android.tr

@Composable
fun SettingsScreen(brain: Brain, back: () -> Unit) {
    var rules by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { rules = withContext(Dispatchers.IO) { brain.rulesFile.takeIf { it.exists() }?.readText().orEmpty() } }
    var wipe by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    val context = LocalContext.current
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var transferring by remember { mutableStateOf(false) }
    var transferMessage by remember { mutableStateOf<String?>(null) }
    fun transfer(action: suspend () -> String) {
        if (transferring) return
        transferring = true
        transferMessage = null
        scope.launch {
            try {
                transferMessage = action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                transferMessage = e.message ?: tr("Операция не завершилась", "The operation did not complete")
            } finally {
                transferring = false
            }
        }
    }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { file ->
        if (file != null) transfer {
            val count = brain.exportChatBackup(file)
            tr("Чатов сохранено: $count", "Chats backed up: $count")
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file ->
        if (file != null) transfer {
            val result = brain.importChatBackup(file)
            tr("Восстановлено: ${result.added}. Уже были в приложении: ${result.skipped}.",
                "Restored: ${result.added}. Already in the app: ${result.skipped}.")
        }
    }
    val openNotifications = {
        context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
    var query by rememberSaveable { mutableStateOf("") }
    var revealBackup by rememberSaveable { mutableStateOf(false) }
    var revealAdvanced by rememberSaveable { mutableStateOf(false) }
    var folders by remember { mutableStateOf(false) }
    Page(tr("Настройки", "Settings"), back) { mod ->
        Column(mod.imePadding()) {
        if (query.isNotBlank()) Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val matches = listOf(
                "custom-api" to tr("Свой API и модели", "Custom API and models"),
                "providers" to tr("Провайдеры", "Providers"),
                "github" to "GitHub",
                "limits" to tr("Лимиты и использование", "Limits and usage"),
                "local" to tr("Локальные модели", "Local models"),
                "config" to tr("Конфигурация OpenCode", "OpenCode configuration"),
            ).filter { it.second.contains(query.trim(), true) }
            for ((route, label) in matches) Column(Modifier.graphitePanel()) {
                SettingsLink(Icons.Filled.Tune, label, "") { brain.screens.add(route) }
            }
            val actions = listOf<Pair<String, () -> Unit>>(
                tr("Уведомления", "Notifications") to { openNotifications() },
                tr("Папка новых чатов", "New chat folder") to { folders = true },
                tr("Резервная копия чатов", "Chat backup") to { revealBackup = true; query = "" },
                tr("Правила модели и данные", "Model rules and data") to { revealAdvanced = true; query = "" },
            ).filter { it.first.contains(query.trim(), true) }
            if (matches.isEmpty() && actions.isEmpty()) Text(tr("Ничего не найдено", "No results"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            for ((label, action) in actions) Column(Modifier.graphitePanel()) {
                SettingsLink(Icons.Filled.Tune, label, "", action)
            }
        } else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
            .padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Spacer(Modifier.height(8.dp))
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Logo(48)
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        Text(tr("Настроить SbandCode", "Customize SbandCode"), style = MaterialTheme.typography.titleLarge)
                        Text(tr("Модели, подключение и поведение агента", "Models, connections and agent behavior"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            SettingsLabel(tr("МОДЕЛИ И ПОДКЛЮЧЕНИЕ", "MODELS AND CONNECTIONS"))
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(32.dp))) {
                SettingsLink(Icons.Filled.Tune, tr("Свой API и модели", "Custom API and models"),
                    tr("Адрес сервера, ключ и список моделей", "Server URL, key and model list")) {
                    brain.screens.add("custom-api")
                }
                SettingsDivider()
                SettingsLink(Icons.Filled.Cloud, tr("Провайдеры", "Providers"),
                    tr("Подключённые сервисы и ключи API", "Connected services and API keys")) {
                    brain.screens.add("providers")
                }
            }

            SettingsLabel(tr("АККАУНТЫ", "ACCOUNTS"))
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(32.dp))) {
                SettingsLink(Icons.Filled.AccountCircle, "GitHub",
                    tr("Войти один раз и отправлять ветки", "Sign in once to push branches")) {
                    brain.screens.add("github")
                }
            }

            SettingsLabel(tr("ПРИЛОЖЕНИЕ", "APP"))
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(32.dp))) {
                SettingsLink(Icons.Filled.FolderOpen, tr("Папка новых чатов", "New chat folder"),
                    brain.folderLabel(brain.folder().absolutePath)) { folders = true }
                SettingsDivider()
                SettingsLink(Icons.Filled.Notifications, tr("Уведомления", "Notifications"),
                    tr("Готовые ответы и разрешения", "Completed answers and permissions")) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else openNotifications()
                }
            }

            SettingsLabel(tr("ДАННЫЕ И УПРАВЛЕНИЕ", "DATA AND CONTROL"))
            ExpandableSection(tr("Резервная копия чатов", "Chat backup"), revealBackup) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ backup.launch("SbandCode-chats.json") },
                        enabled = brain.ready && !transferring && brain.sessions.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()) { Text(tr("Сохранить чаты", "Back up chats")) }
                    FilledTonalButton({ restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        enabled = brain.ready && !transferring, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Восстановить из копии", "Restore from backup"))
                    }
                    if (transferring) Text(tr("Обработка чатов…", "Processing chats…"))
                    transferMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            ExpandableSection(tr("Дополнительно", "Advanced"), revealAdvanced) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ brain.screens.add("local") }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Локальные модели", "Local models"))
                    }
                    FilledTonalButton({ brain.screens.add("limits") }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Лимиты и использование", "Limits and usage"))
                    }
                    FilledTonalButton({ brain.screens.add("config") }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Конфигурация OpenCode", "OpenCode configuration"))
                    }
                    Text(tr("Правила для модели", "Rules for the model"), style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 10.dp))
                    Text(tr("Общий AGENTS.md для всех чатов", "Global AGENTS.md for every chat"),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    rules?.let { r ->
                        MidnightTextField(r, { rules = it }, minLines = 3, maxLines = 12,
                            placeholder = { Text(tr("Например: отвечай кратко и по-русски", "For example: answer briefly")) },
                            modifier = Modifier.fillMaxWidth())
                        FilledTonalButton({ scope.launch { runCatching { brain.saveRules(r) } } }, modifier = Modifier.fillMaxWidth()) {
                            Text(tr("Сохранить правила", "Save rules"))
                        }
                    }
                    FilledTonalButton({ brain.restart() }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Перезапустить OpenCode", "Restart OpenCode"))
                    }
                    FilledTonalButton({ wipe = true }, enabled = brain.sessions.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()) { Text(tr("Удалить все чаты", "Delete all chats")) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SbandCode ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton({ uri.openUri("https://github.com/Afimin128899/SbandCode") }) { Text(tr("О приложении", "About")) }
            }
            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth().graphitePanel().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("О приложении", "About"), style = MaterialTheme.typography.labelLarge)
                Text("SbandCode ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleLarge)
                Text("@Afimin128899", color = MaterialTheme.colorScheme.primary)
                Text(tr("Ваш помощник для кода и проектов", "Your assistant for code and projects"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton({ uri.openUri("https://github.com/Afimin128899/SbandCode") }) { Text("GitHub · Afimin128899/SbandCode") }
            }
            Spacer(Modifier.height(24.dp))
        }
        MidnightTextField(query, { query = it }, singleLine = true,
            placeholder = { Text(tr("Поиск в настройках", "Search settings")) },
            shape = RoundedCornerShape(50), leadingIcon = { Icon(Icons.Filled.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp))
        }
    }

    if (folders) FolderDialog(brain) { folders = false }
    if (wipe) AlertDialog(
        onDismissRequest = { wipe = false },
        title = { Text(tr("Удалить все чаты?", "Delete every chat?")) },
        text = { Text(tr("Вернуть их будет нельзя.", "They can't be brought back.")) },
        confirmButton = { TextButton({ brain.sessions.toList().forEach { brain.delete(it) }; wipe = false }) { Text(tr("Удалить", "Delete")) } },
        dismissButton = { TextButton({ wipe = false }) { Text(tr("Отмена", "Cancel")) } },
    )
}

@Composable
private fun SettingsLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 7.dp, top = 17.dp, bottom = 1.dp))
}

@Composable
private fun SettingsDivider() {
    Spacer(Modifier.fillMaxWidth().height(1.dp)
        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
}

@Composable
private fun SettingsLink(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick)
        .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(detail, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}


@Composable
internal fun ExpandableSection(title: String, initiallyExpanded: Boolean = false, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(title, initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val rotation = animateFloatAsState(if (expanded) 180f else 0f, tween(190), label = "expand arrow")
    Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp))) {
        ListItem(
            headlineContent = { Text(title, style = MaterialTheme.typography.titleSmall) },
            trailingContent = {
                Icon(Icons.Filled.ExpandMore, if (expanded) tr("Свернуть", "Collapse") else tr("Развернуть", "Expand"),
                    Modifier.graphicsLayer { rotationZ = rotation.value })
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(170)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(115)),
        ) { Column { content() } }
    }
}
