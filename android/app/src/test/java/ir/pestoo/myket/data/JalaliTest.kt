package ir.pestoo.myket.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JalaliTest {

    @Test
    fun `known new year dates convert correctly`() {
        assertEquals(JalaliDate(1400, 1, 1), Jalali.fromGregorian(2021, 3, 21))
        assertEquals(JalaliDate(1403, 1, 1), Jalali.fromGregorian(2024, 3, 20))
    }

    @Test
    fun `conversion round-trips across two years of dates`() {
        var date = java.time.LocalDate.of(2024, 1, 1)
        val end = java.time.LocalDate.of(2026, 12, 31)
        while (date.isBefore(end)) {
            val j = Jalali.fromGregorian(date.year, date.monthValue, date.dayOfMonth)
            val (gy, gm, gd) = Jalali.toGregorian(j.year, j.month, j.day)
            assertEquals(date.toString(), gy, date.year)
            assertEquals(date.toString(), gm, date.monthValue)
            assertEquals(date.toString(), gd, date.dayOfMonth)
            date = date.plusDays(1)
        }
    }

    @Test
    fun `month lengths follow the jalali rule`() {
        for (month in 1..6) assertEquals(31, Jalali.daysInMonth(1404, month))
        for (month in 7..11) assertEquals(30, Jalali.daysInMonth(1404, month))
        assertTrue(Jalali.daysInMonth(1404, 12) in 29..30)
    }

    @Test
    fun `month shifting wraps across year boundaries`() {
        assertEquals(1403 to 12, Jalali.shiftMonth(1404, 1, -1))
        assertEquals(1405 to 1, Jalali.shiftMonth(1404, 12, 1))
    }

    @Test
    fun `weekday index is zero on saturday`() {
        // 1403/01/01 was Wednesday 2024-03-20; Saturday is column 0, so Wednesday is 4.
        assertEquals(4, Jalali.monthStartWeekday(1403, 1))
    }
}
