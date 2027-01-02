package com.jootaanim.myworkout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Robolectric API 35 · 1080×1920(xhdpi 360×640dp) 환경에서 핵심 화면을 실제로 렌더해 PNG 로 저장한다.
 * 저장 위치: downloads/workout-calendar-store-v1.0.10/ (v1.0.10 목표 필터·종목 추가·편집·규칙 16 반영 전체 화면)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 27)

    private val outDir: File
        get() {
            val env = System.getenv("SCREENSHOT_OUT_DIR")
            val candidates = listOfNotNull(
                env?.takeIf { it.isNotBlank() }?.let { File(it) },
                File("/workspace/downloads/workout-calendar-store-v1.0.10")
                    .takeIf { File("/workspace/downloads").isDirectory },
                // CI 등 /workspace 가 없는 환경에서는 빌드 폴더에 저장한다
                File("build/screenshots-robolectric-render"),
            )
            for (dir in candidates) {
                if (dir.isDirectory || dir.mkdirs()) return dir
            }
            return File("build/screenshots-robolectric-render").apply { mkdirs() }
        }

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = today
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        File(ctx.filesDir, TimelapsePhotoStore.DIR_NAME).deleteRecursively()
        seedData()
        seedTimelapsePhotos()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        File(ctx.filesDir, TimelapsePhotoStore.DIR_NAME).deleteRecursively()
    }

    private fun seedData() {
        fun rec(d: String, types: List<String>, memo: String = "", w: Double? = null, bf: Double? = null, m: Double? = null) =
            DayRecord(LocalDate.parse(d), types, memo, w, bf, m)

        val records = listOf(
            rec("2026-02-14", listOf("running", "swimming"), "", null, null, null),
            rec("2026-10-15", listOf("running"), "", null, null, null),
            rec("2026-11-10", listOf("pilates"), "", null, null, null),
            rec("2026-11-20", listOf("cycling"), "", null, null, null),
            rec("2026-11-28", listOf("running"), "", 74.8, 19.4, 32.0),
            rec("2026-12-01", listOf("pilates"), "", 74.5, 19.2, 32.1),
            rec("2026-12-02", listOf("pilates", "walking"), "", 74.3, 19.1, 32.2),
            rec("2026-12-05", listOf("running"), "한강 6km", 74.0, 19.0, 32.3),
            rec("2026-12-07", listOf("pilates"), "", 73.8, 18.9, 32.4),
            rec("2026-12-09", listOf("pilates", "weights"), "", 73.5, 18.8, 32.6),
            rec("2026-12-11", listOf("pilates"), "", 73.3, 18.7, 32.7),
            rec("2026-12-13", listOf("hiking"), "관악산", 73.0, 18.6, 32.8),
            rec("2026-12-18", listOf("running", "walking"), "", 72.8, 18.5, 32.9),
            rec("2026-12-21", listOf("pilates"), "", 72.6, 18.4, 33.0),
            rec("2026-12-24", listOf("weights"), "웨이트 50분", 72.4, 18.3, 33.1),
            rec("2026-12-26", listOf("running", "pilates", "walking"), "크리스마스 다음 날 러닝", 72.2, 18.2, 33.1),
            rec("2026-12-27", listOf("weights", "running"), "아침 5km + 웨이트", 72.0, 18.1, 33.2),
        ).associateBy { it.date }
        val settings = WorkoutSettings(
            alarmEnabled = true,
            alarmHour = 7,
            alarmMinute = 0,
            alarmDays = setOf(1, 2, 3, 4, 5),
            customTypes = listOf(WorkoutType("c_1", "클라이밍", "🧗", 4, builtIn = false)),
            // 목표 탭(월/분기/연) 시연용 목표 — 종목별로 다른 달성률이 보이게
            goals = mapOf(
                GoalUnit.MONTH to mapOf("running" to 12, "pilates" to 8, "walking" to 3, "weights" to 8, "hiking" to 2, "c_1" to 4),
                GoalUnit.QUARTER to mapOf("running" to 8, "pilates" to 10, "walking" to 9, "weights" to 12, "hiking" to 3, "cycling" to 4),
                GoalUnit.YEAR to mapOf(
                    "running" to 100, "pilates" to 80, "walking" to 60, "weights" to 60, "hiking" to 24,
                    "cycling" to 20, "swimming" to 12, "tennis" to 12, "pullup" to 24, "c_1" to 30,
                ),
            ),
        )
        WorkoutStore(ctx).save(WorkoutData(records = records, settings = settings))
    }

    /** 타임랩스용 예시 운동 사진 4장(12/21 · 12/24 · 12/26 · 12/27)을 날짜 폴더에 저장한다. */
    private fun seedTimelapsePhotos() {
        val store = TimelapsePhotoStore.from(ctx)
        val days = listOf(
            Triple("2026-12-21", 205f, 0.80f),
            Triple("2026-12-24", 190f, 0.88f),
            Triple("2026-12-26", 170f, 0.95f),
            Triple("2026-12-27", 150f, 1.02f),
        )
        days.forEachIndexed { i, (date, hue, scale) ->
            val bmp = fakeWorkoutPhoto(hue, scale)
            val saved = store.addPhoto(LocalDate.parse(date), bmp, timestamp = 1000L + i)
            assertTrue("timelapse photo $date", saved != null)
            bmp.recycle()
        }
    }

    /** 사람 실루엣 + 아령이 점점 커지는 운동 인증샷 느낌의 가짜 사진(900×1200). */
    private fun fakeWorkoutPhoto(hue: Float, scale: Float): Bitmap {
        val w = 900
        val h = 1200
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val top = Color.HSVToColor(floatArrayOf(hue, 0.42f, 0.96f))
        val bottom = Color.HSVToColor(floatArrayOf(hue + 24f, 0.62f, 0.72f))
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), intArrayOf(top, bottom), null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        // 은은한 창문 빛
        val light = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(34, 255, 255, 255) }
        c.drawCircle(w * 0.82f, h * 0.16f, 260f, light)
        c.drawRect(0f, h * 0.76f, w.toFloat(), h.toFloat(), Paint().apply { color = Color.argb(40, 15, 23, 42) })
        // 바닥 그림자
        c.drawOval(RectF(w * 0.28f, h * 0.80f, w * 0.72f, h * 0.86f), Paint().apply { color = Color.argb(46, 0, 0, 0) })
        // 사람 실루엣 (날짜가 갈수록 커진다)
        val cx = w / 2f
        val s = scale
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawCircle(cx, h * 0.34f - (s - 0.8f) * 90f, 74f * s, body)
        c.drawRoundRect(RectF(cx - 104f * s, h * 0.41f, cx + 104f * s, h * 0.66f), 70f * s, 70f * s, body)
        c.drawRoundRect(RectF(cx - 158f * s, h * 0.43f, cx - 104f * s, h * 0.60f), 30f, 30f, body)
        c.drawRoundRect(RectF(cx + 104f * s, h * 0.43f, cx + 158f * s, h * 0.60f), 30f, 30f, body)
        c.drawRoundRect(RectF(cx - 92f * s, h * 0.64f, cx - 12f * s, h * 0.82f), 36f, 36f, body)
        c.drawRoundRect(RectF(cx + 12f * s, h * 0.64f, cx + 92f * s, h * 0.82f), 36f, 36f, body)
        // 아령
        val dumbbell = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 255, 255, 255) }
        val dy = h * 0.50f
        val half = 190f * s
        c.drawRoundRect(RectF(cx - half, dy - 14f, cx + half, dy + 14f), 14f, 14f, dumbbell)
        val pw = 56f * s
        val ph = 84f * s
        c.drawRoundRect(RectF(cx - half - pw * 0.6f, dy - ph / 2f, cx - half + pw * 0.4f, dy + ph / 2f), 18f, 18f, dumbbell)
        c.drawRoundRect(RectF(cx + half - pw * 0.4f, dy - ph / 2f, cx + half + pw * 0.6f, dy + ph / 2f), 18f, 18f, dumbbell)
        return bmp
    }

    private fun capture(name: String): File {
        compose.waitForIdle()
        val file = File(outDir, name)
        // Robolectric 네이티브 그래픽으로 창 전체(decorView)를 비트맵에 직접 그린다.
        // (captureToImage 는 Robolectric 의 PixelCopy/forceRedraw 대기가 끝나지 않아 쓰지 않는다)
        val decor = compose.activity.window.decorView
        val w = if (decor.width > 0) decor.width else 1080
        val h = if (decor.height > 0) decor.height else 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(242, 244, 246))
        decor.draw(canvas)
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertEquals(1080, bmp.width)
        assertEquals(1920, bmp.height)
        assertTrue(file.length() > 10_000)
        println("SCREENSHOT ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
        return file
    }

    @Test
    fun renderCoreScreens() {
        // 01 달력 탭
        compose.onNodeWithTag("cal_month_label").fetchSemanticsNode()
        capture("01_calendar.png")

        // 02 날짜 바텀시트 (오늘 27일 — 운동 2개 + 메모 + 체성분 + `+ 추가` 칩·`편집` 버튼)
        compose.onNodeWithTag("day_2026-12-27").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("date_sheet").fetchSemanticsNode()
        capture("02_date_sheet.png")
        // 02b `+ 추가` 칩 → 인라인 새 운동 종목 다이얼로그
        compose.onNodeWithTag("chip_add_type").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("add_type_dialog").fetchSemanticsNode()
        capture("02b_date_sheet_add_type.png")
        compose.onNodeWithTag("btn_add_type_cancel").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("btn_close_sheet").performClick()
        compose.waitForIdle()

        // 03 그래프 탭
        compose.onNodeWithTag("tab_graph").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("graph_chart").fetchSemanticsNode()
        capture("03_graph.png")

        // 04 인증샷 탭 (27일 카드 미리보기 — 기본 글래스 템플릿)
        compose.onNodeWithTag("tab_share").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()
        capture("04_share_card.png")

        // 04c 템플릿 선택 — 가로 스크롤 실시간 썸네일 목록 + 색감 토글
        compose.onNodeWithTag("share_style_card").performScrollTo()
        compose.waitForIdle()
        capture("04c_share_templates.png")

        // 04d 신규 템플릿(골든 아워) 적용 큰 미리보기
        compose.onNodeWithTag("template_golden").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()
        capture("04d_share_card_golden.png")

        // 04e 신규 템플릿(시네마틱) + 흑백 톤
        compose.onNodeWithTag("template_row").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("template_cinematic").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("tone_mono").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()
        capture("04e_share_card_cinematic_mono.png")
        compose.onNodeWithTag("tone_original").performScrollTo().performClick()
        compose.waitForIdle()

        // 04b 폴라로이드 템플릿 (장식 원이 카드 밖으로 삐져나오지 않는지 확인용)
        compose.onNodeWithTag("template_row").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("template_polaroid").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()
        capture("04b_share_card_polaroid.png")
        compose.onNodeWithTag("template_row").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("template_glass").performScrollTo().performClick()
        compose.waitForIdle()

        // 05 설정 탭
        compose.onNodeWithTag("tab_settings").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("settings_screen").fetchSemanticsNode()
        capture("05_settings.png")

        // 05b 날짜 시트의 `편집` → 설정 > 운동 종목 관리 카드로 바로 스크롤
        compose.onNodeWithTag("tab_calendar").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("day_2026-12-27").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("btn_sheet_edit_types").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("type_row_pullup").fetchSemanticsNode()
        capture("05b_settings_types_from_edit.png")
    }

    @Test
    fun renderGoalByTypeFilterEmptyState() {
        // 목표가 하나도 없을 때의 `운동별 목표` 카드 — 목표 없는 종목은 숨고 빈 안내 + 목표 설정 버튼
        val prev = WorkoutStore(ctx).load()
        WorkoutStore(ctx).save(prev.copy(settings = prev.settings.copy(goals = emptyMap())))
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithTag("tab_goal").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("btn_goal_set_empty").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("goal_by_type_empty").fetchSemanticsNode()
        compose.onNodeWithTag("btn_goal_set_empty").fetchSemanticsNode()
        capture("07c_goal_by_type_empty.png")
    }

    @Test
    fun renderGoalScreens() {
        // 07 목표 탭 — 월 (현재 달), 스크롤 맨 위
        compose.onNodeWithTag("tab_goal").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("goal_screen").fetchSemanticsNode()
        capture("07_goal_month.png")

        // 08 목표 탭 — 분기 (2026 Q4)
        compose.onNodeWithTag("goal_unit_quarter").performClick()
        compose.waitForIdle()
        capture("08_goal_quarter.png")

        // 09 목표 탭 — 연 (2026)
        compose.onNodeWithTag("goal_unit_year").performClick()
        compose.waitForIdle()
        capture("09_goal_year.png")

        // 다시 월로 돌아와 목록을 보고(운동별 목표 목록), 상단의 목표 설정 버튼으로 설정 시트를 연다
        compose.onNodeWithTag("goal_unit_month").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("goal_row_running").performScrollTo()
        compose.waitForIdle()
        capture("07b_goal_month_list.png")
        // 상단으로 돌아가 목표 설정 버튼을 눌러 바텀시트를 연다
        compose.onNodeWithTag("btn_goal_set").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("btn_goal_set").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("goal_setting_dialog").fetchSemanticsNode()
        capture("10_goal_setting.png")
    }

    @Test
    fun renderTimelapseScreens() {
        compose.onNodeWithTag("tab_share").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_subtab_timelapse").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("timelapse_section").fetchSemanticsNode()
        capture("06_timelapse_top.png")

        // 타임랩스 미리보기 플레이어 카드 전체가 보이게 스크롤
        compose.onNodeWithTag("timelapse_preview_card").performScrollTo()
        compose.waitForIdle()
        compose.onNodeWithTag("timelapse_preview").fetchSemanticsNode()
        capture("06b_timelapse_preview.png")

        // 날짜별 사진 목록으로 스크롤
        compose.onNodeWithTag("timelapse_date_list").performScrollTo()
        compose.waitForIdle()
        capture("06d_timelapse_list.png")

        // 옵션 카드 — 기간·전환 속도가 한 줄에 나란히 보이는지 (v1.0.7 레이아웃 수정)
        compose.onNodeWithTag("timelapse_options").performScrollTo()
        compose.waitForIdle()
        capture("06c_timelapse_options.png")

        // 기간 칩 한 줄 전체
        compose.onNodeWithTag("tl_range_row").performScrollTo()
        compose.waitForIdle()
        capture("06c2_timelapse_range.png")

        // 비율·오버레이 옵션
        compose.onNodeWithTag("tlratio_square").performScrollTo()
        compose.waitForIdle()
        capture("06e_timelapse_ratio_overlay.png")

        // 실제 렌더러로 만든 타임랩스 프레임 샘플 (날짜·D-day·체성분·운동 이모지 오버레이)
        val data = WorkoutStore(ctx).load()
        val frames = TimelapseExport.buildFrames(ctx, data, TimelapsePhotoStore.from(ctx).allPhotos(), today)
        assertTrue("frames >= 2", frames.size >= 2)
        val frame = frames.last()
        assertEquals(LocalDate.parse("2026-12-27"), frame.date)
        val photo = TimelapsePhotoStore.decodeSampled(frame.photo.file, 1280)
        assertTrue(photo != null)
        val labels = TimelapseExport.buildLabels(ctx, frame, data.settings.usePounds)
        val square = TimelapseRenderer.render(photo!!, TimelapseOptions(ratio = TimelapseRatio.SQUARE), labels, scale = 1f)
        assertEquals(720, square.width)
        assertEquals(720, square.height)
        val frameFile = File(outDir, "timelapse_frame.png")
        FileOutputStream(frameFile).use { out -> square.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertTrue(frameFile.length() > 10_000)
        println("FRAME ${frameFile.absolutePath} ${square.width}x${square.height} ${frameFile.length()} bytes")

        val story = TimelapseRenderer.render(photo, TimelapseOptions(ratio = TimelapseRatio.PORTRAIT), labels, scale = 1f)
        assertEquals(720, story.width)
        assertEquals(1280, story.height)
        val storyFile = File(outDir, "timelapse_frame_story.png")
        FileOutputStream(storyFile).use { out -> story.compress(Bitmap.CompressFormat.PNG, 100, out) }
        assertTrue(storyFile.length() > 10_000)
        println("FRAME ${storyFile.absolutePath} ${story.width}x${story.height} ${storyFile.length()} bytes")
    }
}
