package com.jootaanim.myworkout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GoalCalculatorTest {

    private fun rec(d: String, vararg types: String) = DayRecord(LocalDate.parse(d), types.toList())

    private fun records(vararg r: DayRecord): Map<LocalDate, DayRecord> = r.associateBy { it.date }

    private fun types(vararg ids: String): List<WorkoutType> = ids.mapIndexed { i, id ->
        WorkoutType(id = id, name = id, emoji = "🏃", colorIndex = i % COLOR_PALETTE_SIZE, builtIn = true)
    }

    // ── 기간 경계 ──

    @Test
    fun periodRange_monthBoundaries() {
        val anchor = LocalDate.of(2026, 12, 27)
        assertEquals(LocalDate.of(2026, 12, 1), GoalCalculator.periodStart(GoalUnit.MONTH, anchor))
        assertEquals(LocalDate.of(2026, 12, 31), GoalCalculator.periodEnd(GoalUnit.MONTH, anchor))
        // 윤년 2월
        assertEquals(LocalDate.of(2028, 2, 29), GoalCalculator.periodEnd(GoalUnit.MONTH, LocalDate.of(2028, 2, 10)))
        assertEquals(LocalDate.of(2026, 2, 28), GoalCalculator.periodEnd(GoalUnit.MONTH, LocalDate.of(2026, 2, 10)))
    }

    @Test
    fun periodRange_quarterBoundaries() {
        // 12월은 Q4 (10/1~12/31)
        val q4 = LocalDate.of(2026, 12, 31)
        assertEquals(4, GoalCalculator.quarterOf(q4))
        assertEquals(LocalDate.of(2026, 10, 1), GoalCalculator.periodStart(GoalUnit.QUARTER, q4))
        assertEquals(LocalDate.of(2026, 12, 31), GoalCalculator.periodEnd(GoalUnit.QUARTER, q4))
        // 1월은 Q1 (1/1~3/31)
        val q1 = LocalDate.of(2026, 1, 1)
        assertEquals(1, GoalCalculator.quarterOf(q1))
        assertEquals(LocalDate.of(2026, 1, 1), GoalCalculator.periodStart(GoalUnit.QUARTER, q1))
        assertEquals(LocalDate.of(2026, 3, 31), GoalCalculator.periodEnd(GoalUnit.QUARTER, q1))
        // 5월은 Q2 (4/1~6/30), 7월은 Q3 (7/1~9/30)
        assertEquals(2, GoalCalculator.quarterOf(LocalDate.of(2026, 5, 15)))
        assertEquals(LocalDate.of(2026, 4, 1), GoalCalculator.periodStart(GoalUnit.QUARTER, LocalDate.of(2026, 5, 15)))
        assertEquals(LocalDate.of(2026, 6, 30), GoalCalculator.periodEnd(GoalUnit.QUARTER, LocalDate.of(2026, 5, 15)))
        assertEquals(3, GoalCalculator.quarterOf(LocalDate.of(2026, 8, 3)))
        assertEquals(LocalDate.of(2026, 7, 1), GoalCalculator.periodStart(GoalUnit.QUARTER, LocalDate.of(2026, 8, 3)))
        assertEquals(LocalDate.of(2026, 9, 30), GoalCalculator.periodEnd(GoalUnit.QUARTER, LocalDate.of(2026, 8, 3)))
    }

    @Test
    fun periodRange_yearBoundaries() {
        val anchor = LocalDate.of(2026, 7, 1)
        assertEquals(LocalDate.of(2026, 1, 1), GoalCalculator.periodStart(GoalUnit.YEAR, anchor))
        assertEquals(LocalDate.of(2026, 12, 31), GoalCalculator.periodEnd(GoalUnit.YEAR, anchor))
    }

    @Test
    fun shift_movesByUnitAndIsCurrentCheck() {
        val dec = LocalDate.of(2026, 12, 27)
        assertEquals(LocalDate.of(2027, 1, 1), GoalCalculator.shift(GoalUnit.MONTH, dec, 1))
        assertEquals(LocalDate.of(2026, 11, 1), GoalCalculator.shift(GoalUnit.MONTH, dec, -1))
        assertEquals(LocalDate.of(2027, 1, 1), GoalCalculator.shift(GoalUnit.QUARTER, dec, 1))
        assertEquals(LocalDate.of(2026, 7, 1), GoalCalculator.shift(GoalUnit.QUARTER, dec, -1))
        assertEquals(LocalDate.of(2027, 1, 1), GoalCalculator.shift(GoalUnit.YEAR, dec, 1))
        assertEquals(LocalDate.of(2025, 1, 1), GoalCalculator.shift(GoalUnit.YEAR, dec, -1))

        assertTrue(GoalCalculator.isCurrent(GoalUnit.MONTH, dec, LocalDate.of(2026, 12, 1)))
        assertFalse(GoalCalculator.isCurrent(GoalUnit.MONTH, dec, LocalDate.of(2026, 11, 30)))
        assertTrue(GoalCalculator.isCurrent(GoalUnit.QUARTER, LocalDate.of(2026, 10, 1), dec))
        assertFalse(GoalCalculator.isCurrent(GoalUnit.QUARTER, LocalDate.of(2026, 9, 30), dec))
        assertTrue(GoalCalculator.isCurrent(GoalUnit.YEAR, LocalDate.of(2026, 1, 2), dec))
    }

    // ── 기간 내 수행 횟수 집계 ──

    @Test
    fun countsInPeriod_monthExcludesOtherMonths() {
        val data = records(
            rec("2026-11-30", "running"),
            rec("2026-12-01", "running", "pilates"),
            rec("2026-12-05", "running"),
            rec("2026-12-27", "running", "walking"),
            rec("2027-01-01", "running"),
        )
        val dec = GoalCalculator.countsInPeriod(data, GoalUnit.MONTH, LocalDate.of(2026, 12, 15))
        assertEquals(3, dec["running"])
        assertEquals(1, dec["pilates"])
        assertEquals(1, dec["walking"])
        // 11월
        val nov = GoalCalculator.countsInPeriod(data, GoalUnit.MONTH, LocalDate.of(2026, 11, 2))
        assertEquals(mapOf("running" to 1), nov)
        // 기록 없는 달
        assertTrue(GoalCalculator.countsInPeriod(data, GoalUnit.MONTH, LocalDate.of(2026, 8, 1)).isEmpty())
    }

    @Test
    fun countsInPeriod_quarterAndYearCoverWholeRange() {
        val data = records(
            rec("2026-09-30", "running"),     // Q3 마지막 날 — Q4 아님
            rec("2026-10-01", "running"),     // Q4 첫날
            rec("2026-11-15", "pilates", "running"),
            rec("2026-12-31", "running", "weights"), // Q4 마지막 날
            rec("2027-01-01", "running"),     // Q1 — 2026 아님
            rec("2026-03-01", "swimming"),    // 2026 Q1 — 연도에는 포함
        )
        val q4 = GoalCalculator.countsInPeriod(data, GoalUnit.QUARTER, LocalDate.of(2026, 11, 3))
        assertEquals(3, q4["running"])
        assertEquals(1, q4["pilates"])
        assertEquals(1, q4["weights"])
        assertNull(q4["swimming"])

        val year = GoalCalculator.countsInPeriod(data, GoalUnit.YEAR, LocalDate.of(2026, 6, 1))
        assertEquals(4, year["running"]) // 9/30·10/1·11/15·12/31 (2027-01-01 제외)
        assertEquals(1, year["swimming"])
        assertEquals(1, year["weights"])
    }

    @Test
    fun countsInPeriod_ignoresBodyOnlyDaysAndCountsTypeOncePerDay() {
        val data = records(
            // 체성분만 있는 날은 운동 횟수 0
            DayRecord(LocalDate.parse("2026-12-02"), emptyList(), "", 72.0, 18.0, 33.0),
            rec("2026-12-03", "running"),
        )
        val dec = GoalCalculator.countsInPeriod(data, GoalUnit.MONTH, LocalDate.of(2026, 12, 1))
        assertEquals(mapOf("running" to 1), dec)
    }

    // ── 달성률 ──

    @Test
    fun percent_handlesZeroAndCapsAt100() {
        assertNull(GoalCalculator.percent(3, 0))      // 목표 0 → 달성률 없음
        assertNull(GoalCalculator.percent(0, -2))
        assertEquals(0, GoalCalculator.percent(0, 5))
        assertEquals(25, GoalCalculator.percent(3, 12))
        assertEquals(100, GoalCalculator.percent(12, 12))
        assertEquals(100, GoalCalculator.percent(15, 12)) // 초과 달성도 100%
        assertEquals(33, GoalCalculator.percent(1, 3))
        assertEquals(67, GoalCalculator.percent(2, 3))
    }

    @Test
    fun goalItem_flagsAndFraction() {
        val t = types("running").first()
        val done = GoalItem(t, done = 4, goal = 12)
        assertEquals(8, done.remaining)
        assertFalse(done.achieved)
        assertEquals(33, done.percent)
        assertEquals(4f / 12f, done.fraction, 0.0001f)

        val achieved = GoalItem(t, done = 12, goal = 12)
        assertTrue(achieved.achieved)
        assertEquals(0, achieved.remaining)
        assertEquals(1f, achieved.fraction, 0.0001f)

        val over = GoalItem(t, done = 20, goal = 12)
        assertTrue(over.achieved)
        assertEquals(0, over.remaining)
        assertEquals(1f, over.fraction, 0.0001f)
        assertEquals(100, over.percent)

        val none = GoalItem(t, done = 5, goal = 0)
        assertFalse(none.hasGoal)
        assertFalse(none.achieved)
        assertNull(none.percent)
        assertEquals(0f, none.fraction, 0.0001f)
        assertEquals(0, none.remaining)
    }

    // ── 목표 저장·수정 ──

    @Test
    fun withGoal_storesEachUnitIndependently() {
        var s = WorkoutSettings()
        s = GoalCalculator.withGoal(s, GoalUnit.MONTH, "running", 12)
        s = GoalCalculator.withGoal(s, GoalUnit.QUARTER, "running", 36)
        s = GoalCalculator.withGoal(s, GoalUnit.YEAR, "running", 150)
        s = GoalCalculator.withGoal(s, GoalUnit.MONTH, "pilates", 8)

        assertEquals(12, GoalCalculator.goalOf(s, GoalUnit.MONTH, "running"))
        assertEquals(36, GoalCalculator.goalOf(s, GoalUnit.QUARTER, "running"))
        assertEquals(150, GoalCalculator.goalOf(s, GoalUnit.YEAR, "running"))
        assertEquals(8, GoalCalculator.goalOf(s, GoalUnit.MONTH, "pilates"))
        assertEquals(0, GoalCalculator.goalOf(s, GoalUnit.QUARTER, "pilates"))
        assertEquals(mapOf("running" to 12, "pilates" to 8), s.goals[GoalUnit.MONTH])

        // 수정
        s = GoalCalculator.withGoal(s, GoalUnit.MONTH, "running", 20)
        assertEquals(20, GoalCalculator.goalOf(s, GoalUnit.MONTH, "running"))
        assertEquals(36, GoalCalculator.goalOf(s, GoalUnit.QUARTER, "running"))

        // 0 이면 그 종목만 삭제
        s = GoalCalculator.withGoal(s, GoalUnit.MONTH, "running", 0)
        assertEquals(0, GoalCalculator.goalOf(s, GoalUnit.MONTH, "running"))
        assertEquals(mapOf("pilates" to 8), s.goals[GoalUnit.MONTH])
        assertEquals(36, GoalCalculator.goalOf(s, GoalUnit.QUARTER, "running"))

        // 마지막 종목까지 0 이면 단위 키도 정리
        s = GoalCalculator.withGoal(s, GoalUnit.MONTH, "pilates", 0)
        assertNull(s.goals[GoalUnit.MONTH])
        assertTrue(s.goals.containsKey(GoalUnit.QUARTER))
    }

    @Test
    fun withGoal_clampsRange() {
        var s = WorkoutSettings()
        s = GoalCalculator.withGoal(s, GoalUnit.MONTH, "running", -5)
        assertTrue(s.goals.isEmpty())
        s = GoalCalculator.withGoal(s, GoalUnit.MONTH, "running", 5000)
        assertEquals(MAX_GOAL_COUNT, GoalCalculator.goalOf(s, GoalUnit.MONTH, "running"))
    }

    @Test
    fun withGoals_replacesUnitMapAndSanitizes() {
        var s = WorkoutSettings()
        s = GoalCalculator.withGoal(s, GoalUnit.QUARTER, "pilates", 20)
        s = GoalCalculator.withGoals(s, GoalUnit.MONTH, mapOf("running" to 12, "walking" to 0, "swimming" to -3, "cycling" to 2000))
        assertEquals(mapOf("running" to 12, "cycling" to MAX_GOAL_COUNT), s.goals[GoalUnit.MONTH])
        assertEquals(mapOf("pilates" to 20), s.goals[GoalUnit.QUARTER])
        // 빈 맵으로 저장하면 그 단위 목표만 사라진다
        s = GoalCalculator.withGoals(s, GoalUnit.MONTH, emptyMap())
        assertNull(s.goals[GoalUnit.MONTH])
        assertEquals(mapOf("pilates" to 20), s.goals[GoalUnit.QUARTER])
    }

    // ── 진행 현황 요약 ──

    @Test
    fun progress_perTypeAndOverallSummary() {
        val data = records(
            rec("2026-12-01", "running"),
            rec("2026-12-03", "running", "pilates"),
            rec("2026-12-05", "running"),
            rec("2026-12-07", "pilates"),
            rec("2026-12-09", "pilates"),
            rec("2026-12-11", "walking"),
            rec("2026-11-30", "running"), // 다른 달
        )
        var settings = WorkoutSettings()
        settings = GoalCalculator.withGoal(settings, GoalUnit.MONTH, "running", 4)   // 3/4 = 75%
        settings = GoalCalculator.withGoal(settings, GoalUnit.MONTH, "pilates", 3)   // 3/3 = 100% 달성
        settings = GoalCalculator.withGoal(settings, GoalUnit.MONTH, "walking", 0)   // 목표 없음

        val p = GoalCalculator.progress(data, settings, GoalUnit.MONTH, LocalDate.of(2026, 12, 27), types("running", "pilates", "walking"))
        assertEquals(3, p.items.size)
        assertEquals(3, p.items[0].done)
        assertEquals(4, p.items[0].goal)
        assertEquals(75, p.items[0].percent)
        assertEquals(1, p.items[0].remaining)
        assertFalse(p.items[0].achieved)

        assertTrue(p.items[1].achieved)
        assertEquals(0, p.items[1].remaining)

        assertFalse(p.items[2].hasGoal)
        assertEquals(1, p.items[2].done)
        assertNull(p.items[2].percent)

        // '운동별 목표' 카드에 보여 줄 목록은 목표가 설정된 종목만 (걷기는 제외)
        assertEquals(listOf("running", "pilates"), p.goalItems.map { it.type.id })
        assertTrue(p.goalItems.all { it.hasGoal })

        // 합계는 목표가 설정된 종목만 (running 3 + pilates 3 = 6 / 4 + 3 = 7)
        assertEquals(6, p.totalDone)
        assertEquals(7, p.totalGoal)
        assertEquals(2, p.goalCount)
        assertEquals(1, p.achievedCount)
        assertEquals(86, p.percent) // 6/7 = 85.7 → 86%
        assertFalse(p.allAchieved)
        assertTrue(p.hasGoals)
    }

    @Test
    fun progress_noGoals_hasNullPercent() {
        val data = records(rec("2026-12-01", "running"))
        val p = GoalCalculator.progress(data, WorkoutSettings(), GoalUnit.MONTH, LocalDate.of(2026, 12, 27), types("running", "pilates"))
        assertFalse(p.hasGoals)
        assertFalse(p.allAchieved)
        assertNull(p.percent)
        assertEquals(0, p.totalDone)
        assertEquals(0, p.totalGoal)
        assertEquals(0f, p.fraction, 0.0001f)
        // 목표가 없어도 종목별 수행 횟수는 그대로 센다
        assertEquals(1, p.items[0].done)
    }

    @Test
    fun progress_allAchieved_setsOverallBadgeFlag() {
        val data = records(
            rec("2026-10-05", "running"),
            rec("2026-12-05", "running"),
            rec("2026-12-06", "pilates"),
        )
        var settings = WorkoutSettings()
        settings = GoalCalculator.withGoal(settings, GoalUnit.QUARTER, "running", 2)
        settings = GoalCalculator.withGoal(settings, GoalUnit.QUARTER, "pilates", 1)
        val p = GoalCalculator.progress(data, settings, GoalUnit.QUARTER, LocalDate.of(2026, 12, 27), types("running", "pilates"))
        assertTrue(p.allAchieved)
        assertEquals(2, p.achievedCount)
        assertEquals(100, p.percent)
        assertEquals(1f, p.fraction, 0.0001f)
    }

    @Test
    fun progress_includesCustomTypesAndIgnoresHiddenTypes() {
        val data = records(
            rec("2026-12-01", "c_1"),
            rec("2026-12-02", "c_1", "running"),
            rec("2026-12-03", "pullup"),
        )
        var settings = WorkoutSettings()
        settings = settings.copy(
            customTypes = listOf(WorkoutType("c_1", "클라이밍", "🧗", 4, builtIn = false)),
            hiddenTypeIds = setOf("pullup"),
        )
        settings = GoalCalculator.withGoal(settings, GoalUnit.MONTH, "c_1", 4)
        // 숨긴 종목(pullup)에 목표가 있어도 화면 목록·합계에는 빠진다
        settings = GoalCalculator.withGoal(settings, GoalUnit.MONTH, "pullup", 10)

        val visible = types("running", "c_1") // visibleTypes 결과를 흉내
        val p = GoalCalculator.progress(data, settings, GoalUnit.MONTH, LocalDate.of(2026, 12, 27), visible)
        assertEquals(2, p.items.size)
        val custom = p.items.first { it.type.id == "c_1" }
        assertEquals(2, custom.done)
        assertEquals(4, custom.goal)
        assertEquals(50, custom.percent)
        assertEquals(2, p.totalDone)
        assertEquals(4, p.totalGoal)
    }
}
