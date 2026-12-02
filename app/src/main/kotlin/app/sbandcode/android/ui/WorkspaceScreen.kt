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
import app.sbandcode.android.Brain
import app.sbandcode.android.tr

private data class Destination(val route: String, val title: String, val icon: ImageVector, val color: Color)

@Composable
fun WorkspaceScreen(brain: Brain, back: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val destinations = listOf(
        Destination("planner", tr("План проекта", "Project plan"), Icons.Filled.AutoAwesome, Color(0xFFFFCF57)),
        Destination("profiles", tr("Проекты", "Projects"), Icons.Filled.Folder, Color(0xFF2BC5EE)),
        Destination("git", "Git", Icons.Filled.AccountTree, Color(0xFF83A5FF)),
        Destination("tools", tr("Скиллы и MCP", "Skills and MCP"), Icons.Filled.Extension, Color(0xFF5FD5C2)),
        Destination("preview", tr("Предпросмотр", "Preview"), Icons.Filled.Language, Color(0xFF57BEF9)),
        Destination("linux", "Linux", Icons.Filled.Terminal, Color(0xFFB88CFF)),
        Destination("custom-api", tr("Свои API", "Custom APIs"), Icons.Filled.Hub, Color(0xFFBA89FB)),
        Destination("settings", tr("Настроить", "Customize"), Icons.Filled.Tune, Color(0xFFBF89FF)),
    ) + if (brain.open != null) listOf(Destination("changes", tr("Изменения", "Changes"), Icons.Filled.Description, Color(0xFF86DBB1))) else emptyList()
    Page(tr("Ещё", "More"), back) { modifier ->
        Column(modifier.padding(horizontal = 16.dp)) {
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                items(destinations.filter { it.title.contains(query.trim(), true) }, key = { it.route }) { item ->
                    Surface(onClick = { brain.screens.add(item.route) }, shape = RoundedCornerShape(30.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 26.dp))
                            Icon(item.icon, null, Modifier.size(30.dp), tint = item.color)
                        }
                    }
                }
                if (destinations.none { it.title.contains(query.trim(), true) }) item(span = { GridItemSpan(2) }) {
                    Text(tr("Ничего не найдено", "No results"), Modifier.padding(24.dp))
                }
            }
            OutlinedTextField(query, { query = it }, placeholder = { Text(tr("Поиск", "Search")) }, singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) }, shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer))
        }
    }
}
