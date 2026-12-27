package com.jootaanim.myworkout

import android.content.res.Resources
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 기기 언어(리소스 로케일)에 맞춘 날짜·요일 문구. 하드코딩된 한국어 없이 리소스 패턴만 쓴다. */
object DateLabels {
    fun locale(res: Resources): Locale = res.configuration.locales[0]

    private fun formatter(res: Resources, patternRes: Int): DateTimeFormatter =
        DateTimeFormatter.ofPattern(res.getString(patternRes), locale(res))

    fun fullDate(res: Resources, date: LocalDate): String =
        formatter(res, R.string.date_full_format).format(date)

    fun monthYear(res: Resources, ym: YearMonth): String =
        formatter(res, R.string.month_year_format).format(ym)

    fun shortDate(res: Resources, date: LocalDate): String =
        formatter(res, R.string.month_day_short_format).format(date)

    /** 1~12 월 이름 (현지어). */
    fun monthName(res: Resources, month: Int): String =
        DateTimeFormatter.ofPattern("MMMM", locale(res)).format(YearMonth.of(2000, month))

    /** 일요일 시작 인덱스(0=일 … 6=토). */
    private val WEEKDAY_RES = listOf(
        R.string.weekday_sun, R.string.weekday_mon, R.string.weekday_tue, R.string.weekday_wed,
        R.string.weekday_thu, R.string.weekday_fri, R.string.weekday_sat,
    )

    fun weekdayShort(res: Resources, sundayIndex: Int): String =
        res.getString(WEEKDAY_RES[((sundayIndex % 7) + 7) % 7])

    fun weekdayShortForIso(res: Resources, isoDay: Int): String = weekdayShort(res, isoDay % 7)
}
