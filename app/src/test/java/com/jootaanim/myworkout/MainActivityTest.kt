package com.jootaanim.myworkout

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {

    private val today = LocalDate.of(2026, 12, 27)

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = today
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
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

    @Test
    fun calendarTab_emptyState_showsMonthAndEmptySummary() {
        assertShown("calendar_screen")
        compose.onNodeWithTag("cal_month_label").assertTextContains("2026 · 12월")
        compose.onNodeWithTag("month_done_days").assertTextContains("0일 완료")
        assertShown("month_record_empty")
        // 탭 4개 라벨
        listOf("calendar", "graph", "share", "settings").forEach {
            assertShown("tab_$it")
        }
    }

    @Test
    fun addWorkoutViaSheet_thenMonthlySummaryUpdates() {
        click("day_2026-12-27")
        assertShown("date_sheet")
        compose.onNodeWithTag("sheet_date_title").assertTextContains("12월 27일 (일)")
        click("chip_running")
        click("chip_pilates")
        compose.onNodeWithTag("memo_input").performTextInput("아침 5km")
        compose.onNodeWithTag("weight_input").performTextInput("72.4")
        compose.onNodeWithTag("bodyfat_input").performTextInput("18.2")
        compose.onNodeWithTag("muscle_input").performTextInput("33.1")
        click("btn_save")

        val saved = WorkoutStore(ctx).load()
        val rec = saved.records[today]
        assertNotNull(rec)
        assertEquals(listOf("pilates", "running"), rec!!.typeIds)
        assertEquals("아침 5km", rec.memo)
        assertEquals(72.4, rec.weightKg!!, 0.001)
        assertEquals(18.2, rec.bodyFat!!, 0.001)
        assertEquals(33.1, rec.muscleKg!!, 0.001)

        compose.onNodeWithTag("month_done_days").assertTextContains("1일 완료")
        assertShown("summary_running")
        assertShown("summary_pilates")
        assertEquals(0, compose.onAllNodesWithTag("date_sheet").fetchSemanticsNodes().size)
    }

    @Test
    fun deleteRecordFromSheet() {
        seed(
            WorkoutData(
                records = mapOf(
                    LocalDate.of(2026, 12, 20) to DayRecord(LocalDate.of(2026, 12, 20), listOf("walking"), "산책"),
                )
            )
        )
        compose.onNodeWithTag("month_done_days").assertTextContains("1일 완료")
        click("day_2026-12-20")
        click("btn_delete")
        assertTrue(WorkoutStore(ctx).load().records.isEmpty())
        compose.onNodeWithTag("month_done_days").assertTextContains("0일 완료")
    }

    @Test
    fun monthNavigation_andTodayButton() {
        compose.onNodeWithTag("cal_month_label").assertTextContains("2026 · 12월")
        click("btn_prev_month")
        compose.onNodeWithTag("cal_month_label").assertTextContains("2026 · 11월")
        click("btn_next_month")
        click("btn_next_month")
        compose.onNodeWithTag("cal_month_label").assertTextContains("2027 · 1월")
        click("btn_today")
        compose.onNodeWithTag("cal_month_label").assertTextContains("2026 · 12월")
    }

    @Test
    fun shareFromSheet_opensShareTabWithThatDate() {
        seed(
            WorkoutData(
                records = mapOf(
                    LocalDate.of(2026, 12, 25) to DayRecord(LocalDate.of(2026, 12, 25), listOf("weights"), "가슴 day"),
                )
            )
        )
        click("day_2026-12-25")
        click("btn_sheet_share")
        assertShown("share_screen")
        compose.onNodeWithTag("share_date_label").assertTextContains("12월 25일 (금)")
        assertShown("share_preview")
    }

    @Test
    fun graphTab_metricAndRangeSwitch_emptyThenData() {
        click("tab_graph")
        assertShown("graph_screen")
        compose.onNodeWithTag("graph_empty_title").assertTextContains("아직 기록된 몸무게 데이터가 없어요")
        click("btn_go_record")
        assertShown("calendar_screen")

        seed(
            WorkoutData(
                records = mapOf(
                    LocalDate.of(2026, 11, 20) to DayRecord(LocalDate.of(2026, 11, 20), listOf("running"), weightKg = 74.0, bodyFat = 19.5, muscleKg = 32.0),
                    LocalDate.of(2026, 12, 10) to DayRecord(LocalDate.of(2026, 12, 10), listOf("running"), weightKg = 73.0, bodyFat = 18.9, muscleKg = 32.4),
                    LocalDate.of(2026, 12, 27) to DayRecord(LocalDate.of(2026, 12, 27), listOf("weights"), weightKg = 72.0, bodyFat = 18.2, muscleKg = 33.0),
                )
            )
        )
        click("tab_graph")
        assertShown("graph_chart")
        compose.onNodeWithTag("graph_change").assertTextContains("-1 kg")
        compose.onNodeWithTag("graph_stat_min").assertTextContains("72 kg")
        compose.onNodeWithTag("graph_stat_max").assertTextContains("73 kg")
        assertShown("graph_count_running")
        assertShown("graph_count_weights")

        click("metric_bodyfat")
        compose.onNodeWithTag("graph_change").assertTextContains("-0.7 %")
        click("metric_muscle")
        compose.onNodeWithTag("graph_change").assertTextContains("+0.6 kg")
        // 1개월 범위에는 11/20 기록이 빠진다 (11/27 이후만)
        click("range_3m")
        compose.onNodeWithTag("graph_change").assertTextContains("+1 kg")
    }

    @Test
    fun shareTab_templateAndToggleSettingsPersist() {
        click("tab_share")
        assertShown("share_screen")
        click("toggle_body")
        click("ratio_story")
        click("template_polaroid")
        val s = WorkoutStore(ctx).load().settings
        assertTrue(s.shareShowBody)
        assertEquals("story", s.shareRatio)
        assertEquals("polaroid", s.shareTemplate)
        click("toggle_body")
        click("template_badge")
        val s2 = WorkoutStore(ctx).load().settings
        assertTrue(!s2.shareShowBody)
        assertEquals("badge", s2.shareTemplate)
        // 날짜 이동
        compose.onNodeWithTag("share_date_label").assertTextContains("12월 27일 (일)")
        click("share_prev_day")
        compose.onNodeWithTag("share_date_label").assertTextContains("12월 26일 (토)")
    }

    @Test
    fun settingsTab_alarmOnOff_daysAndTime_schedulesAlarm() {
        click("tab_settings")
        assertShown("settings_screen")
        compose.onNodeWithTag("app_version").assertTextContains("v1.0.0")
        assertShown("local_only_notice")
        assertNull(WorkoutReminder.nextTriggerMillis(WorkoutStore(ctx).load().settings))

        click("alarm_switch")
        var settings = WorkoutStore(ctx).load().settings
        assertTrue(settings.alarmEnabled)
        assertNotNull(WorkoutReminder.nextTriggerMillis(settings))
        compose.onNodeWithTag("alarm_hour_label").assertTextContains("07")
        compose.onNodeWithTag("alarm_minute_label").assertTextContains("00")

        click("alarm_hour_plus")
        click("alarm_min_plus")
        settings = WorkoutStore(ctx).load().settings
        assertEquals(8, settings.alarmHour)
        assertEquals(5, settings.alarmMinute)

        // 요일 전부 끄고 월요일만 남긴다
        for (d in listOf(2, 3, 4, 5, 6, 7)) click("day_chip_$d")
        settings = WorkoutStore(ctx).load().settings
        assertEquals(setOf(1), settings.alarmDays)
        val next = WorkoutCalculator.nextAlarm(java.time.ZonedDateTime.of(2026, 12, 27, 9, 0, 0, 0, java.time.ZoneId.systemDefault()), settings.alarmHour, settings.alarmMinute, settings.alarmDays)
        assertEquals(java.time.LocalDate.of(2026, 12, 28), next!!.toLocalDate())

        // 마지막 요일까지 끄면 경고
        click("day_chip_1")
        assertShown("alarm_no_days")
        assertNull(WorkoutReminder.nextTriggerMillis(WorkoutStore(ctx).load().settings))

        // 제목·문구
        compose.onNodeWithTag("alarm_title_input").performTextInput("오늘 운동!")
        compose.onNodeWithTag("alarm_body_input").performTextInput("30분만 움직여요")
        settings = WorkoutStore(ctx).load().settings
        assertEquals("오늘 운동!", settings.alarmTitle)
        assertEquals("30분만 움직여요", settings.alarmBody)

        click("alarm_switch")
        assertTrue(!WorkoutStore(ctx).load().settings.alarmEnabled)
    }

    @Test
    fun settingsTab_addAndDeleteCustomType() {
        click("tab_settings")
        click("btn_add_type")
        assertShown("add_type_dialog")
        click("btn_add_type_confirm")
        assertShown("add_type_error")
        compose.onNodeWithTag("add_type_name").performTextInput("클라이밍")
        click("emoji_option_18")
        click("color_chip_4")
        click("btn_add_type_confirm")
        val saved = WorkoutStore(ctx).load().settings
        assertEquals(1, saved.customTypes.size)
        val t = saved.customTypes[0]
        assertEquals("클라이밍", t.name)
        assertEquals("🧗", t.emoji)
        assertEquals(4, t.colorIndex)
        assertShown("type_row_${t.id}")

        // 커스텀 이모지 직접 입력
        click("btn_add_type")
        compose.onNodeWithTag("add_type_name").performTextInput("요가")
        compose.onNodeWithTag("add_type_emoji_input").performTextInput("🕉️")
        click("btn_add_type_confirm")
        val saved2 = WorkoutStore(ctx).load().settings
        assertEquals(2, saved2.customTypes.size)
        assertEquals("🕉️", saved2.customTypes[1].emoji)

        // 삭제 (커스텀 + 기본 종목 숨김)
        click("type_delete_${t.id}")
        click("type_delete_pullup")
        compose.waitForIdle()
        val saved3 = WorkoutStore(ctx).load().settings
        assertEquals(1, saved3.customTypes.size)
        assertTrue(saved3.hiddenTypeIds.contains("pullup"))
        assertTrue(compose.onAllNodesWithTag("type_row_${t.id}").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithTag("type_row_pullup").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun settingsTab_unitSwitchAndReset() {
        seed(
            WorkoutData(
                records = mapOf(
                    LocalDate.of(2026, 12, 27) to DayRecord(LocalDate.of(2026, 12, 27), listOf("running"), weightKg = 72.4),
                )
            )
        )
        click("tab_settings")
        click("unit_lb")
        assertTrue(WorkoutStore(ctx).load().settings.usePounds)
        click("tab_calendar")
        click("day_2026-12-27")
        // lb 표시로 변환돼 있다 (72.4kg = 159.6lb)
        compose.onNodeWithTag("weight_input").assertTextContains("159.6")
        click("btn_close_sheet")

        click("tab_settings")
        click("btn_reset")
        assertShown("reset_dialog")
        click("btn_reset_cancel")
        assertTrue(WorkoutStore(ctx).load().records.isNotEmpty())
        click("btn_reset")
        click("btn_reset_confirm")
        val after = WorkoutStore(ctx).load()
        assertTrue(after.records.isEmpty())
        assertTrue(!after.settings.usePounds)
    }
}
