package app.sbandcode.android.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sbandcode.android.Brain
import app.sbandcode.android.R
import app.sbandcode.android.data.Session
import app.sbandcode.android.tr
import java.util.Calendar

@Composable
fun Logo(size: Int) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape((size * 0.24f).dp),
        modifier = Modifier.size(size.dp)) {
        // the drawable is the adaptive icon's 108 dp with the visible 72 in the middle
        Icon(painterResource(R.drawable.ic_launcher_foreground), null, tint = androidx.compose.ui.graphics.Color.Unspecified,
            modifier = Modifier.wrapContentSize(unbounded = true).requiredSize((size * 1.5f).dp))
    }
}

private fun fileName(s: Session): String {
    val title = s.title.replace(Regex("[\\\\/:*?\"<>|]"), " ").trim().take(60).ifEmpty { "chat" }
    return "$title.opencode.json"
}

private fun section(updated: Long): String {
    val day = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    return when {
        updated >= day -> tr("Сегодня", "Today")
        updated >= day - 86_400_000L -> tr("Вчера", "Yesterday")
        updated >= day - 7 * 86_400_000L -> tr("На этой неделе", "This week")
        else -> tr("Раньше", "Earlier")
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Drawer(brain: Brain, close: () -> Unit) {
    var renaming by remember { mutableStateOf<Session?>(null) }
    var deleting by remember { mutableStateOf<Session?>(null) }
    var exporting by remember { mutableStateOf<Session?>(null) }
    val scope = rememberCoroutineScope()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val chat = exporting ?: return@rememberLauncherForActivityResult
        exporting = null
        if (uri != null) scope.launch { runCatching { brain.exportSession(chat.id, uri) }.onFailure { brain.notice = it.message } }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { brain.importSession(uri); close() }
    }
    ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 420.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 22.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Logo(42)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("SbandCode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(tr("Ваши диалоги", "Your conversations"), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(close) { Icon(Icons.Filled.Close, tr("Закрыть историю", "Close history")) }
        }
        NavigationDrawerItem(label = { Text(tr("Главная", "Home"), style = MaterialTheme.typography.titleLarge) },
            icon = { Icon(Icons.Filled.Home, null) }, selected = false,
            onClick = { brain.screens.clear(); close() })
        NavigationDrawerItem(label = { Text(tr("Ещё", "More"), style = MaterialTheme.typography.titleLarge) },
            icon = { Icon(Icons.Filled.GridView, null) }, selected = false,
            onClick = { brain.screens.clear(); brain.screens.add("workspace"); close() })
        NavigationDrawerItem(label = { Text(tr("Настройки", "Settings"), style = MaterialTheme.typography.titleLarge) },
            icon = { Icon(Icons.Filled.Settings, null) }, selected = false,
            onClick = { brain.screens.clear(); brain.screens.add("settings"); close() })
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            Surface(onClick = { brain.openSession(null); close() },
                color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(30.dp),
                modifier = Modifier.weight(1f)) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimary)
                    Text(tr("Новый чат", "New chat"), Modifier.padding(start = 9.dp),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Surface(onClick = { brain.screens.add("search"); close() },
                color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.Search, tr("Поиск по чатам", "Search chats"),
                    Modifier.padding(12.dp).size(20.dp))
            }
        }
        Text(tr("ИСТОРИЯ", "HISTORY"), Modifier.padding(start = 28.dp, top = 24.dp, bottom = 4.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.2.sp)
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            var last = ""
            val list = brain.sessions.sortedByDescending { it.updated }
            for (chat in list) {
                val s = section(chat.updated)
                if (s != last) {
                    last = s
                    item(key = "s:$s") {
                        Text(s, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 6.dp))
                    }
                }
                item(key = chat.id) {
                    var menu by remember { mutableStateOf(false) }
                    val selected = chat.id == brain.open
                    Box {
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else androidx.compose.ui.graphics.Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).combinedClickable(
                                onClick = { brain.openSession(chat.id); close() },
                                onLongClick = { menu = true },
                            ),
                        ) {
                            Row(Modifier.padding(start = 11.dp, end = 5.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                    shape = RoundedCornerShape(3.dp), modifier = Modifier.size(width = 3.dp, height = 28.dp)) {}
                                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text(chat.title.ifEmpty { tr("Без названия", "Untitled") }, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                    chat.directory?.let {
                                        Text(brain.folderLabel(it), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (brain.busy[chat.id] == true) {
                                    Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.size(8.dp)) {}
                                }
                                IconButton({ menu = true }, Modifier.size(34.dp)) {
                                    Icon(Icons.Filled.MoreVert, tr("Действия с чатом", "Chat actions"), Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(text = { Text(tr("Переименовать", "Rename")) },
                                leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                onClick = { menu = false; renaming = chat })
                            DropdownMenuItem(text = { Text(tr("Выгрузить в файл", "Export to a file")) },
                                leadingIcon = { Icon(Icons.Filled.FileDownload, null) },
                                onClick = { menu = false; exporting = chat; save.launch(fileName(chat)) })
                            DropdownMenuItem(text = { Text(tr("Удалить", "Delete")) },
                                leadingIcon = { Icon(Icons.Filled.Delete, null) },
                                onClick = { menu = false; deleting = chat })
                        }
                    }
                }
            }
            if (list.isEmpty()) item {
                Text(tr("Здесь будут ваши чаты", "Your chats will be here"), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
            }
        }
        TextButton({ load.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)) {
            Icon(Icons.Filled.FileDownload, null, Modifier.size(17.dp))
            Text(tr("Импорт чата", "Import chat"), Modifier.padding(start = 8.dp))
        }
    }

    renaming?.let { chat ->
        var title by remember(chat.id) { mutableStateOf(chat.title) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(tr("Название чата", "Chat name")) },
            text = { OutlinedTextField(title, { title = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton({ brain.rename(chat, title); renaming = null }) { Text(tr("Сохранить", "Save")) } },
            dismissButton = { TextButton({ renaming = null }) { Text(tr("Отмена", "Cancel")) } },
        )
    }
    deleting?.let { chat ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(tr("Удалить чат?", "Delete the chat?")) },
            text = { Text(chat.title) },
            confirmButton = { TextButton({ brain.delete(chat); deleting = null }) { Text(tr("Удалить", "Delete")) } },
            dismissButton = { TextButton({ deleting = null }) { Text(tr("Отмена", "Cancel")) } },
        )
    }
}
