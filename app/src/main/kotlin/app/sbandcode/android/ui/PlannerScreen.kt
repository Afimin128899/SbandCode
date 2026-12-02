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

@Composable
fun PlannerScreen(brain: Brain, back: () -> Unit) {
    val directory = brain.folder()
    val context = LocalContext.current
    val storage = remember { context.getSharedPreferences("project-planner", 0) }
    val prefix = directory.absolutePath
    var idea by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:idea", "").orEmpty()) }
    var refinement by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:refinement", "").orEmpty()) }
    var result by rememberSaveable(prefix) { mutableStateOf(storage.getString("$prefix:result", "").orEmpty()) }
    LaunchedEffect(idea, refinement, result) {
        storage.edit().putString("$prefix:idea", idea).putString("$prefix:refinement", refinement)
            .putString("$prefix:result", result).apply()
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    fun generate() {
        busy = true
        error = null
        val request = "Help the user design and expand a project plan. Respond in the language of their idea. " +
            "Develop the idea with concrete features, user flows, architecture, milestones, acceptance criteria and open questions. " +
            "Mark assumptions and suggestions clearly. Return the complete updated plan. Do not implement anything.\n\n" +
            "Idea:\n$idea\n\nCurrent plan:\n$result\n\nRequested additions:\n$refinement"
        scope.launch {
            try {
                result = brain.plan(directory, request)
                refinement = ""
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: tr("Не удалось подготовить план", "Could not prepare plan") }
            finally { busy = false }
        }
    }
    Page(tr("План проекта", "Project plan"), back) { modifier ->
        Column(modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            WorkspaceIntro(tr("От идеи к проекту", "From idea to project"),
                tr("Опишите задумку. Помощник предложит функции и этапы, а затем дополнит план по вашим уточнениям.",
                    "Describe your idea. The assistant suggests features and milestones, then refines the plan with your feedback."))
            Text(brain.folderLabel(directory.absolutePath), style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(idea, { idea = it }, label = { Text(tr("Идея и пожелания", "Idea and goals")) },
                minLines = 3, enabled = !busy, modifier = Modifier.fillMaxWidth())
            if (result.isNotBlank()) {
                OutlinedTextField(result, { result = it }, label = { Text(tr("Ваш план — можно редактировать", "Your plan — editable")) },
                    minLines = 8, maxLines = 20, enabled = !busy, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(refinement, { refinement = it }, label = { Text(tr("Что дополнить или изменить?", "What should change?")) },
                    placeholder = { Text(tr("Добавь авторизацию и разбей на этапы", "Add sign-in and break it into milestones")) },
                    minLines = 2, enabled = !busy, modifier = Modifier.fillMaxWidth())
            }
            Button({ generate() }, enabled = !busy && brain.ready && brain.currentModel() != null && idea.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) tr("Продумываю план…", "Planning…") else if (result.isBlank()) tr("Помоги составить план", "Help me plan")
                    else tr("Дополнить план", "Refine plan"))
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (result.isNotBlank()) TextButton({ clipboard.setText(AnnotatedString(result)) }) { Text(tr("Копировать план", "Copy plan")) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text(tr("Создание плана использует выбранную модель и её API. Файлы проекта не изменяются.",
                "Planning uses your selected model and API. Project files are not changed."), style = MaterialTheme.typography.bodySmall)
        }
    }
}
