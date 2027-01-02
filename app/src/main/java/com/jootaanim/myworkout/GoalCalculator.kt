package com.jootaanim.myworkout

import android.content.res.Resources
import java.time.LocalDate
import java.time.YearMonth

/** 운동별 목표 횟수의 상한(직접 입력·+ 버튼 모두 이 범위로 맞춘다). */
const val MAX_GOAL_COUNT = 999

/** 목표 단위의 리소스 라벨(월/분기/연). */
fun GoalUnit.labelRes(): Int = when (this) {
    GoalUnit.MONTH -> R.string.goal_unit_month
    GoalUnit.QUARTER -> R.string.goal_unit_quarter
    GoalUnit.YEAR -> R.string.goal_unit_year
}

/** 선택한 기간의 운동 종목 하나에 대한 진행 현황. */
data class GoalItem(
    val type: WorkoutType,
    val done: Int,
    val goal: Int,
) {
    val hasGoal: Boolean get() = goal > 0
    val achieved: Boolean get() = goal > 0 && done >= goal
    val remaining: Int get() = if (goal > 0) (goal - done).coerceAtLeast(0) else 0

    /** 0~100 달성률. 목표가 0 이면 null. */
    val percent: Int? get() = GoalCalculator.percent(done, goal)

    /** 진행률 바 채움 비율(0f~1f). 목표가 0 이면 0. */
    val fraction: Float get() = if (goal > 0) (done.toFloat() / goal.toFloat()).coerceIn(0f, 1f) else 0f
}

/** 선택한 기간의 전체 목표 요약. 합계는 목표가 설정된 종목만 더한다. */
data class GoalProgress(
    val items: List<GoalItem> = emptyList(),
    val totalDone: Int = 0,
    val totalGoal: Int = 0,
    val goalCount: Int = 0,
    val achievedCount: Int = 0,
) {
    val percent: Int? get() = GoalCalculator.percent(totalDone, totalGoal)
    val fraction: Float get() = if (totalGoal > 0) (totalDone.toFloat() / totalGoal.toFloat()).coerceIn(0f, 1f) else 0f
    val hasGoals: Boolean get() = goalCount > 0
    val allAchieved: Boolean get() = goalCount > 0 && achievedCount == goalCount

    /** 목표가 설정된 종목만 — 목표 탭의 '운동별 목표' 카드에 보여 줄 목록(`목표 없음` 종목은 숨긴다). */
    val goalItems: List<GoalItem> get() = items.filter { it.hasGoal }
}

/**
 * 목표 탭 계산 — 월/분기/연 기간 경계, 기간 내 종목별 수행 횟수, 목표 저장·달성률.
 * 모든 목표는 기기 내부(WorkoutSettings.goals)에만 저장한다.
 */
object GoalCalculator {

    /** anchor 가 속한 기간의 첫날. */
    fun periodStart(unit: GoalUnit, anchor: LocalDate): LocalDate = when (unit) {
        GoalUnit.MONTH -> anchor.withDayOfMonth(1)
        GoalUnit.QUARTER -> LocalDate.of(anchor.year, ((anchor.monthValue - 1) / 3) * 3 + 1, 1)
        GoalUnit.YEAR -> LocalDate.of(anchor.year, 1, 1)
    }

    /** anchor 가 속한 기간의 마지막 날(포함). */
    fun periodEnd(unit: GoalUnit, anchor: LocalDate): LocalDate = when (unit) {
        GoalUnit.MONTH -> periodStart(unit, anchor).plusMonths(1).minusDays(1)
        GoalUnit.QUARTER -> periodStart(unit, anchor).plusMonths(3).minusDays(1)
        GoalUnit.YEAR -> periodStart(unit, anchor).plusYears(1).minusDays(1)
    }

    /** 1~4 분기 번호. */
    fun quarterOf(date: LocalDate): Int = (date.monthValue - 1) / 3 + 1

    /** 단위만큼 앞(-)/뒤(+)로 옮긴 기간의 첫날. */
    fun shift(unit: GoalUnit, anchor: LocalDate, steps: Int): LocalDate {
        val start = periodStart(unit, anchor)
        return when (unit) {
            GoalUnit.MONTH -> start.plusMonths(steps.toLong())
            GoalUnit.QUARTER -> start.plusMonths(3L * steps)
            GoalUnit.YEAR -> start.plusYears(steps.toLong())
        }
    }

    /** anchor 가 today 와 같은 기간에 있는지. */
    fun isCurrent(unit: GoalUnit, anchor: LocalDate, today: LocalDate): Boolean =
        periodStart(unit, anchor) == periodStart(unit, today)

    /** 기간(월/분기/연)에 종목별 수행 횟수 — 운동 기록이 있는 날마다 종목 하나당 1회. */
    fun countsInPeriod(records: Map<LocalDate, DayRecord>, unit: GoalUnit, anchor: LocalDate): Map<String, Int> {
        val start = periodStart(unit, anchor)
        val end = periodEnd(unit, anchor)
        val out = LinkedHashMap<String, Int>()
        records.values
            .filter { it.hasWorkout && it.date >= start && it.date <= end }
            .sortedBy { it.date }
            .forEach { rec -> rec.typeIds.forEach { id -> out[id] = out.getOrDefault(id, 0) + 1 } }
        return out
    }

    /** 달성률(%) — 목표가 0 이하면 null, 100 을 넘지 않게 자른다. 반올림. */
    fun percent(done: Int, goal: Int): Int? {
        if (goal <= 0) return null
        val d = done.coerceAtLeast(0)
        return Math.round(d * 100.0 / goal).toInt().coerceIn(0, 100)
    }

    /** 설정된 목표 횟수(없으면 0). */
    fun goalOf(settings: WorkoutSettings, unit: GoalUnit, typeId: String): Int =
        settings.goals[unit]?.get(typeId) ?: 0

    /** 종목 목표를 바꾼 설정 복사본. count 가 0 이면 그 종목 목표를 지운다. */
    fun withGoal(settings: WorkoutSettings, unit: GoalUnit, typeId: String, count: Int): WorkoutSettings {
        val clamped = count.coerceIn(0, MAX_GOAL_COUNT)
        val unitMap = settings.goals[unit].orEmpty().toMutableMap()
        if (clamped == 0) unitMap.remove(typeId) else unitMap[typeId] = clamped
        val next = settings.goals.toMutableMap()
        if (unitMap.isEmpty()) next.remove(unit) else next[unit] = unitMap.toMap()
        return settings.copy(goals = next)
    }

    /** 단위 하나의 목표 맵을 설정 복사본에 통째로 반영한다. 빈 맵이면 그 단위 목표를 지운다. */
    fun withGoals(settings: WorkoutSettings, unit: GoalUnit, goals: Map<String, Int>): WorkoutSettings {
        val clean = sanitizeGoals(goals)
        val next = settings.goals.toMutableMap()
        if (clean.isEmpty()) next.remove(unit) else next[unit] = clean
        return settings.copy(goals = next)
    }

    /** 0 이하 제거·상한 적용. */
    fun sanitizeGoals(input: Map<String, Int>): Map<String, Int> =
        input.mapValues { it.value.coerceIn(0, MAX_GOAL_COUNT) }.filterValues { it > 0 }

    /** 종목별 진행 현황. visibleTypes 순서 그대로 items 를 만든다. */
    fun progress(
        records: Map<LocalDate, DayRecord>,
        settings: WorkoutSettings,
        unit: GoalUnit,
        anchor: LocalDate,
        visibleTypes: List<WorkoutType>,
    ): GoalProgress {
        val counts = countsInPeriod(records, unit, anchor)
        val goals = settings.goals[unit].orEmpty()
        val items = visibleTypes.map { type ->
            GoalItem(type = type, done = counts[type.id] ?: 0, goal = goals[type.id] ?: 0)
        }
        val withGoal = items.filter { it.hasGoal }
        return GoalProgress(
            items = items,
            totalDone = withGoal.sumOf { it.done },
            totalGoal = withGoal.sumOf { it.goal },
            goalCount = withGoal.size,
            achievedCount = withGoal.count { it.achieved },
        )
    }

    /** 화면에 보여 줄 기간 이름 — "2026 · 12월" / "2026년 4분기" / "2026년". */
    fun periodLabel(res: Resources, unit: GoalUnit, anchor: LocalDate): String = when (unit) {
        GoalUnit.MONTH -> DateLabels.monthYear(res, YearMonth.from(anchor))
        GoalUnit.QUARTER -> res.getString(R.string.goal_period_quarter_format, anchor.year, quarterOf(anchor))
        GoalUnit.YEAR -> res.getString(R.string.goal_period_year_format, anchor.year)
    }
}
