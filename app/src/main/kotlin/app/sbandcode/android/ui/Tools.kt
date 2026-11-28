package app.sbandcode.android.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.sbandcode.android.Brain
import app.sbandcode.android.data.jsonOf
import app.sbandcode.android.data.str
import app.sbandcode.android.tr
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private fun nameOf(context: android.content.Context, uri: Uri): String =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: uri.lastPathSegment ?: "skill"

private fun statusOf(server: JSONObject): String {
    val st = server.opt("status")
    val tag = when (st) {
        is JSONObject -> st.str("status") ?: st.str("type") ?: st.str("_tag")
        is String -> st
        else -> null
    }?.lowercase().orEmpty()
    return when {
        "connected" in tag -> tr("подключён", "connected")
        "pending" in tag -> tr("подключается", "connecting")
        "disabled" in tag -> tr("выключен", "disabled")
        "auth" in tag -> tr("нужен вход", "needs sign-in")
        "fail" in tag -> tr("ошибка", "failed") + ((st as? JSONObject)?.str("error")?.let { ": $it" } ?: "")
        else -> tag
    }
}

/** Skills and MCP servers, both kept where opencode on a computer keeps them. */
@Composable
fun ToolsScreen(brain: Brain, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var round by remember { mutableIntStateOf(0) }
    var skills by remember { mutableStateOf<List<JSONObject>?>(null) }
    var servers by remember { mutableStateOf<List<JSONObject>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    var installResult by remember { mutableStateOf<String?>(null) }
    var installError by remember { mutableStateOf<String?>(null) }

    fun work(block: suspend () -> Unit) {
        busy = true
        scope.launch {
            runCatching { block() }.onFailure { brain.notice = it.message ?: it.toString() }
            busy = false
            round++
        }
    }

    LaunchedEffect(round, brain.skillInstallRevision) {
        skills = runCatching { brain.skills() }.getOrDefault(emptyList())
        servers = runCatching { brain.mcpServers() }.getOrDefault(emptyList())
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) work {
            installResult = null
            installError = null
            try {
                val result = brain.installSkill(uri, nameOf(context, uri))
                installResult = tr("Установлено скиллов: ${result.count}", "Skills installed: ${result.count}")
            } catch (failure: kotlinx.coroutines.CancellationException) {
                throw failure
            } catch (failure: Exception) {
                installError = failure.message ?: tr("Не удалось открыть пакет", "Could not open the package")
            }
        }
    }

    Page(tr("Скиллы и MCP", "Skills and MCP"), back, actions = {
        if (busy) CircularProgressIndicator(Modifier.padding(12.dp).size(22.dp), strokeWidth = 2.dp)
        else IconButton({ round++ }) { Icon(Icons.Outlined.Refresh, tr("Обновить", "Refresh")) }
    }) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp).graphitePanel().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("Добавить скиллы", "Add skills"), style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(address, { address = it; installError = null; installResult = null; brain.dismissSkillStatus() },
                    label = { Text(tr("Ссылка на GitHub или ZIP", "GitHub or ZIP link")) },
                    singleLine = true, enabled = !brain.installingSkill, modifier = Modifier.fillMaxWidth())
                Button({
                    installError = null
                    installResult = null
                    brain.installChatSkill("/skill " + address.trim())
                }, enabled = address.isNotBlank() && !busy && !brain.installingSkill, modifier = Modifier.fillMaxWidth()) {
                    Text(if (brain.installingSkill) tr("Устанавливаю…", "Installing…") else tr("Установить по ссылке", "Install from link"))
                }
                OutlinedButton({ brain.dismissSkillStatus(); pick.launch(arrayOf("*/*")) },
                    enabled = !busy && !brain.installingSkill, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.FileUpload, null, Modifier.size(18.dp))
                    Text(tr("Выбрать файл или ZIP", "Choose file or ZIP"), Modifier.padding(start = 8.dp))
                }
                (installError ?: installResult ?: brain.skillStatus)?.let {
                    Text(it, color = if (installError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val installed = skills
            Section(installed?.let { tr("Установленные (${it.size})", "Installed (${it.size})") } ?: tr("Установленные", "Installed"))
            if (installed == null) CircularProgressIndicator(Modifier.padding(24.dp).size(22.dp), strokeWidth = 2.dp)
            else if (installed.isEmpty()) Text(tr("Здесь появятся установленные скиллы", "Installed skills will appear here"),
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp))
            if (!installed.isNullOrEmpty()) {
                OutlinedTextField(filter, { filter = it }, label = { Text(tr("Найти скилл", "Find a skill")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp))
                val matching = installed.filter { (it.str("name").orEmpty() + " " + it.str("bundle").orEmpty()).contains(filter.trim(), ignoreCase = true) }
                if (matching.isEmpty()) Text(tr("Совпадений нет", "No matches"), Modifier.padding(horizontal = 24.dp))
                for ((bundle, members) in matching.groupBy { it.str("bundle") }) {
                    bundle?.let { Section(it) }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).graphitePanel()) {
                        for (skill in members) Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(skill.str("name") ?: skill.str("id") ?: "?", style = MaterialTheme.typography.titleSmall)
                                skill.str("description")?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                            }
                            val path = skill.str("path").orEmpty()
                            var modelRef by remember(path) { mutableStateOf<String?>(null) }
                            LaunchedEffect(path, round, brain.skillInstallRevision) {
                                modelRef = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    readSkillModel(brain.skillsDir, path)
                                }
                            }
                            brain.model(modelRef)?.let { model ->
                                TextButton({ brain.pick(model) }) {
                                    Text(tr("Выбрать ${model.name}", "Select ${model.name}"), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (brain.removable(path)) IconButton({ work { brain.removeSkill(path) } }, enabled = !busy && !brain.installingSkill) {
                                Icon(Icons.Outlined.Delete, tr("Удалить", "Delete"))
                            }
                        }
                    }
                }
            }

            Section("MCP")
            Text(tr("Серверы с дополнительными инструментами для модели. Удалённые работают по адресу; локальным нужна программа на телефоне.",
                "Servers with extra tools for the model. Remote ones work by address; local ones need a program on the phone."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp))
            val mcp = servers
            if (mcp != null && mcp.isEmpty()) Text(tr("MCP-серверов пока нет", "No MCP servers yet"), color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp))
            for (m in mcp.orEmpty()) Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val name = m.str("name") ?: "?"
                Column(Modifier.weight(1f)) {
                    Text(m.str("title") ?: name, style = MaterialTheme.typography.bodyLarge)
                    Text(statusOf(m), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                m.str("integrationID")?.let { id ->
                    if (statusOf(m) == tr("нужен вход", "needs sign-in")) TextButton({ brain.screens.add("provider:$id") }) {
                        Text(tr("Войти", "Sign in"))
                    }
                }
                IconButton({ work { brain.removeMcp(name) } }) { Icon(Icons.Outlined.Delete, tr("Удалить", "Delete")) }
            }
            OutlinedButton({ adding = true }, enabled = !busy, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Text(tr("Добавить MCP-сервер", "Add an MCP server"), Modifier.padding(start = 8.dp))
            }
            TextButton({ brain.screens.add("config") }, Modifier.padding(horizontal = 12.dp)) {
                Text(tr("Всё остальное в opencode.json", "Everything else is in opencode.json"))
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (adding) McpDialog(onDone = { name, server -> adding = false; work { brain.addMcp(name, server) } }, onCancel = { adding = false })
}

@Composable
private fun McpDialog(onDone: (String, JSONObject) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var remote by remember { mutableStateOf(true) }
    var url by remember { mutableStateOf("") }
    var headers by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(tr("MCP-сервер", "MCP server")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.trim() }, singleLine = true, label = { Text(tr("Имя", "Name")) },
                    modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(remote, { remote = true }, label = { Text(tr("Удалённый", "Remote")) })
                    FilterChip(!remote, { remote = false }, label = { Text(tr("Локальный", "Local")) })
                }
                if (remote) {
                    OutlinedTextField(url, { url = it.trim() }, singleLine = true, label = { Text("URL") },
                        placeholder = { Text("https://mcp.example.com/mcp") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(headers, { headers = it }, label = { Text(tr("Заголовки, по одному: Имя: значение", "Headers, one per line: Name: value")) },
                        minLines = 2, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth())
                } else {
                    OutlinedTextField(command, { command = it }, label = { Text(tr("Команда", "Command")) },
                        placeholder = { Text("python3 server.py") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton({
                val server = if (remote) jsonOf("type" to "remote", "url" to url, "headers" to JSONObject(
                    headers.lines().mapNotNull { l -> l.indexOf(':').takeIf { it > 0 }?.let { l.substring(0, it).trim() to l.substring(it + 1).trim() } }.toMap()
                ).takeIf { it.length() > 0 })
                else jsonOf("type" to "local", "command" to JSONArray(command.trim().split(Regex("\\s+"))))
                onDone(name, server)
            }, enabled = name.isNotEmpty() && (if (remote) url.startsWith("http") else command.isNotBlank())) { Text(tr("Добавить", "Add")) }
        },
        dismissButton = { TextButton(onCancel) { Text(tr("Отмена", "Cancel")) } },
    )
}
/** Optional front matter understood by the developer build. Values identify installed providers. */
private fun readSkillModel(root: java.io.File, path: String): String? = runCatching {
    val file = java.io.File(path).canonicalFile
    if (!file.toPath().startsWith(root.canonicalFile.toPath()) || file.name != "SKILL.md" ||
        !file.isFile || file.length() > 256 * 1024
    ) return null
    file.useLines { lines ->
        val header = lines.iterator()
        if (!header.hasNext() || header.next().trim() != "---") return@useLines null
        var value: String? = null
        while (header.hasNext()) {
            val line = header.next()
            if (line.trim() == "---") return@useLines value
            if (line.startsWith("model:")) {
                if (value != null) return@useLines null
                val candidate = line.substringAfter(':').trim().removeSurrounding("\"").removeSurrounding("'")
                if (!candidate.matches(Regex("[A-Za-z0-9_.-]+/[A-Za-z0-9_.:/-]+"))) return@useLines null
                value = candidate
            }
        }
        null
    }
}.getOrNull()
