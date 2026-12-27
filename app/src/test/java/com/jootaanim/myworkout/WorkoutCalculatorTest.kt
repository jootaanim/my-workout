package com.jootaanim.myworkout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class WorkoutCalculatorTest {

    private val zone = ZoneId.of("Asia/Seoul")

    private fun rec(d: String, vararg types: String, memo: String = "", w: Double? = null, bf: Double? = null, m: Double? = null) =
        DayRecord(LocalDate.parse(d), types.toList(), memo, w, bf, m)

    private fun records(vararg r: DayRecord): Map<LocalDate, DayRecord> = r.associateBy { it.date }

    @Test
    fun monthlyWorkoutDays_andTypeCounts() {
        val data = records(
            rec("2026-12-01", "pilates"),
            rec("2026-12-02", "pilates", "running"),
            rec("2026-12-05", "running"),
            rec("2026-12-27", "weights"),
            rec("2026-11-30", "running"),
            // 몸무게만 있는 날은 '운동한 날'이 아니다
            rec("2026-12-10", w = 72.0),
        )
        val dec = YearMonth.of(2026, 12)
        assertEquals(4, WorkoutCalculator.monthlyWorkoutDays(data, dec))
        val counts = WorkoutCalculator.monthlyTypeCounts(data, dec)
        assertEquals(2, counts["pilates"])
        assertEquals(2, counts["running"])
        assertEquals(1, counts["weights"])
        assertEquals(1, WorkoutCalculator.monthlyWorkoutDays(data, YearMonth.of(2026, 11)))
        assertTrue(WorkoutCalculator.monthlyTypeCounts(data, YearMonth.of(2026, 11)) == mapOf("running" to 1))
    }

    @Test
    fun rangeTypeCounts_sortedByCountAndFilteredByDate() {
        val data = records(
            rec("2026-11-20", "running"),
            rec("2026-12-01", "running", "walking"),
            rec("2026-12-02", "running"),
            rec("2026-12-03", "walking"),
            rec("2026-12-04", "walking"),
            rec("2026-12-27", "tennis"),
        )
        val all = WorkoutCalculator.rangeTypeCounts(data, null, LocalDate.of(2026, 12, 27))
        assertEquals(listOf("running" to 3, "walking" to 3, "tennis" to 1), all)

        val from = LocalDate.of(2026, 12, 1)
        val dec = WorkoutCalculator.rangeTypeCounts(data, from, LocalDate.of(2026, 12, 27))
        assertEquals(2, dec.first { it.first == "running" }.second)
        assertEquals(3, dec.first { it.first == "walking" }.second)
        assertEquals(1, dec.first { it.first == "tennis" }.second)
    }

    @Test
    fun streak_endsTodayOrYesterday() {
        val data = records(
            rec("2026-12-25", "running"),
            rec("2026-12-26", "running"),
            rec("2026-12-27", "walking"),
            rec("2026-12-22", "walking"),
        )
        assertEquals(3, WorkoutCalculator.streak(data, LocalDate.of(2026, 12, 27)))
        // 오늘 아직 기록이 없어도 어제까지의 연속은 이어진다 (25·26·27 → 3일)
        assertEquals(3, WorkoutCalculator.streak(data, LocalDate.of(2026, 12, 28)))
        // 이틀 이상 쉬면 0
        assertEquals(0, WorkoutCalculator.streak(data, LocalDate.of(2026, 12, 30)))
        // 기록이 비어있으면 0
        assertEquals(0, WorkoutCalculator.streak(emptyMap(), LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun longestStreak_countsAnyWorkoutDay() {
        val data = records(
            rec("2026-12-01", "running"),
            rec("2026-12-02", "running"),
            rec("2026-12-03", "walking"),
            rec("2026-12-05", "weights"),
            rec("2026-12-06", "weights"),
            rec("2026-12-07", "weights"),
            rec("2026-12-08", "weights"),
        )
        assertEquals(4, WorkoutCalculator.longestStreak(data))
        assertEquals(0, WorkoutCalculator.longestStreak(emptyMap()))
    }

    @Test
    fun metricPoints_stats_andRangeStart() {
        val today = LocalDate.of(2026, 12, 27)
        val data = records(
            rec("2026-06-01", "running", w = 76.0, bf = 20.0, m = 31.0),
            rec("2026-11-20", "running", w = 74.0, bf = 19.5, m = 32.0),
            rec("2026-12-10", "running", w = 73.0, bf = 18.9, m = 32.4),
            rec("2026-12-27", "weights", w = 72.0, bf = 18.2, m = 33.0),
            rec("2026-12-26", "walking"), // 지표 없음
        )
        val m1 = WorkoutCalculator.metricStats(data, Metric.WEIGHT, WorkoutCalculator.rangeStart(today, GraphRange.M1), today)
        assertEquals(2, m1.points.size)
        assertEquals(LocalDate.of(2026, 12, 10), m1.points.first().date)
        assertEquals(-1.0, m1.change!!, 0.0001)
        assertEquals(72.0, m1.min!!, 0.0001)
        assertEquals(73.0, m1.max!!, 0.0001)
        assertEquals(72.5, m1.avg!!, 0.0001)

        val m3 = WorkoutCalculator.metricStats(data, Metric.WEIGHT, WorkoutCalculator.rangeStart(today, GraphRange.M3), today)
        assertEquals(3, m3.points.size) // 2026-11-20 포함, 06-01 제외
        assertEquals(-2.0, m3.change!!, 0.0001)

        val all = WorkoutCalculator.metricStats(data, Metric.BODY_FAT, null, today)
        assertEquals(4, all.points.size)
        assertEquals(-1.8, all.change!!, 0.0001)

        // 6개월 전(2026-06-27) 이후 → 06-01 기록은 제외
        val m6 = WorkoutCalculator.metricStats(data, Metric.MUSCLE, WorkoutCalculator.rangeStart(today, GraphRange.M6), today)
        assertEquals(3, m6.points.size)

        // 전체(ALL) → 06-01 포함 4개
        val allMuscle = WorkoutCalculator.metricStats(data, Metric.MUSCLE, WorkoutCalculator.rangeStart(today, GraphRange.ALL), today)
        assertEquals(4, allMuscle.points.size)

        // lb 변환은 몸무게·근력량에만 적용
        val lb = WorkoutCalculator.metricStats(data, Metric.WEIGHT, WorkoutCalculator.rangeStart(today, GraphRange.M1), today, usePounds = true)
        assertEquals(72.0 * Units.KG_TO_LB, lb.min!!, 0.01)
        val bfLb = WorkoutCalculator.metricStats(data, Metric.BODY_FAT, null, today, usePounds = true)
        assertEquals(18.2, bfLb.min!!, 0.0001)

        // 포인트 하나면 change 는 null
        val single = WorkoutCalculator.metricStats(records(rec("2026-12-27", "running", w = 72.0)), Metric.WEIGHT, null, today)
        assertNull(single.change)
        assertEquals(72.0, single.avg!!, 0.0001)
    }

    @Test
    fun nextAlarm_respectsTimeAndDayFilter() {
        val sundayNight = ZonedDateTime.of(LocalDateTime.of(2026, 12, 27, 21, 30), zone) // 일요일 밤
        // 매일 07:00 → 다음 날 월요일 07:00
        val daily = WorkoutCalculator.nextAlarm(sundayNight, 7, 0, setOf(1, 2, 3, 4, 5, 6, 7))!!
        assertEquals(LocalDateTime.of(2026, 12, 28, 7, 0), daily.toLocalDateTime())
        // 월·수·금만 → 월요일
        val mwf = WorkoutCalculator.nextAlarm(sundayNight, 7, 0, setOf(1, 3, 5))!!
        assertEquals(LocalDateTime.of(2026, 12, 28, 7, 0), mwf.toLocalDateTime())
        // 토요일만 → 1/2 토요일
        val sat = WorkoutCalculator.nextAlarm(sundayNight, 7, 0, setOf(6))!!
        assertEquals(LocalDateTime.of(2027, 1, 2, 7, 0), sat.toLocalDateTime())
        // 오늘(일요일) 07:00은 이미 지났으니 다음 주 일요일
        val sun = WorkoutCalculator.nextAlarm(sundayNight, 7, 0, setOf(7))!!
        assertEquals(LocalDateTime.of(2027, 1, 3, 7, 0), sun.toLocalDateTime())
        // 아직 안 지난 오늘 시각이면 오늘
        val later = WorkoutCalculator.nextAlarm(sundayNight, 22, 15, setOf(7))!!
        assertEquals(LocalDateTime.of(2026, 12, 27, 22, 15), later.toLocalDateTime())
        // 정확히 같은 시각은 '다음' 회차로
        val exactNow = ZonedDateTime.of(LocalDateTime.of(2026, 12, 27, 22, 15), zone)
        val after = WorkoutCalculator.nextAlarm(exactNow, 22, 15, setOf(7))!!
        assertEquals(LocalDateTime.of(2027, 1, 3, 22, 15), after.toLocalDateTime())
        // 요일이 비면 알림 없음
        assertNull(WorkoutCalculator.nextAlarm(sundayNight, 7, 0, emptySet()))
        // 자정 넘김: 화요일 00:05, 화요일만 → 다음 주 화요일
        val tue = ZonedDateTime.of(LocalDateTime.of(2026, 12, 29, 0, 5), zone)
        val tueNext = WorkoutCalculator.nextAlarm(tue, 0, 5, setOf(2))!!
        assertEquals(LocalDateTime.of(2027, 1, 5, 0, 5), tueNext.toLocalDateTime())
    }

    @Test
    fun monthGrid_startsSundayAndFillsWeeks() {
        val ym = YearMonth.of(2026, 12) // 12/1 = 화요일
        val grid = buildMonthGrid(ym)
        assertEquals(35, grid.cells.size)
        assertNull(grid.cells[0])
        assertNull(grid.cells[1])
        assertEquals(LocalDate.of(2026, 12, 1), grid.cells[2])
        assertEquals(LocalDate.of(2026, 12, 31), grid.cells[32])
        assertEquals(5, grid.cells.chunked(7).size)

        // 일요일 시작하는 달은 앞 빈칸이 없다
        val feb = buildMonthGrid(YearMonth.of(2026, 2)) // 2/1 = 일요일
        assertEquals(LocalDate.of(2026, 2, 1), feb.cells[0])
        assertTrue(feb.cells.size % 7 == 0)
        // 6주가 필요한 달 (2026-08: 8/1 토요일, 31일 → 6+31=37 → 42칸)
        val aug = buildMonthGrid(YearMonth.of(2026, 8))
        assertEquals(42, aug.cells.size)
    }

    @Test
    fun units_convertBothWays() {
        assertEquals(72.4, Units.toKg(Units.toDisplay(72.4, true), true), 1e-9)
        assertEquals(159.6, Units.toDisplay(72.4, true), 0.05)
        assertEquals("72", Units.format(72.0))
        assertEquals("72.4", Units.format(72.36))
        assertEquals("kg", Units.unitLabel(false))
        assertEquals("lb", Units.unitLabel(true))
    }
}
