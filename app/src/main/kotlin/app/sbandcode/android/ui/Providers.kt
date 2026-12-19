package app.sbandcode.android.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sbandcode.android.Brain
import app.sbandcode.android.data.Integration
import app.sbandcode.android.data.objects
import app.sbandcode.android.data.str
import app.sbandcode.android.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Page(title: String, back: () -> Unit, actions: @Composable () -> Unit = {}, content: @Composable (Modifier) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        androidx.compose.material3.CenterAlignedTopAppBar(
            title = { Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1) },
            navigationIcon = {
                Surface(onClick = back, shape = androidx.compose.foundation.shape.CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.padding(start = 12.dp).size(48.dp)) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, tr("Назад", "Back"), tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            },
            actions = { actions() },
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
        )
        content(Modifier.weight(1f).fillMaxWidth())
    }
}

@Composable
fun Section(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp))
}

const val GO = "opencode-go"
const val ZEN = "opencode"

private fun blurb(id: String) = when (id) {
    GO -> tr("Подписка opencode: Kimi, GLM, DeepSeek, Qwen, MiniMax и другие открытые модели за фиксированную цену.",
        "opencode's subscription: Kimi, GLM, DeepSeek, Qwen, MiniMax and other open models for a flat price.")
    ZEN -> tr("Аккаунт opencode: бесплатные модели, а с балансом все модели Zen, включая Claude, GPT и Gemini.",
        "Your opencode account: the free models, and with credit every Zen model, Claude, GPT and Gemini among them.")
    else -> null
}

private fun keyPage(id: String) = when (id) {
    ZEN -> "https://opencode.ai/console"
    GO -> "https://opencode.ai/go"
    "openrouter" -> "https://openrouter.ai/settings/keys"
    "anthropic" -> "https://console.anthropic.com/settings/keys"
    "openai" -> "https://platform.openai.com/api-keys"
    "google" -> "https://aistudio.google.com/apikey"
    "deepseek" -> "https://platform.deepseek.com/api_keys"
    "xai" -> "https://console.x.ai"
    "mistral" -> "https://console.mistral.ai/api-keys"
    "groq" -> "https://console.groq.com/keys"
    else -> null
}

fun Modifier.clickableRounded(onClick: () -> Unit) = clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick)

@Composable
private fun RefreshProviderModels(brain: Brain) {
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    suspend fun refresh(manual: Boolean) {
        try {
            brain.loadProviders()
        } catch (failure: kotlinx.coroutines.CancellationException) {
            throw failure
        } catch (failure: Exception) {
            if (manual) brain.notice = failure.message ?: tr("Не удалось обновить список моделей", "Could not refresh the model list")
        }
    }
    LaunchedEffect(brain.ready) {
        if (!brain.ready) return@LaunchedEffect
        while (true) {
            if (brain.foreground) refresh(false)
            delay(30_000)
        }
    }
    if (refreshing) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
    else IconButton({
        refreshing = true
        scope.launch {
            try { refresh(true) } finally { refreshing = false }
        }
    }, enabled = brain.ready) { Icon(Icons.Filled.Refresh, tr("Обновить список моделей", "Refresh model list")) }
}

@Composable
fun ProvidersScreen(brain: Brain, back: () -> Unit) {
    var query by remember { mutableStateOf("") }
    Page(tr("Провайдеры", "Providers"), back, actions = {
        RefreshProviderModels(brain)
        IconButton({ brain.screens.add("config") }) { Icon(Icons.Filled.Settings, "opencode.json") }
    }) { mod ->
        LazyColumn(mod.navigationBarsPadding().imePadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 4.dp)
                        .clickableRounded { brain.screens.add("custom-api") },
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Filled.Hub, null, Modifier.padding(11.dp).size(22.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(tr("Подключить свой API", "Connect your API"),
                                    style = MaterialTheme.typography.titleMedium)
                                Text(tr("Адрес, ключ и свои модели", "Address, key and your models"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.77f))
                            }
                            Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            item { Section(tr("Готовые подключения", "Ready connections")) }
            for (id in listOf(GO, ZEN)) {
                val p = brain.integrations.firstOrNull { it.id == id } ?: continue
                item(key = "top:$id") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                            .clickableRounded { brain.screens.add("provider:$id") },
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Logo(27)
                                Text(when (id) { ZEN -> "OpenCode Zen"; else -> p.name }, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp).weight(1f))
                                if (p.connected) Icon(Icons.Filled.CheckCircle, tr("Подключён", "Connected"),
                                    Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                                else Icon(Icons.Filled.ChevronRight, null, Modifier.size(21.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(blurb(id).orEmpty(), style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }

            item(key = "phone") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                        .clickableRounded { brain.screens.add("local") },
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("Модели на телефоне", "Models on the phone"),
                                style = MaterialTheme.typography.titleMedium)
                            val n = brain.local.installed().size
                            Text(tr("Без интернета", "Works offline") +
                                if (n > 0) tr(" · скачано: $n", " · downloaded: $n") else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            val others = brain.integrations.filter { it.id != GO && it.id != ZEN }
            val mine = others.filter { it.connected }
            if (mine.isNotEmpty()) {
                item { Section(tr("Подключённые", "Connected")) }
                items(mine, key = { "m:" + it.id }) { p -> Line(brain, p) }
            }
            item { Section(tr("Все провайдеры", "Every provider")) }
            item {
                MidnightTextField(query, { query = it }, singleLine = true, shape = RoundedCornerShape(18.dp),
                    placeholder = { Text(tr("Поиск", "Search")) }, leadingIcon = { Icon(Icons.Filled.Search, null) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp))
            }
            val q = query.trim().lowercase()
            val rest = others.filter { !it.connected && (it.key || it.oauth.isNotEmpty()) &&
                (q.isEmpty() || it.name.lowercase().contains(q) || it.id.contains(q)) }
            items(rest, key = { "a:" + it.id }) { p -> Line(brain, p) }
            item {
                TextButton({ brain.screens.add("config") }, Modifier.padding(start = 14.dp, top = 8.dp)) {
                    Text(tr("Расширенные настройки opencode.json", "Advanced opencode.json settings"))
                    Icon(Icons.Filled.ChevronRight, null, Modifier.padding(start = 4.dp).size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun Line(brain: Brain, p: Integration) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
        .clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
        .clickable { brain.screens.add("provider:${p.id}") }
        .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(p.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(top = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Column(Modifier.weight(1f)) {
            Text(p.name, style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 12.dp))
            val ways = listOfNotNull(if (p.key) tr("ключ", "key") else null, if (p.oauth.isNotEmpty()) tr("вход", "sign-in") else null)
            Text(ways.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp))
        }
        Icon(if (p.connected) Icons.Filled.CheckCircle else Icons.Filled.ChevronRight, null,
            Modifier.size(19.dp),
            tint = if (p.connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun KeyField(value: String, onValue: (String) -> Unit, label: String) {
    var shown by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    MidnightTextField(
        value, onValue,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            Row {
                IconButton({ clipboard.getText()?.text?.trim()?.let(onValue) }) { Icon(Icons.Filled.ContentPaste, tr("Вставить", "Paste")) }
                IconButton({ shown = !shown }) { Icon(if (shown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, null) }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun ProviderScreen(brain: Brain, id: String, back: () -> Unit) {
    val p = brain.integrations.firstOrNull { it.id == id } ?: return Page(id, back) {}
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<String?>(null) }
    /** A sign-in under way: its attempt from opencode. */
    var attempt by remember { mutableStateOf<JSONObject?>(null) }
    var code by remember { mutableStateOf("") }

    fun run(block: suspend () -> Unit) {
        working = true
        problem = null
        scope.launch {
            try { block() } catch (e: Exception) { problem = e.message ?: e.toString() }
            working = false
        }
    }

    // The browser finishes the sign-in; opencode reports when it has the account.
    LaunchedEffect(attempt) {
        val a = attempt ?: return@LaunchedEffect
        if (a.str("mode") == "code") return@LaunchedEffect
        while (true) {
            delay(2000)
            when (runCatching { brain.oauthStatus(id, a.getString("attemptID")) }.getOrDefault("pending")) {
                "complete" -> { attempt = null; brain.loadProviders(); return@LaunchedEffect }
                "failed", "expired" -> { attempt = null; problem = tr("Вход не удался", "Sign-in failed"); return@LaunchedEffect }
            }
        }
    }

    Page(when (id) { ZEN -> "OpenCode Zen"; else -> p.name }, back, actions = { RefreshProviderModels(brain) }) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            blurb(id)?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium) }
            if (p.connected) Surface(color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    Text(tr("Подключён", "Connected"), style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = 10.dp).weight(1f))
                    TextButton({ run { brain.disconnect(id) } }, enabled = !working) { Text(tr("Отключить", "Disconnect")) }
                }
            }
            if (p.oauth.isNotEmpty() || p.key) Surface(color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Подключение", "Connection"), style = MaterialTheme.typography.titleMedium)
                    for (m in p.oauth) FilledTonalButton({
                        run {
                            val a = brain.oauth(id, m.id)
                            a.str("url")?.let { runCatching { uri.openUri(it) } }
                            attempt = a
                            code = ""
                        }
                    }, enabled = !working && attempt == null, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Login, null, Modifier.size(18.dp))
                        Text(m.label ?: tr("Войти", "Sign in"), Modifier.padding(start = 8.dp))
                    }
                    if (p.key) {
                        if (p.oauth.isNotEmpty()) Text(tr("Или используйте ключ API", "Or use an API key"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        KeyField(key, { key = it }, tr("API-ключ", "API key"))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            keyPage(id)?.let { link ->
                                TextButton({ uri.openUri(link) }) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(18.dp))
                                    Text(tr("Получить ключ", "Get a key"), Modifier.padding(start = 6.dp))
                                }
                            }
                            Button({ run { brain.connectKey(id, key); key = "" } },
                                enabled = key.isNotBlank() && !working) {
                                Text(tr("Подключить", "Connect"))
                            }
                        }
                    }
                }
            }
            if (working) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            problem?.let {
                Surface(color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(it, Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall)
                }
            }

            val models = brain.models.filter { it.provider == id }
            if (models.isNotEmpty()) {
                Text(tr("Модели", "Models") + " · ${models.size}",
                    style = MaterialTheme.typography.titleMedium)
                for (m in models.take(12)) Column(Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 11.dp)) {
                    Text(m.name, style = MaterialTheme.typography.bodyLarge)
                    Text(listOfNotNull(m.id, contextLabel(m.context)).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (models.size > 12) Text(tr("Остальные модели доступны в выборе модели чата.",
                    "The remaining models are available in the chat model picker."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    attempt?.let { a ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(tr("Вход в браузере", "Sign in in the browser")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    a.str("instructions")?.let { SelectionContainer { Text(it) } }
                    a.str("url")?.let { u -> TextButton({ runCatching { uri.openUri(u) } }) { Text(tr("Открыть страницу", "Open the page")) } }
                    if (a.str("mode") == "code") MidnightTextField(code, { code = it }, singleLine = true,
                        label = { Text(tr("Код со страницы", "Code from the page")) })
                    else Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(tr("Жду, пока вход завершится…", "Waiting for the sign-in…"), Modifier.padding(start = 10.dp))
                    }
                }
            },
            confirmButton = {
                if (a.str("mode") == "code") TextButton({
                    run { brain.oauthComplete(id, a.getString("attemptID"), code); attempt = null; brain.loadProviders() }
                }, enabled = code.isNotBlank()) { Text(tr("Готово", "Done")) }
            },
            dismissButton = { TextButton({ attempt = null }) { Text(tr("Отмена", "Cancel")) } },
        )
    }
}

/** opencode.json as it is: providers, MCP servers, agents and the rest of opencode's settings. */
@Composable
fun ConfigScreen(brain: Brain, back: () -> Unit) {
    var text by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(Unit) {
        text = withContext(Dispatchers.IO) { brain.configFile.takeIf { it.exists() }?.readText() }
            ?: "{\n  \"\$schema\": \"https://opencode.ai/config.json\"\n}\n"
    }
    Page("opencode.json", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Настройки opencode как на компьютере: свои провайдеры, MCP-серверы, агенты. Можно вставить свой opencode.json целиком.",
                "opencode's settings, as on a computer: your own providers, MCP servers, agents. You can paste your whole opencode.json."),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            val t = text
            if (t != null) MidnightTextField(t, { text = it; result = null }, minLines = 14,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton({ clipboard.getText()?.text?.let { text = it; result = null } }) {
                    Icon(Icons.Filled.ContentPaste, null, Modifier.size(18.dp))
                    Text(tr("Вставить", "Paste"), Modifier.padding(start = 6.dp))
                }
                Button({
                    scope.launch {
                        result = runCatching { brain.saveConfig(text.orEmpty()); tr("Сохранено", "Saved") }
                            .getOrElse { tr("Ошибка: ${it.message}", "Error: ${it.message}") }
                    }
                }) { Text(tr("Сохранить", "Save")) }
            }
            result?.let { Text(it) }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** A question from the model or a provider, drawn from opencode's form fields. */
@Composable
fun FormDialog(form: JSONObject, onAnswer: (JSONObject) -> Unit, onCancel: () -> Unit) {
    val fields = form.optJSONArray("fields").objects()
    val values = remember(form.str("id")) { mutableStateMapOf<String, Any>() }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(form.str("title") ?: tr("Вопрос", "A question")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (f in fields) {
                    val k = f.str("key") ?: continue
                    if (f.optBoolean("hidden")) continue
                    f.str("title")?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    f.str("description")?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    val options = f.optJSONArray("options").objects()
                    val many = f.str("type") == "array"
                    if (options.isNotEmpty()) for (o in options) {
                        val v = o.str("value") ?: continue
                        val chosen = if (many) (values[k] as? List<*>)?.contains(v) == true else values[k] == v
                        Row(Modifier.fillMaxWidth().clickable {
                            values[k] = if (many) {
                                val now = (values[k] as? List<*>)?.filterIsInstance<String>().orEmpty()
                                if (v in now) now - v else now + v
                            } else v
                        }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(chosen, null)
                            Column(Modifier.padding(start = 8.dp)) {
                                Text(o.str("label") ?: v)
                                o.str("description")?.let { Text(it, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    } else MidnightTextField((values[k] as? String).orEmpty(), { values[k] = it },
                        placeholder = { f.str("placeholder")?.let { Text(it) } }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton({
                val answer = JSONObject()
                for ((k, v) in values) answer.put(k, if (v is List<*>) org.json.JSONArray(v) else v)
                onAnswer(answer)
            }) { Text(tr("Ответить", "Answer")) }
        },
        dismissButton = { TextButton(onCancel) { Text(tr("Пропустить", "Skip")) } },
    )
}
