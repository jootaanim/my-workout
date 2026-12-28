package com.jootaanim.myworkout

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareCardRenderTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val data = ShareCardData(
        dateLabel = "12월 27일 (일)",
        typeLabels = listOf("🧘 필라테스", "🏃 러닝"),
        memo = "아침 5km 뛰고 필라테스",
        statsLabel = "이번 달 8일 운동 · 연속 3일",
        bodyLabels = listOf("몸무게 72.4 kg", "체지방률 18.2 %", "근력량 33.1 kg"),
        watermark = "초간단운동달력",
        emptyDayLabel = "이 날은 기록이 없어요. 달력에서 운동을 먼저 기록해 보세요.",
    )

    private fun fakePhoto(w: Int = 900, h: Int = 1200): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(255, 140, 60))
        val p = Paint().apply { color = Color.rgb(40, 90, 200) }
        c.drawCircle(w / 2f, h / 2f, w / 3f, p)
        return bmp
    }

    private fun opts(template: ShareTemplate, ratio: ShareRatio, body: Boolean = false) =
        ShareCardOptions(ratio = ratio, template = template, showBody = body)

    private fun nonBackgroundPixels(bmp: Bitmap): Int {
        val w = bmp.width
        val h = bmp.height
        var count = 0
        val step = 9
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val c = bmp.getPixel(x, y)
                if (Color.alpha(c) > 0) count++
                x += step
            }
            y += step
        }
        return count
    }

    private fun diffPixels(a: Bitmap, b: Bitmap): Int {
        var d = 0
        var y = 0
        while (y < a.height) {
            var x = 0
            while (x < a.width) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) d++
                x += 7
            }
            y += 7
        }
        return d
    }

    @Test
    fun render_allTemplatesAndRatios_withoutPhoto() {
        for (template in ShareTemplate.entries) {
            for (ratio in ShareRatio.entries) {
                val bmp = ShareCardRenderer.render(data, opts(template, ratio), null)
                assertEquals(ratio.width, bmp.width)
                assertEquals(ratio.height, bmp.height)
                // 비어 있지 않은 실제 그림이 그려졌다
                assertTrue("$template/$ratio pixels", nonBackgroundPixels(bmp) > 500)
                // 모서리 픽셀은 불투명 배경
                assertEquals(255, Color.alpha(bmp.getPixel(2, 2)))
            }
        }
    }

    @Test
    fun render_withPhoto_changesImageAndKeepsAspect() {
        val photo = fakePhoto()
        for (template in ShareTemplate.entries) {
            for (ratio in ShareRatio.entries) {
                val withPhoto = ShareCardRenderer.render(data, opts(template, ratio), photo)
                val without = ShareCardRenderer.render(data, opts(template, ratio), null)
                assertEquals(ratio.width, withPhoto.width)
                assertEquals(ratio.height, withPhoto.height)
                assertTrue("$template/$ratio photo differs", diffPixels(withPhoto, without) > 200)
                // 사진의 주황색이 화면 어딘가에 보인다 (템플릿이 사진을 덮어 버리지 않는다)
                var orange = 0
                var y = 0
                while (y < withPhoto.height) {
                    var x = 0
                    while (x < withPhoto.width) {
                        val c = withPhoto.getPixel(x, y)
                        if (Color.red(c) > 200 && Color.green(c) in 90..190 && Color.blue(c) < 120) orange++
                        x += 11
                    }
                    y += 11
                }
                assertTrue("$template/$ratio orange photo pixels=$orange", orange > 20)
            }
        }
    }

    @Test
    fun render_bodyData_offByDefaultOnWithToggle() {
        for (template in ShareTemplate.entries) {
            val off = ShareCardRenderer.render(data, opts(template, ShareRatio.FEED, body = false), null)
            val on = ShareCardRenderer.render(data, opts(template, ShareRatio.FEED, body = true), null)
            assertTrue("$template body hidden by default", diffPixels(off, on) > 50)
        }
    }

    @Test
    fun render_togglesAndWatermark_changeCard() {
        val base = ShareCardRenderer.render(data, opts(ShareTemplate.GLASS, ShareRatio.FEED), null)
        assertTrue(diffPixels(base, ShareCardRenderer.render(data, opts(ShareTemplate.GLASS, ShareRatio.FEED).copy(showDate = false), null)) > 30)
        assertTrue(diffPixels(base, ShareCardRenderer.render(data, opts(ShareTemplate.GLASS, ShareRatio.FEED).copy(showTypes = false), null)) > 30)
        assertTrue(diffPixels(base, ShareCardRenderer.render(data, opts(ShareTemplate.GLASS, ShareRatio.FEED).copy(showMemo = false), null)) > 30)
        assertTrue(diffPixels(base, ShareCardRenderer.render(data, opts(ShareTemplate.GLASS, ShareRatio.FEED).copy(showStats = false), null)) > 30)
        // 워터마크 문구가 실제로 그려진다 (문구를 바꾸면 그림이 달라진다)
        val otherMark = ShareCardRenderer.render(data.copy(watermark = "다른이름"), opts(ShareTemplate.GLASS, ShareRatio.FEED), null)
        assertTrue(diffPixels(base, otherMark) > 5)
        val otherTpl = ShareCardRenderer.render(data.copy(watermark = "다른이름"), opts(ShareTemplate.POLAROID, ShareRatio.FEED), null)
        assertTrue(diffPixels(ShareCardRenderer.render(data, opts(ShareTemplate.POLAROID, ShareRatio.FEED), null), otherTpl) > 5)
        val otherBadge = ShareCardRenderer.render(data.copy(watermark = "다른이름"), opts(ShareTemplate.BADGE, ShareRatio.FEED), null)
        assertTrue(diffPixels(ShareCardRenderer.render(data, opts(ShareTemplate.BADGE, ShareRatio.FEED), null), otherBadge) > 5)
    }

    @Test
    fun render_emptyDayAndPreviewScale() {
        val empty = data.copy(typeLabels = emptyList(), memo = "", bodyLabels = emptyList())
        for (template in ShareTemplate.entries) {
            val bmp = ShareCardRenderer.render(empty, opts(template, ShareRatio.FEED), null)
            assertEquals(1080, bmp.width)
            assertTrue(nonBackgroundPixels(bmp) > 300)
        }
        // 미리보기용 축소 렌더
        val small = ShareCardRenderer.render(data, opts(ShareTemplate.GLASS, ShareRatio.STORY), null, scale = 0.5f)
        assertEquals(540, small.width)
        assertEquals(960, small.height)
    }

    @Test
    fun cardDataBuilder_buildsLocalizedLabelsAndRespectsUnitsAndPrivacy() {
        val today = LocalDate.of(2026, 12, 27)
        WorkoutClock.todayOverride = today
        try {
            val data = WorkoutData(
                records = mapOf(
                    LocalDate.of(2026, 12, 25) to DayRecord(LocalDate.of(2026, 12, 25), listOf("running"), "출근 전 러닝", 72.4, 18.2, 33.1),
                    LocalDate.of(2026, 12, 26) to DayRecord(LocalDate.of(2026, 12, 26), listOf("pilates")),
                    today to DayRecord(today, listOf("weights", "running"), "가슴", 72.0, 18.1, 33.2),
                ),
                settings = WorkoutSettings(customTypes = listOf(WorkoutType("c_1", "클라이밍", "🧗", 4, false))),
            )
            val card = ShareExport.buildCardData(ctx, data, today)
            assertEquals("12월 27일 (일)", card.dateLabel)
            assertEquals(listOf("🏋️ 웨이트", "🏃 러닝"), card.typeLabels)
            assertEquals("가슴", card.memo)
            // 12월 운동일 3일, 연속 3일(25·26·27)
            assertEquals("이번 달 3일 운동 · 연속 3일", card.statsLabel)
            assertEquals(listOf("몸무게 72 kg", "체지방률 18.1 %", "근력량 33.2 kg"), card.bodyLabels)
            assertEquals("초간단운동달력", card.watermark)
            assertTrue(card.emptyDayLabel.contains("이 날은 기록이 없어요"))

            // lb 단위 설정이면 몸무게·근력량을 변환해서 보여 준다
            val lbCard = ShareExport.buildCardData(ctx, data.copy(settings = data.settings.copy(usePounds = true)), today)
            assertTrue(lbCard.bodyLabels[0].startsWith("몸무게 158.7 lb"))
            assertTrue(lbCard.bodyLabels[1] == "체지방률 18.1 %")
            assertTrue(lbCard.bodyLabels[2].startsWith("근력량 73.2 lb"))

            // 기록 없는 날
            val emptyCard = ShareExport.buildCardData(ctx, data, LocalDate.of(2026, 12, 1))
            assertTrue(emptyCard.typeLabels.isEmpty())
            assertEquals("", emptyCard.memo)
            assertTrue(emptyCard.bodyLabels.isEmpty())

            // 기본 옵션: 체성분은 꺼져 있다 (프라이버시)
            val o = ShareExport.optionsFrom(WorkoutSettings())
            assertEquals(ShareRatio.FEED, o.ratio)
            assertEquals(ShareTemplate.GLASS, o.template)
            assertTrue(o.showDate && o.showTypes && o.showMemo && o.showStats)
            assertFalse(o.showBody)
        } finally {
            WorkoutClock.todayOverride = null
        }
    }

    @Test
    fun polaroidDecoration_staysInsideCard_neverLeaksToBackground() {
        val ground = Color.rgb(0xF2, 0xF4, 0xF6)
        for (ratio in ShareRatio.entries) {
            val bmp = ShareCardRenderer.render(data, opts(ShareTemplate.POLAROID, ratio), null)
            val w = bmp.width
            val h = bmp.height
            // 카드(흰 프레임) 바깥 네 모서리·가장자리에는 연회색 배경만 있어야 한다 — 파란 장식 원이 삐져나오지 않는다.
            val probes = listOf(
                2 to 2, w - 3 to 2, 2 to h - 3, w - 3 to h - 3,
                (w * 0.95f).toInt() to (h * 0.05f).toInt(),
                (w * 0.03f).toInt() to (h * 0.95f).toInt(),
                w / 2 to 2, w / 2 to h - 3, 2 to h / 2, w - 3 to h / 2,
            )
            for ((x, y) in probes) {
                assertEquals(
                    "폴라로이드 $ratio 배경 장식이 카드 밖으로 삐져나옴 ($x,$y)",
                    ground,
                    bmp.getPixel(x, y),
                )
            }
        }
    }

    @Test
    fun shareIntent_isImageSendWithPermissionGrant() {
        val uri = Uri.parse("content://com.jootaanim.myworkout.fileprovider/share/workout_card.png")
        val intent = ShareExport.buildShareIntent(ctx, uri)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        @Suppress("DEPRECATION")
        assertEquals(uri, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)
    }

    @Test
    fun shareBitmap_writesCacheFileAndOpensChooser() {
        // Robolectric 은 테스트마다 cacheDir 이 달라지는데 FileProvider 가 static 캐시를 쓰므로 비워 준다.
        try {
            val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            (field.get(null) as MutableMap<*, *>).clear()
        } catch (e: Exception) {
        }
        val bmp = ShareCardRenderer.render(data, opts(ShareTemplate.GLASS, ShareRatio.FEED), null, scale = 0.25f)
        assertTrue(ShareExport.shareBitmap(ctx, bmp, LocalDate.of(2026, 12, 27)))
        val file = java.io.File(ctx.cacheDir, "share/workout_card_2026-12-27.png")
        assertTrue(file.isFile && file.length() > 0)
        val started = org.robolectric.Shadows.shadowOf(ctx as android.app.Application).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, started.action)
    }
}
