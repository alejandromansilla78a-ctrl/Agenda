package com.example.util

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val spanishLocale = Locale("es", "ES")

    fun todayIsoDate(): String = formatCalendarIso(Calendar.getInstance())

    fun tomorrowIsoDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return formatCalendarIso(cal)
    }

    fun formatCalendarIso(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun parseIsoDate(isoDate: String): Calendar? {
        return try {
            val parts = isoDate.split("-")
            if (parts.size != 3) return null
            val year = parts[0].toInt()
            val month = parts[1].toInt() - 1
            val day = parts[2].toInt()
            Calendar.getInstance().apply {
                clear()
                set(year, month, day)
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Returns ISO day of week: 1 = Monday .. 7 = Sunday. */
    fun todayIsoDayOfWeek(): Int = calendarDayToIso(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))

    fun calendarDayToIso(calendarDay: Int): Int = when (calendarDay) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 1440)
        val h = clamped / 60
        val m = clamped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun dayOfWeekShortEs(isoDay: Int): String = when (isoDay) {
        1 -> "Lun"
        2 -> "Mar"
        3 -> "Mié"
        4 -> "Jue"
        5 -> "Vie"
        6 -> "Sáb"
        7 -> "Dom"
        else -> "Lun"
    }

    fun dayOfWeekFullEs(isoDay: Int): String = when (isoDay) {
        1 -> "Lunes"
        2 -> "Martes"
        3 -> "Miércoles"
        4 -> "Jueves"
        5 -> "Viernes"
        6 -> "Sábado"
        7 -> "Domingo"
        else -> "Lunes"
    }

    fun formatTodayHeroHeader(): String {
        val fmt = SimpleDateFormat("EEEE, d 'de' MMMM", spanishLocale)
        val raw = fmt.format(Date())
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
    }

    fun formatMonthYearEs(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", spanishLocale)
        val raw = fmt.format(cal.time)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
    }

    fun formatFriendlyDateEs(isoDate: String): String {
        val today = todayIsoDate()
        val tomorrow = tomorrowIsoDate()
        if (isoDate == today) return "Hoy"
        if (isoDate == tomorrow) return "Mañana"
        val cal = parseIsoDate(isoDate) ?: return isoDate
        val fmt = SimpleDateFormat("EEE, d MMM", spanishLocale)
        return fmt.format(cal.time).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString()
        }
    }

    data class WeekDayCell(
        val dayNumber: Int,
        val isToday: Boolean
    )

    /** Sunday-to-Saturday 7 cells for the Events home-screen widget. */
    fun currentWeekSundayToSaturdayDays(): List<WeekDayCell> {
        val todayCal = Calendar.getInstance()
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayDayOfYear = todayCal.get(Calendar.DAY_OF_YEAR)

        val cursor = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.SUNDAY
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        }
        return (0 until 7).map {
            val isToday = cursor.get(Calendar.YEAR) == todayYear &&
                cursor.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
            val cell = WeekDayCell(
                dayNumber = cursor.get(Calendar.DAY_OF_MONTH),
                isToday = isToday
            )
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            cell
        }
    }

    data class MonthGridCell(
        val isoDate: String?,
        val dayOfMonth: Int?,
        val isToday: Boolean
    )

    /** Sunday-first 6x7 (or 5x7) calendar grid cells for a given year & 0-based month. */
    fun buildMonthGrid(year: Int, monthZeroBased: Int): List<MonthGridCell> {
        val todayIso = todayIsoDate()
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1)
        }
        val firstDayOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7

        return (0 until totalCells).map { index ->
            val dayNum = index - firstDayOffset + 1
            if (dayNum < 1 || dayNum > daysInMonth) {
                MonthGridCell(isoDate = null, dayOfMonth = null, isToday = false)
            } else {
                val iso = String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayNum)
                MonthGridCell(isoDate = iso, dayOfMonth = dayNum, isToday = iso == todayIso)
            }
        }
    }

    fun parseColorHex(hex: String, fallback: Color = Color(0xFFDC2626)): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }

    fun parseColorInt(hex: String, fallback: Int = 0xFFDC2626.toInt()): Int {
        return try {
            android.graphics.Color.parseColor(hex)
        } catch (_: Exception) {
            fallback
        }
    }
}
