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
import com.example.util.DateUtils

class ScheduleWidget : AppWidgetProvider() {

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
        val views = RemoteViews(context.packageName, R.layout.widget_schedule)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            101,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.root, pendingIntent)

        val todayDay = DateUtils.todayIsoDayOfWeek()
        val blocks = WidgetDataCache.loadSchedulesForDay(context, todayDay)

        views.removeAllViews(R.id.rows)
        if (blocks.isEmpty()) {
            views.setViewVisibility(R.id.empty, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.empty, View.GONE)
            blocks.take(6).forEach { block ->
                val row = RemoteViews(context.packageName, R.layout.widget_row)
                row.setTextViewText(R.id.t1, DateUtils.formatMinutes(block.startMinutes.toInt()))
                row.setTextViewText(R.id.t2, DateUtils.formatMinutes(block.endMinutes.toInt()))
                row.setTextViewText(R.id.name, block.subjectName)
                row.setTextViewText(R.id.room, block.room)
                row.setViewVisibility(R.id.room, if (block.room.isBlank()) View.GONE else View.VISIBLE)
                row.setInt(R.id.bar, "setBackgroundColor", DateUtils.parseColorInt(block.colorHex))
                views.addView(R.id.rows, row)
            }
        }
        return views
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
            if (ids.isNotEmpty()) {
                ScheduleWidget().onUpdate(context, manager, ids)
            }
        }
    }
}
