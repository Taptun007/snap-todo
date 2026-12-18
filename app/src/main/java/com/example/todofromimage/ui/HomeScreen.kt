package com.example.todofromimage.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todofromimage.data.TodoEntity
import com.example.todofromimage.theme.Palette

@Composable
fun HomeScreen(
    vm: TodoViewModel,
    palette: Palette,
    onAdd: () -> Unit,
    onSettings: () -> Unit
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf<Int?>(null) }

    val pending = tasks.filter { !it.done }
    val visible = tasks.filter { filter == null || it.priority == filter }

    Scaffold(
        containerColor = palette.bg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = palette.primary,
                contentColor = palette.onAccent
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add tasks from an image")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
        ) {
            item { TopBar(title = null, palette = palette, onSettings = onSettings) }

            item {
                Text(
                    text = "Every Day Your\nTask Plan",
                    color = palette.onBg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    lineHeight = 34.sp
                )
            }

            item {
                PriorityCards(
                    pending = pending,
                    palette = palette,
                    selected = filter,
                    onSelect = { filter = if (filter == it) null else it }
                )
            }

            item { SectionLabel("Today's Tasks", palette) }

            if (visible.isEmpty()) {
                item { EmptyState(palette, onAdd) }
            }

            items(visible, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    palette = palette,
                    onToggle = { vm.toggle(task) },
                    onDelete = { vm.delete(task) }
                )
            }
        }
    }
}

@Composable
private fun PriorityCards(
    pending: List<TodoEntity>,
    palette: Palette,
    selected: Int?,
    onSelect: (Int) -> Unit
) {
    fun count(priority: Int) = pending.count { it.priority == priority }

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PriorityCard(
            title = "First\nPriority",
            count = count(1),
            color = palette.primary,
            onAccent = palette.onAccent,
            selected = selected == 1,
            modifier = Modifier
                .weight(1f)
                .height(148.dp),
            onClick = { onSelect(1) }
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PriorityCard(
                title = "Second Priority",
                count = count(2),
                color = palette.secondary,
                onAccent = palette.onAccent,
                selected = selected == 2,
                modifier = Modifier.height(68.dp),
                onClick = { onSelect(2) }
            )
            PriorityCard(
                title = "Third Priority",
                count = count(3),
                color = palette.tertiary,
                onAccent = palette.onAccent,
                selected = selected == 3,
                modifier = Modifier.height(68.dp),
                onClick = { onSelect(3) }
            )
        }
    }
}

@Composable
private fun PriorityCard(
    title: String,
    count: Int,
    color: androidx.compose.ui.graphics.Color,
    onAccent: androidx.compose.ui.graphics.Color,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .then(
                if (selected) Modifier.border(2.dp, Color.White, RoundedCornerShape(20.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(onAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "≡", color = onAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Column {
            Text(
                text = title,
                color = onAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 17.sp
            )
            Text(
                text = "$count task${if (count == 1) "" else "s"}",
                color = onAccent.copy(alpha = 0.65f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun TaskRow(
    task: TodoEntity,
    palette: Palette,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EmojiTile(task.emoji, palette)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.time ?: "Anytime",
                color = palette.onBg.copy(alpha = 0.55f),
                fontSize = 11.sp
            )
            Text(
                text = task.title,
                color = if (task.done) palette.onBg.copy(alpha = 0.45f) else palette.onBg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                textDecoration = if (task.done) TextDecoration.LineThrough else null
            )
        }

        Checkbox(
            checked = task.done,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = palette.primary,
                uncheckedColor = palette.onBg.copy(alpha = 0.4f),
                checkmarkColor = palette.onAccent
            )
        )

        IconButton(onClick = onDelete) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Delete task",
                tint = palette.onBg.copy(alpha = 0.35f)
            )
        }
    }
}

@Composable
private fun EmptyState(palette: Palette, onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .clickable(onClick = onAdd)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Rounded.ImageSearch,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = "No tasks yet",
            color = palette.onBg,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
        Text(
            text = "Tap here or the + button, then pick a photo of a whiteboard, schedule, note or receipt.",
            color = palette.onBg.copy(alpha = 0.55f),
            fontSize = 12.sp
        )
    }
}