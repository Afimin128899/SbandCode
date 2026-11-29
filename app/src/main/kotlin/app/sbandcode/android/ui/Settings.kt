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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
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
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()) {
            Section(tr("Модели и подключение", "Models and connections"))
            Column(Modifier.padding(horizontal = 16.dp).graphitePanel().padding(vertical = 4.dp)) {
                for ((destination, label) in listOf(
                    "custom-api" to tr("Свой API и модели", "Custom API and models"),
                    "providers" to tr("Провайдеры и ключи API", "Providers and API keys"),
                )) {
                    ListItem(headlineContent = { Text(label) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { brain.screens.add(destination) })
                }
            }
            Section(tr("Аккаунты", "Accounts"))
            ListItem(
                headlineContent = { Text("GitHub") },
                supportingContent = { Text(tr("Вход для отправки веток", "Sign in to push branches")) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.padding(horizontal = 16.dp).graphitePanel().clickable { brain.screens.add("github") },
            )

            Section(tr("Уведомления", "Notifications"))
            TextButton({
                if (Build.VERSION.SDK_INT >= 33 &&
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else openNotifications()
            }, Modifier.padding(start = 12.dp)) {
                Text(tr("Уведомления о завершении и разрешениях", "Completion and permission notifications"))
            }

            Section(tr("Файлы", "Files"))
            var folders by remember { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().clickable { folders = true }.padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Папка для новых чатов", "Folder for new chats"))
                    Text(brain.folderLabel(brain.folder().absolutePath), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (folders) FolderDialog(brain) { folders = false }
            ExpandableSection(tr("Резервная копия чатов", "Chat backup")) {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ backup.launch("SbandCode-chats.json") },
                        enabled = brain.ready && !transferring && brain.sessions.isNotEmpty()) {
                        Text(tr("Сохранить все чаты", "Back up all chats"))
                    }
                    OutlinedButton({ restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        enabled = brain.ready && !transferring) {
                        Text(tr("Восстановить чаты из копии", "Restore chats from backup"))
                    }
                    if (transferring) Text(tr("Обработка чатов…", "Processing chats…"))
                    transferMessage?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }

            ExpandableSection(tr("Дополнительно", "Advanced")) {
                TextButton({ brain.screens.add("local") }, Modifier.padding(start = 12.dp)) {
                    Text(tr("Локальные модели", "Local models"))
                }
                TextButton({ brain.screens.add("limits") }, Modifier.padding(start = 12.dp)) {
                    Text(tr("Лимиты и использование", "Limits and usage"))
                }
                Section(tr("Правила для модели", "Rules for the model"))
                Text(tr("Общий AGENTS.md opencode: что модель должна помнить в каждом чате.",
                    "opencode's global AGENTS.md: what the model keeps in mind in every chat."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
                rules?.let { r ->
                    OutlinedTextField(r, { rules = it }, minLines = 3, maxLines = 12,
                        placeholder = { Text(tr("Например: отвечай кратко и по-русски", "For example: answer briefly")) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                    TextButton({ scope.launch { runCatching { brain.saveRules(r) } } }, Modifier.padding(start = 12.dp)) {
                        Text(tr("Сохранить правила", "Save the rules"))
                    }
                }

                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ brain.screens.add("config") }) { Text(tr("Конфигурация OpenCode", "OpenCode configuration")) }
                    OutlinedButton({ brain.restart() }) { Text(tr("Перезапустить OpenCode", "Restart OpenCode")) }
                    OutlinedButton({ wipe = true }, enabled = brain.sessions.isNotEmpty()) { Text(tr("Удалить все чаты", "Delete every chat")) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("SbandCode ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton({ uri.openUri("https://github.com/Afimin128899/SbandCode") }) { Text(tr("О приложении", "About")) }
            }
            Spacer(Modifier.height(32.dp))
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
internal fun ExpandableSection(title: String, content: @Composable () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val rotation = animateFloatAsState(if (expanded) 180f else 0f, tween(190), label = "expand arrow")
    ListItem(
        headlineContent = { Text(title) },
        trailingContent = {
            Icon(Icons.Outlined.ExpandMore, if (expanded) tr("Свернуть", "Collapse") else tr("Развернуть", "Expand"),
                Modifier.graphicsLayer { rotationZ = rotation.value })
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .graphitePanel().clickable { expanded = !expanded },
    )
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(tween(220)) + fadeIn(tween(170)),
        exit = shrinkVertically(tween(180)) + fadeOut(tween(115)),
    ) { Column { content() } }
}
