package com.jootaanim.myworkout

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 타임랩스 문구·MP4 인코딩·갤러리 저장·공유.
 * 영상은 전부 기기 안에서 만들고(MediaCodec + MediaMuxer), 외부 서버나 API 를 쓰지 않는다.
 */
object TimelapseExport {

    /** 갤러리 저장 폴더 (Android 공용 Movies 아래). */
    const val GALLERY_FOLDER = "Movies/MyWorkout"
    const val MIME_MP4 = "video/mp4"

    private val OVERLAY_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd")

    /** "2026.12.28" — 오버레이 날짜 문구. */
    fun overlayDate(date: LocalDate): String = OVERLAY_DATE_FORMAT.format(date)

    fun parseDate(raw: String): LocalDate? = try {
        if (raw.isBlank()) null else LocalDate.parse(raw)
    } catch (e: Exception) {
        null
    }

    fun optionsFrom(settings: WorkoutSettings): TimelapseOptions = TimelapseOptions(
        range = TimelapseRange.from(settings.timelapseRange),
        customStart = parseDate(settings.timelapseCustomStart),
        customEnd = parseDate(settings.timelapseCustomEnd),
        speed = TimelapseSpeed.from(settings.timelapseSpeed),
        ratio = TimelapseRatio.from(settings.timelapseRatio),
        showDate = settings.timelapseShowDate,
        showDay = settings.timelapseShowDay,
        showBody = settings.timelapseShowBody,
    )

    /** 저장된 설정으로 전체 사진에서 타임랩스 프레임 목록을 만든다. */
    fun buildFrames(context: Context, data: WorkoutData, photos: List<TimelapsePhoto>, today: LocalDate): List<TimelapseFrame> {
        val res = context.resources
        return TimelapseCalculator.buildFrames(
            photos = photos,
            records = data.records,
            options = optionsFrom(data.settings),
            today = today,
            types = visibleTypes(res, data.settings),
        )
    }

    /** 프레임 오버레이 문구를 현재 언어로 만든다. */
    fun buildLabels(context: Context, frame: TimelapseFrame, usePounds: Boolean): TimelapseFrameLabels {
        val res = context.resources
        return TimelapseFrameLabels(
            dateText = overlayDate(frame.date),
            dayText = res.getString(R.string.timelapse_day_format, frame.dayNumber),
            bodyLabels = bodyMetricLabels(res, frame.weightKg, frame.bodyFat, frame.muscleKg, usePounds),
            emojis = frame.typeEmojis,
            watermark = res.getString(R.string.app_name),
        )
    }

    /** 그날 기록의 체성분 문구 — "몸무게 72 kg · 체지방률 18.1 % · 근력량 33.2 kg". 기록이 없으면 "". */
    fun recordSummary(res: Resources, record: DayRecord?, usePounds: Boolean): String {
        if (record == null || record.isEmpty) return ""
        return bodyMetricLabels(res, record.weightKg, record.bodyFat, record.muscleKg, usePounds).joinToString(" · ")
    }

    private fun bodyMetricLabels(
        res: Resources,
        weightKg: Double?,
        bodyFat: Double?,
        muscleKg: Double?,
        usePounds: Boolean,
    ): List<String> {
        val unit = Units.unitLabel(usePounds)
        val out = ArrayList<String>()
        weightKg?.let { out.add("${res.getString(R.string.field_weight)} ${Units.format(Units.toDisplay(it, usePounds))} $unit") }
        bodyFat?.let { out.add("${res.getString(R.string.field_body_fat)} ${Units.format(it)} %") }
        muscleKg?.let { out.add("${res.getString(R.string.field_muscle)} ${Units.format(Units.toDisplay(it, usePounds))} $unit") }
        return out
    }

    /** 프레임을 렌더해 캐시 폴더(`cacheDir/timelapse/`)에 무음 MP4 로 인코딩한다. 실패하면 null. */
    fun encodeToCache(
        context: Context,
        frames: List<TimelapseFrame>,
        options: TimelapseOptions,
        usePounds: Boolean,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
    ): File? {
        if (!TimelapseCalculator.canEncode(frames)) return null
        val dir = File(context.cacheDir, "timelapse").apply { mkdirs() }
        // 지난번 임시 영상 정리
        try {
            dir.listFiles()?.filter { it.isFile && it.name.startsWith("timelapse_") }?.forEach { it.delete() }
        } catch (e: Exception) {
        }
        val out = File(dir, "timelapse_${System.currentTimeMillis()}.mp4")
        val decoded = HashMap<String, Bitmap>()
        val result = TimelapseEncoder.encode(
            frames = frames,
            options = options,
            outFile = out,
            renderFrame = { frame, _ ->
                val photo = decoded.getOrPut(frame.photo.file.absolutePath) {
                    TimelapsePhotoStore.decodeSampled(frame.photo.file, maxSide = maxOf(options.ratio.width, options.ratio.height))
                        ?: throw IllegalStateException("photo missing: ${frame.photo.file.name}")
                }
                val labels = buildLabels(context, frame, usePounds)
                TimelapseRenderer.render(photo, options, labels, scale = 1f)
            },
            onProgress = onProgress,
        )
        decoded.values.forEach { runCatching { it.recycle() } }
        if (result != TimelapseEncodeResult.SUCCESS || !out.isFile || out.length() == 0L) {
            out.delete()
            return null
        }
        return out
    }

    /** Android 10+ MediaStore 에 넣는 값 (갤러리 Movies/MyWorkout). */
    fun galleryContentValues(displayName: String): ContentValues = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Video.Media.MIME_TYPE, MIME_MP4)
        put(MediaStore.Video.Media.RELATIVE_PATH, GALLERY_FOLDER)
        put(MediaStore.Video.Media.IS_PENDING, 1)
    }

    /**
     * 갤러리(Movies/MyWorkout)에 MP4 저장.
     * Android 10+ 는 MediaStore 로 권한 없이, 9 이하는 WRITE_EXTERNAL_STORAGE 가 필요하다.
     */
    fun saveVideoToGallery(
        context: Context,
        videoFile: File,
        displayName: String = "workout_timelapse_${System.currentTimeMillis()}.mp4",
    ): Uri? {
        return try {
            val resolver = context.contentResolver
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, galleryContentValues(displayName)) ?: return null
                val copied = resolver.openOutputStream(uri)?.use { out ->
                    videoFile.inputStream().use { input -> input.copyTo(out) }
                    true
                } ?: false
                if (!copied) {
                    runCatching { resolver.delete(uri, null, null) }
                    return null
                }
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                uri
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "MyWorkout").apply { mkdirs() }
                val dest = File(dir, displayName)
                videoFile.copyTo(dest, overwrite = true)
                Uri.fromFile(dest)
            }
        } catch (e: Exception) {
            null
        }
    }

    /** 인스타·카톡 등 SNS 공유용 ACTION_SEND 인텐트 (video/mp4). */
    fun buildVideoShareIntent(context: Context, uri: Uri): Intent = Intent(Intent.ACTION_SEND).apply {
        type = MIME_MP4
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri("workout_timelapse", uri)
    }

    /** 캐시의 MP4 를 FileProvider URI 로 공유 시트에 띄운다. */
    fun shareVideo(context: Context, videoFile: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
            val chooser = Intent.createChooser(buildVideoShareIntent(context, uri), null).apply {
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            false
        }
    }
}
