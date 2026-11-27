package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.WidgetDataCache
import com.example.model.TaskCategory
import com.example.util.DateUtils
import java.util.Calendar

class EventsWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(context))
        }
    }

    private fun buildRemoteViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_events)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            102,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.root, pendingIntent)

        val now = Calendar.getInstance()
        views.setTextViewText(
            R.id.month,
            DateUtils.formatMonthYearEs(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
        )

        val dayViewIds = intArrayOf(
            R.id.d0, R.id.d1, R.id.d2, R.id.d3, R.id.d4, R.id.d5, R.id.d6
        )
        val weekCells = DateUtils.currentWeekSundayToSaturdayDays()
        for (i in dayViewIds.indices) {
            val cell = weekCells[i]
            views.setTextViewText(dayViewIds[i], cell.dayNumber.toString())
            views.setInt(
                dayViewIds[i],
                "setBackgroundResource",
                if (cell.isToday) R.drawable.day_today else 0
            )
        }

        val tasks = WidgetDataCache.loadPendingTasks(context)
        views.removeAllViews(R.id.rows)
        if (tasks.isEmpty()) {
            views.setViewVisibility(R.id.empty, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.empty, View.GONE)
            tasks.take(4).forEach { task ->
                val row = RemoteViews(context.packageName, R.layout.widget_row)
                row.setTextViewText(R.id.t1, DateUtils.formatFriendlyDateEs(task.dueDate))
                row.setTextViewText(
                    R.id.t2,
                    task.dueTime.ifBlank { TaskCategory.fromRaw(task.category).labelEs }
                )
                row.setTextViewText(R.id.name, task.title)
                row.setTextViewText(R.id.room, task.subjectName)
                row.setViewVisibility(R.id.room, if (task.subjectName.isBlank()) View.GONE else View.VISIBLE)
                row.setInt(R.id.bar, "setBackgroundColor", DateUtils.parseColorInt(task.colorHex))
                views.addView(R.id.rows, row)
            }
        }
        return views
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, EventsWidget::class.java))
            if (ids.isNotEmpty()) {
                EventsWidget().onUpdate(context, manager, ids)
            }
        }
    }
}
