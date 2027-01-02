package com.jootaanim.myworkout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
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
 * v1.0.9 — 인증샷 → 템플릿 가로 썸네일 10종에 번들 샘플 사진(실내에서 덤벨을 들고 서서 운동하는 여성).
 *
 * - 샘플 사진은 가벼운 JPEG 리소스(600×751)로 번들된다.
 * - 사용자가 아직 자기 사진을 고르지 않았으면 10종 모두 샘플 사진으로, 고르면 그 사진으로 그린다.
 * - 얼굴이 위쪽에 있는 사진이라 세로 크롭을 위로 당겨(focusY 0.2) 어떤 템플릿에서도 얼굴이 잘리지 않는다.
 * - 실제 앱 화면(04c_share_templates.png)과 10종 샘플 렌더를 저장해 눈으로 검수한다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareSamplePhotoTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 27)

    // 번들 샘플 사진(600×751)에서 얼굴이 차지하는 대략적인 영역
    private val faceTop = 130
    private val faceBottom = 270
    private val faceLeft = 250
    private val faceRight = 360

    private val cardData = ShareCardData(
        dateLabel = "12월 27일 (일)",
        typeLabels = listOf("🏋️ 웨이트", "🏃 러닝"),
        memo = "아침 5km + 웨이트 50분",
        statsLabel = "이번 달 12일 운동 · 연속 2일",
        bodyLabels = listOf("몸무게 72 kg", "체지방률 18.1 %", "근력량 33.2 kg"),
        watermark = "초간단운동달력",
        emptyDayLabel = "이 날은 기록이 없어요. 달력에서 운동을 먼저 기록해 보세요.",
        isoDate = "2026-12-27",
        monthDays = 12,
        streakDays = 2,
        monthName = "12월",
        weekdayLabel = "일",
        journalLabel = "운동 기록",
        editorialTitle = "운동 일지",
        editorialIssue = "ISSUE 12 · 2026",
        monthStatLabel = "이번 달",
        streakStatLabel = "연속",
    )

    private val outDir: File
        get() {
            val env = System.getenv("SCREENSHOT_OUT_DIR")
            val candidates = listOfNotNull(
                env?.takeIf { it.isNotBlank() }?.let { File(it) },
                File("/workspace/downloads/workout-calendar-store-v1.0.10")
                    .takeIf { File("/workspace/downloads").isDirectory },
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
        val data = WorkoutData(
            records = mapOf(
                today to DayRecord(today, listOf("weights", "running"), "아침 5km + 웨이트", 72.0, 18.1, 33.2),
                LocalDate.of(2026, 12, 26) to DayRecord(LocalDate.of(2026, 12, 26), listOf("running")),
            ),
            settings = WorkoutSettings(),
        )
        WorkoutStore(ctx).save(data)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun diffPixels(a: Bitmap, b: Bitmap): Int {
        var d = 0
        var y = 0
        while (y < minOf(a.height, b.height)) {
            var x = 0
            while (x < minOf(a.width, b.width)) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) d++
                x += 3
            }
            y += 3
        }
        return d
    }

    @Test
    fun samplePhoto_isLightweightJpeg_andDecodes() {
        val bytes = ctx.resources.openRawResource(R.drawable.share_sample_photo).use { it.readBytes() }
        assertTrue("샘플 사진은 가벼운 JPEG 여야 한다 (${bytes.size} bytes)", bytes.size in 20_000..120_000)
        assertEquals("JPEG SOI", 0xFF.toByte(), bytes[0])
        assertEquals("JPEG SOI", 0xD8.toByte(), bytes[1])

        val bmp = ShareExport.loadSamplePhoto(ctx)
        assertNotNull("샘플 사진 디코드", bmp)
        assertEquals(600, bmp!!.width)
        assertEquals(751, bmp.height)
    }

    @Test
    fun templateThumbnails_useSamplePhotoOnlyWhenUserHasNotPickedOwn() {
        val sample = ShareExport.loadSamplePhoto(ctx)!!
        val user = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)

        // 사진을 고르지 않았을 때만 샘플 사진, 고르면 사용자 사진
        assertSame(sample, ShareSampleThumb.photoFor(null, sample))
        assertSame(user, ShareSampleThumb.photoFor(user, sample))

        val base = ShareCardOptions(
            ratio = ShareRatio.STORY,
            template = ShareTemplate.GOLDEN,
            showBody = true,
            tone = ShareTone.CINEMATIC,
        )
        val sampleOpts = ShareSampleThumb.optionsFor(base, usingSample = true)
        assertEquals(ShareTemplate.GLASS, sampleOpts.template)
        assertEquals(ShareRatio.FEED, sampleOpts.ratio)
        assertEquals(ShareSampleThumb.SAMPLE_FOCUS_Y, sampleOpts.photoFocusY, 0f)
        assertTrue("색감·표시 토글은 그대로", sampleOpts.tone == ShareTone.CINEMATIC && sampleOpts.showBody)

        // 사용자 사진은 기존과 같은 가운데 크롭(0.5)
        val userOpts = ShareSampleThumb.optionsFor(base, usingSample = false)
        assertEquals(0.5f, userOpts.photoFocusY, 0f)
    }

    @Test
    fun samplePhotoCrop_keepsFaceInsideEveryTemplatePhotoArea() {
        val w = 600f
        val h = 751f
        // 템플릿별 사진 영역 비율 — 피드 4:5 풀블리드, 스토리 9:16, 폴라로이드 1:1,
        // 스위스 그리드(상단 56% = 1080×756), 에디토리얼(상단 ≈1080×790)
        val areas = mapOf(
            "feed 4:5" to 1080f / 1350f,
            "story 9:16" to 1080f / 1920f,
            "polaroid 1:1" to 1f,
            "swiss 1080x756" to 1080f / 756f,
            "editorial 1080x790" to 1080f / 790f,
        )
        for ((name, ratio) in areas) {
            val r = coverCropRect(w, h, ratio, ShareSampleThumb.SAMPLE_FOCUS_Y)
            assertTrue("$name 얼굴 위쪽 보존 rect=$r", r.top <= faceTop)
            assertTrue("$name 얼굴 아래쪽 보존 rect=$r", r.bottom >= faceBottom)
            assertTrue("$name 얼굴 왼쪽 보존 rect=$r", r.left <= faceLeft)
            assertTrue("$name 얼굴 오른쪽 보존 rect=$r", r.right >= faceRight)
            assertTrue("$name 크롭이 원본 밖으로 나가지 않음 rect=$r", r.top >= 0 && r.bottom <= h.toInt() && r.left >= 0 && r.right <= w.toInt())
        }
        // 기본 가운데 크롭(0.5)이면 스위스 그리드·에디토리얼처럼 가로로 넓은 영역에서 머리 윗부분이 잘린다
        assertTrue(coverCropRect(w, h, 1080f / 756f, 0.5f).top > faceTop)
        assertTrue(coverCropRect(w, h, 1080f / 790f, 0.5f).top > faceTop)
        // 사용자 사진 기본값(0.5)은 예전과 똑같은 가운데 크롭이다 (1px 반올림 포함)
        val center = coverCropRect(w, h, 1f, 0.5f)
        assertEquals((751 - 600) / 2, center.top)
        assertTrue("가운데 크롭 높이 600±1: ${center.bottom - center.top}", (center.bottom - center.top) in 600..601)
    }

    @Test
    fun samplePhoto_rendersAllTenTemplateThumbnails_withPhotoPixels() {
        val sample = ShareExport.loadSamplePhoto(ctx)!!
        val base = ShareCardOptions(showBody = true)
        val rendered = HashMap<ShareTemplate, Bitmap>()
        for (t in ShareTemplate.entries) {
            val opts = ShareSampleThumb.optionsFor(base, usingSample = true).copy(template = t)
            val withPhoto = ShareCardRenderer.render(cardData, opts, sample, scale = ShareSampleThumb.THUMB_SCALE)
            val noPhoto = ShareCardRenderer.render(cardData, opts, null, scale = ShareSampleThumb.THUMB_SCALE)
            assertEquals(238, withPhoto.width)
            assertEquals(297, withPhoto.height)
            assertTrue("${t.key} 썸네일에 샘플 사진이 반영된다", diffPixels(withPhoto, noPhoto) > 200)
            rendered[t] = withPhoto
        }
        // 성인 여성 얼굴 사진이므로 10종 모두 서로 다른 그림이어야 한다
        val all = rendered.values.toList()
        for (i in 1 until all.size) {
            assertTrue("${ShareTemplate.entries[i]} vs ${ShareTemplate.entries[i - 1]}", diffPixels(all[i], all[i - 1]) > 150)
        }
    }

    /** 실제 앱 화면(템플릿 선택)과 템플릿 10종 샘플 렌더를 저장해 눈으로 검수한다. */
    @Test
    fun renderTemplatePickerScreenshots_withWomanSamplePhoto() {
        compose.onNodeWithTag("tab_share").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()

        // 템플릿 선택 카드가 화면에 오도록 스크롤
        compose.onNodeWithTag("share_style_card").performScrollTo()
        compose.waitForIdle()
        capture("04c_share_templates.png")

        // 가로 목록을 오른쪽 끝(골든 아워)까지 밀어 뒤쪽 템플릿도 확인
        runCatching { compose.onNodeWithTag("template_golden").performScrollTo() }
        compose.waitForIdle()
        capture("04c2_share_templates_scrolled.png")

        // 템플릿 10종 샘플 합성 이미지(검수용, 540×675)
        val sample = ShareExport.loadSamplePhoto(ctx)!!
        val sampleDir = File(outDir, "samples_woman").apply { mkdirs() }
        ShareTemplate.entries.forEachIndexed { i, t ->
            val opts = ShareSampleThumb.optionsFor(ShareCardOptions(showBody = true), usingSample = true).copy(template = t)
            val bmp = ShareCardRenderer.render(cardData, opts, sample, scale = 0.5f)
            val file = File(sampleDir, String.format("template_%02d_%s.png", i + 1, t.key))
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            assertTrue("${file.name} 저장", file.length() > 20_000)
        }
    }

    private fun capture(name: String): File {
        compose.waitForIdle()
        val file = File(outDir, name)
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
        assertTrue("${file.name} 크기", file.length() > 10_000)
        println("SCREENSHOT ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
        return file
    }
}
