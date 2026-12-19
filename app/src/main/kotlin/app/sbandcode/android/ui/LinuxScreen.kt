package app.sbandcode.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sbandcode.android.Brain
import app.sbandcode.android.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Alpine Linux for the agent: install, switch on or off, and a small console for one's own commands. */
@Composable
fun LinuxScreen(brain: Brain, back: () -> Unit) {
    val linux = brain.linux
    val scope = rememberCoroutineScope()
    var installed by remember { mutableStateOf(linux.installed) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }
    var command by remember { mutableStateOf("") }
    var log by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }

    fun run(cmd: String) {
        if (cmd.isBlank() || running) return
        running = true
        log += "$ $cmd\n"
        scope.launch {
            val out = runCatching { linux.run(cmd) }.getOrElse { it.message ?: it.toString() }
            log = (log + out + "\n\n").takeLast(20_000)
            running = false
        }
    }

    Page("Linux", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ExpandableSection(tr("Установка и состояние Linux", "Linux installation and status")) {
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(22.dp)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.Terminal, null, tint = MaterialTheme.colorScheme.primary)
                    Text(tr("Среда разработки", "Development environment"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Text(tr("Команды агента и ваша консоль в отдельной среде. Можно ставить Python, Node, Git и другие пакеты.",
                    "A separate environment for agent commands and your console. Install Python, Node, Git and other packages."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Text(if (installed) tr("УСТАНОВЛЕН · ${linux.version.orEmpty()}", "INSTALLED · ${linux.version.orEmpty()}")
                    else tr("НЕ УСТАНОВЛЕН · около 4 МБ", "NOT INSTALLED · about 4 MB"),
                    color = if (installed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall)
            }
            }

            if (!installed) {
                val p = progress
                if (p != null) {
                    LinearProgressIndicator({ p }, Modifier.fillMaxWidth())
                    Text(if (p < 1f) tr("Скачиваю Alpine: ${(p * 100).toInt()}%", "Downloading Alpine: ${(p * 100).toInt()}%")
                        else tr("Распаковываю…", "Unpacking…"), style = MaterialTheme.typography.bodySmall)
                } else Button({
                    progress = 0f
                    problem = null
                    scope.launch {
                        runCatching {
                            linux.install { done, total -> if (total > 0) scope.launch(Dispatchers.Main) { progress = done.toFloat() / total } }
                        }.onSuccess {
                            installed = true
                            brain.restart()
                        }.onFailure { problem = it.message ?: it.toString() }
                        progress = null
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                    Text(tr("Установить Linux", "Install Linux"), Modifier.padding(start = 8.dp))
                }
            } else {
                Row(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(18.dp)).clickable {
                    brain.update { it.copy(linux = !it.linux) }
                    brain.restart()
                }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Команды модели в Linux", "Model's commands in Linux"))
                        Text("Alpine ${linux.version.orEmpty()}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(brain.prefs.linux, { v -> brain.update { it.copy(linux = v) }; brain.restart() })
                }

                Section(tr("Консоль", "Console"))
                Text(tr("Каждая команда запускается отдельно в папке приложения. Например: apk add python3",
                    "Each command runs on its own in the app folder. For example: apk add python3"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (log.isNotEmpty()) Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()) {
                    SelectionContainer {
                        Text(log.trimEnd(), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                            modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState()))
                    }
                }
                MidnightTextField(command, { command = it }, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    placeholder = { Text("apk add python3") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { run(command); command = "" }),
                    trailingIcon = {
                        if (running) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else IconButton({ run(command); command = "" }) { Icon(Icons.AutoMirrored.Filled.Send, null) }
                    },
                    modifier = Modifier.fillMaxWidth())
                Button({ run(command); command = "" }, enabled = !running && command.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text(if (running) tr("Выполняется…", "Running…") else tr("Запустить", "Run"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ run("cat /etc/alpine-release; uname -m; apk --version") }, enabled = !running) {
                        Text(tr("Проверить", "Check"))
                    }
                }
                ExpandableSection(tr("Управление установкой", "Manage installation")) {
                    TextButton({ removing = true }, enabled = !running) { Text(tr("Удалить Linux", "Remove Linux"), color = MaterialTheme.colorScheme.error) }
                }
            }
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (removing) AlertDialog(
        onDismissRequest = { removing = false },
        title = { Text(tr("Удалить Linux?", "Remove Linux?")) },
        text = { Text(tr("Удалится всё, что установлено внутри (пакеты, /root). Ваши папки на телефоне не тронутся.",
            "Everything installed inside goes (packages, /root). Your folders on the phone stay.")) },
        confirmButton = {
            TextButton({
                removing = false
                scope.launch(Dispatchers.IO) {
                    linux.remove()
                    launch(Dispatchers.Main) { installed = false; log = ""; brain.restart() }
                }
            }) { Text(tr("Удалить", "Remove")) }
        },
        dismissButton = { TextButton({ removing = false }) { Text(tr("Отмена", "Cancel")) } },
    )
}
