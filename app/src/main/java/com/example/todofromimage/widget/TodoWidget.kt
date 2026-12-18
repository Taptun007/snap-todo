package com.example.todofromimage.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.CheckboxDefaults
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.todofromimage.MainActivity
import com.example.todofromimage.TodoApp
import com.example.todofromimage.data.TodoEntity
import com.example.todofromimage.theme.Palette
import com.example.todofromimage.theme.Palettes

private val TaskIdKey = ActionParameters.Key<Long>("taskId")

class TodoWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as TodoApp
        val palette = Palettes.byId(app.settings.current().themeId)
        val tasks = app.repo.pending(limit = 6)
        provideContent { WidgetBody(tasks, palette, compact = false) }
    }
}

class TodoLockScreenWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as TodoApp
        val palette = Palettes.byId(app.settings.current().themeId)
        val tasks = app.repo.pending(limit = 3)
        provideContent { WidgetBody(tasks, palette, compact = true) }
    }
}

class TodoWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TodoWidget()
}

class TodoLockScreenWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TodoLockScreenWidget()
}

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TaskIdKey] ?: return
        (context.applicationContext as TodoApp).repo.toggleById(id)
    }
}

@Composable
private fun WidgetBody(tasks: List<TodoEntity>, palette: Palette, compact: Boolean) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(palette.bg))
            .cornerRadius(if (compact) 12.dp else 18.dp)
            .padding(if (compact) 10.dp else 14.dp)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        if (!compact) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today",
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = ColorProvider(palette.onBg),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "${tasks.size} left",
                    style = TextStyle(
                        color = ColorProvider(palette.onBg.copy(alpha = 0.55f)),
                        fontSize = 11.sp
                    )
                )
            }
            Spacer(GlanceModifier.height(8.dp))
        }

        if (tasks.isEmpty()) {
            Text(
                text = "No tasks yet.\nTap to add from an image.",
                style = TextStyle(
                    color = ColorProvider(palette.onBg.copy(alpha = 0.6f)),
                    fontSize = 12.sp
                )
            )
        } else {
            tasks.forEachIndexed { index, task ->
                WidgetRow(task, palette, compact)
                if (index != tasks.lastIndex) {
                    Spacer(GlanceModifier.height(if (compact) 4.dp else 6.dp))
                }
            }
        }
    }
}

@Composable
private fun WidgetRow(task: TodoEntity, palette: Palette, compact: Boolean) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(palette.surface))
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CheckBox(
            checked = task.done,
            onCheckedChange = actionRunCallback<ToggleTaskAction>(
                actionParametersOf(TaskIdKey to task.id)
            ),
            colors = CheckboxDefaults.colors(
                palette.primary,
                palette.onBg.copy(alpha = 0.4f)
            )
        )
        Column(
            modifier = GlanceModifier
                .defaultWeight()
                .padding(start = 6.dp)
        ) {
            Text(
                text = task.title,
                style = TextStyle(
                    color = ColorProvider(if (task.done) palette.onBg.copy(alpha = 0.45f) else palette.onBg),
                    fontSize = if (compact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            if (!compact) {
                Text(
                    text = task.time ?: "Anytime",
                    style = TextStyle(
                        color = ColorProvider(palette.onBg.copy(alpha = 0.5f)),
                        fontSize = 10.sp
                    )
                )
            }
        }
        Text(
            text = task.emoji,
            style = TextStyle(fontSize = if (compact) 14.sp else 16.sp)
        )
    }
}