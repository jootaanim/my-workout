package com.jootaanim.myworkout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * v1.0.7 감성·시네마틱·디자이너급 템플릿 7종 검증 —
 * 렌더링 품질(비트맵 크기·불투명도·서로 다른 결과), 토글/워터마크 반영, 톤 전환,
 * 빈 데이터·긴 운동명 안전 렌더, 선택/톤 영속 저장, 샘플 합성 이미지 저장.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareTemplateDesignTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val NEW_TEMPLATES = listOf(
        ShareTemplate.CINEMATIC, ShareTemplate.FILM, ShareTemplate.EDITORIAL,
        ShareTemplate.FROST, ShareTemplate.SWISS, ShareTemplate.MOOD, ShareTemplate.GOLDEN,
    )

    private val fullData = ShareCardData(
        dateLabel = "12월 27일 (일)",
        typeLabels = listOf("🏋️ 웨이트", "🏃 러닝"),
        memo = "아침 5km + 웨이트 50분",
        statsLabel = "이번 달 16일 운동 · 연속 3일",
        bodyLabels = listOf("몸무게 72 kg", "체지방률 18.1 %", "근력량 33.2 kg"),
        watermark = "초간단운동달력",
        emptyDayLabel = "이 날은 기록이 없어요. 달력에서 운동을 먼저 기록해 보세요.",
        isoDate = "2026-12-27",
        monthDays = 16,
        streakDays = 3,
        monthName = "12월",
        weekdayLabel = "일",
        journalLabel = "운동 기록",
        editorialTitle = "운동 일지",
        editorialIssue = "ISSUE 12 · 2026",
        monthStatLabel = "이번 달",
        streakStatLabel = "연속",
    )

    private fun fakePhoto(w: Int = 900, h: Int = 1200): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w * 0.4f, h.toFloat(), intArrayOf(Color.rgb(255, 170, 90), Color.rgb(60, 100, 190)), null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        c.drawCircle(w * 0.5f, h * 0.42f, w * 0.20f, Paint().apply { color = Color.rgb(30, 35, 50) })
        c.drawRoundRect(RectF(w * 0.26f, h * 0.50f, w * 0.74f, h * 0.95f), 80f, 80f, Paint().apply { color = Color.rgb(30, 35, 50) })
        return bmp
    }

    private fun opts(template: ShareTemplate, ratio: ShareRatio = ShareRatio.FEED, tone: ShareTone = ShareTone.ORIGINAL) =
        ShareCardOptions(ratio = ratio, template = template, showBody = true, tone = tone)

    /** 반복 검증용 절반 해상도 렌더 — 같은 Canvas 경로를 1/4 픽셀로 그려 검증 시간을 줄인다. */
    private fun half(data: ShareCardData, options: ShareCardOptions, photo: Bitmap?): Bitmap =
        ShareCardRenderer.render(data, options, photo, scale = 0.5f)

    private fun diffPixels(a: Bitmap, b: Bitmap): Int {
        var d = 0
        var y = 0
        while (y < minOf(a.height, b.height)) {
            var x = 0
            while (x < minOf(a.width, b.width)) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) d++
                x += 7
            }
            y += 7
        }
        return d
    }

    private fun opaqueRatio(bmp: Bitmap): Float {
        var opaque = 0
        var total = 0
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                total++
                if (Color.alpha(bmp.getPixel(x, y)) == 255) opaque++
                x += 13
            }
            y += 13
        }
        return opaque.toFloat() / total
    }

    @Test
    fun newTemplates_renderAllRatios_withAndWithoutPhoto_andAreDistinct() {
        val photo = fakePhoto(450, 600)
        // 1) 실제 출력 크기(1080×1350 / 1080×1920) 확인 — 대표 2종을 전체 해상도로 렌더
        for (t in listOf(ShareTemplate.CINEMATIC, ShareTemplate.EDITORIAL)) {
            for (ratio in ShareRatio.entries) {
                val bmp = ShareCardRenderer.render(fullData, opts(t, ratio), photo)
                assertEquals(ratio.width, bmp.width)
                assertEquals(ratio.height, bmp.height)
                assertEquals("$t/$ratio 모서리 불투명", 255, Color.alpha(bmp.getPixel(2, 2)))
                bmp.recycle()
            }
        }
        // 2) 절반 해상도로 비율·사진 유무·템플릿 간 구분 검증
        val rendered = HashMap<String, Bitmap>()
        for (t in NEW_TEMPLATES) {
            for (ratio in ShareRatio.entries) {
                val withPhoto = half(fullData, opts(t, ratio), photo)
                assertEquals(Math.round(ratio.width * 0.5f), withPhoto.width)
                assertEquals(Math.round(ratio.height * 0.5f), withPhoto.height)
                assertEquals("$t/$ratio 불투명", 1f, opaqueRatio(withPhoto), 0.001f)
                val without = half(fullData, opts(t, ratio), null)
                assertEquals("$t/$ratio 톤", 1f, opaqueRatio(without), 0.001f)
                assertTrue("$t/$ratio 사진 반영", diffPixels(withPhoto, without) > 200)
                rendered["${t.key}_${ratio.key}"] = withPhoto
            }
        }
        // 신규 템플릿끼리 서로 다른 디자인 (바로 앞 템플릿과 비교)
        for (i in 1 until NEW_TEMPLATES.size) {
            val a = rendered["${NEW_TEMPLATES[i].key}_feed"]!!
            val b = rendered["${NEW_TEMPLATES[i - 1].key}_feed"]!!
            assertTrue("${NEW_TEMPLATES[i]} vs ${NEW_TEMPLATES[i - 1]} 구분", diffPixels(a, b) > 300)
        }
        // 신규 템플릿은 기본 3종과도 확실히 다르다
        val baseRendered = listOf(ShareTemplate.GLASS, ShareTemplate.POLAROID, ShareTemplate.BADGE).map { half(fullData, opts(it), photo) }
        for (t in NEW_TEMPLATES) {
            val a = rendered["${t.key}_feed"]!!
            baseRendered.forEachIndexed { i, b ->
                assertTrue("$t vs 기존${i} 구분", diffPixels(a, b) > 300)
            }
        }
    }

    @Test
    fun newTemplates_respectShowTogglesAndWatermark() {
        val photo = fakePhoto()
        for (t in NEW_TEMPLATES) {
            val base = half(fullData, opts(t), photo)
            assertTrue("$t 날짜 토글", diffPixels(base, half(fullData, opts(t).copy(showDate = false), photo)) > 8)
            assertTrue("$t 종목 토글", diffPixels(base, half(fullData, opts(t).copy(showTypes = false), photo)) > 8)
            assertTrue("$t 메모 토글", diffPixels(base, half(fullData, opts(t).copy(showMemo = false), photo)) > 8)
            assertTrue("$t 통계 토글", diffPixels(base, half(fullData, opts(t).copy(showStats = false), photo)) > 2)
            assertTrue("$t 체성분 토글", diffPixels(base, half(fullData, opts(t).copy(showBody = false), photo)) > 2)
            // 워터마크 문구가 실제로 그려진다
            val otherMark = half(fullData.copy(watermark = "다른이름"), opts(t), photo)
            assertTrue("$t 워터마크", diffPixels(base, otherMark) > 1)
        }
    }

    @Test
    fun newTemplates_toneToggle_changesPixels_withAndWithoutPhoto() {
        val photo = fakePhoto(450, 600)
        for (t in NEW_TEMPLATES) {
            for (p in listOf(photo, null)) {
                val original = half(fullData, opts(t, tone = ShareTone.ORIGINAL), p)
                val cinematic = half(fullData, opts(t, tone = ShareTone.CINEMATIC), p)
                val mono = half(fullData, opts(t, tone = ShareTone.MONO), p)
                assertTrue("$t 톤 시네마틱", diffPixels(original, cinematic) > 50)
                assertTrue("$t 톤 흑백", diffPixels(original, mono) > 50)
                assertNotEquals(0, diffPixels(cinematic, mono))
            }
        }
        // 흑백 톤은 실제로 채도가 빠진다 — 색 오버레이가 없는 사진 영역(프로스트 템플릿 상단)에서 색 성분이 사라진다
        val color = half(fullData, opts(ShareTemplate.FROST, tone = ShareTone.ORIGINAL), photo)
        val mono = half(fullData, opts(ShareTemplate.FROST, tone = ShareTone.MONO), photo)
        var colorSpread = 0L
        var monoSpread = 0L
        var y = 40
        while (y < 200) {
            var x = 40
            while (x < 240) {
                val c1 = color.getPixel(x, y)
                val c2 = mono.getPixel(x, y)
                colorSpread += Math.abs(Color.red(c1) - Color.blue(c1)).toLong()
                monoSpread += Math.abs(Color.red(c2) - Color.blue(c2)).toLong()
                x += 9
            }
            y += 9
        }
        assertTrue("흑백 채도 감소 color=$colorSpread mono=$monoSpread", colorSpread > 2000 && monoSpread < colorSpread / 4)
    }

    @Test
    fun newTemplates_emptyDataAndLongNames_renderWithoutCrash() {
        val photo = fakePhoto(450, 600)
        val empty = fullData.copy(
            dateLabel = "", typeLabels = emptyList(), memo = "", statsLabel = "", bodyLabels = emptyList(),
            emptyDayLabel = "", isoDate = "", monthDays = 0, streakDays = 0, monthName = "", weekdayLabel = "",
            journalLabel = "", editorialTitle = "", editorialIssue = "", monthStatLabel = "", streakStatLabel = "",
        )
        val longName = "아주아주 긴 이름의 초장시간 인터벌 크로스핏 고강도 서킷 트레이닝 프로그램 1234567890"
        val longData = fullData.copy(
            typeLabels = listOf("🏋️ $longName", "🏃 $longName", "🧘 필라테스"),
            memo = longName + " " + longName,
        )
        val noIsoData = fullData.copy(isoDate = "", monthDays = 0, streakDays = 0)
        for (t in NEW_TEMPLATES) {
            for (ratio in ShareRatio.entries) {
                val e = half(empty, opts(t, ratio), photo)
                assertEquals(Math.round(ratio.width * 0.5f), e.width)
                assertEquals("$t 빈 데이터 불투명", 1f, opaqueRatio(e), 0.001f)
                val l = half(longData, opts(t, ratio), photo)
                assertEquals(Math.round(ratio.height * 0.5f), l.height)
                assertEquals("$t 긴 이름 불투명", 1f, opaqueRatio(l), 0.001f)
                assertTrue("$t 긴 이름도 내용이 그려진다", diffPixels(l, e) > 100)
                val n = half(noIsoData, opts(t, ratio), null)
                assertEquals(Math.round(ratio.width * 0.5f), n.width)
                assertEquals("$t ISO 없는 데이터 불투명", 1f, opaqueRatio(n), 0.001f)
            }
            // 빈 데이터여도 워터마크는 남는다
            val e1 = half(empty, opts(t), photo)
            val e2 = half(empty.copy(watermark = "다른이름"), opts(t), photo)
            assertTrue("$t 빈 데이터 워터마크", diffPixels(e1, e2) > 1)
        }
    }

    @Test
    fun templateAndToneSelection_persistInSharedPreferences() {
        val store = WorkoutStore(ctx)
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        store.save(WorkoutData(settings = WorkoutSettings(shareTemplate = ShareTemplate.GOLDEN.key, shareTone = ShareTone.MONO.key)))
        val loaded = store.load().settings
        assertEquals(ShareTemplate.GOLDEN.key, loaded.shareTemplate)
        assertEquals(ShareTone.MONO.key, loaded.shareTone)
        assertEquals(ShareTemplate.GOLDEN, ShareTemplate.from(loaded.shareTemplate))
        assertEquals(ShareTone.MONO, ShareTone.from(loaded.shareTone))

        // 마지막 선택이 새 템플릿이어도 옵션으로 그대로 이어진다
        val opts = ShareExport.optionsFrom(loaded)
        assertEquals(ShareTemplate.GOLDEN, opts.template)
        assertEquals(ShareTone.MONO, opts.tone)

        // 알 수 없는 키는 기본값으로 안전하게 되돌린다
        assertEquals(ShareTemplate.GLASS, ShareTemplate.from("unknown"))
        assertEquals(ShareTone.ORIGINAL, ShareTone.from("unknown"))
        assertEquals(ShareTemplate.GLASS, ShareTemplate.from(null))
        assertEquals(ShareTone.ORIGINAL, ShareTone.from(null))
        // 기본 설정은 기존과 동일(글래스·원본)
        assertEquals(ShareTemplate.GLASS, ShareTemplate.from(WorkoutSettings().shareTemplate))
        assertEquals(ShareTone.ORIGINAL, ShareTone.from(WorkoutSettings().shareTone))

        // 모든 템플릿 키가 서로 겹치지 않고 왕복한다
        val keys = ShareTemplate.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        keys.forEach { assertEquals(it, ShareTemplate.from(it).key) }
        val toneKeys = ShareTone.entries.map { it.key }
        assertEquals(toneKeys.size, toneKeys.toSet().size)
        toneKeys.forEach { assertEquals(it, ShareTone.from(it).key) }
        // 기존 3종 키는 그대로 유지된다
        assertEquals(ShareTemplate.GLASS, ShareTemplate.from("glass"))
        assertEquals(ShareTemplate.POLAROID, ShareTemplate.from("polaroid"))
        assertEquals(ShareTemplate.BADGE, ShareTemplate.from("badge"))
        assertTrue("신규 7종", NEW_TEMPLATES.size == 7 && NEW_TEMPLATES.all { it.isNew })
        assertTrue("기존 3종은 NEW 아님", listOf(ShareTemplate.GLASS, ShareTemplate.POLAROID, ShareTemplate.BADGE).none { it.isNew })
    }

    @Test
    fun cardDataBuilder_fillsStructuredFieldsForNewTemplates() {
        val today = LocalDate.of(2026, 12, 27)
        WorkoutClock.todayOverride = today
        try {
            val data = WorkoutData(
                records = mapOf(
                    LocalDate.of(2026, 12, 25) to DayRecord(LocalDate.of(2026, 12, 25), listOf("running"), "출근 전 러닝", 72.4, 18.2, 33.1),
                    LocalDate.of(2026, 12, 26) to DayRecord(LocalDate.of(2026, 12, 26), listOf("pilates")),
                    today to DayRecord(today, listOf("weights", "running"), "가슴", 72.0, 18.1, 33.2),
                ),
            )
            val card = ShareExport.buildCardData(ctx, data, today)
            assertEquals("2026-12-27", card.isoDate)
            assertEquals(3, card.monthDays)
            assertEquals(3, card.streakDays)
            assertEquals("12월", card.monthName)
            assertEquals("일", card.weekdayLabel)
            assertTrue(card.journalLabel.isNotBlank())
            assertTrue(card.editorialTitle.isNotBlank())
            assertTrue(card.editorialIssue.contains("12") && card.editorialIssue.contains("2026"))
            assertTrue(card.monthStatLabel.isNotBlank())
            assertTrue(card.streakStatLabel.isNotBlank())
            // 기본 옵션의 톤은 원본
            assertEquals(ShareTone.ORIGINAL, ShareExport.optionsFrom(WorkoutSettings()).tone)
        } finally {
            WorkoutClock.todayOverride = null
        }
    }

    /** 실제 생성 샘플 사진(있으면) 위에 신규 템플릿을 합성해 검수용 PNG 로 저장한다. */
    @Test
    fun newTemplates_renderSampleComposites_forReview() {
        val outDir: File = run {
            val env = System.getenv("SCREENSHOT_OUT_DIR")
            val candidates = listOfNotNull(
                env?.takeIf { it.isNotBlank() }?.let { File(it) },
                File("/workspace/downloads/workout-calendar-store-v1.0.10").takeIf { File("/workspace/downloads").isDirectory },
                File("build/screenshots-robolectric-render"),
            )
            candidates.firstOrNull { it.isDirectory || it.mkdirs() } ?: File("build/screenshots-robolectric-render").apply { mkdirs() }
        }
        val sampleDir = File(outDir, "samples").apply { mkdirs() }

        val today = LocalDate.of(2026, 12, 27)
        WorkoutClock.todayOverride = today
        try {
            val data = WorkoutData(
                records = mapOf(
                    today to DayRecord(today, listOf("weights", "running"), "아침 5km + 웨이트 50분", 72.0, 18.1, 33.2),
                    LocalDate.of(2026, 12, 26) to DayRecord(LocalDate.of(2026, 12, 26), listOf("running")),
                    LocalDate.of(2026, 12, 24) to DayRecord(LocalDate.of(2026, 12, 24), listOf("weights")),
                ),
            )
            val card = ShareExport.buildCardData(ctx, data, today)

            val gymFile = File("/workspace/downloads/workout-sample-photo-gym.png")
            val runFile = File("/workspace/downloads/workout-sample-photo-run.png")
            val gym: Bitmap = if (gymFile.isFile) BitmapFactory.decodeFile(gymFile.absolutePath) else fakePhoto(864, 1152)
            val run: Bitmap = if (runFile.isFile) BitmapFactory.decodeFile(runFile.absolutePath) else fakePhoto(864, 1152)

            val plan = listOf(
                Triple("sample_01_cinematic", ShareTemplate.CINEMATIC, gym),
                Triple("sample_02_film", ShareTemplate.FILM, gym),
                Triple("sample_03_editorial", ShareTemplate.EDITORIAL, gym),
                Triple("sample_04_frost", ShareTemplate.FROST, gym),
                Triple("sample_05_swiss", ShareTemplate.SWISS, run),
                Triple("sample_06_mood", ShareTemplate.MOOD, run),
                Triple("sample_07_golden", ShareTemplate.GOLDEN, run),
            )
            for ((name, t, photo) in plan) {
                val bmp = ShareCardRenderer.render(card, ShareCardOptions(ratio = ShareRatio.FEED, template = t, showBody = true), photo)
                val file = File(sampleDir, "$name.png")
                FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
                assertTrue("$name 저장", file.length() > 20_000)
                println("SAMPLE ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
            }
            // 톤 비교 샘플 + 스토리 비율 샘플
            val extras = listOf(
                Triple("sample_08_cinematic_mono", ShareCardOptions(ratio = ShareRatio.FEED, template = ShareTemplate.CINEMATIC, showBody = true, tone = ShareTone.MONO), gym),
                Triple("sample_09_golden_story", ShareCardOptions(ratio = ShareRatio.STORY, template = ShareTemplate.GOLDEN, showBody = true, tone = ShareTone.CINEMATIC), run),
                Triple("sample_10_editorial_nophoto", ShareCardOptions(ratio = ShareRatio.FEED, template = ShareTemplate.EDITORIAL, showBody = true), null),
            )
            for ((name, o, photo) in extras) {
                val bmp = ShareCardRenderer.render(card, o, photo)
                val file = File(sampleDir, "$name.png")
                FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
                assertTrue("$name 저장", file.length() > 20_000)
                println("SAMPLE ${file.absolutePath} ${bmp.width}x${bmp.height} ${file.length()} bytes")
            }
        } finally {
            WorkoutClock.todayOverride = null
        }
    }
}
