package com.example.data

import android.content.Context
import com.example.model.AgendaTask
import com.example.model.ScheduleBlock
import com.example.widgets.EventsWidget
import com.example.widgets.ScheduleWidget
import org.json.JSONArray
import org.json.JSONObject

object WidgetDataCache {
    private const val PREFS_NAME = "agenda_plus_widgets"
    private const val KEY_SCHEDULES = "schedules_json"
    private const val KEY_TASKS = "tasks_json"

    fun saveSchedules(context: Context, schedules: List<ScheduleBlock>) {
        val arr = JSONArray()
        schedules.forEach { block ->
            arr.put(
                JSONObject().apply {
                    put("subjectName", block.subjectName)
                    put("room", block.room)
                    put("dayOfWeek", block.dayOfWeek)
                    put("startMinutes", block.startMinutes)
                    put("endMinutes", block.endMinutes)
                    put("colorHex", block.colorHex)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SCHEDULES, arr.toString())
            .apply()
        ScheduleWidget.updateAll(context.applicationContext)
    }

    fun saveTasks(context: Context, tasks: List<AgendaTask>) {
        val arr = JSONArray()
        tasks.filter { !it.completed }
            .sortedWith(compareBy<AgendaTask> { it.dueDate }.thenBy { it.dueTime })
            .take(8)
            .forEach { task ->
                arr.put(
                    JSONObject().apply {
                        put("title", task.title)
                        put("subjectName", task.subjectName)
                        put("dueDate", task.dueDate)
                        put("dueTime", task.dueTime)
                        put("category", task.category)
                        put("colorHex", task.colorHex)
                    }
                )
            }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TASKS, arr.toString())
            .apply()
        EventsWidget.updateAll(context.applicationContext)
    }

    fun loadSchedulesForDay(context: Context, isoDayOfWeek: Int): List<ScheduleBlock> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<ScheduleBlock>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val day = obj.optLong("dayOfWeek", 1L)
                if (day.toInt() == isoDayOfWeek) {
                    result.add(
                        ScheduleBlock(
                            subjectName = obj.optString("subjectName", ""),
                            room = obj.optString("room", ""),
                            dayOfWeek = day,
                            startMinutes = obj.optLong("startMinutes", 480L),
                            endMinutes = obj.optLong("endMinutes", 570L),
                            colorHex = obj.optString("colorHex", "#DC2626")
                        )
                    )
                }
            }
            result.sortedBy { it.startMinutes }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun loadPendingTasks(context: Context): List<AgendaTask> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TASKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<AgendaTask>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    AgendaTask(
                        title = obj.optString("title", ""),
                        subjectName = obj.optString("subjectName", ""),
                        dueDate = obj.optString("dueDate", ""),
                        dueTime = obj.optString("dueTime", ""),
                        category = obj.optString("category", "TASK"),
                        colorHex = obj.optString("colorHex", "#DC2626")
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearAndRefreshWidgets(context: Context) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        ScheduleWidget.updateAll(appContext)
        EventsWidget.updateAll(appContext)
    }
}
