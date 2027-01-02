package com.jootaanim.myworkout

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GoalUiTest {

    private val today = LocalDate.of(2026, 12, 27)

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = today
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun seed(data: WorkoutData) {
        WorkoutStore(ctx).save(data)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    private fun scrollTo(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.waitForIdle()
    }

    private fun click(tag: String) {
        scrollTo(tag)
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    private fun assertShown(tag: String) {
        scrollTo(tag)
        compose.onNodeWithTag(tag).assertIsDisplayed()
    }

    private fun rec(d: String, vararg types: String) = DayRecord(LocalDate.parse(d), types.toList())

    private fun sampleRecords(): Map<LocalDate, DayRecord> = listOf(
        rec("2026-12-01", "running"),
        rec("2026-12-03", "running", "pilates"),
        rec("2026-12-05", "running"),
        rec("2026-12-07", "walking"),
        rec("2026-12-09", "walking"),
        rec("2026-12-11", "walking"),
        rec("2026-10-02", "running"),   // 4분기
        rec("2026-11-10", "pilates"),   // 4분기
        rec("2026-02-14", "swimming"),  // 연도
    ).associateBy { it.date }

    private fun sampleSettings(): WorkoutSettings = WorkoutSettings(
        goals = mapOf(
            GoalUnit.MONTH to mapOf("running" to 12, "pilates" to 5, "walking" to 3),
            GoalUnit.QUARTER to mapOf("running" to 8, "pilates" to 4),
            GoalUnit.YEAR to mapOf("running" to 40, "swimming" to 2),
        ),
    )

    @Test
    fun goalTab_isFifthTab_andShowsEmptyState() {
        // 하단 탭 5개 — 달력·그래프·목표·인증샷·설정
        listOf("calendar", "graph", "goal", "share", "settings").forEach { assertShown("tab_$it") }
        compose.onNodeWithTag("tab_goal").assertTextContains("목표")

        click("tab_goal")
        assertShown("goal_screen")
        compose.onNodeWithTag("goal_title").assertTextContains("운동 목표")
        assertShown("goal_unit_month")
        assertShown("goal_unit_quarter")
        assertShown("goal_unit_year")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026 · 12월")
        // 목표가 없으면 달성률 대신 "—", 안내 문구, 운동별 목표 카드에는 빈 안내와 목표 설정 버튼만 (목표 없음 종목은 숨김)
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("—")
        assertShown("goal_empty_body")
        compose.onNodeWithTag("goal_total_done").assertTextContains("0회")
        compose.onNodeWithTag("goal_total_goal").assertTextContains("0회")
        assertShown("goal_achieved")
        assertShown("goal_by_type_empty")
        compose.onNodeWithTag("goal_by_type_empty").assertTextContains("아직 목표를 설정한 운동이 없어요")
        assertShown("btn_goal_set_empty")
        compose.onNodeWithTag("btn_goal_set_empty").assertTextContains("목표 설정")
        assertTrue("목표 없는 종목 행은 보이지 않는다", compose.onAllNodesWithTag("goal_row_running").fetchSemanticsNodes().isEmpty())
        assertTrue("목표 없는 종목 행은 보이지 않는다", compose.onAllNodesWithTag("goal_row_pilates").fetchSemanticsNodes().isEmpty())
        assertTrue("목표 없는 종목 행은 보이지 않는다", compose.onAllNodesWithTag("goal_row_weights").fetchSemanticsNodes().isEmpty())
        assertTrue("목표 없음 문구는 나오지 않는다", compose.onAllNodesWithText("목표 없음").fetchSemanticsNodes().isEmpty())
        assertShown("btn_goal_set")
    }

    @Test
    fun goalSetButton_sitsAtTop_withoutScrolling() {
        seed(WorkoutData(records = sampleRecords(), settings = sampleSettings()))
        click("tab_goal")
        // 화면을 스크롤하지 않은 첫 화면에서 바로 보인다
        compose.onNodeWithTag("btn_goal_set").assertIsDisplayed()
        compose.onNodeWithTag("btn_goal_set").assertTextContains("목표 설정")
        val btn = compose.onNodeWithTag("btn_goal_set").fetchSemanticsNode()
        val btnTop = btn.positionInRoot.y
        val btnBottom = btnTop + btn.size.height
        val unit = compose.onNodeWithTag("goal_unit_month").fetchSemanticsNode()
        val period = compose.onNodeWithTag("goal_period_label").fetchSemanticsNode()
        val summaryPercent = compose.onNodeWithTag("goal_overall_percent").fetchSemanticsNode()
        val summaryTile = compose.onNodeWithTag("goal_total_done").fetchSemanticsNode()
        val firstRow = compose.onNodeWithTag("goal_row_running").fetchSemanticsNode()
        // 기간 선택(월/분기/연)과 기간 이동 줄 아래, 전체 요약 카드 바로 위
        assertTrue("button below unit selector", btnTop >= unit.positionInRoot.y + unit.size.height)
        assertTrue("button below period row", btnTop >= period.positionInRoot.y + period.size.height)
        assertTrue("button above summary percent", btnBottom <= summaryPercent.positionInRoot.y)
        assertTrue("button above summary tiles", btnBottom <= summaryTile.positionInRoot.y)
        // 운동별 목록 카드(화면 아래쪽)가 아니라 상단에 있다
        assertTrue("button above by-type list", btnBottom <= firstRow.positionInRoot.y)
        assertTrue("button in first viewport", btnBottom <= compose.onNodeWithTag("content_host").fetchSemanticsNode().size.height)
        // 상단 버튼으로 바로 목표 설정 바텀시트를 연다
        compose.onNodeWithTag("btn_goal_set").performClick()
        compose.waitForIdle()
        assertShown("goal_setting_dialog")
    }

    @Test
    fun goalTab_monthShowsPerTypeProgressAndOverallSummary() {
        seed(WorkoutData(records = sampleRecords(), settings = sampleSettings()))
        click("tab_goal")

        // 러닝 3/12 = 25%, 9회 남음
        compose.onNodeWithTag("goal_count_running").assertTextContains("3 / 12회")
        compose.onNodeWithTag("goal_percent_running").assertTextContains("25%")
        compose.onNodeWithTag("goal_remaining_running").assertTextContains("9회 남음")
        // 필라테스 1/5 = 20%, 4회 남음
        compose.onNodeWithTag("goal_count_pilates").assertTextContains("1 / 5회")
        compose.onNodeWithTag("goal_remaining_pilates").assertTextContains("4회 남음")
        // 걷기 3/3 = 100% 달성 배지, 남은 횟수 대신 배지
        compose.onNodeWithTag("goal_count_walking").assertTextContains("3 / 3회")
        compose.onNodeWithTag("goal_badge_walking").assertTextContains("달성 ✓")
        compose.onNodeWithTag("goal_percent_walking").assertTextContains("100%")
        assertTrue(compose.onAllNodesWithTag("goal_remaining_walking").fetchSemanticsNodes().isEmpty())
        // 목표 없는 종목(웨이트)은 '운동별 목표' 목록에서 숨긴다
        assertTrue(compose.onAllNodesWithTag("goal_row_weights").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithTag("goal_row_swimming").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithTag("goal_by_type_empty").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("목표 없음").fetchSemanticsNodes().isEmpty())

        // 전체 요약: 목표 설정 종목만 합산 (3+1+3=7 / 12+5+3=20 = 35%, 1개 달성)
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("35%")
        compose.onNodeWithTag("goal_overall_counts").assertTextContains("7 / 20회")
        compose.onNodeWithTag("goal_total_done").assertTextContains("7회")
        compose.onNodeWithTag("goal_total_goal").assertTextContains("20회")
        compose.onNodeWithTag("goal_achieved").assertTextContains("1개")
        assertTrue(compose.onAllNodesWithTag("goal_empty_body").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun goalTab_quarterAndYearAggregateCountsIndependently() {
        seed(WorkoutData(records = sampleRecords(), settings = sampleSettings()))
        click("tab_goal")

        // 분기 (2026 Q4 = 10/1~12/31): 러닝 4/8, 필라테스 2/4 → 6/12 = 50%
        click("goal_unit_quarter")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026년 4분기")
        compose.onNodeWithTag("goal_count_running").assertTextContains("4 / 8회")
        compose.onNodeWithTag("goal_percent_running").assertTextContains("50%")
        compose.onNodeWithTag("goal_count_pilates").assertTextContains("2 / 4회")
        // 분기에 목표가 없는 걷기는 목록에서 숨긴다
        assertTrue(compose.onAllNodesWithTag("goal_row_walking").fetchSemanticsNodes().isEmpty())
        assertShown("goal_row_running")
        compose.onNodeWithTag("goal_count_running").assertTextContains("4 / 8회")
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("50%")
        compose.onNodeWithTag("goal_overall_counts").assertTextContains("6 / 12회")

        // 연 (2026 = 1/1~12/31): 수영 1/2, 러닝 4/40
        click("goal_unit_year")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026년")
        compose.onNodeWithTag("goal_count_swimming").assertTextContains("1 / 2회")
        compose.onNodeWithTag("goal_remaining_swimming").assertTextContains("1회 남음")
        compose.onNodeWithTag("goal_count_running").assertTextContains("4 / 40회")
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("12%") // 5/42 = 11.9% → 12%
        compose.onNodeWithTag("goal_overall_counts").assertTextContains("5 / 42회")
    }

    @Test
    fun goalTab_periodArrowsNavigateAndCurrentResets() {
        seed(WorkoutData(records = sampleRecords(), settings = sampleSettings()))
        click("tab_goal")

        // 월: 12월 → 11월(필라테스 1/5) → 10월 → 12월 → 2027년 1월 → 이번 기간
        click("goal_prev")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026 · 11월")
        compose.onNodeWithTag("goal_count_pilates").assertTextContains("1 / 5회")
        compose.onNodeWithTag("goal_count_running").assertTextContains("0 / 12회")
        click("goal_prev")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026 · 10월")
        compose.onNodeWithTag("goal_count_running").assertTextContains("1 / 12회")
        click("goal_next")
        click("goal_next")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026 · 12월")
        click("goal_next")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2027 · 1월")
        compose.onNodeWithTag("goal_count_running").assertTextContains("0 / 12회")
        click("goal_current")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026 · 12월")

        // 분기: Q4 → Q3 → 이번 기간
        click("goal_unit_quarter")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026년 4분기")
        click("goal_prev")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026년 3분기")
        compose.onNodeWithTag("goal_count_running").assertTextContains("0 / 8회")
        click("goal_next")
        click("goal_next")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2027년 1분기")
        click("goal_current")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026년 4분기")

        // 연: 2026 → 2025 → 이번 기간
        click("goal_unit_year")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026년")
        click("goal_prev")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2025년")
        compose.onNodeWithTag("goal_count_swimming").assertTextContains("0 / 2회")
        click("goal_current")
        compose.onNodeWithTag("goal_period_label").assertTextContains("2026년")
    }

    @Test
    fun goalSetting_savesEachUnitSeparatelyAndPersists() {
        seed(WorkoutData(records = sampleRecords()))
        click("tab_goal")
        // 목표가 없으니 전체 달성률 —
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("—")

        click("btn_goal_set")
        assertShown("goal_setting_dialog")
        compose.onNodeWithTag("goal_setting_title").assertTextContains("운동별 목표 횟수")
        // 처음에는 모두 0
        compose.onNodeWithTag("goal_input_running").assertTextContains("0")
        // 러닝 + 세 번 → 3, 필라테스 직접 입력 8, 걷기 − 는 0 아래로 내려가지 않는다
        click("goal_plus_running")
        click("goal_plus_running")
        click("goal_plus_running")
        compose.onNodeWithTag("goal_input_running").assertTextContains("3")
        click("goal_minus_walking")
        compose.onNodeWithTag("goal_input_walking").assertTextContains("0")
        compose.onNodeWithTag("goal_input_pilates").performTextReplacement("8")
        compose.waitForIdle()
        click("goal_setting_save")

        // 저장 후 시트 닫힘 + 월 목표만 저장
        assertTrue(compose.onAllNodesWithTag("goal_setting_dialog").fetchSemanticsNodes().isEmpty())
        val saved = WorkoutStore(ctx).load().settings
        assertEquals(mapOf("running" to 3, "pilates" to 8), saved.goals[GoalUnit.MONTH])
        assertNull(saved.goals[GoalUnit.QUARTER])
        compose.onNodeWithTag("goal_count_running").assertTextContains("3 / 3회")
        compose.onNodeWithTag("goal_badge_running").assertTextContains("달성 ✓")
        compose.onNodeWithTag("goal_count_pilates").assertTextContains("1 / 8회")
        // 3+1=4 / 3+8=11 → 36%
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("36%")

        // 분기 화면에선 아직 목표 없음 → 종목 행 없이 빈 안내
        click("goal_unit_quarter")
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("—")
        assertShown("goal_by_type_empty")
        assertTrue(compose.onAllNodesWithTag("goal_row_running").fetchSemanticsNodes().isEmpty())
        // 분기 러닝 36회를 따로 저장 → 월 목표는 그대로
        click("btn_goal_set")
        compose.onNodeWithTag("goal_input_running").performTextReplacement("36")
        compose.waitForIdle()
        click("goal_setting_save")
        val saved2 = WorkoutStore(ctx).load().settings
        assertEquals(mapOf("running" to 3, "pilates" to 8), saved2.goals[GoalUnit.MONTH])
        assertEquals(mapOf("running" to 36), saved2.goals[GoalUnit.QUARTER])
        compose.onNodeWithTag("goal_count_running").assertTextContains("4 / 36회")

        // 다시 열면 저장된 값이 채워져 있다
        click("btn_goal_set")
        compose.onNodeWithTag("goal_input_running").assertTextContains("36")
        compose.onNodeWithTag("goal_input_pilates").assertTextContains("0")
        click("goal_setting_cancel")
        assertTrue(compose.onAllNodesWithTag("goal_setting_dialog").fetchSemanticsNodes().isEmpty())

        // 액티비티를 다시 띄워도 유지
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        click("tab_goal")
        compose.onNodeWithTag("goal_count_running").assertTextContains("3 / 3회")
        click("goal_unit_quarter")
        compose.onNodeWithTag("goal_count_running").assertTextContains("4 / 36회")
    }

    @Test
    fun goalSetting_zeroRemovesGoal_andClampsTo999() {
        seed(
            WorkoutData(
                records = sampleRecords(),
                settings = WorkoutSettings(goals = mapOf(GoalUnit.MONTH to mapOf("running" to 1, "pilates" to 999))),
            )
        )
        click("tab_goal")
        compose.onNodeWithTag("goal_count_running").assertTextContains("3 / 1회")
        compose.onNodeWithTag("goal_badge_running").assertTextContains("달성 ✓")

        click("btn_goal_set")
        // 러닝 1 → − → 0 이 되면 저장 시 목표 삭제
        click("goal_minus_running")
        compose.onNodeWithTag("goal_input_running").assertTextContains("0")
        // 999 에서 + 는 그대로 999, 직접 1000 을 넣어도 세 자리까지만
        click("goal_plus_pilates")
        compose.onNodeWithTag("goal_input_pilates").assertTextContains("999")
        compose.onNodeWithTag("goal_input_walking").performTextReplacement("1234")
        compose.waitForIdle()
        compose.onNodeWithTag("goal_input_walking").assertTextContains("123")
        click("goal_setting_save")

        val saved = WorkoutStore(ctx).load().settings.goals[GoalUnit.MONTH]!!
        assertTrue(!saved.containsKey("running"))
        assertEquals(999, saved["pilates"])
        assertEquals(123, saved["walking"])
        assertTrue("목표를 지운 러닝은 목록에서 빠진다", compose.onAllNodesWithTag("goal_row_running").fetchSemanticsNodes().isEmpty())
        assertShown("goal_row_pilates")
        assertShown("goal_row_walking")
        // 남은 목표: 필라테스 1/999, 걷기 3/123 → 4/1122 = 0.36% → 0%
        compose.onNodeWithTag("goal_overall_counts").assertTextContains("4 / 1122회")
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("0%")

        // 모두 0 으로 저장하면 그 단위 목표가 사라진다
        click("btn_goal_set")
        compose.onNodeWithTag("goal_input_pilates").performTextReplacement("0")
        compose.onNodeWithTag("goal_input_walking").performTextReplacement("0")
        compose.waitForIdle()
        click("goal_setting_save")
        assertTrue(WorkoutStore(ctx).load().settings.goals.isEmpty())
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("—")
        assertShown("goal_empty_body")
        assertShown("goal_by_type_empty")
        assertShown("btn_goal_set_empty")
        assertTrue(compose.onAllNodesWithTag("goal_row_pilates").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun goalTab_includesCustomWorkoutType() {
        val custom = WorkoutType("c_1", "클라이밍", "🧗", 4, builtIn = false)
        seed(
            WorkoutData(
                records = mapOf(
                    LocalDate.of(2026, 12, 2) to DayRecord(LocalDate.of(2026, 12, 2), listOf("c_1")),
                    LocalDate.of(2026, 12, 4) to DayRecord(LocalDate.of(2026, 12, 4), listOf("c_1")),
                ),
                settings = WorkoutSettings(customTypes = listOf(custom)),
            )
        )
        click("tab_goal")
        assertShown("goal_by_type_empty")
        assertTrue("목표 없는 커스텀 종목은 숨김", compose.onAllNodesWithTag("goal_row_c_1").fetchSemanticsNodes().isEmpty())
        click("btn_goal_set")
        assertShown("goal_setting_row_c_1")
        compose.onNodeWithTag("goal_input_c_1").performTextReplacement("4")
        compose.waitForIdle()
        click("goal_setting_save")
        assertEquals(mapOf("c_1" to 4), WorkoutStore(ctx).load().settings.goals[GoalUnit.MONTH])
        assertShown("goal_row_c_1")
        compose.onNodeWithTag("goal_count_c_1").assertTextContains("2 / 4회")
        compose.onNodeWithTag("goal_percent_c_1").assertTextContains("50%")
        compose.onNodeWithTag("goal_remaining_c_1").assertTextContains("2회 남음")
        compose.onNodeWithTag("goal_overall_percent").assertTextContains("50%")
    }

    @Test
    fun goalTab_byTypeCard_showsOnlyWorkoutsWithGoals_andEmptyCardButtonOpensSetting() {
        // 목표가 없을 땐 빈 안내 + 목표 설정 버튼뿐, 버튼을 누르면 목표 설정 바텀시트가 열린다
        seed(WorkoutData(records = sampleRecords()))
        click("tab_goal")
        assertShown("goal_by_type_empty")
        assertShown("btn_goal_set_empty")
        compose.onNodeWithTag("goal_by_type_empty").assertTextContains("아직 목표를 설정한 운동이 없어요")
        compose.onAllNodesWithText("목표 없음").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_row_pullup").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_row_running").assertCountEquals(0)
        click("btn_goal_set_empty")
        assertShown("goal_setting_dialog")
        // 목표 설정 시트에는 목표가 없는 종목까지 전부 나와서 목표를 정할 수 있다
        assertShown("goal_setting_row_weights")
        assertShown("goal_setting_row_swimming")
        click("goal_setting_cancel")

        // 월 목표: 러닝 12 · 필라테스 5 · 걷기 3 → 이 세 종목만 행이 보인다
        seed(WorkoutData(records = sampleRecords(), settings = sampleSettings()))
        click("tab_goal")
        compose.onAllNodesWithTag("goal_by_type_empty").assertCountEquals(0)
        assertShown("btn_goal_set")
        assertShown("goal_row_running")
        assertShown("goal_row_pilates")
        assertShown("goal_row_walking")
        compose.onAllNodesWithTag("goal_row_pullup").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_row_weights").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_row_swimming").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_row_cycling").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_row_hiking").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_row_tennis").assertCountEquals(0)
        compose.onAllNodesWithText("목표 없음").assertCountEquals(0)
        // 목표 없는 종목은 '목표 없음' 행조차 없다
        compose.onAllNodesWithTag("goal_none_running").assertCountEquals(0)
        compose.onAllNodesWithTag("goal_none_weights").assertCountEquals(0)

        // 분기(러닝·필라테스)·연(러닝·수영)도 각각 목표가 있는 종목만
        click("goal_unit_quarter")
        assertShown("goal_row_running")
        assertShown("goal_row_pilates")
        compose.onAllNodesWithTag("goal_row_walking").assertCountEquals(0)
        click("goal_unit_year")
        assertShown("goal_row_running")
        assertShown("goal_row_swimming")
        compose.onAllNodesWithTag("goal_row_pilates").assertCountEquals(0)
    }
}
