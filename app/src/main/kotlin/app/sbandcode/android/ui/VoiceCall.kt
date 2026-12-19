package app.sbandcode.android.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.*
import android.speech.tts.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.sbandcode.android.Brain
import kotlinx.coroutines.*
import java.util.Locale

@Composable
fun PhoneControls() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("voice", 0)
    var enabled by remember { mutableStateOf(prefs.getBoolean("control", false)) }
    var confirm by remember { mutableStateOf(false) }
    fun set(value: Boolean) {
        enabled = value
        prefs.edit().putBoolean("control", value).apply()
    }
    ListItem(headlineContent = { Text("Управление телефоном") },
        supportingContent = { Text(if (enabled) "Голосовые команды включены" else "Только с вашего разрешения") },
        leadingContent = { Icon(Icons.Filled.Mic, null) },
        trailingContent = { Switch(enabled, { if (it) confirm = true else set(false) }) },
        modifier = Modifier.graphitePanel(), colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent))
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Разрешить голосовые команды?") },
        text = { Text("Во время разговора можно сказать «Открой камеру», «Открой настройки» или «Открой GitHub». Приложение не читает экран. Микрофон запрашивается отдельно при начале разговора.") },
        confirmButton = { Button({ set(true); confirm = false }) { Text("Разрешить") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Отмена") } })
}

@Composable
fun VoiceCall(brain: Brain, back: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var active by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Нажмите микрофон для начала") }
    var phrase by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var turn by remember { mutableIntStateOf(0) }
    var speaker by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    var cloud by remember { mutableStateOf(false) }
    var available by remember { mutableStateOf(false) }
    LaunchedEffect(brain) { available = runCatching { brain.speechKey() != null }.getOrDefault(false) }
    val busy = brain.open?.let { brain.isRunning(it) } == true
    fun pause(reason: String) {
        active = false
        turn++
        speaker?.stop()
        status = reason
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) pause("На паузе")
        }
        lifecycle.addObserver(observer)
        val tts = TextToSpeech(context) { code -> scope.launch {
            ready = code == TextToSpeech.SUCCESS
            if (!ready) status = "Включите синтез речи Android"
        } }
        speaker = tts
        onDispose {
            lifecycle.removeObserver(observer)
            tts.stop()
            tts.shutdown()
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        active = granted
        if (!granted) status = "Разрешите микрофон в настройках Android"
    }
    LaunchedEffect(active, turn) {
        if (!active) return@LaunchedEffect
        if (busy) return@LaunchedEffect pause("Дождитесь ответа в чате")
        val current = turn
        val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
            ?: return@LaunchedEffect pause("Распознавание речи недоступно")
        val heard = CompletableDeferred<String>()
        try {
            status = "Слушаю…"
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onError(error: Int) { heard.complete("") }
                override fun onResults(results: Bundle?) {
                    heard.complete(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
                }
            })
            recognizer.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag()))
            phrase = withTimeoutOrNull(45000) { heard.await() }.orEmpty()
        } catch (_: RuntimeException) {
            ensureActive()
            return@LaunchedEffect pause("Проверьте доступ к микрофону")
        } finally { recognizer.destroy() }
        if (!active || turn != current) return@LaunchedEffect
        if (phrase.isBlank()) return@LaunchedEffect pause("Не расслышал. Нажмите микрофон ещё раз")
        val command = when (phrase.lowercase().trim().trimEnd('.', '!')) {
            "открой настройки" -> Intent(android.provider.Settings.ACTION_SETTINGS)
            "открой камеру" -> Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "открой github", "открой гитхаб" -> Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com"))
            else -> null
        }
        if (command != null) {
            if (!context.getSharedPreferences("voice", 0).getBoolean("control", false))
                return@LaunchedEffect pause("Включите управление телефоном в настройках SbandCode")
            pause("На паузе")
            runCatching { context.startActivity(command) }.onFailure { status = "Нет подходящего приложения" }
            return@LaunchedEffect
        }
        status = "Отправляю в чат…"
        answer = ""
        try {
            val reply = withTimeoutOrNull(240000) {
                brain.voiceReply(phrase) { status = "В чате · жду ответ…" }
            } ?: return@LaunchedEffect pause("Проверьте ответ в чате")
            ensureActive()
            if (!active || current != turn) return@LaunchedEffect
            answer = reply
            status = "Отвечаю…"
            if (cloud) {
                val key = brain.speechKey() ?: error("Проверьте подключение OpenAI")
                for (chunk in reply.chunked(1800)) speakCloud(context, key, chunk)
                ensureActive()
                if (active && current == turn) turn++
                return@LaunchedEffect
            }
            val tts = speaker ?: error("Нет синтеза речи")
            val done = CompletableDeferred<Boolean>()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { if (id == current.toString()) done.complete(true) }
                override fun onError(id: String?) { if (id == current.toString()) done.complete(false) }
            })
            check(tts.speak(reply.take(TextToSpeech.getMaxSpeechInputLength()), TextToSpeech.QUEUE_FLUSH, null, current.toString()) == TextToSpeech.SUCCESS)
            if (withTimeoutOrNull(180000) { done.await() } == true && active && turn == current) turn++
            else pause("Озвучивание остановлено")
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { pause(if (answer.isBlank()) (e as? IllegalStateException)?.message ?: "Проверьте чат"
            else "Ответ в чате. Проверьте голос и доступ к API") }
    }
    Page("Звонок в чате", back) { mod ->
        Column(mod.navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                Logo(84)
                Text(brain.currentModel()?.name ?: "Выберите модель в чате")
                Text(status, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (phrase.isNotEmpty()) Text(phrase, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (answer.isNotEmpty()) Text(answer)
                if (!active) {
                    Text("После паузы каждая фраза автоматически отправляется в этот чат. Действуют разрешения выбранного агента. Речь распознаёт служба Android.", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Голос OpenAI · Coral", Modifier.weight(1f))
                        Switch(cloud, { cloud = it }, enabled = available)
                    }
                    Text(when {
                        !available -> "Сейчас голос Android. Для Coral добавьте https://api.openai.com/v1 с ключом в «Свои API»."
                        cloud -> "Текст ответов передаётся OpenAI для синтеза речи. Тарификация API."
                        else -> "Голос Android. При включении Coral ответы отправляются OpenAI за плату по тарифу API."
                    }, style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                FilledIconButton({
                    if (active && status == "Отвечаю…") { speaker?.stop(); turn++ }
                    else if (active) pause("На паузе")
                    else if (!SpeechRecognizer.isRecognitionAvailable(context)) status = "Установите службу распознавания речи"
                    else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) active = true
                    else permission.launch(Manifest.permission.RECORD_AUDIO)
                }, Modifier.size(64.dp), enabled = active || ((ready || cloud) && !busy && brain.ready && brain.currentModel() != null)) {
                    Icon(if (active && status != "Отвечаю…") Icons.Filled.MicOff else Icons.Filled.Mic, if (status == "Отвечаю…") "Перебить" else if (active) "Пауза" else "Начать")
                }
                FilledIconButton({ pause("Завершено"); back() }, Modifier.size(64.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Icon(Icons.Filled.CallEnd, "Завершить", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private suspend fun speakCloud(context: android.content.Context, key: String, text: String) {
    val file = java.io.File.createTempFile("voice-", ".mp3", context.cacheDir)
    try {
        withContext(Dispatchers.IO) {
            val http = java.net.URL("https://api.openai.com/v1/audio/speech").openConnection() as javax.net.ssl.HttpsURLConnection
            try {
                http.instanceFollowRedirects = false
                http.connectTimeout = 10000
                http.readTimeout = 45000
                http.requestMethod = "POST"
                http.doOutput = true
                http.setRequestProperty("Authorization", "Bearer $key")
                http.setRequestProperty("Content-Type", "application/json")
                val body = org.json.JSONObject().put("model", "gpt-4o-mini-tts").put("voice", "coral")
                    .put("input", text).put("instructions", "Speak warmly and conversationally, at a natural pace.")
                http.outputStream.use { it.write(body.toString().toByteArray()) }
                check(http.responseCode == 200)
                http.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
            } finally { http.disconnect() }
        }
        currentCoroutineContext().ensureActive()
        val player = android.media.MediaPlayer()
        try {
            val done = CompletableDeferred<Boolean>()
            player.setOnCompletionListener { done.complete(true) }
            player.setOnErrorListener { _, _, _ -> done.complete(false); true }
            player.setOnPreparedListener { it.start() }
            player.setDataSource(file.absolutePath)
            player.prepareAsync()
            check(withTimeoutOrNull(300000) { done.await() } == true)
        } finally { player.release() }
    } finally { file.delete() }
}
