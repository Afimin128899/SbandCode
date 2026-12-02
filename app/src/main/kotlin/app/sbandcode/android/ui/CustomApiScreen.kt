package app.sbandcode.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.sbandcode.android.Brain
import app.sbandcode.android.data.CustomApi
import app.sbandcode.android.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun CustomApiScreen(brain: Brain, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf(CustomApi()) }
    var ids by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageError by remember { mutableStateOf(false) }
    var keyVisible by remember { mutableStateOf(false) }
    var slot by remember { mutableStateOf(0) }
    var contextText by remember { mutableStateOf("32768") }
    var outputText by remember { mutableStateOf("4096") }
    var listing by remember { mutableStateOf(true) }
    var names by remember { mutableStateOf<List<String>?>(null) }
    var listRevision by remember { mutableStateOf(0) }
    LaunchedEffect(listRevision) {
        try { names = (0..9).map { brain.customApi(it).name }; message = null }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { message = tr("Не удалось прочитать подключения. Проверьте конфигурацию.", "Could not read connections. Check configuration.") }
    }
    BackHandler(!listing && !working) { listing = true }

    LaunchedEffect(slot) {
        ready = false
        message = null
        try {
            profile = brain.customApi(slot)
            contextText = profile.context.toString()
            outputText = profile.output.toString()
            keyVisible = false
            ids = profile.models.joinToString("\n")
            ready = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            messageError = true
            message = tr("Не удалось прочитать opencode.json. Проверьте файл в настройках.",
                "Could not read opencode.json. Check the file in Settings.")
        }
    }

    fun perform(action: suspend () -> Unit) {
        working = true
        message = null
        messageError = false
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messageError = true
                message = e.message.orEmpty().ifBlank { tr("Не удалось выполнить запрос.", "The request failed.") }
            } finally {
                working = false
            }
        }
    }

    Page(tr("Свой API и модели", "Custom API and models"), { if (!working) { if (listing) back() else listing = true } }) { mod ->
        if (listing) Column(mod.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("Подключения · до 10 API", "Connections · up to 10 APIs"), style = MaterialTheme.typography.titleLarge)
            if (names == null) androidx.compose.material3.CircularProgressIndicator()
            if (names == null && message != null) {
                Text(message.orEmpty(), color = MaterialTheme.colorScheme.error)
                TextButton({ listRevision++ }) { Text(tr("Повторить", "Retry")) }
            }
            names?.forEachIndexed { index, title ->
                if (title.isNotBlank()) FilledTonalButton({ slot = index; listing = false }, modifier = Modifier.fillMaxWidth()) { Text(title) }
            }
            Button({ slot = names?.indexOfFirst { it.isBlank() }?.takeIf { it >= 0 } ?: 0; listing = false },
                enabled = names?.any { it.isBlank() } == true, modifier = Modifier.fillMaxWidth()) { Text(tr("Добавить подключение", "Add connection")) }
        } else
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(tr("Ваши подключения · до 10 API", "Your connections · up to 10 APIs"), style = MaterialTheme.typography.titleMedium)
            Text(tr("Подключите OpenAI-совместимый сервис. Модели появятся в выборе модели чата.",
                "Connect an OpenAI-compatible service. Its models will appear in the chat model picker."),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val edit = ready && !working
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Подключение", "Connection"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("Протокол API", "API protocol"), style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = !profile.responses && !profile.anthropic, enabled = edit, onClick = { profile = profile.copy(responses = false, anthropic = false) }, label = { Text("OpenAI · Chat Completions") })
                        FilterChip(selected = profile.responses && !profile.anthropic, enabled = edit, onClick = { profile = profile.copy(responses = true, anthropic = false) }, label = { Text("OpenAI · Responses") })
                        FilterChip(selected = profile.anthropic, enabled = edit, onClick = { profile = profile.copy(responses = false, anthropic = true) }, label = { Text("Anthropic · Messages") })
                    }
                    Text(tr("Для GPT-6.2 Sol выберите Responses. Базовый URL должен заканчиваться на /v1, без /responses.",
                        "For GPT-6.2 Sol select Responses. Use a base URL ending in /v1, without /responses."), style = MaterialTheme.typography.bodySmall)
                    MidnightTextField(profile.name, { profile = profile.copy(name = it) }, Modifier.fillMaxWidth(),
                        label = { Text(tr("Имя провайдера", "Provider name")) },
                        singleLine = true, enabled = edit, shape = RoundedCornerShape(16.dp))
                    MidnightTextField(profile.address, { profile = profile.copy(address = it) }, Modifier.fillMaxWidth(),
                        label = { Text(tr("Базовый URL", "Base URL")) },
                        placeholder = { Text("https://example.com/v1") },
                        singleLine = true, enabled = edit,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                    MidnightTextField(profile.key, { profile = profile.copy(key = it) }, Modifier.fillMaxWidth(),
                        label = { Text(tr("Ключ API (если требуется)", "API key (if required)")) },
                        singleLine = true, enabled = edit, shape = RoundedCornerShape(16.dp),
                        visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton({ keyVisible = !keyVisible }) {
                                Icon(if (keyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    tr("Показать ключ", "Show key"))
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Модели", "Models"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("Введите ID вручную или получите список с сервера.",
                        "Enter model IDs or fetch the list from the server."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MidnightTextField(ids, { ids = it }, Modifier.fillMaxWidth(),
                        label = { Text(tr("Один ID на строку", "One ID per line")) },
                        minLines = 3, enabled = edit, shape = RoundedCornerShape(16.dp))
                    FilledTonalButton({
                        perform {
                            val found = profile.listModels()
                            if (found.isEmpty()) {
                                messageError = true
                                message = tr("Сервер не вернул модели. Введите ID вручную.",
                                    "The server returned no models. Enter IDs manually.")
                            } else {
                                ids = (ids.lines().map(String::trim).filter(String::isNotBlank) + found)
                                    .distinct().joinToString("\n")
                                message = tr("Сервер ответил. Найдено моделей: ${found.size}.",
                                    "The server responded. Models found: ${found.size}.")
                            }
                        }
                    }, enabled = edit && profile.address.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Refresh, null)
                        Text(tr("Проверить и загрузить модели", "Check and load models"),
                            Modifier.padding(start = 8.dp))
                    }
                }
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Возможности моделей", "Model capabilities"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("Лимиты применяются ко всем моделям этого подключения. Укажите значения, которые поддерживает ваш сервер.",
                        "Limits apply to every model in this connection. Use values supported by your server."), style = MaterialTheme.typography.bodySmall)
                    MidnightTextField(contextText, { contextText = it },
                        label = { Text(tr("Контекст, токенов", "Context tokens")) }, enabled = edit, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    MidnightTextField(outputText, { outputText = it },
                        label = { Text(tr("Максимальный ответ, токенов", "Maximum output tokens")) }, enabled = edit, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(tr("Инструменты агента", "Agent tools"), Modifier.weight(1f))
                        Switch(profile.tools, { profile = profile.copy(tools = it) }, enabled = edit)
                    }
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(tr("Изображения", "Images"), Modifier.weight(1f))
                        Switch(profile.images, { profile = profile.copy(images = it) }, enabled = edit)
                    }
                }
            }
            Button({
                perform {
                    val context = contextText.toIntOrNull() ?: error(tr("Укажите контекст числом", "Enter a numeric context limit"))
                    val output = outputText.toIntOrNull() ?: error(tr("Укажите лимит ответа числом", "Enter a numeric output limit"))
                    brain.saveCustomApi(profile.copy(models = ids.lines().map(String::trim).filter(String::isNotEmpty), context = context, output = output), slot)
                    names = (0..9).map { brain.customApi(it).name }
                    message = tr("Сохранено. Модели доступны в выборе модели чата.", "Saved. Models are in the chat model picker.")
                }
            }, enabled = edit && brain.ready && profile.address.isNotBlank() && ids.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.CheckCircle, null)
                Text(tr("Сохранить", "Save"), Modifier.padding(start = 8.dp))
            }
            message?.let {
                Surface(color = if (messageError) MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(it, Modifier.padding(14.dp),
                        color = if (messageError) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}
