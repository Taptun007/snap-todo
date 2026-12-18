package com.example.todofromimage.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.todofromimage.MainActivity
import com.example.todofromimage.R
import com.example.todofromimage.TodoApp
import com.example.todofromimage.data.TodoEntity
import com.example.todofromimage.theme.Palette
import com.example.todofromimage.theme.Palettes
import com.example.todofromimage.util.scheduleLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val ACTION_TOGGLE_TASK = "com.example.todofromimage.action.TOGGLE_TASK"
private const val EXTRA_TASK_ID = "widget_task_id"

/** Classic RemoteViews widget so it shows up in every launcher's widget picker. */
open class BaseTodoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refreshAsync(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?
    ) {
        refreshAsync(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TASK) {
            val id = intent.getLongExtra(EXTRA_TASK_ID, -1L)
            if (id <= 0) return
            val result = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    (context.applicationContext as TodoApp).repo.toggleById(id)
                } finally {
                    result.finish()
                }
            }
        }
    }

    private fun refreshAsync(context: Context) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                renderAllWidgets(context)
            } finally {
                result.finish()
            }
        }
    }
}

class TodoWidgetProvider : BaseTodoWidgetProvider()

class TodoLockWidgetProvider : BaseTodoWidgetProvider()

/** Re-renders every placed widget from the DB + current theme. */
suspend fun renderAllWidgets(context: Context) {
    val app = context.applicationContext as TodoApp
    val palette = Palettes.byId(app.settings.current().themeId)
    val pending = app.repo.pendingAll()
    val manager = AppWidgetManager.getInstance(context)
    render(context, manager, TodoWidgetProvider::class.java, pending, palette, compact = false)
    render(context, manager, TodoLockWidgetProvider::class.java, pending, palette, compact = true)
}

private fun render(
    context: Context,
    manager: AppWidgetManager,
    providerClass: Class<*>,
    pending: List<TodoEntity>,
    palette: Palette,
    compact: Boolean
) {
    val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
    ids.forEach { widgetId ->
        val options = manager.getAppWidgetOptions(widgetId)
        val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            .takeIf { it > 0 } ?: if (compact) 110 else 250
        val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            .takeIf { it > 0 } ?: if (compact) 110 else 150
        val maxRows = if (compact) {
            ((heightDp - 24) / 42).coerceIn(1, 3)
        } else {
            ((heightDp - 56) / 44).coerceIn(1, 6)
        }
        val views = buildViews(context, widgetId, pending.take(maxRows), palette, compact, maxRows)
        manager.updateAppWidget(widgetId, views)
    }
}

private fun buildViews(
    context: Context,
    widgetId: Int,
    tasks: List<TodoEntity>,
    palette: Palette,
    compact: Boolean,
    maxRows: Int
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_todo)
    views.setInt(R.id.widget_bg, "setBackgroundColor", palette.bg.toArgb())
    views.setOnClickPendingIntent(R.id.widget_root, launchAppIntent(context, widgetId))

    views.setViewVisibility(R.id.widget_header, if (compact) View.GONE else View.VISIBLE)
    views.setTextColor(R.id.widget_title, palette.onBg.toArgb())
    views.setTextColor(R.id.widget_count, palette.onBg.copy(alpha = 0.55f).toArgb())
    views.setTextViewText(R.id.widget_count, "${tasks.size} left")

    views.removeAllViews(R.id.widget_rows)
    if (tasks.isEmpty()) {
        views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
        views.setTextColor(R.id.widget_empty, palette.onBg.copy(alpha = 0.6f).toArgb())
        return views
    }
    views.setViewVisibility(R.id.widget_empty, View.GONE)

    tasks.take(maxRows).forEach { task ->
        val row = RemoteViews(context.packageName, R.layout.widget_todo_row)
        row.setInt(R.id.row_root, "setBackgroundColor", palette.surface.toArgb())
        row.setTextViewText(R.id.row_title, task.title)
        row.setTextColor(
            R.id.row_title,
            (if (task.done) palette.onBg.copy(alpha = 0.45f) else palette.onBg).toArgb()
        )
        row.setTextViewText(R.id.row_emoji, task.emoji)

        row.setTextViewText(R.id.row_sub, scheduleLabel(task.date, task.time))
        row.setTextColor(R.id.row_sub, palette.onBg.copy(alpha = 0.5f).toArgb())
        row.setViewVisibility(R.id.row_sub, if (compact) View.GONE else View.VISIBLE)

        if (task.done) {
            row.setImageViewResource(R.id.row_check, R.drawable.widget_check_done)
            row.setInt(R.id.row_check, "setColorFilter", palette.primary.toArgb())
        } else {
            row.setImageViewResource(R.id.row_check, R.drawable.widget_check_empty)
            row.setInt(R.id.row_check, "setColorFilter", palette.onBg.copy(alpha = 0.4f).toArgb())
        }

        row.setOnClickPendingIntent(R.id.row_root, toggleIntent(context, task.id))
        views.addView(R.id.widget_rows, row)
    }
    return views
}

private fun toggleIntent(context: Context, taskId: Long): PendingIntent {
    val intent = Intent(context, TodoWidgetProvider::class.java).apply {
        action = ACTION_TOGGLE_TASK
        putExtra(EXTRA_TASK_ID, taskId)
    }
    return PendingIntent.getBroadcast(
        context,
        taskId.toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

private fun launchAppIntent(context: Context, widgetId: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return PendingIntent.getActivity(
        context,
        widgetId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}