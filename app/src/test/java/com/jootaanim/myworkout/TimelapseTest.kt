package com.jootaanim.myworkout

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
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
class TimelapseTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 27)
    private lateinit var root: File

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = today
        root = File(ctx.cacheDir, "tl_test_${System.nanoTime()}").apply { mkdirs() }
        File(ctx.filesDir, TimelapsePhotoStore.DIR_NAME).deleteRecursively()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        root.deleteRecursively()
        File(ctx.filesDir, TimelapsePhotoStore.DIR_NAME).deleteRecursively()
    }

    private fun solid(w: Int, h: Int, color: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(color)
        return bmp
    }

    private fun photoStore(): TimelapsePhotoStore = TimelapsePhotoStore(root)

    private fun addPhoto(store: TimelapsePhotoStore, date: String, ts: Long, color: Int = Color.rgb(90, 140, 230)): TimelapsePhoto {
        val p = store.addPhoto(LocalDate.parse(date), solid(120, 90, color), timestamp = ts)
        assertNotNull("photo added $date", p)
        return p!!
    }

    private fun typesForKoTab(): List<WorkoutType> = defaultTypes(ctx.resources)

    // ───────────────────────── 사진 보관소 ─────────────────────────

    @Test
    fun photoStore_addMultiplePerDate_sortedByDateAndTime_andPersists() {
        val store = photoStore()
        addPhoto(store, "2026-12-26", 2000)
        addPhoto(store, "2026-12-24", 1000)
        addPhoto(store, "2026-12-26", 1000)
        addPhoto(store, "2026-12-27", 3000)

        val all = store.allPhotos()
        assertEquals(4, all.size)
        assertEquals(
            listOf("2026-12-24", "2026-12-26", "2026-12-26", "2026-12-27"),
            all.map { it.date.toString() },
        )
        // 같은 날짜 안에서는 저장 시각(파일명) 순
        val d26 = store.photosForDate(LocalDate.parse("2026-12-26"))
        assertEquals(listOf("1000_0.jpg", "2000_0.jpg"), d26.map { it.file.name })
        assertEquals(listOf("2026-12-24", "2026-12-26", "2026-12-27"), store.datesWithPhotos().map { it.toString() })
        assertEquals(4, store.count())
        // 날짜 폴더 구조 (filesDir/timelapse_photos/yyyy-MM-dd)
        assertTrue(File(store.dirFor(LocalDate.parse("2026-12-26")), "1000_0.jpg").isFile)

        // 새 인스턴스(앱 재시작)에서도 그대로 보인다
        val reopened = TimelapsePhotoStore(root)
        assertEquals(all.map { it.file.absolutePath }, reopened.allPhotos().map { it.file.absolutePath })
        val decoded = TimelapsePhotoStore.decodeSampled(all[0].file, 256)
        assertNotNull(decoded)
        assertTrue(decoded!!.width > 0 && decoded.height > 0)
        // 잘못된 날짜 폴더·사진이 아닌 파일은 무시
        File(root, "not-a-date").mkdirs()
        File(store.dirFor(LocalDate.parse("2026-12-26")), "notes.txt").writeText("x")
        assertEquals(4, reopened.allPhotos().size)
    }

    @Test
    fun photoStore_replaceKeepsPositionAndChangesImage_deleteCleansEmptyFolder() {
        val store = photoStore()
        val a = addPhoto(store, "2026-12-27", 1000, Color.rgb(40, 90, 220))
        val b = addPhoto(store, "2026-12-27", 2000, Color.rgb(40, 90, 220))
        val before = a.file.readBytes()

        val replaced = store.replacePhoto(a, solid(120, 90, Color.rgb(240, 60, 40)))
        assertNotNull(replaced)
        assertEquals(a.file.absolutePath, replaced!!.file.absolutePath)
        assertEquals(listOf(a.file.name, b.file.name), store.photosForDate(LocalDate.parse("2026-12-27")).map { it.file.name })
        assertNotEquals(before.toList(), a.file.readBytes().toList())
        val px = TimelapsePhotoStore.decodeSampled(a.file, 256)!!.getPixel(60, 45)
        assertTrue("교체된 사진은 빨간색: ${Integer.toHexString(px)}", Color.red(px) > 180 && Color.blue(px) < 120)

        assertTrue(store.deletePhoto(a))
        assertEquals(1, store.count())
        assertTrue(store.deletePhoto(b))
        assertEquals(0, store.count())
        assertFalse("빈 날짜 폴더는 정리된다", store.dirFor(LocalDate.parse("2026-12-27")).exists())
        // 없는 사진 삭제도 안전하게 true
        assertTrue(store.deletePhoto(b))
    }

    @Test
    fun photoStore_scaleDownKeepsAspectRatio() {
        val big = solid(4000, 3000, Color.BLUE)
        val small = TimelapsePhotoStore.scaleDown(big, 1600)
        assertEquals(1600, small.width)
        assertEquals(1200, small.height)
        val same = solid(800, 600, Color.GREEN)
        assertTrue(TimelapsePhotoStore.scaleDown(same, 1600) === same)
    }

    // ───────────────────────── 기간 필터·프레임 ─────────────────────────

    @Test
    fun buildFrames_sortsAscending_andFiltersByRange_includingBoundaries() {
        val store = photoStore()
        addPhoto(store, "2026-12-27", 5000)
        addPhoto(store, "2026-09-01", 1000)
        addPhoto(store, "2026-11-28", 2000) // today-29 → 최근 30일 경계 포함
        addPhoto(store, "2026-11-27", 3000) // today-30 → 30일 밖, 90일 안
        addPhoto(store, "2026-12-20", 4000)
        val all = store.allPhotos().shuffled() // 순서가 섞여 있어도
        val types = typesForKoTab()

        val framesAll = TimelapseCalculator.buildFrames(all, emptyMap(), TimelapseOptions(range = TimelapseRange.ALL), today, types)
        assertEquals(5, framesAll.size)
        assertEquals(framesAll.map { it.date }.sorted(), framesAll.map { it.date })
        assertEquals(listOf(1, 2, 3, 4, 5), framesAll.map { it.dayNumber })

        val f30 = TimelapseCalculator.buildFrames(all, emptyMap(), TimelapseOptions(range = TimelapseRange.DAYS_30), today, types)
        assertEquals(listOf("2026-11-28", "2026-12-20", "2026-12-27"), f30.map { it.date.toString() })
        assertEquals(listOf(1, 2, 3), f30.map { it.dayNumber })

        val f90 = TimelapseCalculator.buildFrames(all, emptyMap(), TimelapseOptions(range = TimelapseRange.DAYS_90), today, types)
        assertEquals(listOf("2026-11-27", "2026-11-28", "2026-12-20", "2026-12-27"), f90.map { it.date.toString() })

        val custom = TimelapseCalculator.buildFrames(
            all, emptyMap(),
            TimelapseOptions(
                range = TimelapseRange.CUSTOM,
                customStart = LocalDate.parse("2026-11-28"),
                customEnd = LocalDate.parse("2026-12-20"),
            ),
            today, types,
        )
        assertEquals(listOf("2026-11-28", "2026-12-20"), custom.map { it.date.toString() })
        assertEquals(listOf(1, 2), custom.map { it.dayNumber })

        // 오늘보다 미래 날짜 사진은 최근 30/90일 필터에서 빠진다 (ALL 에서는 포함)
        val future = TimelapseCalculator.filterPhotos(all, TimelapseRange.DAYS_30, today)
        assertTrue(future.all { !it.date.isAfter(today) })
    }

    @Test
    fun buildFrames_attachesThatDaysRecord_metricsAndEmojis() {
        val store = photoStore()
        addPhoto(store, "2026-12-25", 1000)
        addPhoto(store, "2026-12-27", 2000)
        val records = mapOf(
            LocalDate.parse("2026-12-27") to DayRecord(
                date = LocalDate.parse("2026-12-27"),
                typeIds = listOf("weights", "running", "pilates"),
                memo = "아침",
                weightKg = 72.4,
                bodyFat = 18.2,
                muscleKg = 33.1,
            ),
        )
        val frames = TimelapseCalculator.buildFrames(store.allPhotos(), records, TimelapseOptions(), today, typesForKoTab())
        assertEquals(2, frames.size)
        assertNull(frames[0].weightKg)
        assertTrue(frames[0].typeEmojis.isEmpty())
        val f = frames[1]
        assertEquals(LocalDate.parse("2026-12-27"), f.date)
        assertEquals(2, f.dayNumber)
        assertEquals(72.4, f.weightKg!!, 0.0001)
        assertEquals(18.2, f.bodyFat!!, 0.0001)
        assertEquals(33.1, f.muscleKg!!, 0.0001)
        assertEquals(listOf("🏋️", "🏃", "🧘"), f.typeEmojis)
    }

    @Test
    fun canEncode_requiresAtLeastTwoPhotos() {
        assertFalse(TimelapseCalculator.canEncode(emptyList()))
        val one = TimelapseFrame(LocalDate.parse("2026-12-27"), 1, TimelapsePhoto(LocalDate.parse("2026-12-27"), File(root, "a.jpg")))
        assertFalse(TimelapseCalculator.canEncode(listOf(one)))
        val two = one.copy(dayNumber = 2, photo = one.photo.copy(file = File(root, "b.jpg")))
        assertTrue(TimelapseCalculator.canEncode(listOf(one, two)))
        assertNull(TimelapsePlan.from(listOf(one), TimelapseOptions()))
        assertNotNull(TimelapsePlan.from(listOf(one, two), TimelapseOptions()))
        // 직접 선택 기간 기본값
        val store = photoStore()
        addPhoto(store, "2026-12-10", 1000)
        addPhoto(store, "2026-12-27", 2000)
        assertEquals(LocalDate.parse("2026-12-10") to today, TimelapseCalculator.defaultCustomRange(store.allPhotos(), today))
        assertEquals(today.minusDays(13) to today, TimelapseCalculator.defaultCustomRange(emptyList(), today))
    }

    // ───────────────────────── 프레임 렌더러 ─────────────────────────

    private fun samplePhotoOrange(w: Int = 900, h: Int = 1200): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(255, 140, 60))
        val p = android.graphics.Paint().apply { color = Color.rgb(40, 90, 200) }
        c.drawCircle(w / 2f, h / 2f, w / 3f, p)
        return bmp
    }

    private fun sampleFrame(): TimelapseFrame {
        val date = LocalDate.parse("2026-12-27")
        return TimelapseFrame(
            date = date,
            dayNumber = 15,
            photo = TimelapsePhoto(date, root.resolve("frame.jpg")),
            weightKg = 72.4,
            bodyFat = 18.2,
            muscleKg = 33.1,
            typeEmojis = listOf("🏋️", "🏃"),
        )
    }

    private fun sampleLabels(): TimelapseFrameLabels = TimelapseFrameLabels(
        dateText = "2026.12.27",
        dayText = "DAY 15",
        bodyLabels = listOf("몸무게 72.4 kg", "체지방률 18.2 %", "근력량 33.1 kg"),
        emojis = listOf("🏋️", "🏃"),
        watermark = "초간단운동달력",
    )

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

    private fun orangePixels(bmp: Bitmap): Int {
        var orange = 0
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val c = bmp.getPixel(x, y)
                if (Color.red(c) > 190 && Color.green(c) in 80..190 && Color.blue(c) < 120) orange++
                x += 11
            }
            y += 11
        }
        return orange
    }

    @Test
    fun renderer_ratios_coverPhoto_andPreviewScale() {
        val photo = samplePhotoOrange()
        for (ratio in TimelapseRatio.entries) {
            val bmp = TimelapseRenderer.render(photo, TimelapseOptions(ratio = ratio), sampleLabels())
            assertEquals(ratio.width, bmp.width)
            assertEquals(ratio.height, bmp.height)
            assertEquals("모서리까지 불투명", 255, Color.alpha(bmp.getPixel(2, 2)))
            assertEquals(255, Color.alpha(bmp.getPixel(ratio.width - 3, ratio.height - 3)))
            // 사진이 캔버스 전체를 덮는다 (가운데 주황/파랑 영역이 충분히 크다)
            assertTrue("사진 픽셀 부족 $ratio", orangePixels(bmp) > 200)
        }
        val small = TimelapseRenderer.render(photo, TimelapseOptions(ratio = TimelapseRatio.PORTRAIT), sampleLabels(), scale = 0.5f)
        assertEquals(360, small.width)
        assertEquals(640, small.height)
        // 정사각 캔버스를 세로 사진이 채워도 빈 곳이 없이 불투명
        val fromLandscape = TimelapseRenderer.render(solid(1200, 600, Color.rgb(20, 30, 40)), TimelapseOptions(ratio = TimelapseRatio.SQUARE), sampleLabels())
        assertEquals(255, Color.alpha(fromLandscape.getPixel(360, 360)))
    }

    @Test
    fun renderer_overlayToggles_andTexts_changeTheFrame() {
        val photo = samplePhotoOrange()
        val opts = TimelapseOptions()
        val base = TimelapseRenderer.render(photo, opts, sampleLabels())

        val noDate = TimelapseRenderer.render(photo, opts.copy(showDate = false), sampleLabels())
        assertTrue("날짜 토글", diffPixels(base, noDate) > 30)
        val noDay = TimelapseRenderer.render(photo, opts.copy(showDay = false), sampleLabels())
        assertTrue("D-day 토글", diffPixels(base, noDay) > 30)
        val noBody = TimelapseRenderer.render(photo, opts.copy(showBody = false), sampleLabels())
        assertTrue("체성분·운동 토글", diffPixels(base, noBody) > 80)

        // 날짜 문구가 실제로 그려진다
        val otherDate = TimelapseRenderer.render(photo, opts, sampleLabels().copy(dateText = "2027.01.01"))
        assertTrue(diffPixels(base, otherDate) > 10)
        // D-day 번호가 실제로 그려진다
        val otherDay = TimelapseRenderer.render(photo, opts, sampleLabels().copy(dayText = "DAY 150"))
        assertTrue(diffPixels(base, otherDay) > 10)
        // 체성분·이모지가 없으면 배지가 그려지지 않는다 (토글 ON 이어도 차이가 난다)
        val thin = TimelapseRenderer.render(photo, opts, sampleLabels().copy(bodyLabels = emptyList(), emojis = emptyList()))
        assertTrue(diffPixels(base, thin) > 80)
        // 워터마크 문구도 반영된다
        val otherMark = TimelapseRenderer.render(photo, opts, sampleLabels().copy(watermark = "다른이름"))
        assertTrue(diffPixels(base, otherMark) > 5)
        // 아주 긴 문구(여러 줄로 감김)도 예외 없이 그려진다
        val longLabels = sampleLabels().copy(
            bodyLabels = listOf("Körpergewicht 72.4 kg", "Körperfett 18.2 %", "Muskelmasse 33.1 kg", "Krafttraining & Laufen"),
        )
        val longBmp = TimelapseRenderer.render(photo, TimelapseOptions(ratio = TimelapseRatio.SQUARE), longLabels)
        assertEquals(720, longBmp.width)
        assertTrue(diffPixels(base, longBmp) > 50)
    }

    @Test
    fun exportLabels_localizedTexts_unitsAndRecordSummary() {
        val frame = sampleFrame()
        val labels = TimelapseExport.buildLabels(ctx, frame, usePounds = false)
        assertEquals("2026.12.27", labels.dateText)
        assertEquals("DAY 15", labels.dayText)
        assertEquals(listOf("몸무게 72.4 kg", "체지방률 18.2 %", "근력량 33.1 kg"), labels.bodyLabels)
        assertEquals(listOf("🏋️", "🏃"), labels.emojis)
        assertEquals("초간단운동달력", labels.watermark)

        val lb = TimelapseExport.buildLabels(ctx, frame, usePounds = true)
        assertTrue("72.4kg=159.6lb: ${lb.bodyLabels[0]}", lb.bodyLabels[0].startsWith("몸무게 159.6 lb"))
        assertEquals("체지방률 18.2 %", lb.bodyLabels[1])
        assertTrue("33.1kg=73lb: ${lb.bodyLabels[2]}", lb.bodyLabels[2].startsWith("근력량 73 lb"))

        val res = ctx.resources
        val rec = DayRecord(LocalDate.parse("2026-12-27"), listOf("running"), "", 72.0, 18.1, 33.2)
        assertEquals("몸무게 72 kg · 체지방률 18.1 % · 근력량 33.2 kg", TimelapseExport.recordSummary(res, rec, false))
        assertEquals("", TimelapseExport.recordSummary(res, null, false))
        assertEquals("", TimelapseExport.recordSummary(res, DayRecord(LocalDate.parse("2026-12-27")), false))
    }

    // ───────────────────────── MP4 인코딩 계획·루프 ─────────────────────────

    @Test
    fun plan_fpsPtsAndDuration_followSpeedAndRatio() {
        val frames = List(5) { i ->
            val d = LocalDate.parse("2026-12-2${i + 1}")
            TimelapseFrame(d, i + 1, TimelapsePhoto(d, File(root, "p$i.jpg")))
        }
        val slow = TimelapsePlan.from(frames, TimelapseOptions(speed = TimelapseSpeed.SLOW, ratio = TimelapseRatio.SQUARE))!!
        assertEquals(1, slow.fps)
        assertEquals(1_000_000L, slow.frameDurationUs)
        assertEquals(5_000L, slow.totalDurationMs)
        assertEquals(listOf(0L, 1_000_000L, 2_000_000L, 3_000_000L, 4_000_000L), (0 until 5).map { slow.presentationTimeUs(it) })
        assertEquals(720, slow.width)
        assertEquals(720, slow.height)

        val normal = TimelapsePlan.from(frames, TimelapseOptions(speed = TimelapseSpeed.NORMAL, ratio = TimelapseRatio.PORTRAIT))!!
        assertEquals(2, normal.fps)
        assertEquals(500_000L, normal.frameDurationUs)
        assertEquals(2_500L, normal.totalDurationMs)
        assertEquals(720, normal.width)
        assertEquals(1280, normal.height)

        val fast = TimelapsePlan.from(frames, TimelapseOptions(speed = TimelapseSpeed.FAST))!!
        assertEquals(4, fast.fps)
        assertEquals(250_000L, fast.frameDurationUs)
        assertEquals(1_250L, fast.totalDurationMs)
        assertTrue((1 until 5).all { fast.presentationTimeUs(it) > fast.presentationTimeUs(it - 1) })
    }

    private class FakeBackend(
        var startOk: Boolean = true,
        var finishOk: Boolean = true,
        var failAtRender: Int = -1,
        var throwAtRender: Int = -1,
    ) : TimelapseCodecBackend {
        var started = 0
        var finished = 0
        var released = 0
        val rendered = ArrayList<Triple<Int, Long, Pair<Int, Int>>>()
        override fun start(): Boolean {
            started++
            return startOk
        }
        override fun renderFrame(index: Int, presentationTimeUs: Long, bitmap: Bitmap): Boolean {
            if (index == throwAtRender) throw IllegalStateException("boom")
            if (index == failAtRender) return false
            rendered.add(Triple(index, presentationTimeUs, bitmap.width to bitmap.height))
            return true
        }
        override fun finish(): Boolean {
            finished++
            return finishOk
        }
        override fun release() {
            released++
        }
    }

    private fun frameList(n: Int): List<TimelapseFrame> = List(n) { i ->
        val d = LocalDate.parse("2026-12-01").plusDays(i.toLong())
        TimelapseFrame(d, i + 1, TimelapsePhoto(d, File(root, "p$i.jpg")))
    }

    @Test
    fun encoder_success_iteratesFramesInOrder_withPtsAndProgress_andReleases() {
        val backend = FakeBackend()
        val progress = ArrayList<Pair<Int, Int>>()
        val out = File(root, "out/test.mp4")
        val frames = frameList(4)
        var factoryCalls = 0
        var capturedPlan: TimelapsePlan? = null
        val result = TimelapseEncoder.encode(
            frames = frames,
            options = TimelapseOptions(speed = TimelapseSpeed.FAST, ratio = TimelapseRatio.PORTRAIT),
            outFile = out,
            renderFrame = { _, plan ->
                capturedPlan = plan
                Bitmap.createBitmap(plan.width, plan.height, Bitmap.Config.ARGB_8888)
            },
            onProgress = { done, total -> progress.add(done to total) },
            createBackend = { file, plan ->
                factoryCalls++
                assertEquals(out.absolutePath, file.absolutePath)
                assertEquals(720, plan.width)
                assertEquals(1280, plan.height)
                assertEquals(4, plan.fps)
                backend
            },
        )
        assertEquals(TimelapseEncodeResult.SUCCESS, result)
        assertEquals(1, factoryCalls)
        assertEquals(1, backend.started)
        assertEquals(1, backend.finished)
        assertEquals(1, backend.released)
        assertEquals(4, backend.rendered.size)
        assertEquals(listOf(0, 1, 2, 3), backend.rendered.map { it.first })
        assertEquals(listOf(0L, 250_000L, 500_000L, 750_000L), backend.rendered.map { it.second })
        assertTrue(backend.rendered.all { it.third == (720 to 1280) })
        assertEquals(listOf(1 to 4, 2 to 4, 3 to 4, 4 to 4), progress)
        assertTrue(out.parentFile!!.isDirectory)
        assertEquals(4, capturedPlan!!.frameCount)
        assertEquals(1_000L, capturedPlan!!.totalDurationMs)
    }

    @Test
    fun encoder_failurePaths_releaseBackendAndReturnClearResults() {
        val out = File(root, "fail/out.mp4")
        val frames = frameList(3)
        val listener: (TimelapseFrame, TimelapsePlan) -> Bitmap = { _, plan ->
            Bitmap.createBitmap(plan.width, plan.height, Bitmap.Config.ARGB_8888)
        }

        // 1) 사진 1장 이하 → NEED_MORE_PHOTOS, 백엔드 생성조차 안 함
        var created = 0
        val tooFew = TimelapseEncoder.encode(
            frames = frameList(1), options = TimelapseOptions(), outFile = out,
            renderFrame = listener, createBackend = { _, _ -> created++; FakeBackend() },
        )
        assertEquals(TimelapseEncodeResult.NEED_MORE_PHOTOS, tooFew)
        assertEquals(0, created)

        // 2) start 실패 → FAILED, release 호출
        val badStart = FakeBackend(startOk = false)
        assertEquals(
            TimelapseEncodeResult.FAILED,
            TimelapseEncoder.encode(frames, TimelapseOptions(), out, listener, createBackend = { _, _ -> badStart }),
        )
        assertEquals(0, badStart.finished)
        assertEquals(1, badStart.released)

        // 3) 중간 프레임 렌더 실패 → FAILED, finish 없이 release
        val badRender = FakeBackend(failAtRender = 1)
        assertEquals(
            TimelapseEncodeResult.FAILED,
            TimelapseEncoder.encode(frames, TimelapseOptions(), out, listener, createBackend = { _, _ -> badRender }),
        )
        assertEquals(1, badRender.rendered.size)
        assertEquals(0, badRender.finished)
        assertEquals(1, badRender.released)

        // 4) finish 실패 → FAILED, release
        val badFinish = FakeBackend(finishOk = false)
        assertEquals(
            TimelapseEncodeResult.FAILED,
            TimelapseEncoder.encode(frames, TimelapseOptions(), out, listener, createBackend = { _, _ -> badFinish }),
        )
        assertEquals(1, badFinish.finished)
        assertEquals(1, badFinish.released)

        // 5) 프레임 렌더 중 예외 → FAILED 로 감싸고 release
        val throwing = FakeBackend(throwAtRender = 2)
        assertEquals(
            TimelapseEncodeResult.FAILED,
            TimelapseEncoder.encode(frames, TimelapseOptions(), out, listener, createBackend = { _, _ -> throwing }),
        )
        assertEquals(2, throwing.rendered.size)
        assertEquals(1, throwing.released)

        // 6) 백엔드 생성 중 예외 → FAILED
        assertEquals(
            TimelapseEncodeResult.FAILED,
            TimelapseEncoder.encode(
                frames, TimelapseOptions(), out, listener,
                createBackend = { _, _ -> throw IllegalStateException("no codec") },
            ),
        )
    }

    @Test
    fun encodeToCache_returnsNullWhenLessThanTwoFrames() {
        val frames = frameList(1)
        assertNull(TimelapseExport.encodeToCache(ctx, frames, TimelapseOptions(), usePounds = false))
        assertNull(TimelapseExport.encodeToCache(ctx, emptyList(), TimelapseOptions(), usePounds = false))
    }

    // ───────────────────────── 저장·공유 ─────────────────────────

    @Test
    fun videoShareIntent_isVideoSendWithPermission_andChooserStarts() {
        val uri = Uri.parse("content://com.jootaanim.myworkout.fileprovider/timelapse/workout_timelapse.mp4")
        val intent = TimelapseExport.buildVideoShareIntent(ctx, uri)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("video/mp4", intent.type)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        @Suppress("DEPRECATION")
        assertEquals(uri, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals(uri, intent.clipData?.getItemAt(0)?.uri)

        // 캐시의 MP4 를 FileProvider URI 로 공유 시트에 띄운다
        resetFileProviderCache()
        val dir = File(ctx.cacheDir, "timelapse").apply { mkdirs() }
        val video = File(dir, "timelapse_test.mp4").apply { writeBytes(ByteArray(1024) { it.toByte() }) }
        assertTrue(TimelapseExport.shareVideo(ctx, video))
        val started = org.robolectric.Shadows.shadowOf(ctx as android.app.Application).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, started.action)
        video.delete()
    }

    /** Robolectric 은 테스트마다 cacheDir 이 달라지는데 FileProvider 가 static 캐시를 쓰므로 비워 준다. */
    private fun resetFileProviderCache() {
        try {
            val field = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            (field.get(null) as MutableMap<*, *>).clear()
        } catch (e: Exception) {
        }
    }

    @Test
    fun galleryContentValues_pointToMoviesMyWorkoutMp4() {
        val values = TimelapseExport.galleryContentValues("workout_timelapse_1.mp4")
        assertEquals("workout_timelapse_1.mp4", values.getAsString(android.provider.MediaStore.Video.Media.DISPLAY_NAME))
        assertEquals("video/mp4", values.getAsString(android.provider.MediaStore.Video.Media.MIME_TYPE))
        assertEquals("Movies/MyWorkout", values.getAsString(android.provider.MediaStore.Video.Media.RELATIVE_PATH))
        assertEquals(1, values.getAsInteger(android.provider.MediaStore.Video.Media.IS_PENDING))
        assertEquals("Movies/MyWorkout", TimelapseExport.GALLERY_FOLDER)
        assertEquals("2026.12.28", TimelapseExport.overlayDate(LocalDate.parse("2026-12-28")))
    }

    // ───────────────────────── 설정 저장·복원 ─────────────────────────

    @Test
    fun timelapseSettings_roundTripAndDefaultsForOlderData() {
        val settings = WorkoutSettings(
            timelapseRange = TimelapseRange.CUSTOM.key,
            timelapseSpeed = TimelapseSpeed.FAST.key,
            timelapseRatio = TimelapseRatio.PORTRAIT.key,
            timelapseShowDate = false,
            timelapseShowDay = true,
            timelapseShowBody = false,
            timelapseCustomStart = "2026-12-01",
            timelapseCustomEnd = "2026-12-27",
        )
        val back = WorkoutJson.decode(WorkoutJson.encode(WorkoutData(settings = settings))).settings
        assertEquals(settings, back)
        val opts = TimelapseExport.optionsFrom(back)
        assertEquals(TimelapseRange.CUSTOM, opts.range)
        assertEquals(LocalDate.parse("2026-12-01"), opts.customStart)
        assertEquals(LocalDate.parse("2026-12-27"), opts.customEnd)
        assertEquals(TimelapseSpeed.FAST, opts.speed)
        assertEquals(TimelapseRatio.PORTRAIT, opts.ratio)
        assertFalse(opts.showDate)
        assertTrue(opts.showDay)
        assertFalse(opts.showBody)

        // 예전 저장 데이터(타임랩스 키 없음)는 기본값으로 읽고, 알 수 없는 값도 기본값으로 보정
        val old = WorkoutJson.decode("{\"app\":\"simple-workout-calendar\",\"schema\":1,\"records\":[]}").settings
        assertEquals(WorkoutSettings(), old)
        assertEquals(TimelapseRange.ALL, TimelapseExport.optionsFrom(old).range)
        assertEquals(TimelapseSpeed.NORMAL, TimelapseExport.optionsFrom(old).speed)
        assertEquals(TimelapseRatio.SQUARE, TimelapseExport.optionsFrom(old).ratio)
        val weird = WorkoutJson.decode(
            "{\"records\":[],\"settings\":{\"timelapseRange\":\"nope\",\"timelapseSpeed\":\"nope\",\"timelapseRatio\":\"nope\",\"timelapseCustomStart\":\"bad\"}}"
        ).settings
        assertEquals("all", weird.timelapseRange)
        assertEquals("normal", weird.timelapseSpeed)
        assertEquals("square", weird.timelapseRatio)
        assertNull(TimelapseExport.optionsFrom(weird).customStart)
    }
}
