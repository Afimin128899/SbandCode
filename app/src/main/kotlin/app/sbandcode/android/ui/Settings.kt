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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    Page(tr("Настройки", "Settings"), back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()
            .padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(tr("SBANDCODE", "SBANDCODE"), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(tr("Твоё рабочее пространство", "Your workspace"), style = MaterialTheme.typography.headlineSmall)
                Text(tr("Модели, подключения и данные в одном месте", "Models, connections and data in one place"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SettingsLabel(tr("МОДЕЛИ И ПОДКЛЮЧЕНИЕ", "MODELS AND CONNECTIONS"))
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp))) {
                SettingsLink(Icons.Outlined.Tune, tr("Свой API и модели", "Custom API and models"),
                    tr("Адрес сервера, ключ и список моделей", "Server URL, key and model list")) {
                    brain.screens.add("custom-api")
                }
                SettingsDivider()
                SettingsLink(Icons.Outlined.Cloud, tr("Провайдеры", "Providers"),
                    tr("Подключённые сервисы и ключи API", "Connected services and API keys")) {
                    brain.screens.add("providers")
                }
            }

            SettingsLabel(tr("АККАУНТЫ", "ACCOUNTS"))
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp))) {
                SettingsLink(Icons.Outlined.AccountCircle, "GitHub",
                    tr("Войти один раз и отправлять ветки", "Sign in once to push branches")) {
                    brain.screens.add("github")
                }
            }

            SettingsLabel(tr("ПРИЛОЖЕНИЕ", "APP"))
            var folders by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp))) {
                SettingsLink(Icons.Outlined.FolderOpen, tr("Папка новых чатов", "New chat folder"),
                    brain.folderLabel(brain.folder().absolutePath)) { folders = true }
                SettingsDivider()
                SettingsLink(Icons.Outlined.NotificationsNone, tr("Уведомления", "Notifications"),
                    tr("Готовые ответы и разрешения", "Completed answers and permissions")) {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else openNotifications()
                }
            }
            if (folders) FolderDialog(brain) { folders = false }

            SettingsLabel(tr("ДАННЫЕ И УПРАВЛЕНИЕ", "DATA AND CONTROL"))
            ExpandableSection(tr("Резервная копия чатов", "Chat backup")) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ backup.launch("SbandCode-chats.json") },
                        enabled = brain.ready && !transferring && brain.sessions.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()) { Text(tr("Сохранить чаты", "Back up chats")) }
                    OutlinedButton({ restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        enabled = brain.ready && !transferring, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Восстановить из копии", "Restore from backup"))
                    }
                    if (transferring) Text(tr("Обработка чатов…", "Processing chats…"))
                    transferMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            ExpandableSection(tr("Дополнительно", "Advanced")) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ brain.screens.add("local") }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Локальные модели", "Local models"))
                    }
                    OutlinedButton({ brain.screens.add("limits") }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Лимиты и использование", "Limits and usage"))
                    }
                    OutlinedButton({ brain.screens.add("config") }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Конфигурация OpenCode", "OpenCode configuration"))
                    }
                    Text(tr("Правила для модели", "Rules for the model"), style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 10.dp))
                    Text(tr("Общий AGENTS.md для всех чатов", "Global AGENTS.md for every chat"),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    rules?.let { r ->
                        OutlinedTextField(r, { rules = it }, minLines = 3, maxLines = 12,
                            placeholder = { Text(tr("Например: отвечай кратко и по-русски", "For example: answer briefly")) },
                            modifier = Modifier.fillMaxWidth())
                        OutlinedButton({ scope.launch { runCatching { brain.saveRules(r) } } }, modifier = Modifier.fillMaxWidth()) {
                            Text(tr("Сохранить правила", "Save rules"))
                        }
                    }
                    OutlinedButton({ brain.restart() }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Перезапустить OpenCode", "Restart OpenCode"))
                    }
                    OutlinedButton({ wipe = true }, enabled = brain.sessions.isNotEmpty(),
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
    }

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
    Spacer(Modifier.fillMaxWidth().padding(start = 72.dp, end = 16.dp).height(1.dp)
        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
}

@Composable
private fun SettingsLink(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}


@Composable
internal fun ExpandableSection(title: String, content: @Composable () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rotation = animateFloatAsState(if (expanded) 180f else 0f, tween(190), label = "expand arrow")
    Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp))) {
        ListItem(
            headlineContent = { Text(title, style = MaterialTheme.typography.titleSmall) },
            trailingContent = {
                Icon(Icons.Outlined.ExpandMore, if (expanded) tr("Свернуть", "Collapse") else tr("Развернуть", "Expand"),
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
