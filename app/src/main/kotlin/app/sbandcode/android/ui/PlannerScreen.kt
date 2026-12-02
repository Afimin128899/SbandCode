package app.sbandcode.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.sbandcode.android.Brain
import app.sbandcode.android.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
fun PlannerScreen(brain: Brain, back: () -> Unit) {
    val directory = brain.folder()
    val context = LocalContext.current
    val storage = remember { context.getSharedPreferences("project-planner", 0) }
    val prefix = directory.absolutePath
    var idea by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:idea", "").orEmpty()) }
    var refinement by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:refinement", "").orEmpty()) }
    var result by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:result", "").orEmpty()) }
    var proposal by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:proposal", "").orEmpty()) }
    var questions by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:questions", "").orEmpty()) }
    var answers by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:answers", "").orEmpty()) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var mode by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf("create") }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    LaunchedEffect(idea, refinement, result, proposal, questions, answers) {
        storage.edit().putString("$prefix:idea", idea).putString("$prefix:refinement", refinement)
            .putString("$prefix:result", result).putString("$prefix:proposal", proposal)
            .putString("$prefix:questions", questions).putString("$prefix:answers", answers).apply()
    }
    fun generate(kind: String) {
        if (mode != null) return
        mode = kind; retry = kind; error = null
        val request = if (kind == "add") {
            "Suggest ONLY missing steps and clarifications for the following project plan. Return additions as markdown, " +
                "never replace or repeat the whole plan. User must approve before applying. Respond in user's language. " +
                "No execution.\nIdea: $idea\nCurrent plan:\n$result\nRequested changes:\n$refinement"
        } else {
            "Help design a project, not execute it. Return ONLY JSON with fields questions (array of up to 3 short questions) " +
                "and draft (markdown string with goal, milestones, concrete tasks, acceptance criteria). " +
                "If essential information is missing and no answers are given, ask questions and leave draft empty. " +
                "If answers are provided, produce the draft and mark remaining assumptions; no further interview. " +
                "Respond in user's language.\nIdea:\n$idea\nQuestions:\n$questions\nAnswers:\n$answers"
        }
        scope.launch {
            try {
                val response = brain.plan(directory, request)
                if (kind == "add") { proposal = response }
                else {
                    val json = JSONObject(response.substringAfter('{', "").let { "{" + it.substringBeforeLast('}') + "}" })
                    val list = json.optJSONArray("questions")
                    val draft = json.optString("draft").trim()
                    val nextQuestions = (0 until minOf(list?.length() ?: 0, 3)).mapNotNull { list?.optString(it)?.takeIf(String::isNotBlank) }
                    check(draft.isNotBlank() || nextQuestions.isNotEmpty()) { tr("Модель вернула пустой план. Повторите попытку.", "The model returned an empty plan. Retry.") }
                    if (draft.isNotBlank()) { result = draft; questions = ""; answers = "" }
                    else questions = nextQuestions.mapIndexed { i, q -> "${i + 1}. $q" }.joinToString("\n")
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: tr("Не удалось составить план", "Could not prepare plan") }
            finally { mode = null }
        }
    }
    val busy = mode != null
    val canGenerate = brain.ready && brain.currentModel() != null && idea.isNotBlank() && !busy
    Page(tr("План проекта", "Project plan"), back) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            WorkspaceIntro(tr("От идеи к плану", "From idea to plan"),
                tr("Опишите задачу. ИИ уточнит детали и поможет составить план. Выполнение не запускается.",
                    "Describe a task. AI clarifies details and helps draft a plan. It will not execute it."))
            Text(brain.folderLabel(directory.absolutePath), style = MaterialTheme.typography.labelMedium)
            MidnightTextField(idea, { idea = it }, label = { Text(tr("Идея и пожелания", "Idea and goals")) },
                minLines = 3, enabled = !busy, modifier = Modifier.fillMaxWidth())
            FilledTonalButton({
                idea = brain.messages.filter { it.role == "user" || it.role == "assistant" }
                    .takeLast(12).joinToString("\n\n") { "${it.role}: ${it.text}" }.takeLast(12000)
            }, enabled = !busy && brain.messages.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text(tr("Взять за основу текущий чат", "Use current chat")) }
            if (questions.isNotBlank()) {
                Text(questions, style = MaterialTheme.typography.bodyLarge)
                MidnightTextField(answers, { answers = it }, label = { Text(tr("Ответы на вопросы", "Your answers")) },
                    minLines = 3, enabled = !busy, modifier = Modifier.fillMaxWidth())
            }
            if (result.isBlank()) Button({ generate("create") }, enabled = canGenerate && (questions.isBlank() || answers.isNotBlank()), modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) tr("Составляем план…", "Drafting plan…") else tr("Составить", "Create plan"))
            }
            if (result.isNotBlank()) {
                if (editing) MidnightTextField(result, { result = it }, label = { Text(tr("План", "Plan")) },
                    minLines = 8, maxLines = 20, enabled = !busy, modifier = Modifier.fillMaxWidth())
                else androidx.compose.foundation.text.selection.SelectionContainer { Markdown(result) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton({ editing = !editing }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(if (editing) tr("Готово", "Done") else tr("Редактировать", "Edit")) }
                    FilledTonalButton({ clipboard.setText(AnnotatedString(result)) }, modifier = Modifier.weight(1f)) { Text(tr("Копировать", "Copy")) }
                }
                MidnightTextField(refinement, { refinement = it }, label = { Text(tr("Что дополнить?", "What should we add?")) },
                    minLines = 2, enabled = !busy, modifier = Modifier.fillMaxWidth())
                Button({ generate("add") }, enabled = canGenerate && proposal.isBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text(if (mode == "add") tr("Дополняем план…", "Refining plan…") else tr("Дополнить", "Refine"))
                }
            }
            if (proposal.isNotBlank()) Column(Modifier.graphitePanel().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Предложения ИИ · ещё не применены", "AI suggestions · not applied"), style = MaterialTheme.typography.titleMedium)
                Markdown(proposal)
                Button({ result = result + "\n\n" + proposal; proposal = ""; refinement = "" },
                    enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(tr("Подтвердить и добавить", "Confirm and append")) }
                TextButton({ proposal = "" }, enabled = !busy) { Text(tr("Отклонить", "Discard")) }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                FilledTonalButton({ generate(retry) }, enabled = canGenerate) { Text(tr("Повторить попытку", "Retry")) }
            }
            if (!brain.ready || brain.currentModel() == null) Text(tr("Подключите модель в настройках API", "Connect a model in API settings"))
        }
    }
}
