package com.notionwidget.data

import java.time.LocalDate

/** Consecutive days with at least one done task, ending today (or yesterday if nothing is done yet today). */
fun streakDays(doneDays: Set<LocalDate>, today: LocalDate): Int {
    var day = if (today in doneDays) today else today.minusDays(1)
    var count = 0
    while (day in doneDays) {
        count++
        day = day.minusDays(1)
    }
    return count
}
