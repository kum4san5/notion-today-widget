package com.notionwidget.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakTest {
    private val today = LocalDate.of(2026, 3, 1)
    private fun days(vararg ago: Long) = ago.map { today.minusDays(it) }.toSet()

    @Test
    fun countsBackFromTodayOrYesterday() {
        assertEquals(0, streakDays(emptySet(), today))
        assertEquals(2, streakDays(days(0, 1), today))
        assertEquals(2, streakDays(days(1, 2), today))
        assertEquals(1, streakDays(days(0, 2, 3), today))
        assertEquals(0, streakDays(days(2), today))
    }
}
