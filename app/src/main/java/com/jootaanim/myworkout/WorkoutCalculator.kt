package com.jootaanim.myworkout

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime

enum class Metric { WEIGHT, BODY_FAT, MUSCLE }

enum class GraphRange(val key: String) {
    M1("1m"), M3("3m"), M6("6m"), ALL("all");

    companion object {
        fun from(key: String?): GraphRange = entries.firstOrNull { it.key == key } ?: M1
    }
}

data class MetricPoint(val date: LocalDate, val value: Double)

data class MetricStats(
    val points: List<MetricPoint> = emptyList(),
    val change: Double? = null,
    val min: Double? = null,
    val max: Double? = null,
    val avg: Double? = null,
)

object WorkoutCalculator {

    /** 그 달에 운동 종목을 하나라도 기록한 날 수. */
    fun monthlyWorkoutDays(records: Map<LocalDate, DayRecord>, ym: YearMonth): Int =
        records.values.count { !it.isEmpty && it.hasWorkout && YearMonth.from(it.date) == ym }

    /** 그 달 종목별 기록 횟수(종목 하나 이상 기록한 날 기준). */
    fun monthlyTypeCounts(records: Map<LocalDate, DayRecord>, ym: YearMonth): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        records.values.filter { it.hasWorkout && YearMonth.from(it.date) == ym }
            .sortedBy { it.date }
            .forEach { rec -> rec.typeIds.forEach { id -> out[id] = (out.getOrDefault(id, 0)) + 1 } }
        return out
    }

    /** 기간 내 종목별 횟수 (많은 순, 같으면 id 순). */
    fun rangeTypeCounts(
        records: Map<LocalDate, DayRecord>,
        from: LocalDate?,
        to: LocalDate,
    ): List<Pair<String, Int>> {
        val counts = LinkedHashMap<String, Int>()
        records.values
            .filter { it.hasWorkout && it.date <= to && (from == null || it.date >= from) }
            .sortedBy { it.date }
            .forEach { rec -> rec.typeIds.forEach { id -> counts[id] = counts.getOrDefault(id, 0) + 1 } }
        return counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key to it.value }
    }

    /** 오늘(또는 오늘 운동이 없으면 어제)까지 이어진 연속 운동일. */
    fun streak(records: Map<LocalDate, DayRecord>, today: LocalDate): Int {
        fun hasWorkout(d: LocalDate) = records[d]?.hasWorkout == true
        var cursor = if (hasWorkout(today)) today else today.minusDays(1)
        var count = 0
        while (hasWorkout(cursor)) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    /** 기록 전체에서 가장 길었던 연속 운동일. */
    fun longestStreak(records: Map<LocalDate, DayRecord>): Int {
        val days = records.values.filter { it.hasWorkout }.map { it.date }.sorted()
        if (days.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until days.size) {
            run = if (days[i] == days[i - 1].plusDays(1)) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    /** 기간 필터의 시작일(포함). ALL 이면 null. */
    fun rangeStart(today: LocalDate, range: GraphRange): LocalDate? = when (range) {
        GraphRange.M1 -> today.minusMonths(1)
        GraphRange.M3 -> today.minusMonths(3)
        GraphRange.M6 -> today.minusMonths(6)
        GraphRange.ALL -> null
    }

    /** 기록에서 지표 값을 kg(몸무게·근력량) 또는 %(체지방률) 그대로 꺼낸다. */
    fun metricRaw(record: DayRecord, metric: Metric): Double? = when (metric) {
        Metric.WEIGHT -> record.weightKg
        Metric.BODY_FAT -> record.bodyFat
        Metric.MUSCLE -> record.muscleKg
    }

    /** 기간 내 지표 포인트. 표시 단위로 변환(usePounds 는 몸무게·근력량에만 적용). */
    fun metricPoints(
        records: Map<LocalDate, DayRecord>,
        metric: Metric,
        from: LocalDate?,
        to: LocalDate,
        usePounds: Boolean = false,
    ): List<MetricPoint> = records.values
        .asSequence()
        .filter { it.date <= to && (from == null || it.date >= from) }
        .mapNotNull { rec ->
            val raw = metricRaw(rec, metric) ?: return@mapNotNull null
            val v = if (usePounds && metric != Metric.BODY_FAT) Units.toDisplay(raw, true) else raw
            MetricPoint(rec.date, v)
        }
        .sortedBy { it.date }
        .toList()

    fun stats(points: List<MetricPoint>): MetricStats {
        if (points.isEmpty()) return MetricStats()
        val values = points.map { it.value }
        return MetricStats(
            points = points,
            change = if (values.size >= 2) values.last() - values.first() else null,
            min = values.minOrNull(),
            max = values.maxOrNull(),
            avg = values.average(),
        )
    }

    fun metricStats(
        records: Map<LocalDate, DayRecord>,
        metric: Metric,
        from: LocalDate?,
        to: LocalDate,
        usePounds: Boolean = false,
    ): MetricStats = stats(metricPoints(records, metric, from, to, usePounds))

    /**
     * 지금 이후로 가장 먼저 울릴 알림 시각.
     * days 는 DayOfWeek.value (1=월 … 7=일). days 가 비어 있으면 null.
     */
    fun nextAlarm(now: ZonedDateTime, hour: Int, minute: Int, days: Set<Int>): ZonedDateTime? {
        if (days.isEmpty()) return null
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        for (offset in 0..7) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val candidate = ZonedDateTime.of(date.atTime(h, m), now.zone)
            if (!candidate.isAfter(now)) continue
            if (candidate.dayOfWeek.value in days) return candidate
        }
        return null
    }

    fun dayOfWeekLabelIndex(isoDay: Int): Int = isoDay % 7 // 1=월 → 1 … 7=일 → 0 (일요일 시작 그리드 인덱스)
}

/** 그리드용 달력 계산 (일요일 시작). */
data class MonthGrid(val yearMonth: YearMonth, val cells: List<LocalDate?>) {
    val weekdayCount: Int get() = 7
}

fun buildMonthGrid(ym: YearMonth): MonthGrid {
    val first = ym.atDay(1)
    val leading = first.dayOfWeek.value % 7 // 일요일=0, 월요일=1 … 토요일=6
    val days = ym.lengthOfMonth()
    val cells = ArrayList<LocalDate?>()
    repeat(leading) { cells.add(null) }
    for (d in 1..days) cells.add(ym.atDay(d))
    while (cells.size % 7 != 0) cells.add(null)
    // 5주로 끝나는 달은 그대로 두고, 최소 5주 높이
    while (cells.size < 35) cells.add(null)
    return MonthGrid(ym, cells)
}

fun dayOfWeekFromIso(iso: Int): DayOfWeek = DayOfWeek.of(iso)
