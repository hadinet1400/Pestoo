package ir.pestoo.vault.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Jalali (Solar Hijri) date conversion.
 *
 * Android's ICU build does not expose a Persian calendar on every API level,
 * so the well-known arithmetic conversion is implemented here. It is exact for
 * the range this app will ever display (roughly 1900–2100) and is covered by
 * round-trip unit tests.
 */
data class JalaliDate(val year: Int, val month: Int, val day: Int)

object Jalali {

    private val GREGORIAN_DAYS_BEFORE_MONTH =
        intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    fun fromGregorian(gy: Int, gm: Int, gd: Int): JalaliDate {
        val leapAdjustedYear = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) +
            ((leapAdjustedYear + 3) / 4) -
            ((leapAdjustedYear + 99) / 100) +
            ((leapAdjustedYear + 399) / 400) +
            gd + GREGORIAN_DAYS_BEFORE_MONTH[gm - 1]

        var jy = -1595 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        return if (days < 186) {
            JalaliDate(jy, 1 + days / 31, 1 + days % 31)
        } else {
            JalaliDate(jy, 7 + (days - 186) / 30, 1 + (days - 186) % 30)
        }
    }

    fun toGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val shifted = jy + 1595
        var days = -355668 + (365 * shifted) + ((shifted / 33) * 8) +
            (((shifted % 33) + 3) / 4) + jd +
            (if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186)

        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * ((days - 1) / 36524)
            days = (days - 1) % 36524
            if (days >= 365) days += 1
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }

        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val monthLengths = intArrayOf(
            0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31,
        )
        var gm = 1
        while (gm <= 12 && gd > monthLengths[gm]) {
            gd -= monthLengths[gm]
            gm += 1
        }
        return Triple(gy, gm, gd)
    }

    fun daysInMonth(jy: Int, jm: Int): Int = when {
        jm <= 6 -> 31
        jm <= 11 -> 30
        else -> if (isLeapYear(jy)) 30 else 29
    }

    fun isLeapYear(jy: Int): Boolean {
        val (y1, m1, d1) = toGregorian(jy, 1, 1)
        val (y2, m2, d2) = toGregorian(jy + 1, 1, 1)
        val start = LocalDate.of(y1, m1, d1)
        val next = LocalDate.of(y2, m2, d2)
        return ChronoUnit.DAYS.between(start, next) == 366L
    }

    /** Column index of the first day of the month, where Saturday is 0. */
    fun monthStartWeekday(jy: Int, jm: Int): Int {
        val (gy, gm, gd) = toGregorian(jy, jm, 1)
        // LocalDate: Monday = 1 … Sunday = 7, so Saturday = 6 becomes 0.
        return (LocalDate.of(gy, gm, gd).dayOfWeek.value + 1) % 7
    }

    /** Today in the Jalali calendar. */
    fun today(): JalaliDate {
        val now = LocalDate.now()
        return fromGregorian(now.year, now.monthValue, now.dayOfMonth)
    }

    fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + delta
        return (total / 12) to (total % 12 + 1)
    }
}
