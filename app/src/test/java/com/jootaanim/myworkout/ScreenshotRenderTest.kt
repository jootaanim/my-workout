package com.jootaanim.myworkout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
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
 * Robolectric API 35 · 1080×1920(xhdpi 360×640dp) 환경에서 핵심 화면 5장을 실제로 렌더해 PNG 로 저장한다.
 * 저장 위치: downloads/workout-calendar-store-v1.0.1/screenshots-robolectric-render/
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
                File("/workspace/downloads/workout-calendar-store-v1.0.1/screenshots-robolectric-render")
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
        seedData()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    private fun seedData() {
        fun rec(d: String, types: List<String>, memo: String = "", w: Double? = null, bf: Double? = null, m: Double? = null) =
            DayRecord(LocalDate.parse(d), types, memo, w, bf, m)

        val records = listOf(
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
        )
        WorkoutStore(ctx).save(WorkoutData(records = records, settings = settings))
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
        canvas.drawColor(android.graphics.Color.rgb(242, 244, 246))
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

        // 02 날짜 바텀시트 (오늘 27일 — 운동 2개 + 메모 + 체성분)
        compose.onNodeWithTag("day_2026-12-27").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("date_sheet").fetchSemanticsNode()
        capture("02_date_sheet.png")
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

        // 04b 폴라로이드 템플릿 (장식 원이 카드 밖으로 삐져나오지 않는지 확인용)
        compose.onNodeWithTag("template_polaroid").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()
        capture("04b_share_card_polaroid.png")
        compose.onNodeWithTag("template_glass").performScrollTo().performClick()
        compose.waitForIdle()

        // 05 설정 탭
        compose.onNodeWithTag("tab_settings").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("settings_screen").fetchSemanticsNode()
        capture("05_settings.png")
    }
}
