package app.sbandcode.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.sbandcode.android.Brain
import app.sbandcode.android.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun GitHubScreen(brain: Brain, back: () -> Unit) {
    var login by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var token by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf<String?>(null) }
    val browser = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(brain.github) {
        login = brain.github.login()
        loading = false
    }

    fun update(action: suspend () -> Unit) {
        if (loading) return
        loading = true
        problem = null
        scope.launch {
            try {
                action()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                problem = failure.message ?: tr("Не удалось подключиться к GitHub", "Could not connect to GitHub")
            } finally {
                loading = false
            }
        }
    }

    Page("GitHub", back) { modifier ->
        Column(modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (login == null) Icons.Outlined.Link else Icons.Outlined.CheckCircle, null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
                Column(Modifier.padding(start = 14.dp)) {
                    Text(if (login == null) tr("Подключение", "Connection") else tr("Аккаунт подключён", "Account connected"),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(if (login == null) tr("Для отправки веток и работы с репозиториями", "For branches and repositories")
                        else tr("Вход сохранён на этом устройстве", "Signed in on this device"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(Modifier.fillMaxWidth().graphitePanel().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val account = login
                if (account == null) {
                    Text(tr("Войти один раз", "Sign in once"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("Создайте токен для своих репозиториев с разрешением Contents → Read and write. Он сохранится в защищённом хранилище телефона.",
                        "Create a token for your repositories with Contents → Read and write permission. It will be stored in the phone's secure storage."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    TextButton({
                        runCatching { browser.openUri("https://github.com/settings/personal-access-tokens/new?name=SbandCode&contents=write") }
                            .onFailure { problem = tr("Не удалось открыть браузер", "Could not open the browser") }
                    }) { Text(tr("Создать токен на GitHub", "Create token on GitHub")) }
                    OutlinedTextField(token, { token = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        enabled = !loading, label = { Text(tr("Токен GitHub", "GitHub token")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = PasswordVisualTransformation())
                    Button({ update { login = brain.github.signIn(token); token = "" } }, enabled = !loading && token.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()) {
                        if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(tr("Подключить GitHub", "Connect GitHub"))
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("@$account", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(tr("Отправляйте ветки в разделе Инструменты → Git.",
                        "Push branches in Tools → Git."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton({ update { brain.github.signOut(); login = null } }, enabled = !loading) {
                        Text(tr("Отключить аккаунт", "Disconnect account"))
                    }
                }
                problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
