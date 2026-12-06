package app.sbandcode.android.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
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
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    var installOpen by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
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
        else IconButton({ round++ }) { Icon(Icons.Filled.Refresh, tr("Обновить", "Refresh")) }
    }) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Spacer(Modifier.height(8.dp))
            TabRow(tab, containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface, divider = {}) {
                Tab(tab == 0, { tab = 0 }, text = { Text(tr("Скиллы", "Skills")) })
                Tab(tab == 1, { tab = 1 }, text = { Text("MCP") })
            }
            if (tab == 0) {
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(24.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(tr("РАСШИРЕНИЯ", "EXTENSIONS"), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(tr("Библиотека скиллов", "Skill library"), style = MaterialTheme.typography.headlineSmall)
                Text(tr("Скиллы обучают ассистента задачам, MCP подключает инструменты", "Skills guide the assistant; MCP connects tools"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button({ installOpen = !installOpen }, modifier = Modifier.fillMaxWidth()) { Text(tr("Добавить", "Add")) }
            if (installOpen) {
            Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr("GitHub или файл", "GitHub or file"), style = MaterialTheme.typography.titleMedium)
                Text(tr("Можно установить репозиторий с несколькими скиллами", "A repository can contain several skills"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                MidnightTextField(address, { address = it; installError = null; installResult = null; brain.dismissSkillStatus() },
                    label = { Text(tr("Ссылка на GitHub или ZIP", "GitHub or ZIP link")) },
                    singleLine = true, enabled = !brain.installingSkill, modifier = Modifier.fillMaxWidth())
                Button({
                    installError = null
                    installResult = null
                    brain.installChatSkill("/skill " + address.trim())
                }, enabled = address.isNotBlank() && !busy && !brain.installingSkill, modifier = Modifier.fillMaxWidth()) {
                    Text(if (brain.installingSkill) tr("Устанавливаю…", "Installing…") else tr("Установить по ссылке", "Install from link"))
                }
                FilledTonalButton({ brain.dismissSkillStatus(); pick.launch(arrayOf("*/*")) },
                    enabled = !busy && !brain.installingSkill, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.FileUpload, null, Modifier.size(18.dp))
                    Text(tr("Выбрать файл или ZIP", "Choose file or ZIP"), Modifier.padding(start = 8.dp))
                }
                (installError ?: installResult ?: brain.skillStatus)?.let {
                    Text(it, color = if (installError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            }
            val installed = skills
            ToolsLabel(installed?.let { tr("УСТАНОВЛЕННЫЕ · ${it.size}", "INSTALLED · ${it.size}") }
                ?: tr("УСТАНОВЛЕННЫЕ", "INSTALLED"))
            if (installed == null) CircularProgressIndicator(Modifier.padding(14.dp).size(22.dp), strokeWidth = 2.dp)
            else if (installed.isEmpty()) Text(tr("Установленные скиллы появятся здесь", "Installed skills will appear here"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp)).padding(18.dp))
            if (!installed.isNullOrEmpty()) {
                MidnightTextField(filter, { filter = it }, label = { Text(tr("Найти скилл", "Find a skill")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                val matching = installed.filter { (it.str("name").orEmpty() + " " + it.str("bundle").orEmpty()).contains(filter.trim(), ignoreCase = true) }
                if (matching.isEmpty()) Text(tr("Совпадений нет", "No matches"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(10.dp))
                for ((bundle, members) in matching.groupBy { it.str("bundle") }) {
                    bundle?.let { ToolsLabel(it) }
                    Column(Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(19.dp))) {
                        for ((index, skill) in members.withIndex()) {
                            if (index > 0) Spacer(Modifier.fillMaxWidth().padding(start = 70.dp, end = 14.dp)
                                .height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)))
                            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Code, null, tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(skill.str("name") ?: skill.str("id") ?: "?", style = MaterialTheme.typography.titleSmall)
                                    skill.str("description")?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                                }
                                val path = skill.str("path").orEmpty()
                                if (brain.removable(path)) Box {
                                    var menu by remember { mutableStateOf(false) }
                                    IconButton({ menu = true }, enabled = !busy && !brain.installingSkill) { Icon(Icons.Filled.MoreVert, tr("Действия", "Actions")) }
                                    DropdownMenu(menu, { menu = false }) {
                                        DropdownMenuItem(text = { Text(tr("Удалить", "Delete"), color = MaterialTheme.colorScheme.error) },
                                            onClick = { menu = false; deleting = path to false })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            } else {
            ToolsLabel(tr("СЕРВЕРЫ MCP", "MCP SERVERS"))
                Text(tr("Серверы с дополнительными инструментами для модели. Удалённые работают по адресу; локальным нужна программа на телефоне.",
                    "Servers with extra tools for the model. Remote ones work by address; local ones need a program on the phone."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp))
                val mcp = servers
                if (mcp != null && mcp.isEmpty()) Text(tr("MCP-серверов пока нет", "No MCP servers yet"), color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                for (m in mcp.orEmpty()) Surface(color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        val name = m.str("name") ?: "?"
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Code, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f).padding(start = 11.dp)) {
                            Text(m.str("title") ?: name, style = MaterialTheme.typography.titleSmall)
                            Text(statusOf(m), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        m.str("integrationID")?.let { id ->
                            if (statusOf(m) == tr("нужен вход", "needs sign-in")) TextButton({ brain.screens.add("provider:$id") }) {
                                Text(tr("Войти", "Sign in"))
                            }
                        }
                        IconButton({ deleting = name to true }) { Icon(Icons.Filled.Delete, tr("Удалить", "Delete"), tint = MaterialTheme.colorScheme.error) }
                    }
                }
                FilledTonalButton({ adding = true }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Text(tr("Добавить MCP-сервер", "Add an MCP server"), Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (adding) McpWizard(brain, onDone = { name, server -> brain.addMcp(name, server); round++; adding = false }, onCancel = { adding = false })
    deleting?.let { target -> AlertDialog(onDismissRequest = { deleting = null },
        title = { Text(tr("Удалить?", "Delete?")) }, text = { Text(target.first) },
        confirmButton = { TextButton({ deleting = null; work { if (target.second) brain.removeMcp(target.first) else brain.removeSkill(target.first) } }) {
            Text(tr("Удалить", "Delete"), color = MaterialTheme.colorScheme.error)
        } }, dismissButton = { TextButton({ deleting = null }) { Text(tr("Отмена", "Cancel")) } }) }
}

@Composable
private fun ToolsLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 7.dp, top = 17.dp, bottom = 1.dp))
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
                MidnightTextField(name, { name = it.trim() }, singleLine = true, label = { Text(tr("Имя", "Name")) },
                    modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(remote, { remote = true }, label = { Text(tr("Удалённый", "Remote")) })
                    FilterChip(!remote, { remote = false }, label = { Text(tr("Локальный", "Local")) })
                }
                if (remote) {
                    MidnightTextField(url, { url = it.trim() }, singleLine = true, label = { Text("URL") },
                        placeholder = { Text("https://mcp.example.com/mcp") }, modifier = Modifier.fillMaxWidth())
                    MidnightTextField(headers, { headers = it }, label = { Text(tr("Заголовки, по одному: Имя: значение", "Headers, one per line: Name: value")) },
                        minLines = 2, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth())
                } else {
                    MidnightTextField(command, { command = it }, label = { Text(tr("Команда", "Command")) },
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
