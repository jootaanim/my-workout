package com.jootaanim.myworkout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelapseUiTest {

    private val today = LocalDate.of(2026, 12, 27)

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val photoRoot: File get() = File(ctx.filesDir, TimelapsePhotoStore.DIR_NAME)

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = today
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        photoRoot.deleteRecursively()
        // 규칙이 먼저 Activity 를 띄우므로 고정한 '오늘'로 다시 구성한다
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        photoRoot.deleteRecursively()
    }

    private fun solid(color: Int): Bitmap {
        val bmp = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(color)
        return bmp
    }

    private fun addPhoto(date: String, ts: Long, color: Int = Color.rgb(90, 140, 230)) {
        val p = TimelapsePhotoStore.from(ctx).addPhoto(LocalDate.parse(date), solid(color), timestamp = ts)
        assertTrue("photo $date", p != null)
    }

    private fun seedData(data: WorkoutData) {
        WorkoutStore(ctx).save(data)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    private fun recreate() {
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

    private fun openTimelapseTab() {
        click("tab_share")
        click("share_subtab_timelapse")
        assertShown("timelapse_section")
    }

    @Test
    fun shareSubTabs_defaultCard_andTimelapseEmptyStates() {
        // 기본은 인증샷 카드 서브 탭 — 기존 카드 UI 그대로
        click("tab_share")
        assertShown("share_card_section")
        assertShown("share_preview")
        assertShown("share_subtab_card")
        assertShown("share_subtab_timelapse")

        // 타임랩스 서브 탭 — 사진 0장 빈 상태
        click("share_subtab_timelapse")
        assertShown("timelapse_section")
        assertShown("timelapse_empty")
        compose.onNodeWithTag("timelapse_empty_title").assertTextContains("사진이 2장 이상 있어야 타임랩스를 만들 수 있어요")
        assertShown("timelapse_list_empty")
        assertShown("tl_date_empty")
        assertShown("tl_photo_add")
        assertShown("tl_photo_camera")
        assertTrue(compose.onAllNodesWithTag("timelapse_preview").fetchSemanticsNodes().isEmpty())
        assertShown("tl_range_all")
        assertShown("tlspeed_normal")
        assertShown("tlratio_square")
        assertShown("tl_toggle_date")
        assertShown("tl_toggle_day")
        assertShown("tl_toggle_body")

        // 사진 1장 — 아직 2장 미만이라 빈 상태 유지
        addPhoto("2026-12-27", 1000)
        recreate()
        openTimelapseTab()
        assertShown("timelapse_empty")
        assertShown("tl_photo_0")
        assertShown("tl_date_row_2026-12-27")
        compose.onNodeWithTag("tl_date_label").assertTextContains("12월 27일 (일)")
        assertTrue(compose.onAllNodesWithTag("timelapse_preview").fetchSemanticsNodes().isEmpty())

        // 2장째를 추가하면 미리보기 플레이어가 나타난다
        addPhoto("2026-12-26", 900)
        recreate()
        openTimelapseTab()
        assertShown("timelapse_preview")
        assertShown("timelapse_frame_label")
        compose.onNodeWithTag("timelapse_frame_label").assertTextContains("DAY 2", substring = true)
        compose.onNodeWithTag("timelapse_frame_label").assertTextContains("12월 27일 (일)", substring = true)
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("2 / 2")
        assertShown("timelapse_slider")
        assertShown("timelapse_play_pause")
        compose.onNodeWithTag("timelapse_play_pause").assertTextContains("재생", substring = true)
        assertShown("timelapse_save")
        assertShown("timelapse_share")
        assertShown("tl_date_row_2026-12-26")
        assertShown("tl_date_row_2026-12-27")
        assertTrue(compose.onAllNodesWithTag("timelapse_empty").fetchSemanticsNodes().isEmpty())
        // 1:1 비율이면 미리보기 박스가 정사각형(132dp)
        val box = compose.onNodeWithTag("timelapse_preview").fetchSemanticsNode().boundsInRoot
        assertEquals(box.width, box.height, 2f)
    }

    @Test
    fun timelapsePhotos_selectReplaceDelete_andDateNavigation() {
        addPhoto("2026-12-27", 1000, Color.rgb(200, 60, 60))
        addPhoto("2026-12-26", 1000, Color.rgb(60, 200, 90))
        addPhoto("2026-12-26", 2000, Color.rgb(60, 90, 220))
        seedData(
            WorkoutData(
                records = mapOf(
                    LocalDate.parse("2026-12-27") to DayRecord(
                        LocalDate.parse("2026-12-27"), listOf("weights", "running"), "아침", 72.4, 18.2, 33.1,
                    ),
                ),
            )
        )
        openTimelapseTab()

        // 선택한 날짜(오늘)의 기록 + 사진 1장이 보인다
        compose.onNodeWithTag("tl_date_label").assertTextContains("12월 27일 (일)")
        compose.onNodeWithTag("tl_day_record").assertTextContains("몸무게 72.4 kg", substring = true)
        compose.onNodeWithTag("tl_day_record").assertTextContains("🏋️", substring = true)
        assertShown("tl_photo_0")
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("3 / 3")

        // 썸네일을 누르면 선택되고 교체·삭제 버튼이 나타난다
        assertTrue(compose.onAllNodesWithTag("tl_photo_delete").fetchSemanticsNodes().isEmpty())
        click("tl_photo_0")
        assertShown("tl_photo_replace")
        assertShown("tl_photo_delete")

        // 삭제 → 12/27 사진이 사라지고 프레임이 2장으로 줄어든다
        click("tl_photo_delete")
        assertTrue(TimelapsePhotoStore.from(ctx).photosForDate(LocalDate.parse("2026-12-27")).isEmpty())
        assertEquals(2, TimelapsePhotoStore.from(ctx).count())
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("2 / 2")
        assertShown("tl_date_empty")
        assertTrue(compose.onAllNodesWithTag("tl_date_row_2026-12-27").fetchSemanticsNodes().isEmpty())

        // 날짜 이동 ‹ → 12/26 (사진 2장)
        click("tl_prev_day")
        compose.onNodeWithTag("tl_date_label").assertTextContains("12월 26일 (토)")
        assertShown("tl_photo_0")
        assertShown("tl_photo_1")
        // 날짜 목록 행을 누르면 그 날짜로 이동
        click("tl_date_row_2026-12-26")
        compose.onNodeWithTag("tl_date_label").assertTextContains("12월 26일 (토)")
        // 첫 사진 선택 후 삭제 → 12/26 에 1장만 남는다 (1장이면 타임랩스 불가 → 빈 상태)
        click("tl_photo_0")
        click("tl_photo_delete")
        assertEquals(1, TimelapsePhotoStore.from(ctx).count())
        assertShown("timelapse_empty")
        assertShown("tl_date_row_2026-12-26")
    }

    @Test
    fun timelapseOptions_persist_rangeFilter_sliderAndCustomRange() {
        addPhoto("2026-11-01", 1000)
        addPhoto("2026-12-01", 2000)
        addPhoto("2026-12-27", 3000)
        WorkoutStore(ctx).save(WorkoutData())
        recreate()
        openTimelapseTab()

        // 전체: 3장
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("3 / 3")
        compose.onNodeWithTag("timelapse_frame_label").assertTextContains("DAY 3", substring = true)

        // 슬라이더를 처음(0)으로 → 첫 프레임
        scrollTo("timelapse_slider")
        compose.onNodeWithTag("timelapse_slider").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        compose.waitForIdle()
        compose.onNodeWithTag("timelapse_frame_label").assertTextContains("DAY 1", substring = true)
        compose.onNodeWithTag("timelapse_frame_label").assertTextContains("11월 1일 (일)", substring = true)
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("1 / 3")

        // 최근 30일 → 12/01, 12/27 만
        click("tl_range_30")
        assertEquals("30", WorkoutStore(ctx).load().settings.timelapseRange)
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("2 / 2")
        // 최근 90일 → 3장 모두
        click("tl_range_90")
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("3 / 3")

        // 직접 선택 → 기본값(첫 사진 ~ 오늘) + 시작/종료일 스테퍼
        click("tl_range_custom")
        var s = WorkoutStore(ctx).load().settings
        assertEquals("custom", s.timelapseRange)
        assertEquals("2026-11-01", s.timelapseCustomStart)
        assertEquals("2026-12-27", s.timelapseCustomEnd)
        assertShown("tl_start_label")
        assertShown("tl_end_label")
        compose.onNodeWithTag("tl_start_label").assertTextContains("11월 1일 (일)")
        compose.onNodeWithTag("tl_end_label").assertTextContains("12월 27일 (일)")

        // 종료일을 하루 앞당기면 → 11/01, 12/01 → 2장
        click("tl_end_prev")
        s = WorkoutStore(ctx).load().settings
        assertEquals("2026-12-26", s.timelapseCustomEnd)
        compose.onNodeWithTag("tl_end_label").assertTextContains("12월 26일 (토)")
        compose.onNodeWithTag("timelapse_frame_counter").assertTextContains("2 / 2")
        // 시작일을 12/01 까지 올리면 종료일도 같이 올라가 1장 → 빈 상태
        for (i in 1..30) click("tl_start_next")
        s = WorkoutStore(ctx).load().settings
        assertEquals("2026-12-01", s.timelapseCustomStart)
        assertShown("timelapse_empty")
        assertTrue(compose.onAllNodesWithTag("timelapse_slider").fetchSemanticsNodes().isEmpty())

        // 속도·비율·오버레이 토글 저장
        click("tlspeed_fast")
        click("tlratio_portrait")
        click("tl_toggle_date")
        click("tl_toggle_day")
        click("tl_toggle_body")
        s = WorkoutStore(ctx).load().settings
        assertEquals("fast", s.timelapseSpeed)
        assertEquals("portrait", s.timelapseRatio)
        assertFalse(s.timelapseShowDate)
        assertFalse(s.timelapseShowDay)
        assertFalse(s.timelapseShowBody)
        click("tlspeed_slow")
        assertEquals("slow", WorkoutStore(ctx).load().settings.timelapseSpeed)
        click("tlratio_square")
        assertEquals("square", WorkoutStore(ctx).load().settings.timelapseRatio)
    }
}
