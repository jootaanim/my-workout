package com.jootaanim.myworkout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * 날짜별 운동 사진 보관소 — 앱 내부 저장소(`filesDir/timelapse_photos/YYYY-MM-DD/`)에
 * 사진 파일을 날짜 폴더로 나눠 저장한다. 외부 저장소·서버를 쓰지 않으며 권한이 필요 없다.
 */
class TimelapsePhotoStore(private val rootDir: File) {

    fun dirFor(date: LocalDate): File = File(rootDir, date.toString())

    /** 사진 추가. 파일명은 `<millis>_<seq>.jpg` 로 만들어 같은 날짜 안에서 저장 순으로 정렬된다. */
    fun addPhoto(date: LocalDate, bitmap: Bitmap, timestamp: Long = System.currentTimeMillis()): TimelapsePhoto? {
        return try {
            val dir = dirFor(date).apply { mkdirs() }
            var seq = 0
            var file = File(dir, "${timestamp}_$seq.jpg")
            while (file.exists()) {
                seq++
                file = File(dir, "${timestamp}_$seq.jpg")
            }
            if (!writeJpeg(bitmap, file)) {
                file.delete()
                return null
            }
            TimelapsePhoto(date, file)
        } catch (e: Exception) {
            null
        }
    }

    /** 기존 사진을 같은 자리(같은 날짜·같은 순서)에서 새 사진으로 교체한다. */
    fun replacePhoto(photo: TimelapsePhoto, bitmap: Bitmap): TimelapsePhoto? {
        return try {
            val dir = photo.file.parentFile ?: return null
            val tmp = File(dir, photo.file.name + ".tmp")
            if (!writeJpeg(bitmap, tmp)) {
                tmp.delete()
                return null
            }
            val backup = File(dir, photo.file.name + ".bak")
            if (photo.file.exists()) {
                if (backup.exists()) backup.delete()
                if (!photo.file.renameTo(backup)) {
                    tmp.delete()
                    return null
                }
            }
            if (tmp.renameTo(photo.file)) {
                backup.delete()
                photo
            } else {
                if (backup.exists()) backup.renameTo(photo.file)
                tmp.delete()
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    /** 사진 한 장 삭제. 날짜 폴더가 비면 폴더도 지운다. */
    fun deletePhoto(photo: TimelapsePhoto): Boolean {
        return try {
            val ok = !photo.file.exists() || photo.file.delete()
            val dir = photo.file.parentFile
            if (dir != null && dir.isDirectory && dir.list()?.isEmpty() != false) dir.delete()
            ok
        } catch (e: Exception) {
            false
        }
    }

    /** 그 날짜의 사진 목록 — 저장 순(오름차순). */
    fun photosForDate(date: LocalDate): List<TimelapsePhoto> {
        val dir = dirFor(date)
        if (!dir.isDirectory) return emptyList()
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".jpg", ignoreCase = true) } ?: return emptyList()
        return files.sortedBy { it.name }.map { TimelapsePhoto(date, it) }
    }

    /** 모든 날짜의 사진 — 날짜 오름차순, 같은 날짜 안에서는 저장 순. */
    fun allPhotos(): List<TimelapsePhoto> {
        if (!rootDir.isDirectory) return emptyList()
        val dirs = rootDir.listFiles { f -> f.isDirectory && DATE_DIR.matches(f.name) } ?: return emptyList()
        val out = ArrayList<TimelapsePhoto>()
        dirs.sortedBy { it.name }.forEach { d ->
            val date = try {
                LocalDate.parse(d.name)
            } catch (e: Exception) {
                null
            } ?: return@forEach
            out.addAll(photosForDate(date))
        }
        return out
    }

    fun datesWithPhotos(): List<LocalDate> = allPhotos().map { it.date }.distinct().sorted()

    fun count(): Int = allPhotos().size

    private fun writeJpeg(bitmap: Bitmap, file: File): Boolean {
        val scaled = scaleDown(bitmap, MAX_SIDE)
        return try {
            FileOutputStream(file).use { out -> scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out) }
        } catch (e: Exception) {
            false
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    companion object {
        const val DIR_NAME = "timelapse_photos"
        const val MAX_SIDE = 1600
        const val JPEG_QUALITY = 88

        private val DATE_DIR = Regex("^\\d{4}-\\d{2}-\\d{2}$")

        fun from(context: Context): TimelapsePhotoStore =
            TimelapsePhotoStore(File(context.applicationContext.filesDir, DIR_NAME))

        /** 긴 변이 maxSide 를 넘으면 비율을 유지해 줄인다. */
        fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
            val longest = maxOf(bitmap.width, bitmap.height)
            if (longest <= maxSide) return bitmap
            val ratio = maxSide.toFloat() / longest
            val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
            val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, w, h, true)
        }

        /** 파일에서 표시·렌더용으로 축소해 디코딩한다. 파일이 없거나 깨졌으면 null. */
        fun decodeSampled(file: File, maxSide: Int): Bitmap? {
            return try {
                if (!file.isFile) return null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
                var sample = 1
                while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } catch (e: Exception) {
                null
            }
        }
    }
}
