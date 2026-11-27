package com.example

import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DateUtilsTest {

    @Test
    fun formatMinutes_formatsHoursAndMinutesWithLeadingZeros() {
        assertEquals("00:00", DateUtils.formatMinutes(0))
        assertEquals("08:05", DateUtils.formatMinutes(8 * 60 + 5))
        assertEquals("23:59", DateUtils.formatMinutes(23 * 60 + 59))
        assertEquals("24:00", DateUtils.formatMinutes(1440))
    }

    @Test
    fun calendarDayToIso_mapsMondayThroughSundayCorrectly() {
        assertEquals(1, DateUtils.calendarDayToIso(Calendar.MONDAY))
        assertEquals(5, DateUtils.calendarDayToIso(Calendar.FRIDAY))
        assertEquals(7, DateUtils.calendarDayToIso(Calendar.SUNDAY))
    }

    @Test
    fun buildMonthGrid_november2026_startsOnSundayWith30Days() {
        val cells = DateUtils.buildMonthGrid(2026, Calendar.NOVEMBER)
        val nonNullDays = cells.mapNotNull { it.dayOfMonth }
        assertEquals(30, nonNullDays.size)
        assertEquals(1, nonNullDays.first())
        assertEquals(30, nonNullDays.last())
        assertEquals(35, cells.size)
        assertEquals("2026-11-01", cells.first().isoDate)
    }

    @Test
    fun currentWeekSundayToSaturdayDays_alwaysHas7DaysAndOneToday() {
        val week = DateUtils.currentWeekSundayToSaturdayDays()
        assertEquals(7, week.size)
        assertEquals(1, week.count { it.isToday })
        assertTrue(week.all { it.dayNumber in 1..31 })
    }
}
