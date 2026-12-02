package app.sbandcode.android.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.sbandcode.android.Brain
import app.sbandcode.android.tr

@Composable
fun WorkspaceScreen(brain: Brain, back: () -> Unit) {
    Page(tr("Инструменты", "Tools"), back) { modifier ->
        Column(
            modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.fillMaxWidth().graphitePanel(RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(tr("РАБОЧАЯ ОБЛАСТЬ", "WORKSPACE"), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(tr("Ваш проект", "Your project"), style = MaterialTheme.typography.headlineSmall)
                Text(brain.folderLabel(brain.folder().absolutePath), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            ToolLink(brain, "planner", Icons.Outlined.Description, tr("План проекта", "Project plan"),
                tr("Придумать, дополнить и разбить на этапы", "Develop ideas, refine and create milestones"))
            ExpandableSection(tr("Код и Git", "Code and Git")) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolLink(brain, "git", Icons.Outlined.AccountTree, "Git",
                tr("История, ветки и отправка на GitHub", "History, branches and push to GitHub"))
            if (brain.open != null) ToolLink(brain, "changes", Icons.Outlined.Description,
                tr("Изменения в чате", "Chat changes"),
                tr("Просмотреть файлы и сравнить правки", "Review files and compare edits"))
            ToolLink(brain, "preview", Icons.Outlined.Language,
                tr("Предпросмотр", "Preview"),
                tr("Открыть сайт и консоль", "Open the site and console"))
            }
            }

            ToolLink(brain, "tools", Icons.Outlined.Code,
                tr("Скиллы и MCP", "Skills and MCP"),
                tr("Добавить навыки и подключить инструменты", "Add skills and connect tools"))
            ExpandableSection(tr("Дополнительно", "More tools")) {
                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToolLink(brain, "profiles", Icons.Outlined.FolderOpen,
                        tr("Профили проектов", "Project profiles"),
                        tr("Папки, модели и разрешения", "Folders, models and permissions"))
                    ToolLink(brain, "linux", Icons.Outlined.Terminal, "Linux",
                        if (brain.linux.installed) tr("Открыть терминал Alpine", "Open the Alpine terminal")
                        else tr("Установить среду Alpine", "Install the Alpine environment"))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WorkspaceLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 7.dp, top = 17.dp, bottom = 1.dp))
}

@Composable
private fun ToolLink(brain: Brain, route: String, icon: ImageVector, title: String, detail: String) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, tween(130), label = "tool press")
    Row(
        Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }
            .graphitePanel(RoundedCornerShape(19.dp))
            .clickable(interactionSource = interactions, indication = null) { brain.screens.add(route) }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(21.dp))
    }
}
