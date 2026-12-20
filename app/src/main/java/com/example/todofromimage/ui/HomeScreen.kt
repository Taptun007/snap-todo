package com.example.todofromimage.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.todofromimage.data.TodoEntity
import com.example.todofromimage.theme.Palette
import com.example.todofromimage.update.UpdateInfo
import com.example.todofromimage.util.scheduleLabel
import com.example.todofromimage.widget.TodoWidgetProvider

@Composable
fun HomeScreen(
    vm: TodoViewModel,
    palette: Palette,
    onAdd: () -> Unit,
    onSettings: () -> Unit
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val update = vm.update
    val context = LocalContext.current
    val pending = tasks.count { !it.done }
    val done = tasks.count { it.done }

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
            item {
                TopBar(
                    title = null,
                    palette = palette,
                    onSettings = onSettings,
                    onWidget = { requestPinWidget(context) }
                )
            }

            if (update != null) {
                item {
                    UpdateBanner(update, palette) { openUpdate(context, update.downloadUrl) }
                }
            }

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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("$pending to do", palette.primary, palette.onAccent, Modifier.weight(1f))
                    StatChip("$done done", palette.surface, palette.onBg, Modifier.weight(1f))
                }
            }

            item { SectionLabel("Your Tasks", palette) }

            if (tasks.isEmpty()) {
                item { EmptyState(palette, onAdd) }
            }

            items(tasks, key = { it.id }) { task ->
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
private fun StatChip(text: String, background: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = content, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                text = scheduleLabel(task.date, task.time),
                color = if (task.date != null || task.time != null) palette.secondary else palette.onBg.copy(alpha = 0.45f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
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

@Composable
private fun UpdateBanner(update: UpdateInfo, palette: Palette, onDownload: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceAlt)
            .clickable(onClick = onDownload)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            Icons.Rounded.Download,
            contentDescription = null,
            tint = palette.primary,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Update available: ${update.tag}",
                color = palette.onBg,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = "Tap to download the new APK",
                color = palette.onBg.copy(alpha = 0.55f),
                fontSize = 11.sp
            )
        }
    }
}

private fun openUpdate(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
        .onFailure { Toast.makeText(context, "Open this link: $url", Toast.LENGTH_LONG).show() }
}

/** Pins the widget straight to the home screen (Android 8+), or explains where to find it. */
private fun requestPinWidget(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    if (manager.isRequestPinAppWidgetSupported) {
        manager.requestPinAppWidget(ComponentName(context, TodoWidgetProvider::class.java), null, null)
    } else {
        Toast.makeText(
            context,
            "Long-press your home screen → Widgets → Snap Todo",
            Toast.LENGTH_LONG
        ).show()
    }
}