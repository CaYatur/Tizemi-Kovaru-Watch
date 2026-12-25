package com.cayadev.tizemikovaru

import java.util.Calendar

/** The few days a year on which the characters throw a party. Plain Kotlin, unit tested. */
enum class SpecialDay { NEW_YEAR_EVE, NEW_YEAR, MUSIC_DAY }

object SpecialDays {
    fun of(cal: Calendar): SpecialDay? = of(cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

    fun of(month: Int, day: Int): SpecialDay? = when (month * 100 + day) {
        1231 -> SpecialDay.NEW_YEAR_EVE
        101 -> SpecialDay.NEW_YEAR
        621 -> SpecialDay.MUSIC_DAY     // World Music Day
        else -> null
    }

    /** yyyyMMdd, used to celebrate each day only once. */
    fun dayKey(cal: Calendar): Int =
        cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)

    fun greeting(day: SpecialDay, year: Int, turkish: Boolean): String = when (day) {
        SpecialDay.NEW_YEAR_EVE -> if (turkish) "Yılın son günü! ♪" else "Last day of the year! ♪"
        SpecialDay.NEW_YEAR -> if (turkish) "Mutlu yıllar $year!" else "Happy New Year $year!"
        SpecialDay.MUSIC_DAY -> if (turkish) "Dünya Müzik Günü! ♪" else "World Music Day! ♪"
    }
}
