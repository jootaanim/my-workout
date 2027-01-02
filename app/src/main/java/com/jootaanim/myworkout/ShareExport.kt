package com.jootaanim.myworkout

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth

/** 인증샷 저장·공유·사진 불러오기 + 카드 문구 만들기. */
object ShareExport {

    /** shareDate 의 기록으로 인증샷 문구를 만든다(현재 언어 리소스 기준). */
    fun buildCardData(context: Context, data: WorkoutData, date: LocalDate): ShareCardData {
        val res = context.resources
        val settings = data.settings
        val record = data.records[date]
        val all = allTypes(res, settings)
        val typeLabels = record?.typeIds?.mapNotNull { id ->
            all.firstOrNull { it.id == id }?.let { "${it.emoji} ${it.name}" }
        } ?: emptyList()

        val monthDays = WorkoutCalculator.monthlyWorkoutDays(data.records, YearMonth.from(date))
        val streak = WorkoutCalculator.streak(data.records, WorkoutClock.today())
        val statsLabel = res.getString(R.string.share_stats_format, monthDays, streak)

        val usePounds = settings.usePounds
        val unit = Units.unitLabel(usePounds)
        val bodyLabels = ArrayList<String>()
        record?.weightKg?.let {
            bodyLabels.add("${res.getString(R.string.field_weight)} ${Units.format(Units.toDisplay(it, usePounds))} $unit")
        }
        record?.bodyFat?.let {
            bodyLabels.add("${res.getString(R.string.field_body_fat)} ${Units.format(it)} %")
        }
        record?.muscleKg?.let {
            bodyLabels.add("${res.getString(R.string.field_muscle)} ${Units.format(Units.toDisplay(it, usePounds))} $unit")
        }

        return ShareCardData(
            dateLabel = DateLabels.fullDate(res, date),
            typeLabels = typeLabels,
            memo = record?.memo ?: "",
            statsLabel = statsLabel,
            bodyLabels = bodyLabels,
            watermark = res.getString(R.string.app_name),
            emptyDayLabel = res.getString(R.string.share_empty_day),
            isoDate = date.toString(),
            monthDays = monthDays,
            streakDays = streak,
            monthName = DateLabels.monthName(res, date.monthValue),
            weekdayLabel = DateLabels.weekdayShort(res, date.dayOfWeek.value % 7),
            journalLabel = res.getString(R.string.share_journal_label),
            editorialTitle = res.getString(R.string.share_editorial_title),
            editorialIssue = res.getString(R.string.share_issue_format, date.monthValue, date.year),
            monthStatLabel = res.getString(R.string.share_stat_month_label),
            streakStatLabel = res.getString(R.string.share_stat_streak_label),
        )
    }

    fun optionsFrom(settings: WorkoutSettings): ShareCardOptions = ShareCardOptions(
        ratio = ShareRatio.from(settings.shareRatio),
        template = ShareTemplate.from(settings.shareTemplate),
        showDate = settings.shareShowDate,
        showTypes = settings.shareShowTypes,
        showMemo = settings.shareShowMemo,
        showStats = settings.shareShowStats,
        showBody = settings.shareShowBody,
        tone = ShareTone.from(settings.shareTone),
    )

    /** 갤러리(Pictures/SimpleWorkoutCalendar)에 PNG 로 저장. Android 10+ 무권한, 9 이하는 WRITE_EXTERNAL_STORAGE 필요. */
    fun saveToGallery(context: Context, bitmap: Bitmap, date: LocalDate): Boolean {
        val fileName = "workout_card_${date}_${System.currentTimeMillis()}.png"
        return try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SimpleWorkoutCalendar")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                } else {
                    @Suppress("DEPRECATION")
                    val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "SimpleWorkoutCalendar")
                    if (!dir.exists()) dir.mkdirs()
                    @Suppress("DEPRECATION")
                    put(MediaStore.Images.Media.DATA, File(dir, fileName).absolutePath)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            val ok = resolver.openOutputStream(uri)?.use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) } ?: false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            ok
        } catch (e: Exception) {
            false
        }
    }

    /** 인스타그램·SNS 공유용 ACTION_SEND 인텐트. */
    fun buildShareIntent(context: Context, uri: Uri): Intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newRawUri("workout_card", uri)
    }

    /** 캐시 폴더에 PNG 를 쓰고 FileProvider URI 로 공유 시트를 연다. */
    fun shareBitmap(context: Context, bitmap: Bitmap, date: LocalDate): Boolean {
        return try {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, "workout_card_${date}.png")
            FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val send = buildShareIntent(context, uri)
            val chooser = Intent.createChooser(send, null).apply {
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * 템플릿 미리보기용 번들 샘플 사진(실내에서 덤벨을 들고 서서 운동하는 여성 사진).
     * 사용자가 아직 자기 사진을 고르지 않았을 때 템플릿 썸네일 10종 모두에 넣어 보여 준다.
     * res/drawable-nodpi 에 가볍게 리사이즈한 JPEG(600×751, 약 58KB)로 들어 있다.
     */
    fun loadSamplePhoto(context: Context): Bitmap? {
        return try {
            BitmapFactory.decodeResource(
                context.resources,
                R.drawable.share_sample_photo,
                BitmapFactory.Options().apply { inScaled = false },
            )
        } catch (e: Exception) {
            null
        }
    }

    /** Photo Picker 결과 URI → Bitmap (긴 변 maxSide 이하로 샘플링). */
    fun loadBitmapFromUri(context: Context, uri: Uri, maxSide: Int = 2048): Bitmap? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: Exception) {
            null
        }
    }
}
