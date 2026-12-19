package app.sbandcode.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.sbandcode.android.Brain
import app.sbandcode.android.engine.McpProbe
import app.sbandcode.android.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun McpWizard(brain: Brain, onDone: suspend (String, JSONObject) -> Unit, onCancel: () -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var name by rememberSaveable { mutableStateOf("") }
    var remote by rememberSaveable { mutableStateOf(true) }
    var url by rememberSaveable { mutableStateOf("") }
    var command by rememberSaveable { mutableStateOf("") }
    var headers by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun server(): JSONObject {
        val result = JSONObject().put("type", if (remote) "remote" else "local")
        if (remote) {
            val fields = JSONObject()
            for (line in headers.lines().filter(String::isNotBlank)) {
                val index = line.indexOf(':')
                require(index > 0) { tr("Заголовок: Имя: значение", "Header format: Name: value") }
                fields.put(line.substring(0, index).trim(), line.substring(index + 1).trim())
            }
            result.put("url", url.trim()).put("headers", fields)
        } else {
            val args = JSONArray(command)
            require(args.length() > 0 && (0 until args.length()).all { args.get(it) is String && args.getString(it).isNotBlank() }) {
                tr("Укажите JSON-массив строк команды", "Enter a JSON array of command arguments")
            }
            result.put("command", args)
        }
        return result
    }
    AlertDialog(onDismissRequest = { if (!busy) onCancel() },
        title = { Text(tr("Добавить MCP · ${step + 1}/4", "Add MCP · ${step + 1}/4")) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (step) {
                0 -> {
                    Text(tr("Тип подключения", "Connection type"))
                    FilterChip(remote, { remote = true }, label = { Text(tr("Удалённый HTTP", "Remote HTTP")) })
                    FilterChip(!remote, { remote = false }, label = { Text(tr("Локальный stdio", "Local stdio")) })
                }
                1 -> {
                    MidnightTextField(name, { name = it }, label = { Text(tr("Имя", "Name")) }, modifier = Modifier.fillMaxWidth())
                    if (remote) {
                        MidnightTextField(url, { url = it }, label = { Text("URL") }, modifier = Modifier.fillMaxWidth())
                        MidnightTextField(headers, { headers = it }, label = { Text(tr("Заголовки: Имя: значение", "Headers: Name: value")) },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    } else {
                        Text(tr("Команда и аргументы в JSON. Проверка запускает процесс и выполняет только MCP initialize.",
                            "Command and arguments in JSON. Checking starts the process and sends only MCP initialize."))
                        MidnightTextField(command, { command = it }, placeholder = { Text("[\"python3\", \"server.py\"]") },
                            label = { Text(tr("Команда", "Command")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                }
                2 -> {
                    Text(tr("Проверка протокола MCP без вызова инструментов и без сохранения подключения.",
                        "Check the MCP protocol without invoking tools or saving the connection."))
                    Button({
                        busy = true; message = null; checked = false
                        scope.launch {
                            try {
                                val who = McpProbe.check(server(), brain.engine.baseEnv() + brain.linux.env(brain.prefs.linux))
                                checked = true; message = tr("Подключение подтверждено: $who", "Connection verified: $who")
                            } catch (e: CancellationException) { throw e }
                            catch (e: Exception) { message = e.message ?: tr("Проверка не удалась", "Check failed") }
                            finally { busy = false }
                        }
                    }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(tr("Проверить", "Check")) }
                }
                3 -> Text(tr("Сохранить проверенное подключение «${name.trim()}»?", "Save verified connection '${name.trim()}'?"))
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            message?.let { Text(it, color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton({
            if (step < 3) { step++; message = null }
            else {
                busy = true
                scope.launch {
                    try {
                        check(brain.mcpServers().none { it.optString("name") == name.trim() }) { tr("Имя уже занято", "Name already exists") }
                        onDone(name.trim(), server())
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { message = e.message ?: tr("Не удалось сохранить", "Save failed") }
                    finally { busy = false }
                }
            }
        }, enabled = !busy && when(step) { 1 -> name.trim().matches(Regex("[A-Za-z0-9_-]{1,80}")) && (if (remote) url.isNotBlank() else command.isNotBlank()); 2, 3 -> checked; else -> true }) {
            Text(if (step == 3) tr("Сохранить", "Save") else tr("Далее", "Next"))
        } },
        dismissButton = { TextButton({ if (step > 0) { step--; checked = false; message = null } else onCancel() }, enabled = !busy) {
            Text(if (step > 0) tr("Назад", "Back") else tr("Отмена", "Cancel"))
        } })
}
