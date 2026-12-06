package app.sbandcode.android.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.material3.OutlinedTextField
import kotlinx.coroutines.CancellationException
import java.io.File
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sbandcode.android.Brain
import app.sbandcode.android.data.Message
import app.sbandcode.android.data.Model
import app.sbandcode.android.data.Part
import app.sbandcode.android.data.ResponseRetry
import app.sbandcode.android.data.str
import org.json.JSONObject
import app.sbandcode.android.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

fun thinkingLabel(v: String) = when (v) {
    "" -> tr("Авто", "Auto")
    "none" -> tr("Выкл", "Off")
    "minimal" -> tr("Минимум", "Minimal")
    "low" -> tr("Мало", "Low")
    "medium" -> tr("Средне", "Medium")
    "high" -> tr("Много", "High")
    "xhigh" -> tr("Очень много", "Extra high")
    "max" -> tr("Максимум", "Max")
    "ultra" -> "Ultra"
    "extreme" -> "Extreme"
    "thinking" -> tr("Размышление", "Thinking")
    else -> v
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(brain: Brain, openDrawer: () -> Unit) {
    val id = brain.open
    val model = brain.currentModel()
    val running = id != null && brain.isRunning(id)
    val retry = brain.retryProgress(id).takeIf { running }
    var picker by remember { mutableStateOf(false) }
    var showQueue by remember(id) { mutableStateOf(false) }
    val directory = brain.session()?.directory ?: brain.folder().absolutePath
    val draftKey = id ?: "new:$directory"
    val draft = remember(draftKey) { brain.draft(id) }
    var text by remember(draftKey) { mutableStateOf(draft.first) }
    val pictures = remember(draftKey) { mutableStateListOf(*draft.second.toTypedArray()) }
    LaunchedEffect(draftKey) {
        snapshotFlow { text to pictures.toList() }.collect { (body, files) -> brain.saveDraft(draftKey, body, files) }
    }
    var showTemplates by remember(directory) { mutableStateOf(false) }
    var template by remember(directory) { mutableStateOf("") }
    var templates by remember(directory) { mutableStateOf(brain.templates(directory)) }
    var planning by remember(draftKey) { mutableStateOf(false) }
    var approvedPlan by remember(draftKey) { mutableStateOf<Pair<String, String>?>(null) }
    var editing by remember(id) { mutableStateOf<Message?>(null) }
    var editedText by remember(id) { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var importProgress by remember { mutableStateOf(0 to 0) }
    var attachmentMenu by remember { mutableStateOf(false) }
    fun importAttachments(uris: List<android.net.Uri>, photos: Boolean) {
        if (importing || uris.isEmpty()) return
        importing = true
        val selected = uris.take((24 - pictures.size).coerceAtLeast(0))
        importProgress = 0 to selected.size
        scope.launch {
            var failed = 0
            try {
                for ((index, uri) in selected.withIndex()) {
                    val path = if (photos) brain.importPicture(uri) else brain.importSharedFile(uri)
                    if (path == null) failed++ else pictures.add(path)
                    // Persist each finished photo so a restart never loses the whole batch.
                    brain.saveDraft(draftKey, text, pictures.toList())
                    importProgress = index + 1 to selected.size
                }
                if (failed > 0 || selected.size < uris.size) brain.notice = tr(
                    "Добавлено: ${selected.size - failed}. Не удалось: $failed. До 24 вложений в сообщении; файлы до 25 МБ.",
                    "Added: ${selected.size - failed}. Failed: $failed. Up to 24 attachments per message; files up to 25 MB.")
            } finally { importing = false }
        }
    }
    val latestTurn = brain.messages.lastOrNull { it.role == "idle" }?.id
    var changedFiles by remember(id) { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(id, latestTurn, running) {
        changedFiles = emptyList()
        if (id != null && latestTurn != null && !running) {
            changedFiles = runCatching { brain.changes(id).mapNotNull { it.str("file") } }.getOrDefault(emptyList())
        }
    }

    LaunchedEffect(brain.shared) {
        val s = brain.shared ?: return@LaunchedEffect
        if (text.trim() != s.first.trim()) text = listOf(text, s.first).filter { it.isNotBlank() }.joinToString("\n")
        pictures.addAll(s.second.filterNot { it in pictures })
        brain.shared = null
    }

    Column(Modifier.fillMaxSize().softBackdrop((picker || showQueue || attachmentMenu) && !running && !importing)) {
        TopAppBar(
            navigationIcon = {
                Surface(onClick = openDrawer, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.padding(start = 12.dp).size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Menu, tr("История чатов", "Chat history")) }
                }
            },
            title = {
                Row(
                    Modifier.clip(RoundedCornerShape(14.dp)).clickable(enabled = brain.ready) { picker = true }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Column(Modifier.weight(1f, fill = false)) {
                        Text(model?.name ?: "SbandCode", maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(model?.let { brain.providerName(it.provider) } ?: tr("Выберите модель", "Choose a model"),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (brain.ready) Icon(Icons.Filled.KeyboardArrowDown, tr("Выбрать модель", "Choose model"),
                        Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            actions = {
                IconButton({ showQueue = true }, enabled = id != null) {
                    Icon(Icons.Filled.Add, tr("Дополнить задачу", "Add follow-up"))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        )

        val session = brain.session()
        if (session != null && brain.ready) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Folder, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(session.title.ifBlank { tr("Новый чат", "New chat") }, Modifier.weight(1f), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    Text(brain.folderLabel(session.directory), Modifier.widthIn(max = 106.dp), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            val shown = brain.shown()
            when {
                !brain.ready -> Starting(brain)
                id == null || shown.isEmpty() -> Welcome(brain) { text = it }
                else -> {
                    val list = rememberLazyListState()

                    val latestAssistant = shown.lastOrNull { it.role == "assistant" }
                    val lastAnswer = latestAssistant?.id
                    val end = shown.lastOrNull()?.takeIf { it.role == "idle" && it.outcome == "failed" }
                    val recoveredError = end != null && (end.connectionInterrupted ||
                        (end.error == null && latestAssistant?.connectionInterrupted == true))
                    val showDots = running && retry == null && shown.last().role != "assistant"
                    // A failed turn can carry the same error on the assistant and the terminal event.
                    val repeated = shown.indices.filter { i ->
                        shown[i].role == "idle" && shown[i].error != null && shown.getOrNull(i - 1)?.error == shown[i].error &&
                            !(recoveredError && shown[i].id == end?.id)
                    }.map { shown[it].id }.toSet()
                    val reversed = shown.filter { it.id !in repeated }.asReversed()
                    LaunchedEffect(id, shown.size, showDots, brain.focusedMessage) {
                        val focus = brain.focusedMessage
                        val index = reversed.indexOfFirst { it.id == focus }
                        val dots = if (showDots) 1 else 0
                        list.scrollToItem(if (index >= 0) index + dots else 0)
                    }
                    LazyColumn(state = list, reverseLayout = true, modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        if (showDots) item(key = "dots") { Dots() }
                        items(reversed, key = { it.id }) { m ->
                            when (m.role) {
                                "user" -> UserBubble(m, onEdit = {
                                    editing = m
                                    editedText = m.text
                                }, onFork = { brain.fork(m) })
                                "assistant" -> Column {
                                    val recoveryHere = recoveredError && m.id == lastAnswer
                                    Answer(m, live = running && !m.done,
                                        last = !running && m.id == lastAnswer && !recoveredError,
                                        hideError = m.connectionInterrupted && (running || recoveryHere || m.id != lastAnswer),
                                        again = { brain.again() }, fork = { brain.fork(m) })
                                    if (!running && m.id == lastAnswer && changedFiles.isNotEmpty()) {
                                        WorkStage(tr("Правки", "Changes"), active = false) {
                                            ChangedFiles(changedFiles) { brain.screens.add("changes") }
                                        }
                                    }
                                }
                                "idle" -> when {
                                    recoveredError && m.id == end?.id -> ConnectionCard(
                                        m.error ?: latestAssistant?.error,
                                        if (running) null else { { brain.continueResponse() } },
                                    )
                                    m.error != null -> ErrorCard(m.error)
                                    m.outcome == "interrupted" -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(tr("Задача прервана", "Task interrupted"), Modifier.weight(1f),
                                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                                        if (!running && m == shown.lastOrNull()) FilledTonalButton({ brain.continueResponse() }) {
                                            Text(tr("Продолжить", "Continue"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        retry?.let { RetryCard(it) }

        val queued = brain.followUpCount(id)
        if (id != null && queued > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(Modifier.padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    val paused = brain.canRetryFollowUps(id)
                    TextButton({ showQueue = true }, Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Filled.FormatListBulleted, null, Modifier.size(16.dp))
                        Text(if (paused) tr("Не отправлено · $queued", "Not sent · $queued") else tr("Отправляется · $queued", "Sending · $queued"),
                            Modifier.padding(start = 6.dp))
                    }
                    if (paused) TextButton({ brain.retryFollowUps(id) }) { Text(tr("Отправить", "Send")) }
                    IconButton({ brain.clearFollowUps(id) }) { Icon(Icons.Filled.Close, tr("Очистить очередь", "Clear queue")) }
                }
            }
        }

        Composer(
            brain = brain,
            text = if (editing == null) text else editedText,
            onText = { if (editing == null) text = it else editedText = it },
            pictures = pictures,
            editing = editing,
            cancelEdit = { editing = null; editedText = "" },
            running = running,
            importing = importing,
            importProgress = importProgress,
            extras = attachmentMenu,
            onExtras = { attachmentMenu = it },
            openTemplates = { showTemplates = true },
            plan = if (editing == null && !running && text.isNotBlank() && model != null && brain.ready && !planning) ({
                val task = text
                planning = true
                scope.launch {
                    try {
                        val response = brain.plan(File(directory), task)
                        if (brain.open == id) approvedPlan = task to response
                    } catch (failure: CancellationException) {
                        throw failure
                    } catch (failure: Exception) {
                        brain.notice = failure.message ?: tr("Не удалось составить план", "Could not prepare a plan")
                    } finally {
                        planning = false
                    }
                }
            }) else null,
            onPick = { importAttachments(it, true) },
            onFiles = { importAttachments(it, false) },
            send = {
                val e = editing
                if (e != null) {
                    brain.resend(e, editedText)
                    editing = null
                    editedText = ""
                } else if (brain.isSkillCommand(text)) {
                    brain.installChatSkill(text)
                } else {
                    brain.send(text, pictures.toList())
                    text = ""
                    pictures.clear()
                    brain.saveDraft(draftKey, "", emptyList())
                }
            },
            stop = { brain.stop() },
        )
    }

    if (planning) AlertDialog(onDismissRequest = {}, title = { Text(tr("Модель составляет план", "Preparing a plan")) },
        text = { CircularProgressIndicator() }, confirmButton = {})
    approvedPlan?.let { (task, plan) ->
        AlertDialog(onDismissRequest = { approvedPlan = null },
            title = { Text(tr("План задачи", "Task plan")) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                WorkStage(tr("План", "Plan"), active = false) { SelectionContainer { Text(plan) } }
            } },
            confirmButton = { TextButton({
                approvedPlan = null
                brain.send("$task\n\n" + tr("Согласованный план:\n", "Approved plan:\n") + plan, pictures.toList())
                text = ""
                pictures.clear()
                brain.saveDraft(draftKey, "", emptyList())
            }, enabled = !running && brain.ready && brain.currentModel() != null) { Text(tr("Выполнить", "Implement")) } },
            dismissButton = { TextButton({ approvedPlan = null }) { Text(tr("Отмена", "Cancel")) } })
    }
    if (showTemplates) AlertDialog(onDismissRequest = { showTemplates = false },
        title = { Text(tr("Шаблоны проекта", "Project templates")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                templates.forEachIndexed { index, value ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton({
                            text = listOf(text, value).filter(String::isNotBlank).joinToString("\n\n")
                            showTemplates = false
                        }, Modifier.weight(1f)) { Text(value, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                        IconButton({
                            templates = templates.filterIndexed { i, _ -> i != index }
                            brain.saveTemplates(directory, templates)
                        }) { Icon(Icons.Filled.Close, tr("Удалить шаблон", "Remove template")) }
                    }
                }
                MidnightTextField(template, { template = it }, label = { Text(tr("Новый шаблон", "New template")) })
                TextButton({
                    templates = templates + template.trim()
                    brain.saveTemplates(directory, templates)
                    template = ""
                }, enabled = template.isNotBlank()) { Text(tr("Сохранить шаблон", "Save template")) }
            }
        }, confirmButton = { TextButton({ showTemplates = false }) { Text(tr("Закрыть", "Close")) } })

    brain.skillStatus?.let { status ->
        AlertDialog(
            onDismissRequest = brain::dismissSkillStatus,
            title = { Text(tr("Установка скиллов", "Install skills")) },
            text = { Text(status) },
            confirmButton = { TextButton(brain::dismissSkillStatus, enabled = !brain.installingSkill) {
                Text(tr("Закрыть", "Close"))
            } },
        )
    }
    if (picker) ModelSheet(brain) { picker = false }
    if (showQueue && id != null) FollowUpQueue(brain, id) { showQueue = false }
    Asks(brain)
    brain.notice?.let { n ->
        AlertDialog(
            onDismissRequest = { brain.notice = null },
            title = { Text(tr("Не получилось", "That didn't work")) },
            text = { Text(n) },
            confirmButton = { TextButton({ brain.notice = null }) { Text("OK") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FollowUpQueue(brain: Brain, id: String, dismiss: () -> Unit) {
    val pending = brain.pendingFollowUps(id)
    var editingKey by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var addition by remember(id) { mutableStateOf(brain.draft("followup:$id").first) }
    LaunchedEffect(id, addition) { brain.saveDraft("followup:$id", addition, emptyList()) }
    var deleting by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Дополнить задачу", "Add to task"), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(dismiss) { Icon(Icons.Filled.Close, tr("Закрыть", "Close")) }
            }
            Text(tr("Отправляется в чат сразу, даже во время ответа. Модель учтёт уточнение на ближайшем шаге.",
                "Sends to the chat immediately, even during a response. The model uses it at the next step."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            MidnightTextField(addition, { addition = it }, placeholder = { Text(tr("Что добавить или уточнить?", "What should we add or clarify?")) },
                modifier = Modifier.fillMaxWidth(), maxLines = 4)
            Button({ if (brain.enqueueFollowUp(id, addition)) {
                addition = ""; brain.saveDraft("followup:$id", "", emptyList()); dismiss()
            } }, enabled = addition.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Add, null)
                Text(tr("Отправить сейчас", "Send now"), Modifier.padding(start = 8.dp))
            }
            if (pending.isEmpty()) {
                Text(tr("Нет ожидающих сообщений", "No pending messages"), style = MaterialTheme.typography.bodySmall)
            } else {
                if (!brain.ready) Text(tr("Нет соединения. Текст сохранён до подключения.", "Disconnected. Text is saved."), color = MaterialTheme.colorScheme.error)
                if (brain.canRetryFollowUps(id)) FilledTonalButton({ brain.retryFollowUps(id) }, enabled = brain.ready,
                    modifier = Modifier.fillMaxWidth()) { Text(tr("Повторить отправку", "Retry sending")) }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(pending, key = { _, item -> item.key }) { index, item ->
                        Column(Modifier.fillMaxWidth().graphitePanel().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Дополнение ${index + 1}", "Follow-up ${index + 1}"), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary)
                            if (editingKey == item.key) {
                                MidnightTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text(tr("Текст дополнения", "Follow-up message")) },
                                    maxLines = 5,
                                )
                            } else if (item.text.isNotBlank()) {
                                Text(item.text)
                            }
                            val sending = brain.sendingFollowUp(id, item.key)
                            if (sending) Text(tr("Отправляется…", "Sending…"), style = MaterialTheme.typography.labelMedium)
                            if (item.pictures.isNotEmpty()) {
                                val count = item.pictures.size
                                Text(
                                    tr("Вложений: $count", "Attachments: $count"),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (editingKey == item.key) {
                                    FilledTonalButton(
                                        onClick = {
                                            brain.editFollowUp(id, item.key, draft)
                                            editingKey = null
                                        },
                                        enabled = !sending && (draft.isNotBlank() || item.pictures.isNotEmpty()), modifier = Modifier.weight(1f),
                                    ) { Text(tr("Сохранить", "Save")) }
                                    FilledTonalButton({ editingKey = null }, modifier = Modifier.weight(1f)) { Text(tr("Отмена", "Cancel")) }
                                } else {
                                    FilledTonalButton({ draft = item.text; editingKey = item.key }, enabled = !sending, modifier = Modifier.weight(1f)) {
                                        Text(tr("Править", "Edit"))
                                    }
                                    if (index > 0) IconButton({ brain.moveFollowUpUp(id, item.key) }, enabled = !sending && !brain.sendingFollowUp(id, pending[index - 1].key)) {
                                        Icon(Icons.Filled.ExpandLess, tr("Поднять выше", "Move up"))
                                    }
                                    IconButton({ deleting = item.key }, enabled = !sending) {
                                        Icon(Icons.Filled.Close, tr("Удалить", "Remove"), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    deleting?.let { key -> AlertDialog(onDismissRequest = { deleting = null },
        title = { Text(tr("Удалить дополнение?", "Delete follow-up?")) },
        confirmButton = { Button({ brain.removeFollowUp(id, key); deleting = null }) { Text(tr("Удалить", "Delete")) } },
        dismissButton = { FilledTonalButton({ deleting = null }) { Text(tr("Отмена", "Cancel")) } }) }
}

@Composable
private fun Starting(brain: Brain) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(72)
        Spacer(Modifier.height(24.dp))
        val err = brain.engineError
        if (err == null) {
            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
            Text(tr("Запускаю opencode…", "Starting opencode…"), color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp))
        } else {
            Text(tr("opencode не запустился", "opencode didn't start"), style = MaterialTheme.typography.titleMedium)
            SelectionContainer {
                Text(err, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp))
            }
            Button({ brain.restart() }) { Text(tr("Ещё раз", "Try again")) }
        }
    }
}

@Composable
private fun Welcome(brain: Brain, onSuggestion: (String) -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            Text(when (hour) {
                in 5..11 -> tr("Доброе утро!", "Good morning!")
                in 12..17 -> tr("Добрый день!", "Good afternoon!")
                else -> tr("Добрый вечер!", "Good evening!")
            }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Medium)
            Text(tr("Чем я могу вам помочь?", "How can I help you?"), style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (brain.currentModel() == null) TextButton({ brain.screens.add("providers") }) {
                Text(tr("Подключить модель", "Connect a model"))
            }
        }
    }
}

@Composable
private fun WelcomeSuggestions(brain: Brain, onSuggestion: (String) -> Unit) {
    Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Logo(52)
            Spacer(Modifier.height(24.dp))
            Text(tr("ВАШЕ РАБОЧЕЕ ПРОСТРАНСТВО", "YOUR WORKSPACE"),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.4.sp)
            Spacer(Modifier.height(8.dp))
            Text(tr("С чего начнём?", "What shall we build?"),
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(tr("Опишите задачу или выберите быстрый старт ниже.", "Describe a task or pick a starting point below."),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))
            if (brain.currentModel() == null) {
                Surface(onClick = { brain.screens.add("settings"); brain.screens.add("providers") },
                    color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Подключить модель", "Connect a model"), Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Icon(Icons.Filled.Add, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            } else {
                Text(tr("БЫСТРЫЙ СТАРТ", "QUICK START"), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(10.dp))
                for ((label, prompt) in listOf(
                    tr("Найти и исправить ошибку", "Find and fix a bug") to
                        tr("Найди причину ошибки в проекте, объясни её и предложи исправление.",
                            "Find the cause of a bug in this project, explain it, and propose a fix."),
                    tr("Объяснить проект", "Explain this project") to
                        tr("Изучи структуру проекта и кратко объясни, как он устроен.",
                            "Inspect the project structure and briefly explain how it works."),
                    tr("Добавить функцию", "Build a feature") to
                        tr("Помоги добавить новую функцию в этот проект. Сначала изучи код и предложи план.",
                            "Help add a new feature to this project. Inspect the code and propose a plan first."),
                )) {
                    Surface(onClick = { onSuggestion(prompt) }, color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Icon(Icons.Filled.Add, null, Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Thumb(path: String, size: Int, modifier: Modifier = Modifier) {
    var bitmap by remember(path, size) { mutableStateOf<ImageBitmap?>(null) }
    val pixels = with(LocalDensity.current) { size.dp.roundToPx() }
    LaunchedEffect(path, pixels) {
        bitmap = PhotoThumbnails.load(path, pixels)?.asImageBitmap()
    }
    Box(modifier.size(size.dp).clip(RoundedCornerShape(14.dp))) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxSize()) {}
        bitmap?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun Attachment(path: String, size: Int) {
    if (path.substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif")) Thumb(path, size)
    else Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Text(java.io.File(path).name, modifier = Modifier.widthIn(max = 140.dp).padding(12.dp), maxLines = 2,
            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserBubble(m: Message, onEdit: () -> Unit, onFork: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var menu by remember { mutableStateOf(false) }
    val pictures = m.files
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        if (pictures.isNotEmpty()) LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            reverseLayout = true,
        ) {
            items(pictures.asReversed()) { p -> Attachment(p, 120) }
        }
        if (m.text.isEmpty() && pictures.isNotEmpty()) {
            TextButton(onFork) { Text(tr("Ветка отсюда", "Fork from here")) }
        }
        if (m.text.isNotEmpty()) Box {
            val shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = shape,
                modifier = Modifier.widthIn(max = 340.dp).clip(shape).combinedClickable(onClick = {}, onLongClick = { menu = true }),
            ) {
                Text(m.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp))
            }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text(tr("Копировать", "Copy")) }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                    onClick = { clipboard.setText(AnnotatedString(m.text)); menu = false })
                DropdownMenuItem(text = { Text(tr("Ветка отсюда", "Fork from here")) },
                    onClick = { menu = false; onFork() })
                DropdownMenuItem(text = { Text(tr("Изменить", "Edit")) }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                    onClick = { menu = false; onEdit() })
            }
        }
    }
}

@Composable
private fun Dots() {
    val t = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 10.dp)) {
        for (i in 0 until 3) {
            val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600, delayMillis = i * 150), RepeatMode.Reverse), label = "d$i")
            Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.size(8.dp).alpha(a)) {}
        }
    }
}

private fun seconds(ms: Long) = ((ms + 500) / 1000).coerceAtLeast(1)

private fun tokens(n: Long) = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1e6)
    n >= 10_000 -> "${n / 1000}k"
    n >= 1000 -> "%.1fk".format(n / 1e3)
    else -> n.toString()
}

@Composable
private fun RetryCard(retry: ResponseRetry) {
    var remaining by remember(retry) { mutableStateOf((retry.at - System.currentTimeMillis()).coerceAtLeast(0L)) }
    LaunchedEffect(retry) {
        while (remaining > 0L) {
            delay(1_000)
            remaining = (retry.at - System.currentTimeMillis()).coerceAtLeast(0L)
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            Column {
                Text(tr("Восстанавливаю ответ", "Reconnecting"), style = MaterialTheme.typography.titleSmall)
                val seconds = (remaining + 999) / 1_000
                Text(if (seconds > 0) tr("Попытка ${retry.attempt} через $seconds с", "Attempt ${retry.attempt} in ${seconds}s")
                    else tr("Попытка ${retry.attempt}…", "Attempt ${retry.attempt}…"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ConnectionCard(error: String?, continueAnswer: (() -> Unit)?) {
    var details by remember(error) { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Icon(Icons.Filled.WifiOff, null, Modifier.size(19.dp))
                Text(tr("Ответ прервался", "Response interrupted"), style = MaterialTheme.typography.titleMedium)
            }
            Text(tr("Соединение с провайдером оборвалось. Можно продолжить в этом чате.",
                "The provider connection closed. You can continue in this chat."),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (continueAnswer != null) Button(continueAnswer) { Text(tr("Продолжить ответ", "Continue response")) }
            if (error != null) {
                TextButton({ details = !details }) { Text(tr("Технические детали", "Technical details")) }
                AnimatedVisibility(details) {
                    SelectionContainer { Text(error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun ChangedFiles(files: List<String>, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(Icons.Filled.Description, null, Modifier.size(19.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Изменено файлов: ${files.size}", "Files changed: ${files.size}"), style = MaterialTheme.typography.titleSmall)
                Text(files.take(3).joinToString(" · ") { it.substringAfterLast('/') },
                    maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ErrorCard(e: String) {
    var details by remember(e) { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Error, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                Text(tr("Не удалось выполнить запрос", "Request failed"), style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(start = 10.dp))
            }
            Text(e.lineSequence().firstOrNull().orEmpty().take(180),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
            if (e.length > 180 || e.contains('\n')) {
                TextButton({ details = !details }) {
                    Text(if (details) tr("Скрыть детали", "Hide details") else tr("Показать детали", "Show details"))
                }
                AnimatedVisibility(details) {
                    SelectionContainer { Text(e, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun Thoughts(p: Part.Reasoning, live: Boolean) {
    var open by remember { mutableStateOf(false) }
    if (p.text.isBlank()) return
    WorkStage(tr("Анализ", "Analysis"), active = live) {
        TextButton({ open = !open }) {
            Text(if (open) tr("Скрыть подробности", "Hide details") else tr("Показать подробности", "Show details"))
        }
        AnimatedVisibility(open) {
            Text(p.text.trim(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
        }
    }
}

@Composable
private fun WorkStage(
    title: String, active: Boolean, failed: Boolean = false,
    content: @Composable () -> Unit,
) {
    val accent = when {
        failed -> MaterialTheme.colorScheme.error
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val markerColor by animateColorAsState(
        when {
            failed -> MaterialTheme.colorScheme.errorContainer
            active -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }, tween(220), label = "stage color",
    )
    val markerScale = animateFloatAsState(if (active) 1.12f else 1f, tween(220), label = "stage marker")
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(22.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.fillMaxHeight().width(2.dp).background(accent.copy(alpha = 0.35f)))
            Surface(Modifier.padding(top = 11.dp).size(20.dp).graphicsLayer {
                scaleX = markerScale.value
                scaleY = markerScale.value
            }, shape = CircleShape, color = markerColor) {
                Crossfade(active to failed, animationSpec = tween(160), label = "stage status") { (running, error) ->
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            running -> CircularProgressIndicator(Modifier.size(12.dp), color = accent, strokeWidth = 2.dp)
                            error -> Icon(Icons.Filled.Error, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onError)
                            else -> Icon(Icons.Filled.TaskAlt, null, Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).padding(bottom = 6.dp).graphitePanel().padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

/** What a tool did, in one line; the details open on tap. */
private fun summary(t: Part.Tool): String {
    val i = t.input
    val arg = i.str("command") ?: i.str("filePath")?.substringAfterLast('/') ?: i.str("path")?.substringAfterLast('/')
        ?: i.str("pattern") ?: i.str("url") ?: i.str("query") ?: i.str("description")
    return if (arg != null) "${t.name}: $arg" else t.name
}

@Composable
private fun ToolCard(t: Part.Tool) {
    var open by remember { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { open = !open }) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (t.status) {
                    "completed" -> Icon(Icons.Filled.TaskAlt, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    "error" -> Icon(Icons.Filled.Error, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    else -> CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                }
                Text(summary(t), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp).weight(1f))
                Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(open) {
                val body = listOfNotNull(t.input.toString(2).takeIf { t.input.length() > 0 }, t.error, t.output.ifBlank { null })
                    .joinToString("\n\n")
                Text(body.take(6000), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()))
            }
        }
    }
}

private fun isVerification(tool: Part.Tool): Boolean {
    val command = tool.input.str("command").orEmpty()
    return Regex("""(?i)(?:^|\s)(?:pytest|cargo test|go test|npm test|pnpm test|yarn test|lintDebug|testDebugUnitTest)(?=\s|$)""")
        .containsMatchIn(command)
}

@Composable
private fun ToolRun(tools: List<Part.Tool>) {
    if (tools.isEmpty()) return
    val failed = tools.any { it.status == "error" || it.status == "failed" }
    val active = tools.any { it.status != "completed" && it.status != "error" && it.status != "failed" }
    val title = when {
        tools.size > 1 -> tr("Действия · ${tools.size}", "Actions · ${tools.size}")
        isVerification(tools.first()) -> tr("Проверка", "Verification")
        else -> tr("Действие", "Action")
    }
    var expanded by remember { mutableStateOf(false) }
    WorkStage(title, active = active, failed = failed) {
        if (tools.size == 1) {
            ToolCard(tools.first())
        } else {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { expanded = !expanded }
                .padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(summary(tools.last()), Modifier.weight(1f), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null,
                    Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    tools.forEach { ToolCard(it) }
                }
            }
            if (!expanded && (active || failed)) {
                ToolCard(tools.lastOrNull { it.status == "error" || it.status == "failed" } ?: tools.last())
            }
        }
    }
}

@Composable
private fun Answer(m: Message, live: Boolean, last: Boolean, hideError: Boolean, again: () -> Unit, fork: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val text = m.parts.filterIsInstance<Part.Text>().joinToString("\n\n") { it.text }.trim()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
            Logo(27)
            Text("SbandCode", Modifier.padding(start = 9.dp), style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold)
            if (live) Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape,
                modifier = Modifier.padding(start = 8.dp).size(6.dp)) {}
        }
        m.parts.forEachIndexed { i, p ->
            when (p) {
                is Part.Reasoning -> Thoughts(p, live && i == m.parts.lastIndex)
                is Part.Text -> {
                    // some models write their thinking into the answer itself, between <think> tags
                    val t = p.text.trimStart()
                    if (t.startsWith("<think>")) {
                        val end = t.indexOf("</think>")
                        val thought = if (end < 0) t.removePrefix("<think>") else t.substring(7, end)
                        Thoughts(Part.Reasoning(thought, 0), live && end < 0)
                        val rest = if (end < 0) "" else t.substring(end + 8).trim()
                        if (rest.isNotEmpty()) SelectionContainer { Markdown(rest) }
                    } else if (p.text.isNotBlank()) SelectionContainer { Markdown(p.text.trim()) }
                }
                is Part.Tool -> if (i == 0 || m.parts[i - 1] !is Part.Tool) {
                    ToolRun(m.parts.drop(i).takeWhile { it is Part.Tool }.filterIsInstance<Part.Tool>())
                }
            }
        }
        if (live && m.parts.isEmpty()) Dots()
        if (!hideError) m.error?.let { ErrorCard(it) }
        if (!live && (text.isNotEmpty() || last || m.done)) Row(verticalAlignment = Alignment.CenterVertically) {
            val small = Modifier.size(48.dp)
            val tint = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            if (text.isNotEmpty()) IconButton({ clipboard.setText(AnnotatedString(text)) }, small, colors = tint) {
                Icon(Icons.Filled.ContentCopy, tr("Копировать", "Copy"), Modifier.size(18.dp))
            }
            if (last) IconButton(again, small, colors = tint) {
                Icon(Icons.Filled.Refresh, tr("Ответить заново", "Answer again"), Modifier.size(19.dp))
            }
            val info = listOfNotNull(m.model, if (m.tokensOut > 0) "${tokens(m.tokensIn)} → ${tokens(m.tokensOut)}" else null)
                .joinToString(" · ")
            Text(info, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Composer(
    brain: Brain,
    text: String,
    onText: (String) -> Unit,
    pictures: MutableList<String>,
    editing: Message?,
    cancelEdit: () -> Unit,
    running: Boolean,
    importing: Boolean,
    importProgress: Pair<Int, Int>,
    extras: Boolean,
    onExtras: (Boolean) -> Unit,
    openTemplates: () -> Unit,
    plan: (() -> Unit)?,
    onPick: (List<android.net.Uri>) -> Unit,
    onFiles: (List<android.net.Uri>) -> Unit,
    send: () -> Unit,
    stop: () -> Unit,
) {
    val model = brain.currentModel()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(24)) { onPick(it) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { onFiles(it) }
    val hasAttachments = editing?.files?.isNotEmpty() ?: pictures.isNotEmpty()
    val skillCommand = editing == null && brain.isSkillCommand(text)
    val canSend = !importing && (if (skillCommand) !brain.installingSkill
        else brain.ready && model != null && (text.isNotBlank() || hasAttachments))
    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 4.dp,
    ) {
        Column(Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
            editing?.let {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp)) {
                    Icon(Icons.Filled.Edit, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(tr("Изменение сообщения", "Editing a message"), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 6.dp).weight(1f))
                    IconButton(cancelEdit, Modifier.size(48.dp)) { Icon(Icons.Filled.Close, tr("Отмена", "Cancel"), Modifier.size(18.dp)) }
                }
            }
            if (importing || pictures.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (importing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(if (importing) tr("Добавляем · ${importProgress.first}/${importProgress.second}", "Adding · ${importProgress.first}/${importProgress.second}")
                    else tr("Вложения · ${pictures.size}", "Attachments · ${pictures.size}"),
                    Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (editing == null && pictures.isNotEmpty()) LazyRow(Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pictures.toList()) { p -> Box {
                    Attachment(p, 80)
                    IconButton(onClick = { pictures.remove(p) }, enabled = !importing,
                        modifier = Modifier.align(Alignment.TopEnd).size(48.dp)) {
                        Surface(color = Color.Black.copy(alpha = 0.7f), shape = CircleShape) {
                            Icon(Icons.Filled.Close, tr("Убрать вложение", "Remove attachment"), tint = Color.White,
                                modifier = Modifier.padding(5.dp).size(16.dp))
                        }
                    }
                } }
            }
            TextField(
                value = text, onValueChange = onText,
                placeholder = { Text(tr("Напишите сообщение…", "Write a message…"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant) },
                minLines = 1, maxLines = 6,
                leadingIcon = {
                    IconButton({ onExtras(true) }, enabled = !importing) { Icon(Icons.Filled.Add, tr("Вложения и параметры", "Attachments and options")) }
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (running) IconButton(stop) { Icon(Icons.Filled.Stop, tr("Остановить", "Stop")) }
                        if (canSend) IconButton(send, enabled = !running || editing == null) {
                            Icon(Icons.AutoMirrored.Filled.Send, tr("Отправить", "Send"), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (extras) ModalBottomSheet(
        onDismissRequest = { onExtras(false) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Добавить и настроить", "Add and configure"), style = MaterialTheme.typography.titleLarge)
                    Text(tr("Файлы, проект и режим ответа", "Files, project and response mode"),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton({ onExtras(false) }) { Icon(Icons.Filled.Close, tr("Закрыть", "Close")) }
            }
            if (editing == null) {
                val actions = listOfNotNull(
                    SheetAction(Icons.Filled.AttachFile, tr("Файлы", "Files")) {
                        onExtras(false); files.launch(arrayOf("*/*"))
                    },
                    SheetAction(Icons.Filled.AddPhotoAlternate, tr("Фото", "Photos"), enabled = model?.images == true) {
                        onExtras(false); pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    SheetAction(Icons.Filled.Description, tr("План", "Plan")) {
                        onExtras(false); brain.screens.add("planner")
                    },
                )
                Text(tr("ДЕЙСТВИЯ", "ACTIONS"), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.2.sp)
                for (pair in actions.chunked(2)) Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    for (action in pair) SheetActionCard(action, Modifier.weight(1f))
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                if (model?.images != true) Text(tr("Фото недоступно: выбранная модель не принимает изображения.", "Photos unavailable: this model does not accept images."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Папка проекта", "Project folder"), Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium)
                    FolderChip(brain)
                }
                ExpandableSection(tr("Другие действия", "More actions")) {
                    TextButton({ onExtras(false); openTemplates() }) { Text(tr("Шаблоны проекта", "Project templates")) }
                    if (plan != null) TextButton({ onExtras(false); plan() }) { Text(tr("План для этого сообщения", "Plan for this message")) }
                }
            }
            if (model != null) ResponseModes(brain, model, enabled = !running)
            if (model != null && brain.isLocal(model)) {
                Surface(onClick = { brain.setLocalTools(!brain.prefs.localTools) }, enabled = !running,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().alpha(if (running) 0.48f else 1f)) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Build, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(start = 11.dp)) {
                            Text(tr("Локальная модель", "Local model"), style = MaterialTheme.typography.labelLarge)
                            Text(if (brain.prefs.localTools) tr("Агент с инструментами", "Agent with tools")
                                else tr("Только чат", "Chat only"), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.Check, null, Modifier.size(18.dp),
                            tint = if (brain.prefs.localTools) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class SheetAction(val icon: ImageVector, val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

@Composable
private fun SheetActionCard(action: SheetAction, modifier: Modifier = Modifier) {
    Surface(onClick = action.onClick, enabled = action.enabled, color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp), modifier = modifier.heightIn(min = 76.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween) {
            Icon(action.icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Text(action.label, style = MaterialTheme.typography.labelLarge, maxLines = 2)
        }
    }
}

@Composable
private fun ModeChip(active: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = if (active) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(13.dp)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Psychology, null, Modifier.size(17.dp),
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(tr("Режим", "Mode"), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ResponseModes(brain: Brain, model: Model, enabled: Boolean) {
    val speed = brain.responseSpeed(model)
    val depth = brain.variantOf(model)
    val speeds = listOf(
        "normal" to tr("Обычный", "Normal"),
        "fast" to tr("Быстрый", "Fast"),
        "very_fast" to tr("Очень быстрый", "Very fast"),
    )
    val depths = listOf(
        "" to tr("Обычный", "Normal"),
        "medium" to tr("Средний", "Medium"),
        "high" to tr("Высокий", "High"),
        "xhigh" to tr("Очень высокий", "Very high"),
        "max" to "Max",
        "ultra" to "Ultra",
        "extreme" to "Extreme",
    )
    Text(tr("РЕЖИМ ОТВЕТА", "RESPONSE MODE"), style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.2.sp)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bolt, null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
                Text(tr("Скорость ответа", "Response speed"), Modifier.padding(start = 9.dp),
                    style = MaterialTheme.typography.titleSmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val available = brain.availableResponseSpeeds(model)
                for ((id, label) in speeds) ModeChoice(label, selected = speed == id,
                    enabled = enabled && id in available, modifier = Modifier.weight(1f),
                    onClick = { brain.setResponseSpeed(model, id) })
            }
            Text(tr("Ускорение выбирает более лёгкий режим рассуждения, если модель его поддерживает. Скорость зависит от провайдера.",
                "Acceleration uses lighter reasoning when the model supports it. Actual speed depends on the provider."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Psychology, null, Modifier.size(21.dp), tint = MaterialTheme.colorScheme.primary)
                Text(tr("Глубина анализа", "Reasoning depth"), Modifier.padding(start = 9.dp),
                    style = MaterialTheme.typography.titleSmall)
            }
            if (depth.isNotEmpty() && depths.none { it.first == depth }) Text(
                tr("Сейчас: ${thinkingLabel(depth)}", "Current: ${thinkingLabel(depth)}"),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            for (pair in depths.chunked(2)) {
                if (pair.size == 1) {
                    val (id, label) = pair.first()
                    ModeChoice(label, selected = depth == id,
                        enabled = enabled && (id.isEmpty() || id in model.variants),
                        modifier = Modifier.fillMaxWidth(), onClick = { brain.setVariant(model, id) })
                } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    for ((id, label) in pair) ModeChoice(label, selected = depth == id,
                        enabled = enabled && (id.isEmpty() || id in model.variants),
                        modifier = Modifier.weight(1f), onClick = { brain.setVariant(model, id) })
                }
            }
            Text(tr("Недоступные уровни не поддерживаются выбранной моделью.",
                "Unavailable levels are not supported by the selected model."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (speed != "normal") {
                val effective = brain.effectiveVariantOf(model)
                if (effective != depth) Text(tr("При этой скорости используется: ${thinkingLabel(effective)}",
                    "At this speed, the effective level is: ${thinkingLabel(effective)}"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ModeChoice(label: String, selected: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val background = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
    Surface(onClick = onClick, enabled = enabled, color = background,
        shape = RoundedCornerShape(12.dp), modifier = modifier.heightIn(min = 48.dp).alpha(if (enabled) 1f else 0.48f)) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text((if (selected) "✓ " else "") + label, style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            )
            if (!enabled) Text(tr("Недоступно для модели или во время ответа", "Unavailable for this model or while responding"),
                style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** opencode asking before a tool runs, or a question the model put as a form. */
@Composable
private fun Asks(brain: Brain) {
    val ask = brain.asks.firstOrNull { it.session == brain.open }
    if (ask != null) {
        var input by remember(ask.id) { mutableStateOf<JSONObject?>(null) }
        LaunchedEffect(ask.id) { input = runCatching { brain.permissionInput(ask) }.getOrNull() }
        val directory = ask.directory ?: input?.str("workdir") ?: input?.str("cwd") ?: brain.session(ask.session)?.directory
        val command = ask.command ?: input?.str("command")
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Filled.Build, null) },
            title = { Text(tr("Разрешить: ${ask.action}?", "Allow ${ask.action}?")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ask.message?.let { Text(it) }
                    directory?.let {
                        Text(tr("Рабочая папка: $it", "Working directory: $it"))
                    }
                    command?.let { Text(it, fontFamily = FontFamily.Monospace) }
                    for (r in ask.resources) Text(r, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = {
                TextButton({ brain.reply(ask, "once") }) { Text(tr("Разрешить один раз", "Allow once")) }
            },
            dismissButton = { TextButton({ brain.reply(ask, "reject") }) { Text(tr("Запретить", "Deny")) } },
        )
        return
    }
    val form = brain.forms.firstOrNull() ?: return
    FormDialog(form, onAnswer = { brain.answer(form, it) }, onCancel = { brain.dismiss(form) })
}
