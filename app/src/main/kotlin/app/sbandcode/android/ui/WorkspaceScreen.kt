package app.sbandcode.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sbandcode.android.Brain
import app.sbandcode.android.tr

private data class Destination(val route: String, val title: String, val detail: String, val icon: ImageVector, val color: Color)

@Composable
fun WorkspaceScreen(brain: Brain, back: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val destinations = listOf(
        Destination("planner", tr("План проекта", "Project plan"), tr("Цель и этапы", "Goals and steps"), Icons.Filled.AutoAwesome, Color(0xFFFFC857)),
        Destination("profiles", tr("Проекты", "Projects"), tr("Папки и профили", "Folders and profiles"), Icons.Filled.Folder, Color(0xFF44C7E8)),
        Destination("git", "Git", tr("Ветки и коммиты", "Branches and commits"), Icons.Filled.AccountTree, Color(0xFF8DAAFF)),
        Destination("tools", tr("Скиллы и MCP", "Skills and MCP"), tr("Расширения агента", "Agent extensions"), Icons.Filled.Extension, Color(0xFF62D2BF)),
        Destination("preview", tr("Предпросмотр", "Preview"), tr("Проверить приложение", "Check the app"), Icons.Filled.Language, Color(0xFF57BEF9)),
        Destination("linux", "Linux", tr("Терминал и окружение", "Terminal and runtime"), Icons.Filled.Terminal, Color(0xFFBD9CFF)),
        Destination("custom-api", tr("Свои API", "Custom APIs"), tr("Ключи и модели", "Keys and models"), Icons.Filled.Hub, Color(0xFFC19AFF)),
        Destination("settings", tr("Настроить", "Customize"), tr("Приложение и данные", "App and data"), Icons.Filled.Tune, Color(0xFFC19AFF)),
    ) + if (brain.open != null) listOf(Destination("changes", tr("Изменения", "Changes"), tr("Diff текущего чата", "Current chat diff"), Icons.Filled.Description, Color(0xFF86DBB1))) else emptyList()
    Page(tr("Ещё", "More"), back) { modifier ->
        Column(modifier.padding(horizontal = 16.dp)) {
            Text(tr("РАБОЧЕЕ ПРОСТРАНСТВО", "WORKSPACE"), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.3.sp,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, bottom = 2.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(destinations.filter { it.title.contains(query.trim(), true) }, key = { it.route }) { item ->
                    Surface(onClick = { brain.screens.add(item.route) }, shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().height(138.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = item.color.copy(alpha = 0.14f), shape = RoundedCornerShape(14.dp), modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                    Icon(item.icon, null, Modifier.size(22.dp), tint = item.color)
                                }
                            }
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(item.detail, style = MaterialTheme.typography.labelSmall, maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (destinations.none { it.title.contains(query.trim(), true) }) item(span = { GridItemSpan(2) }) {
                    Text(tr("Ничего не найдено", "No results"), Modifier.padding(24.dp))
                }
            }
            MidnightTextField(query, { query = it }, placeholder = { Text(tr("Поиск", "Search")) }, singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) }, shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                colors = TextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer))
        }
    }
}
