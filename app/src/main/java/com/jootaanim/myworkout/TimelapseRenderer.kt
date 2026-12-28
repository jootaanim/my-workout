package com.jootaanim.myworkout

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/**
 * 타임랩스 프레임 렌더러 — 720×720(1:1) / 720×1280(9:16) 캔버스에
 * 사진을 꽉 채워 그리고 날짜·D-day·체성분·운동 이모지 오버레이를 얹는다.
 * 이 비트맵이 미리보기와 MP4 인코더 입력으로 그대로 쓰인다.
 */
object TimelapseRenderer {

    private const val BLUE = 0xFF3182F6.toInt()
    private const val GLASS_DARK = 0x99111827.toInt()

    fun render(
        photo: Bitmap,
        options: TimelapseOptions,
        labels: TimelapseFrameLabels,
        scale: Float = 1f,
    ): Bitmap {
        val width = Math.round(options.ratio.width * scale).coerceAtLeast(1)
        val height = Math.round(options.ratio.height * scale).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val u = width / 720f

        drawCoverPhoto(canvas, photo, width, height)
        drawScrims(canvas, width, height, u)

        // 상단: 날짜(왼쪽) + D-day(오른쪽)
        val topPad = 26f * u
        val pillH = 56f * u
        val topTextSize = 30f * u
        if (options.showDate && labels.dateText.isNotBlank()) {
            val paint = textPaint(topTextSize, Color.WHITE, bold = true)
            val padH = 24f * u
            val pillW = paint.measureText(labels.dateText) + padH * 2
            val left = topPad
            drawPill(canvas, left, topPad, left + pillW, topPad + pillH, pillH / 2f, GLASS_DARK)
            drawCenteredText(canvas, labels.dateText, paint, left + pillW / 2f, topPad + pillH / 2f)
        }
        if (options.showDay && labels.dayText.isNotBlank()) {
            val paint = textPaint(topTextSize, Color.WHITE, bold = true)
            val padH = 24f * u
            val pillW = paint.measureText(labels.dayText) + padH * 2
            val right = width - topPad
            val left = right - pillW
            drawPill(canvas, left, topPad, right, topPad + pillH, pillH / 2f, BLUE)
            drawCenteredText(canvas, labels.dayText, paint, left + pillW / 2f, topPad + pillH / 2f)
        }

        // 하단: 체성분·운동 이모지 배지 (최대 3줄, 아래에서 위로 쌓는다)
        if (options.showBody) {
            val items = ArrayList<Pair<String, Paint>>()
            val emojiText = labels.emojis.filter { it.isNotBlank() }.joinToString(" ")
            if (emojiText.isNotBlank()) items.add(emojiText to textPaint(30f * u, Color.WHITE))
            labels.bodyLabels.filter { it.isNotBlank() }.forEach { items.add(it to textPaint(26f * u, Color.WHITE, bold = true)) }
            if (items.isNotEmpty()) {
                val maxWidth = width - topPad * 2
                val gap = 10f * u
                val badgeH = 52f * u
                val padH = 20f * u
                val lines = layoutPills(items, maxWidth, gap, padH, maxLines = 3)
                var y = height - 40f * u - badgeH - (lines.size - 1) * (badgeH + gap)
                for (line in lines) {
                    var x = topPad
                    for (item in line) {
                        drawPill(canvas, x, y, x + item.width, y + badgeH, badgeH / 2f, GLASS_DARK)
                        drawCenteredText(canvas, item.text, item.paint, x + item.width / 2f, y + badgeH / 2f)
                        x += item.width + gap
                    }
                    y += badgeH + gap
                }
            }
        }

        // 워터마크 (오른쪽 아래)
        if (labels.watermark.isNotBlank()) {
            val wm = textPaint(18f * u, Color.argb(190, 255, 255, 255))
            wm.textAlign = Paint.Align.RIGHT
            canvas.drawText(labels.watermark, width - topPad, height - 14f * u, wm)
        }
        return bmp
    }

    // ───────────────────────── 그리기 도우미 ─────────────────────────

    private class LaidPill(val text: String, val paint: Paint, val width: Float)

    private fun layoutPills(
        items: List<Pair<String, Paint>>,
        maxWidth: Float,
        gap: Float,
        padH: Float,
        maxLines: Int,
    ): List<List<LaidPill>> {
        val lines = ArrayList<MutableList<LaidPill>>()
        var current = ArrayList<LaidPill>()
        var currentWidth = 0f
        for ((text, paint) in items) {
            val w = paint.measureText(text) + padH * 2
            if (current.isNotEmpty() && currentWidth + gap + w > maxWidth) {
                lines.add(current)
                if (lines.size >= maxLines) break
                current = ArrayList()
                currentWidth = 0f
            }
            // 한 줄에 하나도 안 들어가는 아주 긴 문구는 그대로 그린다.
            current.add(LaidPill(text, paint, w))
            currentWidth += (if (currentWidth > 0f) gap else 0f) + w
        }
        if (current.isNotEmpty() && lines.size < maxLines) lines.add(current)
        return lines
    }

    private fun textPaint(size: Float, color: Int, bold: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            textAlign = Paint.Align.CENTER
            typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD)
            else Typeface.create("sans-serif", Typeface.NORMAL)
        }

    private fun drawPill(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, radius: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, paint)
    }

    private fun drawCenteredText(canvas: Canvas, text: String, paint: Paint, centerX: Float, centerY: Float) {
        val fm = paint.fontMetrics
        val baseline = centerY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, centerX, baseline, paint)
    }

    private fun drawScrims(canvas: Canvas, width: Int, height: Int, u: Float) {
        val topH = 190f * u
        val top = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, topH,
                intArrayOf(0xB3000000.toInt(), 0x00000000),
                null, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), topH, top)
        val bottomH = 280f * u
        val bottom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height - bottomH, 0f, height.toFloat(),
                intArrayOf(0x00000000, 0xB3000000.toInt()),
                null, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, height - bottomH, width.toFloat(), height.toFloat(), bottom)
    }

    /** 사진을 비율에 맞춰 가운데 크롭(cover)으로 캔버스 전체에 꽉 채운다. */
    private fun drawCoverPhoto(canvas: Canvas, photo: Bitmap, width: Int, height: Int) {
        val pw = photo.width.toFloat()
        val ph = photo.height.toFloat()
        val destRatio = width.toFloat() / height.toFloat()
        val srcW: Float
        val srcH: Float
        if (pw / ph > destRatio) {
            srcH = ph
            srcW = ph * destRatio
        } else {
            srcW = pw
            srcH = pw / destRatio
        }
        val src = Rect(
            Math.floor(((pw - srcW) / 2f).toDouble()).toInt(),
            Math.floor(((ph - srcH) / 2f).toDouble()).toInt(),
            Math.ceil(((pw + srcW) / 2f).toDouble()).toInt(),
            Math.ceil(((ph + srcH) / 2f).toDouble()).toInt(),
        )
        val dst = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.save()
        val clip = Path().apply { addRect(dst, Path.Direction.CW) }
        canvas.clipPath(clip)
        canvas.drawBitmap(photo, src, dst, paint)
        canvas.restore()
    }
}
