package com.jootaanim.myworkout

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.util.Locale
import java.util.Random
import kotlin.math.hypot

data class ShareCardOptions(
    val ratio: ShareRatio = ShareRatio.FEED,
    val template: ShareTemplate = ShareTemplate.GLASS,
    val showDate: Boolean = true,
    val showTypes: Boolean = true,
    val showMemo: Boolean = true,
    val showStats: Boolean = true,
    val showBody: Boolean = false,
    val tone: ShareTone = ShareTone.ORIGINAL,
    // 사진 세로 크롭 기준 — 0.5f 는 가운데(기본), 0f 는 맨 위 정렬. 템플릿 썸네일 샘플 사진처럼
    // 얼굴이 위쪽에 있는 인물 사진은 0.2f 정도로 위를 살려 잘라 얼굴이 잘리지 않게 한다.
    val photoFocusY: Float = 0.5f,
)

/**
 * 사진을 대상 영역 비율([destRatio] = 너비/높이)에 꽉 채우는(cover) 원본 크롭 영역.
 * 가로는 가운데, 세로는 [focusY](0 = 맨 위, 0.5 = 가운데, 1 = 맨 아래) 기준으로 잘라낸다.
 * 얼굴이 위쪽에 있는 인물 사진을 스위스 그리드·에디토리얼처럼 가로로 넓은 사진 영역에 넣을 때
 * 기본 가운데 크롭으로는 이마·머리가 잘리므로 [focusY]를 낮춰 얼굴을 살린다.
 */
internal fun coverCropRect(pw: Float, ph: Float, destRatio: Float, focusY: Float = 0.5f): android.graphics.Rect {
    val srcW: Float
    val srcH: Float
    if (pw / ph > destRatio) {
        srcH = ph
        srcW = ph * destRatio
    } else {
        srcW = pw
        srcH = pw / destRatio
    }
    val maxTop = (ph - srcH).coerceAtLeast(0f)
    val srcTop = maxTop * focusY.coerceIn(0f, 1f)
    val srcBottom = (srcTop + srcH).coerceAtMost(ph)
    return android.graphics.Rect(
        Math.floor(((pw - srcW) / 2f).toDouble()).toInt(),
        Math.floor(srcTop.toDouble()).toInt(),
        Math.ceil(((pw + srcW) / 2f).toDouble()).toInt(),
        Math.ceil(srcBottom.toDouble()).toInt(),
    )
}

/**
 * 인증샷 이미지 렌더러 — Android Canvas 로 1080×1350(피드) / 1080×1920(스토리) 비트맵을 그린다.
 * 템플릿 10종(글래스 오버레이 · 폴라로이드 · 미니멀 뱃지 · 시네마틱 레터박스 · 아날로그 필름 ·
 * 에디토리얼 매거진 · 프로스티드 글래스 · 스위스 그리드 · 소프트 무드 페이드 · 골든 아워),
 * 사진 없이도 템플릿별 그라디언트 배경으로 그려진다.
 */
object ShareCardRenderer {

    private const val TOSS_BLUE = 0xFF3182F6.toInt()
    private const val TOSS_BLUE_DEEP = 0xFF1B64DA.toInt()
    private const val TEXT_DARK = 0xFF191F28.toInt()
    private const val SUB_DARK = 0xFF6B7684.toInt()
    private const val MUTED_DARK = 0xFF8B95A1.toInt()
    private const val GROUND = 0xFFF2F4F6.toInt()

    fun render(
        data: ShareCardData,
        options: ShareCardOptions,
        photo: Bitmap?,
        scale: Float = 1f,
    ): Bitmap {
        val width = Math.round(options.ratio.width * scale).coerceAtLeast(1)
        val height = Math.round(options.ratio.height * scale).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val u = width / 1080f
        when (options.template) {
            ShareTemplate.GLASS -> drawGlass(canvas, width, height, u, data, options, photo)
            ShareTemplate.POLAROID -> drawPolaroid(canvas, width, height, u, data, options, photo)
            ShareTemplate.BADGE -> drawBadge(canvas, width, height, u, data, options, photo)
            ShareTemplate.CINEMATIC -> drawCinematic(canvas, width, height, u, data, options, photo)
            ShareTemplate.FILM -> drawFilm(canvas, width, height, u, data, options, photo)
            ShareTemplate.EDITORIAL -> drawEditorial(canvas, width, height, u, data, options, photo)
            ShareTemplate.FROST -> drawFrost(canvas, width, height, u, data, options, photo)
            ShareTemplate.SWISS -> drawSwiss(canvas, width, height, u, data, options, photo)
            ShareTemplate.MOOD -> drawMood(canvas, width, height, u, data, options, photo)
            ShareTemplate.GOLDEN -> drawGolden(canvas, width, height, u, data, options, photo)
        }
        return bmp
    }

    // ───────────────────────── 공통 그리기 도우미 ─────────────────────────

    private class Theme(val primary: Int, val sub: Int, val accent: Int)

    private val LIGHT = Theme(TEXT_DARK, SUB_DARK, TOSS_BLUE)
    private val DARK = Theme(0xFFFFFFFF.toInt(), 0xFFD1D6DB.toInt(), 0xFF8AB4FF.toInt())

    private class IsoDate(val year: Int, val month: Int, val day: Int)

    private fun parseIsoDate(iso: String): IsoDate? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return IsoDate(y, m, d)
    }

    private fun textPaint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        family: String = "sans-serif",
        letterSpacingEm: Float = 0f,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(family, if (bold) Typeface.BOLD else Typeface.NORMAL)
        letterSpacing = letterSpacingEm
    }

    private fun fontH(p: Paint): Float {
        val fm = p.fontMetrics
        return fm.descent - fm.ascent
    }

    private fun baselineForTop(p: Paint, top: Float): Float {
        val fm = p.fontMetrics
        return top - fm.ascent
    }

    private fun middleBaseline(p: Paint, cy: Float): Float {
        val fm = p.fontMetrics
        return cy - (fm.ascent + fm.descent) / 2f
    }

    private fun fitOneLine(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var t = text
        while (t.length > 1 && paint.measureText("$t…") > maxWidth) t = t.dropLast(1)
        return "$t…"
    }

    private fun fitTextSize(text: String, paint: Paint, maxWidth: Float, minSize: Float): Float {
        var size = paint.textSize
        while (size > minSize && paint.measureText(text, 0, text.length) * (size / paint.textSize) > maxWidth) {
            size *= 0.92f
        }
        paint.textSize = size
        while (size > minSize && paint.measureText(text) > maxWidth) {
            size *= 0.92f
            paint.textSize = size
        }
        return size
    }

    // ───── 색감(톤)·템플릿 고유 색보정 ─────

    private fun contrastMatrix(c: Float, r: Float, g: Float, b: Float): ColorMatrix {
        val t = (1f - c) * 127.5f
        return ColorMatrix(
            floatArrayOf(
                r * c, 0f, 0f, 0f, t + (r - 1f) * 40f,
                0f, g * c, 0f, 0f, t + (g - 1f) * 40f,
                0f, 0f, b * c, 0f, t + (b - 1f) * 40f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
    }

    private fun warmGrade(sat: Float, r: Float, g: Float, b: Float, lift: Float): ColorMatrix =
        ColorMatrix().apply {
            setSaturation(sat)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        r, 0f, 0f, 0f, lift,
                        0f, g, 0f, 0f, lift * 0.5f,
                        0f, 0f, b, 0f, -lift * 0.4f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }

    private fun toneMatrix(tone: ShareTone): ColorMatrix? = when (tone) {
        ShareTone.ORIGINAL -> null
        ShareTone.CINEMATIC -> ColorMatrix().apply {
            setSaturation(0.86f)
            postConcat(contrastMatrix(1.10f, 1.04f, 1.0f, 0.95f))
        }
        ShareTone.MONO -> ColorMatrix().apply {
            setSaturation(0f)
            postConcat(contrastMatrix(1.10f, 1f, 1f, 1f))
        }
    }

    private fun effectFilter(tone: ShareTone, grade: ColorMatrix? = null): ColorFilter? {
        var m = toneMatrix(tone)
        if (grade != null) {
            m = if (m == null) ColorMatrix(grade) else ColorMatrix(m).apply { postConcat(grade) }
        }
        return m?.let { ColorMatrixColorFilter(it) }
    }

    private fun filmGrade(): ColorMatrix = warmGrade(0.90f, 1.06f, 1.0f, 0.86f, 12f)
    private fun goldenGrade(): ColorMatrix = warmGrade(0.96f, 1.10f, 1.02f, 0.82f, 14f)
    private fun editorialGrade(): ColorMatrix = warmGrade(0.94f, 1.03f, 1.0f, 0.95f, 6f)
    private fun frostGrade(): ColorMatrix = warmGrade(0.98f, 1.0f, 1.0f, 1.03f, 0f)
    private fun moodGrade(): ColorMatrix = warmGrade(0.78f, 1.02f, 1.0f, 0.98f, 12f)
    private fun cinematicGrade(): ColorMatrix = warmGrade(0.88f, 0.97f, 1.0f, 1.05f, 2f)

    // ───── 그라디언트·그레인·비네팅 ─────

    private fun verticalGradient(
        canvas: Canvas, l: Float, t: Float, r: Float, b: Float,
        colors: IntArray, positions: FloatArray? = null, filter: ColorFilter? = null,
    ) {
        if (b <= t) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, t, 0f, b, colors, positions, Shader.TileMode.CLAMP)
            colorFilter = filter
        }
        canvas.drawRect(l, t, r, b, p)
    }

    private fun diagonalGradient(
        canvas: Canvas, l: Float, t: Float, r: Float, b: Float,
        colors: IntArray, filter: ColorFilter? = null,
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(l, t, r, b, colors, null, Shader.TileMode.CLAMP)
            colorFilter = filter
        }
        canvas.drawRect(l, t, r, b, p)
    }

    /** 결정적 미세 필름 그레인 — 점을 규칙적으로 흩뿌려 가볍게 그린다(점을 Path 로 모아 한 번에). */
    private fun drawGrain(canvas: Canvas, w: Int, h: Int, u: Float, intensity: Int, seed: Long = 7919L) {
        if (u < 0.25f) return
        val rnd = Random(seed)
        val count = ((w.toFloat() * h) / 300f).toInt().coerceIn(60, 5200)
        val size = 2.1f * u
        val whitePath = Path()
        val blackPath = Path()
        for (i in 0 until count) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h
            val target = if (rnd.nextBoolean()) whitePath else blackPath
            target.addRect(x, y, x + size, y + size, Path.Direction.CW)
        }
        canvas.drawPath(whitePath, Paint().apply { color = Color.argb(intensity, 255, 255, 255) })
        canvas.drawPath(blackPath, Paint().apply { color = Color.argb(intensity, 0, 0, 0) })
    }

    private fun drawVignette(canvas: Canvas, w: Int, h: Int, strength: Int) {
        val cx = w / 2f
        val cy = h / 2f
        val radius = hypot(w.toDouble(), h.toDouble()).toFloat() * 0.62f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(Color.TRANSPARENT, Color.argb(strength, 0, 0, 0)),
                floatArrayOf(0.45f, 1f), Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    }

    private class Block(
        val text: String,
        val paint: Paint,
        val lineHeight: Float,
        val gapAfter: Float,
        val maxLines: Int = 1,
    )

    private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        if (text.isBlank()) return emptyList()
        val out = ArrayList<String>()
        for (paragraph in text.split('\n')) {
            if (out.size >= maxLines) break
            if (paragraph.isBlank()) {
                out.add("")
                continue
            }
            val words = paragraph.trim().split(' ')
            var line = StringBuilder()
            for (word in words) {
                val candidate = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = StringBuilder(candidate)
                } else {
                    if (line.isNotEmpty()) {
                        out.add(line.toString())
                        line = StringBuilder()
                        if (out.size >= maxLines) break
                    }
                    // 단어 하나가 너무 길면 글자 단위로 잘라 넣는다
                    var rest = word
                    while (paint.measureText(rest) > maxWidth && rest.length > 1) {
                        var cut = rest.length - 1
                        while (cut > 1 && paint.measureText(rest.substring(0, cut)) > maxWidth) cut--
                        out.add(rest.substring(0, cut))
                        rest = rest.substring(cut)
                        if (out.size >= maxLines) break
                    }
                    if (out.size >= maxLines) break
                    line = StringBuilder(rest)
                }
            }
            if (line.isNotEmpty() && out.size < maxLines) out.add(line.toString())
        }
        if (out.size == maxLines && out.isNotEmpty()) {
            // 마지막 줄이 넘치는 경우 말줄임표
            val last = out.last()
            val remaining = text.replace("\n", " ")
            if (remaining.length > out.joinToString(" ").length && !last.endsWith("…")) {
                var l = last
                while (l.isNotEmpty() && paint.measureText("$l…") > maxWidth) l = l.dropLast(1)
                out[out.size - 1] = "$l…"
            }
        }
        return out
    }

    /** 정보 블록 목록을 만들고 (높이, 블록별 줄 목록)을 돌려준다. */
    private fun buildBlocks(
        data: ShareCardData,
        options: ShareCardOptions,
        u: Float,
        theme: Theme,
        maxWidth: Float,
    ): Pair<Float, List<Pair<Block, List<String>>>> {
        val blocks = ArrayList<Block>()
        if (options.showDate && data.dateLabel.isNotBlank()) {
            blocks.add(Block(data.dateLabel, textPaint(46f * u, theme.primary, bold = true), 58f * u, 14f * u, 1))
        }
        val hasTypes = options.showTypes && data.typeLabels.isNotEmpty()
        if (hasTypes) {
            blocks.add(Block(data.typeLabels.joinToString("  ·  "), textPaint(36f * u, theme.primary), 48f * u, 10f * u, 2))
        }
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        if (hasMemo) {
            blocks.add(Block(data.memo.trim(), textPaint(31f * u, theme.sub), 42f * u, 10f * u, 2))
        }
        if (!hasTypes && !hasMemo && data.emptyDayLabel.isNotBlank()) {
            blocks.add(Block(data.emptyDayLabel, textPaint(31f * u, theme.sub), 42f * u, 10f * u, 2))
        }
        if (options.showStats && data.statsLabel.isNotBlank()) {
            blocks.add(Block(data.statsLabel, textPaint(30f * u, theme.accent, bold = true), 40f * u, 8f * u, 1))
        }
        if (options.showBody && data.bodyLabels.isNotEmpty()) {
            blocks.add(Block(data.bodyLabels.joinToString("  ·  "), textPaint(29f * u, theme.sub), 40f * u, 8f * u, 2))
        }
        var total = 0f
        val laid = ArrayList<Pair<Block, List<String>>>()
        blocks.forEachIndexed { _, b ->
            val lines = wrapText(b.text, b.paint, maxWidth, b.maxLines)
            laid.add(b to lines)
            total += lines.size * b.lineHeight + b.gapAfter
        }
        // 마지막 블록의 gapAfter 제거
        if (laid.isNotEmpty()) total -= laid.last().first.gapAfter
        return total to laid
    }

    private fun drawBlocks(canvas: Canvas, laid: List<Pair<Block, List<String>>>, x: Float, startY: Float, alignRight: Boolean = false, alignPaint: Paint? = null): Float {
        var y = startY
        for ((block, lines) in laid) {
            val p = if (alignRight && alignPaint != null) alignPaint else block.paint
            p.textAlign = if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
            for (line in lines) {
                y += block.lineHeight
                canvas.drawText(line, x, y - block.lineHeight * 0.28f, p)
            }
            y += block.gapAfter
        }
        return y
    }

    private fun drawGradientBackground(canvas: Canvas, width: Int, height: Int, u: Float, tone: ShareTone = ShareTone.ORIGINAL) {
        val filter = effectFilter(tone)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF4B95FF.toInt(), TOSS_BLUE, TOSS_BLUE_DEEP),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
            )
            colorFilter = filter
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
        val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(22, 255, 255, 255) }
        canvas.drawCircle(width * 0.88f, height * 0.12f, 260f * u, circle)
        canvas.drawCircle(width * 0.08f, height * 0.82f, 320f * u, circle)
        canvas.drawCircle(width * 0.92f, height * 0.70f, 150f * u, circle)
        // 은은한 흰 점 무늬
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(26, 255, 255, 255) }
        val step = 72f * u
        val r = 7f * u
        var y = step / 2
        while (y < height) {
            var x = step / 2
            while (x < width) {
                canvas.drawCircle(x, y, r, dot)
                x += step
            }
            y += step
        }
    }

    private fun drawCoverPhoto(
        canvas: Canvas, photo: Bitmap, left: Float, top: Float, width: Float, height: Float,
        radius: Float = 0f, filter: ColorFilter? = null, focusY: Float = 0.5f,
    ) {
        val src = coverCropRect(
            photo.width.toFloat(), photo.height.toFloat(), width / height, focusY,
        )
        val dst = RectF(left, top, left + width, top + height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { colorFilter = filter }
        canvas.save()
        if (radius > 0f) {
            val clip = Path().apply { addRoundRect(dst, radius, radius, Path.Direction.CW) }
            canvas.clipPath(clip)
        }
        canvas.drawBitmap(photo, src, dst, paint)
        canvas.restore()
    }

    private fun drawBackgroundFor(
        canvas: Canvas, width: Int, height: Int, u: Float, photo: Bitmap?, tone: ShareTone = ShareTone.ORIGINAL,
        focusY: Float = 0.5f,
    ) {
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, width.toFloat(), height.toFloat(), filter = effectFilter(tone), focusY = focusY)
        } else {
            drawGradientBackground(canvas, width, height, u, tone)
        }
    }

    private fun roundRect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, radius: Float, paint: Paint) {
        canvas.drawRoundRect(RectF(left, top, right, bottom), radius, radius, paint)
    }

    private fun drawWatermark(canvas: Canvas, text: String, x: Float, baseline: Float, size: Float, color: Int, align: Paint.Align) {
        val p = textPaint(size, color)
        p.textAlign = align
        canvas.drawText(text, x, baseline, p)
    }

    // ───── 공용: 알약(칩) 줄바꿈 ─────

    private fun layoutChipRows(labels: List<String>, paint: Paint, maxWidth: Float, padH: Float, gap: Float): List<List<Pair<String, Float>>> {
        val rows = ArrayList<MutableList<Pair<String, Float>>>()
        var cur = ArrayList<Pair<String, Float>>()
        var x = 0f
        for (label in labels) {
            var text = label
            var w = paint.measureText(text) + padH * 2
            if (w > maxWidth) {
                text = fitOneLine(label, paint, maxWidth - padH * 2)
                w = paint.measureText(text) + padH * 2
            }
            if (cur.isNotEmpty() && x + w > maxWidth) {
                rows.add(cur)
                cur = ArrayList()
                x = 0f
            }
            cur.add(text to w)
            x += w + gap
        }
        if (cur.isNotEmpty()) rows.add(cur)
        return rows
    }

    private fun drawChipRows(
        canvas: Canvas, rows: List<List<Pair<String, Float>>>, x0: Float, y0: Float,
        paint: Paint, padH: Float, padV: Float, gap: Float, rowGap: Float, u: Float,
    ): Float {
        if (rows.isEmpty()) return 0f
        val rh = fontH(paint) + padV * 2
        var y = y0
        for (row in rows) {
            var x = x0
            for ((text, w) in row) {
                val rect = RectF(x, y, x + w, y + rh)
                canvas.drawRoundRect(rect, rh / 2f, rh / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(46, 255, 255, 255) })
                canvas.drawRoundRect(
                    rect, rh / 2f, rh / 2f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE; strokeWidth = 1.8f * u; color = Color.argb(110, 255, 255, 255)
                    },
                )
                canvas.drawText(text, x + padH, middleBaseline(paint, y + rh / 2f), paint)
                x += w + gap
            }
            y += rh + rowGap
        }
        return y - rowGap - y0
    }

    // ───────────────────────── 1. 글래스 오버레이 ─────────────────────────

    private fun drawGlass(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val hasPhoto = photo != null
        drawBackgroundFor(canvas, w, h, u, photo, options.tone, options.photoFocusY)

        // 사진 위 가독성을 위한 하단 스크림
        if (hasPhoto) {
            val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, h * 0.45f, 0f, h.toFloat(),
                    intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(120, 0, 0, 0)),
                    null, Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, h * 0.45f, w.toFloat(), h.toFloat(), scrim)
        }

        val theme = if (hasPhoto) DARK else LIGHT
        val margin = 36f * u
        val pad = 44f * u
        val bottomMargin = if (options.ratio == ShareRatio.STORY) 120f * u else 44f * u
        val cardWidth = w - margin * 2
        val textMaxWidth = cardWidth - pad * 2
        val (contentHeight, laid) = buildBlocks(data, options, u, theme, textMaxWidth)
        val watermarkSize = 24f * u
        val cardHeight = pad * 2 + contentHeight + watermarkSize + 26f * u
        val cardBottom = h - bottomMargin
        val cardTop = cardBottom - cardHeight

        // 카드 (반투명 유리)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasPhoto) Color.argb(178, 17, 24, 39) else Color.argb(244, 255, 255, 255)
        }
        roundRect(canvas, margin, cardTop, w - margin, cardBottom, 44f * u, cardPaint)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * u
            color = if (hasPhoto) Color.argb(56, 255, 255, 255) else Color.argb(255, 229, 232, 235)
        }
        roundRect(canvas, margin, cardTop, w - margin, cardBottom, 44f * u, stroke)

        drawBlocks(canvas, laid, margin + pad, cardTop + pad)
        drawWatermark(
            canvas, data.watermark, w - margin - pad, cardBottom - pad + 4f * u, watermarkSize,
            if (hasPhoto) Color.argb(170, 255, 255, 255) else MUTED_DARK, Paint.Align.RIGHT,
        )
    }

    // ───────────────────────── 2. 폴라로이드 프레임 ─────────────────────────

    private fun drawPolaroid(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        canvas.drawColor(GROUND)

        val frameWidth = 900f * u
        val frameLeft = (w - frameWidth) / 2f
        val framePad = 48f * u
        val photoSide = frameWidth - framePad * 2
        // 아래 요약 문구 영역 높이 계산 (배경과 관계없이 진한 글자)
        val (contentHeight, laid) = buildBlocks(data, options, u, LIGHT, photoSide - 8f * u)
        val gapPhotoToText = 26f * u
        val watermarkSize = 24f * u
        val bottomPad = 34f * u
        val frameHeight = framePad + photoSide + gapPhotoToText + contentHeight + 18f * u + watermarkSize + bottomPad
        val frameTop = (h - frameHeight) / 2f - (if (options.ratio == ShareRatio.STORY) 40f * u else 0f)

        // 배경 장식 원 — 카드(폴라로이드 프레임) 안쪽으로만 그리도록 클립해
        // 카드 바깥으로 장식이 절대 삐져나오지 않게 한다.
        val frameClip = Path().apply {
            addRoundRect(
                RectF(frameLeft, frameTop, frameLeft + frameWidth, frameTop + frameHeight),
                14f * u, 14f * u, Path.Direction.CW,
            )
        }
        canvas.save()
        canvas.clipPath(frameClip)
        val deco = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(34, 49, 130, 246) }
        canvas.drawCircle(w * 0.95f, h * 0.05f, 230f * u, deco)
        canvas.drawCircle(w * 0.03f, h * 0.95f, 300f * u, Paint(deco).apply { color = Color.argb(26, 49, 130, 246) })
        canvas.restore()

        // 그림자 + 프레임
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            setShadowLayer(36f * u, 0f, 16f * u, 0x33000000)
        }
        roundRect(canvas, frameLeft, frameTop, frameLeft + frameWidth, frameTop + frameHeight, 14f * u, shadow)

        // 사진 영역
        val photoLeft = frameLeft + framePad
        val photoTop = frameTop + framePad
        val photoRect = RectF(photoLeft, photoTop, photoLeft + photoSide, photoTop + photoSide)
        if (photo != null) {
            drawCoverPhoto(canvas, photo, photoLeft, photoTop, photoSide, photoSide, radius = 10f * u, filter = effectFilter(options.tone), focusY = options.photoFocusY)
        } else {
            val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    photoLeft, photoTop, photoLeft + photoSide, photoTop + photoSide,
                    intArrayOf(0xFF4B95FF.toInt(), TOSS_BLUE_DEEP), null, Shader.TileMode.CLAMP,
                )
                colorFilter = effectFilter(options.tone)
            }
            roundRect(canvas, photoLeft, photoTop, photoLeft + photoSide, photoTop + photoSide, 10f * u, grad)
            val emojiPaint = textPaint(240f * u, Color.WHITE).apply { textAlign = Paint.Align.CENTER }
            val fm = emojiPaint.fontMetrics
            val baseY = photoTop + photoSide / 2f - (fm.ascent + fm.descent) / 2f
            canvas.drawText("\uD83D\uDCAA", photoLeft + photoSide / 2f, baseY, emojiPaint) // 💪
        }
        // 사진 테두리
        val photoStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * u
            color = Color.argb(30, 25, 31, 40)
        }
        roundRect(canvas, photoRect.left, photoRect.top, photoRect.right, photoRect.bottom, 10f * u, photoStroke)

        val textTop = photoTop + photoSide + gapPhotoToText
        drawBlocks(canvas, laid, photoLeft + 4f * u, textTop)
        drawWatermark(
            canvas, data.watermark, frameLeft + frameWidth / 2f,
            frameTop + frameHeight - bottomPad + 4f * u, watermarkSize, MUTED_DARK, Paint.Align.CENTER,
        )
    }

    // ───────────────────────── 3. 미니멀 뱃지 ─────────────────────────

    private fun drawBadge(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val hasPhoto = photo != null
        drawBackgroundFor(canvas, w, h, u, photo, options.tone, options.photoFocusY)

        // 상단 토스 블루 뱃지 (날짜)
        val pillText = if (options.showDate && data.dateLabel.isNotBlank()) data.dateLabel else data.watermark
        val pillPaint = textPaint(36f * u, Color.WHITE, bold = true)
        val pillPadH = 34f * u
        val pillH = 76f * u
        val pillW = pillPaint.measureText(pillText) + pillPadH * 2
        val pillLeft = 40f * u
        val pillTop = 48f * u
        val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TOSS_BLUE }
        roundRect(canvas, pillLeft, pillTop, pillLeft + pillW, pillTop + pillH, pillH / 2f, pill)
        val fm = pillPaint.fontMetrics
        canvas.drawText(pillText, pillLeft + pillPadH, pillTop + pillH / 2f - (fm.ascent + fm.descent) / 2f, pillPaint)

        // 하단 흰 카드
        val margin = 36f * u
        val pad = 44f * u
        val bottomMargin = if (options.ratio == ShareRatio.STORY) 110f * u else 40f * u
        val cardWidth = w - margin * 2
        val textX = margin + pad + 14f * u
        val textMaxWidth = cardWidth - pad * 2 - 14f * u
        val (contentHeight, laid) = buildBlocks(data, options, u, LIGHT, textMaxWidth)
        val watermarkSize = 24f * u
        val cardHeight = pad * 2 + contentHeight + watermarkSize + 30f * u
        val cardBottom = h - bottomMargin
        val cardTop = cardBottom - cardHeight

        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        roundRect(canvas, margin, cardTop, w - margin, cardBottom, 40f * u, card)
        // 왼쪽 파란 포인트 바
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TOSS_BLUE }
        roundRect(canvas, margin + pad - 4f * u, cardTop + pad + 6f * u, margin + pad + 4f * u, cardTop + pad + minOf(contentHeight, 60f * u), 4f * u, bar)

        drawBlocks(canvas, laid, textX, cardTop + pad)
        drawWatermark(
            canvas, data.watermark, w - margin - pad, cardBottom - pad + 4f * u, watermarkSize,
            TOSS_BLUE, Paint.Align.RIGHT,
        )
    }

    // ───────────────────────── 4. 시네마틱 레터박스 ─────────────────────────

    private fun drawCinematic(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        val hasPhoto = photo != null
        if (hasPhoto) {
            drawCoverPhoto(canvas, photo!!, 0f, 0f, wf, hf, filter = effectFilter(options.tone, cinematicGrade()), focusY = options.photoFocusY)
        } else {
            val filter = effectFilter(options.tone)
            verticalGradient(canvas, 0f, 0f, wf, hf, intArrayOf(0xFF0A111A.toInt(), 0xFF1B2A3A.toInt(), 0xFF0D141C.toInt()), floatArrayOf(0f, 0.55f, 1f), filter)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    wf * 0.68f, hf * 0.30f, wf * 0.62f,
                    intArrayOf(Color.argb(76, 231, 194, 126), Color.argb(0, 231, 194, 126)), null, Shader.TileMode.CLAMP,
                )
                colorFilter = filter
            }
            canvas.drawRect(0f, 0f, wf, hf, glow)
        }
        drawVignette(canvas, w, h, 170)
        drawGrain(canvas, w, h, u, 26)

        val centerX = wf / 2f
        val margin = 72f * u
        val textW = wf - margin * 2
        val pSub = textPaint(24f * u, Color.argb(214, 236, 226, 208), bold = true, letterSpacingEm = 0.30f)
        val pTypes = textPaint(44f * u, Color.WHITE, bold = true)
        val pExtra = textPaint(30f * u, Color.argb(235, 226, 232, 238))
        val pMemo = textPaint(28f * u, Color.argb(205, 200, 208, 216))
        val pStats = textPaint(24f * u, 0xFFE7C27E.toInt(), bold = true, letterSpacingEm = 0.08f)
        val pBody = textPaint(23f * u, Color.argb(185, 180, 190, 200), letterSpacingEm = 0.04f)

        class Item(val lines: List<String>, val paint: Paint, val lineH: Float, val gap: Float)
        val items = ArrayList<Item>()

        val iso = parseIsoDate(data.isoDate)
        val dotted = iso?.let { String.format(Locale.US, "%04d.%02d.%02d", it.year, it.month, it.day) }
        val subParts = ArrayList<String>()
        if (data.journalLabel.isNotBlank()) subParts.add(data.journalLabel.uppercase(Locale.ROOT))
        if (options.showDate) {
            if (dotted != null) subParts.add(dotted) else if (data.dateLabel.isNotBlank()) subParts.add(data.dateLabel)
        }
        if (subParts.isNotEmpty()) {
            items.add(Item(listOf(fitOneLine(subParts.joinToString("  ·  "), pSub, textW)), pSub, 34f * u, 18f * u))
        }
        val hasTypes = options.showTypes && data.typeLabels.isNotEmpty()
        if (hasTypes) {
            val lines = wrapText(data.typeLabels.joinToString("  ·  "), pTypes, textW, 2)
            if (lines.isNotEmpty()) items.add(Item(lines, pTypes, 54f * u, 12f * u))
        }
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        if (hasMemo) {
            val lines = wrapText(data.memo.trim(), pMemo, textW, 2)
            if (lines.isNotEmpty()) items.add(Item(lines, pMemo, 38f * u, 12f * u))
        }
        if (!hasTypes && !hasMemo && data.emptyDayLabel.isNotBlank()) {
            items.add(Item(wrapText(data.emptyDayLabel, pExtra, textW, 2), pExtra, 40f * u, 10f * u))
        }
        if (options.showStats && data.statsLabel.isNotBlank()) {
            items.add(Item(listOf(fitOneLine(data.statsLabel, pStats, textW)), pStats, 34f * u, 10f * u))
        }
        if (options.showBody && data.bodyLabels.isNotEmpty()) {
            items.add(Item(wrapText(data.bodyLabels.joinToString("  ·  "), pBody, textW, 2), pBody, 34f * u, 8f * u))
        }
        var contentH = 0f
        items.forEachIndexed { i, it -> contentH += it.lines.size * it.lineH + if (i < items.size - 1) it.gap else 0f }

        val topBarH = 108f * u
        val bottomBarH = (contentH + 70f * u).coerceIn(190f * u, hf * 0.52f)
        val barTop = hf - bottomBarH

        val barPaint = Paint().apply { color = 0xFF050607.toInt() }
        canvas.drawRect(0f, 0f, wf, topBarH, barPaint)
        canvas.drawRect(0f, barTop, wf, hf, barPaint)
        canvas.drawRect(0f, barTop, wf, barTop + 2.5f * u, Paint().apply { color = 0xFFE7C27E.toInt(); alpha = 130 })

        var y = barTop + (bottomBarH - contentH) / 2f
        for (it in items) {
            it.paint.textAlign = Paint.Align.CENTER
            for (line in it.lines) {
                canvas.drawText(line, centerX, baselineForTop(it.paint, y), it.paint)
                y += it.lineH
            }
            it.paint.textAlign = Paint.Align.LEFT
            y += it.gap
        }

        // 좌하단 씬 번호 · 요일 마커
        if (options.showDate) {
            val marker = if (iso != null) {
                listOfNotNull(
                    String.format(Locale.US, "N° %02d", iso.day),
                    data.weekdayLabel.takeIf { it.isNotBlank() },
                ).joinToString("  ·  ")
            } else data.dateLabel
            if (marker.isNotBlank()) {
                val pMark = textPaint(24f * u, Color.argb(220, 255, 255, 255), bold = true, letterSpacingEm = 0.16f)
                val mx = 56f * u
                val my = barTop - 30f * u
                canvas.drawCircle(mx + 6f * u, my - 8f * u, 6f * u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE7C27E.toInt() })
                canvas.drawText(fitOneLine(marker, pMark, wf - mx - 260f * u), mx + 26f * u, my, pMark)
            }
        }
        // 상단 바 우측 워터마크
        val pMarkW = textPaint(22f * u, Color.argb(150, 255, 255, 255))
        pMarkW.textAlign = Paint.Align.RIGHT
        canvas.drawText(data.watermark, wf - 54f * u, middleBaseline(pMarkW, topBarH / 2f), pMarkW)
    }

    // ───────────────────────── 5. 아날로그 필름 ─────────────────────────

    private fun drawFilm(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, wf, hf, filter = effectFilter(options.tone, filmGrade()), focusY = options.photoFocusY)
        } else {
            verticalGradient(
                canvas, 0f, 0f, wf, hf,
                intArrayOf(0xFF6E5A44.toInt(), 0xFFB79B79.toInt(), 0xFFE4D2B8.toInt()),
                null, effectFilter(options.tone),
            )
        }
        // 따뜻한 빛샘 (우상단)
        val leak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                wf * 0.86f, hf * 0.10f, wf * 0.62f,
                intArrayOf(Color.argb(92, 255, 214, 160), Color.argb(0, 255, 214, 160)), null, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, wf, hf, leak)
        drawVignette(canvas, w, h, 150)
        drawGrain(canvas, w, h, u, 38, seed = 9973L)
        verticalGradient(canvas, 0f, 0f, wf, hf * 0.30f, intArrayOf(Color.argb(120, 20, 14, 8), Color.argb(0, 20, 14, 8)), null)
        verticalGradient(canvas, 0f, hf * 0.60f, wf, hf, intArrayOf(Color.argb(0, 20, 14, 8), Color.argb(155, 20, 14, 8)), null)

        val margin = 64f * u
        // 얇은 필름 프레임 라인
        val frameInset = 30f * u
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f * u
            color = Color.argb(95, 255, 246, 228)
        }
        canvas.drawRoundRect(RectF(frameInset, frameInset, wf - frameInset, hf - frameInset), 22f * u, 22f * u, framePaint)
        // 좌상단 코너 강조 라인
        val corner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f * u
            color = Color.argb(225, 255, 246, 228)
            strokeCap = Paint.Cap.SQUARE
        }
        val cLen = 54f * u
        val fx = margin - 18f * u
        val fy = margin - 18f * u
        canvas.drawLine(fx, fy, fx + cLen, fy, corner)
        canvas.drawLine(fx, fy, fx, fy + cLen, corner)

        // 좌상단 미니멀 기록 태그
        var y = margin + 26f * u
        val pTag = textPaint(21f * u, Color.argb(228, 255, 240, 214), bold = true, letterSpacingEm = 0.28f)
        if (data.journalLabel.isNotBlank()) {
            canvas.drawText(
                fitOneLine(data.journalLabel.uppercase(Locale.ROOT), pTag, wf - margin * 2 - 80f * u),
                margin, baselineForTop(pTag, y), pTag,
            )
            y += 34f * u
        }
        canvas.drawRect(margin, y, margin + 46f * u, y + 3f * u, Paint().apply { color = 0xFFFFA24A.toInt() })
        y += 20f * u

        val pTypes = textPaint(32f * u, Color.WHITE, bold = true)
        val hasTypes = options.showTypes && data.typeLabels.isNotEmpty()
        if (hasTypes) {
            val lines = wrapText(data.typeLabels.joinToString("  ·  "), pTypes, wf - margin * 2 - 110f * u, 2)
            for (line in lines) {
                canvas.drawText(line, margin, baselineForTop(pTypes, y), pTypes)
                y += 42f * u
            }
            y += 8f * u
        }
        val pStats = textPaint(21f * u, Color.argb(228, 255, 236, 206), bold = true, letterSpacingEm = 0.10f)
        if (options.showStats && data.statsLabel.isNotBlank()) {
            canvas.drawText(fitOneLine(data.statsLabel, pStats, wf - margin * 2 - 100f * u), margin, baselineForTop(pStats, y), pStats)
            y += 32f * u
        }
        if (options.showDate && parseIsoDate(data.isoDate) == null && data.dateLabel.isNotBlank()) {
            val pDateSmall = textPaint(26f * u, Color.argb(232, 255, 248, 236))
            canvas.drawText(data.dateLabel, margin, baselineForTop(pDateSmall, y), pDateSmall)
        }

        // 하단 좌측: 메모 · 체성분 (날짜 스탬프 자리는 비워 둔다)
        val stampW = 470f * u
        val textMax = wf - margin * 2 - stampW
        var by = hf - margin - 28f * u
        val pBody = textPaint(21f * u, Color.argb(205, 255, 240, 220), letterSpacingEm = 0.04f)
        if (options.showBody && data.bodyLabels.isNotEmpty()) {
            val lines = wrapText(data.bodyLabels.joinToString("  ·  "), pBody, textMax, 2)
            by -= lines.size * 30f * u + 10f * u
            var ty = by
            for (l in lines) {
                canvas.drawText(l, margin, baselineForTop(pBody, ty), pBody)
                ty += 30f * u
            }
        }
        val pMemo = textPaint(27f * u, Color.argb(240, 255, 246, 230))
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        if (hasMemo) {
            val lines = wrapText(data.memo.trim(), pMemo, textMax, 2)
            by -= lines.size * 36f * u
            var ty = by
            for (l in lines) {
                canvas.drawText(l, margin, baselineForTop(pMemo, ty), pMemo)
                ty += 36f * u
            }
        }
        if (!hasTypes && !hasMemo && data.emptyDayLabel.isNotBlank()) {
            val pEmpty = textPaint(24f * u, Color.argb(215, 255, 244, 228))
            val lines = wrapText(data.emptyDayLabel, pEmpty, textMax, 2)
            by -= lines.size * 32f * u
            var ty = by
            for (l in lines) {
                canvas.drawText(l, margin, baselineForTop(pEmpty, ty), pEmpty)
                ty += 32f * u
            }
        }

        // 우하단 레트로 앰버 오렌지 도트 날짜 스탬프: '27 01 01
        if (options.showDate) {
            val iso = parseIsoDate(data.isoDate)
            val stamp = if (iso != null) String.format(Locale.US, "'%02d %02d %02d", iso.year % 100, iso.month, iso.day) else data.dateLabel
            val pStamp = textPaint(if (iso != null) 66f * u else 38f * u, 0xFFFFA24A.toInt(), bold = true, family = "monospace", letterSpacingEm = 0.02f)
            if (iso == null) fitTextSize(stamp, pStamp, stampW, 22f * u)
            val sx = wf - margin
            val sb = hf - margin - 28f * u
            pStamp.textAlign = Paint.Align.RIGHT
            val glow = Paint(pStamp).apply { color = Color.argb(110, 255, 140, 40) }
            canvas.drawText(stamp, sx + 3f * u, sb + 3f * u, glow)
            canvas.drawText(stamp, sx, sb, pStamp)
            pStamp.textAlign = Paint.Align.LEFT
        }
        // 상단 우측 워터마크
        val pMark = textPaint(20f * u, Color.argb(155, 255, 246, 230))
        pMark.textAlign = Paint.Align.RIGHT
        canvas.drawText(data.watermark, wf - margin, baselineForTop(pMark, margin + 4f * u), pMark)
    }

    // ───────────────────────── 6. 에디토리얼 매거진 ─────────────────────────

    private fun drawEditorial(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        val paper = 0xFFF3EFE7.toInt()
        val ink = 0xFF15130F.toInt()
        val subInk = 0xFF6E6658.toInt()
        val barW = 58f * u
        val margin = 52f * u
        val contentRight = wf - barW - margin
        val contentW = contentRight - margin
        canvas.drawColor(paper)

        val iso = parseIsoDate(data.isoDate)
        val pBig = textPaint(92f * u, ink, bold = true, family = "serif")
        val pLabel = textPaint(19f * u, subInk, bold = true, letterSpacingEm = 0.18f)
        val pTypes = textPaint(36f * u, ink, bold = true, family = "serif")
        val pMemo = textPaint(27f * u, subInk)
        val pSmall = textPaint(22f * u, subInk, letterSpacingEm = 0.04f)

        // 스탯 그리드 셀 (날짜 | 이번 달 | 연속) — 값이 있는 것만
        class Cell(val value: String, val label: String)
        val cells = ArrayList<Cell>()
        if (options.showDate) {
            if (iso != null) {
                val lab = listOfNotNull(data.monthName.takeIf { it.isNotBlank() }, data.weekdayLabel.takeIf { it.isNotBlank() })
                    .joinToString(" ").uppercase(Locale.ROOT)
                cells.add(Cell(String.format(Locale.US, "%02d", iso.day), lab))
            }
        }
        if (options.showStats) {
            if (data.monthDays > 0 && data.monthStatLabel.isNotBlank()) cells.add(Cell(data.monthDays.toString(), data.monthStatLabel.uppercase(Locale.ROOT)))
            if (data.streakDays > 0 && data.streakStatLabel.isNotBlank()) cells.add(Cell(data.streakDays.toString(), data.streakStatLabel.uppercase(Locale.ROOT)))
        }
        val gridH = if (cells.isNotEmpty()) fontH(pBig) + 10f * u + fontH(pLabel) else 0f

        val typesLines = if (options.showTypes && data.typeLabels.isNotEmpty()) wrapText(data.typeLabels.joinToString("  ·  "), pTypes, contentW, 2) else emptyList()
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        val memoLines = if (hasMemo) wrapText(data.memo.trim(), pMemo, contentW, 2) else emptyList()
        val emptyLines = if (typesLines.isEmpty() && memoLines.isEmpty() && data.emptyDayLabel.isNotBlank()) wrapText(data.emptyDayLabel, pSmall, contentW, 2) else emptyList()
        val fallbackStats = if (options.showStats && data.monthDays <= 0 && data.streakDays <= 0 && data.statsLabel.isNotBlank()) listOf(fitOneLine(data.statsLabel, pSmall, contentW)) else emptyList()
        val dateTextFallback = if (options.showDate && iso == null && data.dateLabel.isNotBlank()) listOf(data.dateLabel) else emptyList()
        val bodyLines = if (options.showBody && data.bodyLabels.isNotEmpty()) wrapText(data.bodyLabels.joinToString("  ·  "), pSmall, contentW, 2) else emptyList()

        var bottomH = 30f * u
        if (cells.size >= 1) bottomH += gridH + 26f * u
        bottomH += 26f * u // 헤어라인 아래 여백
        if (dateTextFallback.isNotEmpty()) bottomH += fontH(pTypes) + 8f * u
        if (typesLines.isNotEmpty()) bottomH += typesLines.size * 46f * u + 10f * u
        if (emptyLines.isNotEmpty()) bottomH += emptyLines.size * 32f * u + 8f * u
        if (fallbackStats.isNotEmpty()) bottomH += 32f * u + 6f * u
        if (memoLines.isNotEmpty()) bottomH += memoLines.size * 38f * u + 10f * u
        if (bodyLines.isNotEmpty()) bottomH += bodyLines.size * 32f * u
        bottomH += 76f * u // 워터마크·아래 여백
        val photoH = (hf - bottomH).coerceIn(hf * 0.40f, hf * 0.64f)

        // ── 상단 사진 ──
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, wf, photoH, filter = effectFilter(options.tone, editorialGrade()), focusY = options.photoFocusY)
        } else {
            verticalGradient(canvas, 0f, 0f, wf, photoH, intArrayOf(0xFF6F6353.toInt(), 0xFFB9A78F.toInt(), 0xFFD9CBB6.toInt()), floatArrayOf(0f, 0.6f, 1f), effectFilter(options.tone))
        }
        verticalGradient(canvas, 0f, 0f, wf, photoH * 0.62f, intArrayOf(Color.argb(130, 15, 12, 8), Color.argb(0, 15, 12, 8)), null)

        // 마스트헤드 (굵은 세리프 타이틀 + ISSUE)
        val title = (data.editorialTitle.ifBlank { data.watermark }).uppercase(Locale.ROOT)
        val pTitle = textPaint(94f * u, Color.WHITE, bold = true, family = "serif", letterSpacingEm = 0.01f)
        fitTextSize(title, pTitle, contentW, 46f * u)
        val titleTop = 62f * u
        canvas.drawText(title, margin + 3f * u, baselineForTop(pTitle, titleTop) + 3f * u, Paint(pTitle).apply { color = Color.argb(90, 0, 0, 0) })
        canvas.drawText(title, margin, baselineForTop(pTitle, titleTop), pTitle)
        val pIssue = textPaint(22f * u, Color.argb(236, 255, 255, 255), bold = true, letterSpacingEm = 0.22f)
        val issueTop = titleTop + fontH(pTitle) + 10f * u
        if (data.editorialIssue.isNotBlank()) {
            canvas.drawText(fitOneLine(data.editorialIssue.uppercase(Locale.ROOT), pIssue, contentW), margin, baselineForTop(pIssue, issueTop), pIssue)
        }
        // 사진 위 좌하단: 날짜 라벨 (ISO 없는 경우 대비 + 감성 표기)
        if (options.showDate && data.dateLabel.isNotBlank()) {
            val pDateOnPhoto = textPaint(26f * u, Color.argb(225, 255, 255, 255), bold = true, letterSpacingEm = 0.08f)
            canvas.drawText(fitOneLine(data.dateLabel, pDateOnPhoto, contentW), margin, photoH - 34f * u, pDateOnPhoto)
        }

        // ── 하단 페이퍼 패널 ──
        // 헤어라인
        canvas.drawRect(0f, photoH, wf, photoH + 2.5f * u, Paint().apply { color = ink })

        var y = photoH + 34f * u
        if (cells.isNotEmpty()) {
            val cellW = contentW / cells.size
            cells.forEachIndexed { i, cell ->
                val cx = margin + cellW * i + if (i > 0) 22f * u else 0f
                if (i > 0) {
                    canvas.drawRect(margin + cellW * i, y, margin + cellW * i + 1.5f * u, y + gridH, Paint().apply { color = Color.argb(70, 21, 19, 15) })
                }
                val pCell = Paint(pBig)
                fitTextSize(cell.value, pCell, cellW - if (i > 0) 34f * u else 8f * u, 40f * u)
                canvas.drawText(cell.value, cx, baselineForTop(pCell, y), pCell)
                canvas.drawText(fitOneLine(cell.label, pLabel, cellW - 24f * u), cx, baselineForTop(pLabel, y + fontH(pBig) + 12f * u), pLabel)
            }
            y += gridH + 26f * u
        }
        // 얇은 헤어라인
        canvas.drawRect(margin, y, contentRight, y + 1.5f * u, Paint().apply { color = Color.argb(90, 21, 19, 15) })
        y += 26f * u

        if (dateTextFallback.isNotEmpty()) {
            val pD = textPaint(34f * u, ink, bold = true, family = "serif")
            canvas.drawText(dateTextFallback.first(), margin, baselineForTop(pD, y), pD)
            y += fontH(pD) + 8f * u
        }
        for (line in typesLines) {
            canvas.drawText(line, margin, baselineForTop(pTypes, y), pTypes)
            y += 46f * u
        }
        if (typesLines.isNotEmpty()) y += 10f * u
        for (line in emptyLines) {
            canvas.drawText(line, margin, baselineForTop(pSmall, y), pSmall)
            y += 32f * u
        }
        if (emptyLines.isNotEmpty()) y += 8f * u
        for (line in fallbackStats) {
            canvas.drawText(line, margin, baselineForTop(pSmall, y), pSmall)
            y += 32f * u
        }
        if (fallbackStats.isNotEmpty()) y += 6f * u
        for (line in memoLines) {
            canvas.drawText(line, margin, baselineForTop(pMemo, y), pMemo)
            y += 38f * u
        }
        if (memoLines.isNotEmpty()) y += 10f * u
        for (line in bodyLines) {
            canvas.drawText(line, margin, baselineForTop(pSmall, y), pSmall)
            y += 32f * u
        }

        // 워터마크 (페이퍼 하단 우측)
        val pMark = textPaint(19f * u, Color.argb(205, 110, 102, 88), bold = true, letterSpacingEm = 0.16f)
        pMark.textAlign = Paint.Align.RIGHT
        canvas.drawText(data.watermark, contentRight, hf - 34f * u, pMark)

        // ── 우측 세로 인덱스 바 ──
        canvas.drawRect(wf - barW, 0f, wf, hf, Paint().apply { color = ink })
        val barCx = wf - barW / 2f
        val barCy = hf / 2f
        val indexText = listOf(data.editorialIssue, data.journalLabel, data.watermark)
            .filter { it.isNotBlank() }
            .joinToString("   ·   ")
            .uppercase(Locale.ROOT)
        val pIndex = textPaint(20f * u, Color.argb(232, 243, 239, 231), bold = true, letterSpacingEm = 0.26f)
        fitTextSize(indexText, pIndex, hf - 120f * u, 10f * u)
        pIndex.textAlign = Paint.Align.CENTER
        canvas.save()
        canvas.rotate(90f, barCx, barCy)
        canvas.drawText(indexText, barCx, middleBaseline(pIndex, barCy), pIndex)
        canvas.restore()
        pIndex.textAlign = Paint.Align.LEFT
    }

    // ───────────────────────── 7. 프로스티드 글래스 카드 ─────────────────────────

    private fun drawFrost(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, wf, hf, filter = effectFilter(options.tone, frostGrade()), focusY = options.photoFocusY)
        } else {
            verticalGradient(canvas, 0f, 0f, wf, hf, intArrayOf(0xFF1E2A44.toInt(), 0xFF3B4E80.toInt(), 0xFF6D7FB5.toInt()), null, effectFilter(options.tone))
        }
        verticalGradient(canvas, 0f, hf * 0.35f, wf, hf, intArrayOf(Color.argb(0, 8, 12, 22), Color.argb(130, 8, 12, 22)), null)
        drawVignette(canvas, w, h, 120)
        drawGrain(canvas, w, h, u, 22, seed = 4243L)

        val margin = 44f * u
        val pad = 46f * u
        val bottomMargin = if (options.ratio == ShareRatio.STORY) 120f * u else 48f * u
        val cardW = wf - margin * 2
        val innerW = cardW - pad * 2
        val iso = parseIsoDate(data.isoDate)

        val pDay = textPaint(140f * u, Color.WHITE, bold = true, letterSpacingEm = (-0.03f))
        val pMonth = textPaint(34f * u, Color.argb(238, 255, 255, 255), bold = true, letterSpacingEm = 0.06f)
        val pWeek = textPaint(23f * u, Color.argb(205, 255, 255, 255), bold = true, letterSpacingEm = 0.22f)
        val pDateText = textPaint(48f * u, Color.WHITE, bold = true)
        val pChip = textPaint(26f * u, Color.WHITE, bold = true)
        val pMemo = textPaint(30f * u, Color.argb(242, 255, 255, 255))
        val pStats = textPaint(24f * u, Color.argb(214, 255, 255, 255), bold = true, letterSpacingEm = 0.04f)
        val pBody = textPaint(23f * u, Color.argb(192, 255, 255, 255))
        val pEmpty = textPaint(28f * u, Color.argb(225, 255, 255, 255))
        val pMark = textPaint(21f * u, Color.argb(170, 255, 255, 255), bold = true, letterSpacingEm = 0.12f)

        // 내용 높이 계산
        var contentH = 0f
        val showHeader = options.showDate && (iso != null || data.dateLabel.isNotBlank())
        if (showHeader) contentH += if (iso != null) fontH(pDay) else fontH(pDateText)
        val hasTypes = options.showTypes && data.typeLabels.isNotEmpty()
        val chipRows = if (hasTypes) layoutChipRows(data.typeLabels, pChip, innerW, 22f * u, 10f * u) else emptyList()
        val chipRh = fontH(pChip) + 14f * u
        if (chipRows.isNotEmpty()) contentH += 18f * u + chipRows.size * chipRh + (chipRows.size - 1) * 10f * u
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        val memoLines = if (hasMemo) wrapText(data.memo.trim(), pMemo, innerW, 2) else emptyList()
        if (memoLines.isNotEmpty()) contentH += 16f * u + memoLines.size * 40f * u
        val emptyLines = if (!hasTypes && !hasMemo && data.emptyDayLabel.isNotBlank()) wrapText(data.emptyDayLabel, pEmpty, innerW, 2) else emptyList()
        if (emptyLines.isNotEmpty()) contentH += 14f * u + emptyLines.size * 38f * u
        val hasStats = options.showStats && data.statsLabel.isNotBlank()
        if (hasStats) contentH += 16f * u + fontH(pStats)
        val hasBody = options.showBody && data.bodyLabels.isNotEmpty()
        val bodyLines = if (hasBody) wrapText(data.bodyLabels.joinToString("  ·  "), pBody, innerW, 2) else emptyList()
        if (bodyLines.isNotEmpty()) contentH += 10f * u + bodyLines.size * 32f * u
        contentH += 20f * u + fontH(pMark)

        val cardBottom = hf - bottomMargin
        val cardH = pad * 2 + contentH
        val cardTop = cardBottom - cardH
        val cardRect = RectF(margin, cardTop, wf - margin, cardBottom)
        val radius = 52f * u
        val clip = Path().apply { addRoundRect(cardRect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)
        verticalGradient(canvas, margin, cardTop, wf - margin, cardBottom, intArrayOf(Color.argb(66, 255, 255, 255), Color.argb(26, 255, 255, 255)), null)
        diagonalGradient(canvas, margin, cardTop, wf - margin, cardBottom, intArrayOf(Color.argb(44, 255, 255, 255), Color.argb(0, 255, 255, 255)))
        canvas.restore()
        canvas.drawRoundRect(cardRect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2.5f * u; color = Color.argb(118, 255, 255, 255)
        })
        // 상단 글래스 광택 라인
        canvas.drawLine(
            margin + 44f * u, cardTop + 3f * u, wf - margin - 44f * u, cardTop + 3f * u,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1.5f * u; color = Color.argb(95, 255, 255, 255) },
        )

        var y = cardTop + pad
        val x = margin + pad
        if (showHeader) {
            if (iso != null) {
                canvas.drawText(String.format(Locale.US, "%02d", iso.day), x, baselineForTop(pDay, y), pDay)
                val rx = x + pDay.measureText(String.format(Locale.US, "%02d", iso.day)) + 22f * u
                val baseM = baselineForTop(pDay, y) - 34f * u
                if (data.monthName.isNotBlank()) {
                    val pM = Paint(pMonth)
                    fitTextSize(data.monthName.uppercase(Locale.ROOT), pM, innerW - (rx - x) - 6f * u, 20f * u)
                    canvas.drawText(data.monthName.uppercase(Locale.ROOT), rx, baseM, pM)
                }
                if (data.weekdayLabel.isNotBlank()) {
                    canvas.drawText(data.weekdayLabel.uppercase(Locale.ROOT), rx, baseM - 42f * u, pWeek)
                }
                y += fontH(pDay)
            } else {
                canvas.drawText(fitOneLine(data.dateLabel, pDateText, innerW), x, baselineForTop(pDateText, y), pDateText)
                y += fontH(pDateText)
            }
        }
        if (chipRows.isNotEmpty()) {
            y += 18f * u
            val hChips = drawChipRows(canvas, chipRows, x, y, pChip, 22f * u, 7f * u, 10f * u, 10f * u, u)
            y += hChips
        }
        if (memoLines.isNotEmpty()) {
            y += 16f * u
            for (line in memoLines) {
                canvas.drawText(line, x, baselineForTop(pMemo, y), pMemo)
                y += 40f * u
            }
        }
        for (line in emptyLines) {
            y += 14f * u
            canvas.drawText(line, x, baselineForTop(pEmpty, y), pEmpty)
            y += 38f * u
        }
        if (hasStats) {
            y += 16f * u
            // 작은 포인트 점 + 통계
            canvas.drawCircle(x + 5f * u, y + fontH(pStats) / 2f, 5f * u, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8AB4FF.toInt() })
            canvas.drawText(fitOneLine(data.statsLabel, pStats, innerW - 22f * u), x + 20f * u, baselineForTop(pStats, y), pStats)
            y += fontH(pStats)
        }
        if (bodyLines.isNotEmpty()) {
            y += 10f * u
            for (line in bodyLines) {
                canvas.drawText(line, x, baselineForTop(pBody, y), pBody)
                y += 32f * u
            }
        }
        y += 20f * u
        pMark.textAlign = Paint.Align.RIGHT
        canvas.drawText(data.watermark, wf - margin - pad, baselineForTop(pMark, y), pMark)
        pMark.textAlign = Paint.Align.LEFT
    }

    // ───────────────────────── 8. 스위스 그리드 (미니멀 HUD) ─────────────────────────

    private fun drawSwiss(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        val paper = 0xFFF7F6F3.toInt()
        val ink = 0xFF111111.toInt()
        val gray = 0xFF6B6B6B.toInt()
        val accent = 0xFFE63B2E.toInt()
        canvas.drawColor(paper)

        val margin = 44f * u
        val photoH = hf * 0.56f
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, wf, photoH, filter = effectFilter(options.tone, warmGrade(0.94f, 1.0f, 1.0f, 1.0f, 0f)), focusY = options.photoFocusY)
        } else {
            verticalGradient(canvas, 0f, 0f, wf, photoH, intArrayOf(0xFF202830.toInt(), 0xFF4E5D6C.toInt(), 0xFF9AA7B2.toInt()), null, effectFilter(options.tone))
        }
        // 사진 위 스크림 (상단 텍스트 가독성)
        verticalGradient(canvas, 0f, 0f, wf, photoH * 0.35f, intArrayOf(Color.argb(120, 0, 0, 0), Color.argb(0, 0, 0, 0)), null)

        // 스위스 그리드 가이드라인 — 사진 위(흰 선)
        canvas.save()
        canvas.clipRect(0f, 0f, wf, photoH)
        val gW = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1.5f * u; color = Color.argb(70, 255, 255, 255) }
        canvas.drawLine(wf / 3f, 0f, wf / 3f, photoH, gW)
        canvas.drawLine(wf * 2f / 3f, 0f, wf * 2f / 3f, photoH, gW)
        canvas.drawLine(0f, photoH / 2f, wf, photoH / 2f, gW)
        canvas.drawLine(0f, photoH * 0.86f, wf, photoH * 0.86f, gW)
        canvas.restore()
        // 페이퍼 영역 그리드 — 검은 선
        val gD = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 1.5f * u; color = Color.argb(34, 17, 17, 17) }
        canvas.drawLine(wf / 3f, photoH, wf / 3f, hf, gD)
        canvas.drawLine(wf * 2f / 3f, photoH, wf * 2f / 3f, hf, gD)

        // 십자 마크
        val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 3f * u; color = accent }
        val arm = 15f * u
        fun plus(cx: Float, cy: Float) {
            canvas.drawLine(cx - arm, cy, cx + arm, cy, cross)
            canvas.drawLine(cx, cy - arm, cx, cy + arm, cross)
        }
        plus(wf / 3f, photoH)
        plus(wf * 2f / 3f, photoH)
        plus(wf / 3f, photoH * 0.86f)
        plus(wf * 2f / 3f, photoH * 0.86f)

        // 코너 크롭 마크 (사진 좌상단·우상단)
        val crop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f * u; color = Color.argb(235, 255, 255, 255); strokeCap = Paint.Cap.SQUARE
        }
        val ci = 26f * u
        val cl = 44f * u
        canvas.drawLine(ci, ci, ci + cl, ci, crop); canvas.drawLine(ci, ci, ci, ci + cl, crop)
        canvas.drawLine(wf - ci, ci, wf - ci - cl, ci, crop); canvas.drawLine(wf - ci, ci, wf - ci, ci + cl, crop)

        // 상단 좌/우 헤더
        val sq = 18f * u
        canvas.drawRect(margin, 48f * u, margin + sq, 48f * u + sq, Paint().apply { color = accent })
        val pTop = textPaint(22f * u, Color.WHITE, bold = true, letterSpacingEm = 0.22f)
        if (data.journalLabel.isNotBlank()) {
            canvas.drawText(
                fitOneLine(data.journalLabel.uppercase(Locale.ROOT), pTop, wf * 0.55f),
                margin + sq + 14f * u, middleBaseline(pTop, 48f * u + sq / 2f), pTop,
            )
        }
        val pTopR = textPaint(19f * u, Color.argb(230, 255, 255, 255), bold = true, letterSpacingEm = 0.16f)
        pTopR.textAlign = Paint.Align.RIGHT
        val topRight = data.editorialIssue.ifBlank { data.dateLabel }
        if (topRight.isNotBlank()) {
            canvas.drawText(fitOneLine(topRight.uppercase(Locale.ROOT), pTopR, wf * 0.40f), wf - margin, middleBaseline(pTopR, 48f * u + sq / 2f), pTopR)
        }
        pTopR.textAlign = Paint.Align.LEFT

        // 사진 하단: 큰 날짜/스탯 대신 헤어라인 + 날짜 라벨(사진 안 좌하단)
        if (options.showDate && data.dateLabel.isNotBlank()) {
            val pDateOn = textPaint(26f * u, Color.argb(235, 255, 255, 255), bold = true, letterSpacingEm = 0.10f)
            canvas.drawText(fitOneLine(data.dateLabel, pDateOn, wf - margin * 2), margin, photoH - 26f * u, pDateOn)
        }

        // ── 페이퍼: 좌측 굵은 숫자 지표 / 우측 텍스트 열 ──
        canvas.drawRect(0f, photoH, wf, photoH + 3f * u, Paint().apply { color = ink })
        val iso = parseIsoDate(data.isoDate)
        val bigValue: String
        val bigLabel: String
        if (options.showStats && data.streakDays > 0) {
            bigValue = data.streakDays.toString(); bigLabel = data.streakStatLabel.uppercase(Locale.ROOT)
        } else if (options.showStats && data.monthDays > 0) {
            bigValue = data.monthDays.toString(); bigLabel = data.monthStatLabel.uppercase(Locale.ROOT)
        } else if (options.showDate && iso != null) {
            bigValue = String.format(Locale.US, "%02d", iso.day); bigLabel = data.weekdayLabel.uppercase(Locale.ROOT)
        } else {
            bigValue = ""; bigLabel = ""
        }
        val colRightX = wf * 0.37f
        val colRightW = wf - margin - colRightX
        val pDate = textPaint(38f * u, ink, bold = true)
        val pTypes = textPaint(29f * u, ink, bold = true)
        val pMemo = textPaint(25f * u, gray)
        val pStats = textPaint(21f * u, accent, bold = true, letterSpacingEm = 0.06f)
        val pBody = textPaint(21f * u, gray, letterSpacingEm = 0.02f)
        val pBigLab = textPaint(20f * u, accent, bold = true, letterSpacingEm = 0.18f)
        val pBigNum = textPaint(210f * u, ink, bold = true, letterSpacingEm = (-0.04f))

        val hasTypes = options.showTypes && data.typeLabels.isNotEmpty()
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        val dateLines = if (options.showDate && data.dateLabel.isNotBlank()) wrapText(data.dateLabel, pDate, colRightW, 2) else emptyList()
        val typeLines = if (hasTypes) wrapText(data.typeLabels.joinToString("  ·  "), pTypes, colRightW, 2) else emptyList()
        val memoLines = if (hasMemo) wrapText(data.memo.trim(), pMemo, colRightW, 2) else emptyList()
        val emptyLines = if (!hasTypes && !hasMemo && data.emptyDayLabel.isNotBlank()) wrapText(data.emptyDayLabel, pMemo, colRightW, 3) else emptyList()
        val statsLine = if (options.showStats && data.statsLabel.isNotBlank()) listOf(fitOneLine(data.statsLabel, pStats, colRightW)) else emptyList()
        val bodyLines = if (options.showBody && data.bodyLabels.isNotEmpty()) wrapText(data.bodyLabels.joinToString("  ·  "), pBody, colRightW, 2) else emptyList()

        var ry = photoH + 46f * u
        for (l in dateLines) { canvas.drawText(l, colRightX, baselineForTop(pDate, ry), pDate); ry += 50f * u }
        if (dateLines.isNotEmpty()) ry += 8f * u
        for (l in typeLines) { canvas.drawText(l, colRightX, baselineForTop(pTypes, ry), pTypes); ry += 40f * u }
        if (typeLines.isNotEmpty()) ry += 10f * u
        for (l in emptyLines) { canvas.drawText(l, colRightX, baselineForTop(pMemo, ry), pMemo); ry += 34f * u }
        if (emptyLines.isNotEmpty()) ry += 8f * u
        for (l in memoLines) { canvas.drawText(l, colRightX, baselineForTop(pMemo, ry), pMemo); ry += 34f * u }
        if (memoLines.isNotEmpty()) ry += 10f * u
        for (l in statsLine) { canvas.drawText(l, colRightX, baselineForTop(pStats, ry), pStats); ry += 32f * u }
        for (l in bodyLines) { canvas.drawText(l, colRightX, baselineForTop(pBody, ry), pBody); ry += 32f * u }

        // 좌측 굵은 숫자
        if (bigValue.isNotBlank()) {
            val leftW = colRightX - margin - 24f * u
            val pNum = Paint(pBigNum)
            fitTextSize(bigValue, pNum, leftW, 60f * u)
            val numH = fontH(pNum)
            val numTop = (hf - 64f * u) - numH
            canvas.drawText(bigValue, margin, baselineForTop(pNum, numTop), pNum)
            // 포인트 컬러 언더라인
            canvas.drawRect(margin, hf - 64f * u - 2f * u, margin + minOf(leftW * 0.55f, 140f * u), hf - 64f * u + 5f * u, Paint().apply { color = accent })
            if (bigLabel.isNotBlank()) {
                canvas.drawText(fitOneLine(bigLabel, pBigLab, leftW), margin, numTop - 16f * u, pBigLab)
            }
        }

        // 워터마크 (페이퍼 우하단)
        val pMark = textPaint(18f * u, Color.argb(210, 107, 107, 107), bold = true, letterSpacingEm = 0.14f)
        pMark.textAlign = Paint.Align.RIGHT
        canvas.drawText(data.watermark, wf - margin, hf - 26f * u, pMark)
        pMark.textAlign = Paint.Align.LEFT
    }

    // ───────────────────────── 9. 소프트 무드 페이드 ─────────────────────────

    private fun drawMood(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, wf, hf, filter = effectFilter(options.tone, moodGrade()), focusY = options.photoFocusY)
        } else {
            verticalGradient(
                canvas, 0f, 0f, wf, hf,
                intArrayOf(0xFF2C3947.toInt(), 0xFF7E8087.toInt(), 0xFFC9B8A3.toInt()),
                floatArrayOf(0f, 0.55f, 1f), effectFilter(options.tone),
            )
        }
        // 상·하단 딥차콜/슬레이트 페이드
        verticalGradient(canvas, 0f, 0f, wf, hf * 0.34f, intArrayOf(Color.argb(165, 24, 26, 30), Color.argb(0, 24, 26, 30)), null)
        verticalGradient(canvas, 0f, hf * 0.40f, wf, hf, intArrayOf(Color.argb(0, 26, 22, 18), Color.argb(246, 26, 22, 18)), floatArrayOf(0f, 1f), null)
        drawVignette(canvas, w, h, 110)
        drawGrain(canvas, w, h, u, 22, seed = 3301L)

        val margin = 76f * u
        val textW = wf - margin * 2
        val cx = wf / 2f
        val iso = parseIsoDate(data.isoDate)
        val dotted = iso?.let { String.format(Locale.US, "%04d.%02d.%02d", it.year, it.month, it.day) }

        val pLabel = textPaint(23f * u, Color.argb(196, 255, 246, 235), bold = true, letterSpacingEm = 0.30f)
        val pDate = textPaint(58f * u, Color.WHITE, bold = true, family = "serif")
        val pTypes = textPaint(34f * u, Color.argb(240, 255, 255, 255), letterSpacingEm = 0.04f)
        val pMemo = textPaint(28f * u, Color.argb(210, 246, 236, 222))
        val pStats = textPaint(23f * u, Color.argb(178, 255, 255, 255), bold = true, letterSpacingEm = 0.06f)
        val pBody = textPaint(22f * u, Color.argb(160, 255, 255, 255), letterSpacingEm = 0.03f)
        val pMark = textPaint(19f * u, Color.argb(145, 255, 255, 255), bold = true, letterSpacingEm = 0.20f)

        // 항목: (타입, 줄들, 페인트, 줄높이)
        class Item(val kind: Int, val lines: List<String>, val paint: Paint, val lineH: Float)
        val items = ArrayList<Item>()
        val labelParts = ArrayList<String>()
        if (data.journalLabel.isNotBlank()) labelParts.add(data.journalLabel.uppercase(Locale.ROOT))
        if (options.showDate) {
            if (dotted != null) labelParts.add(dotted) else if (data.dateLabel.isNotBlank()) labelParts.add(data.dateLabel)
        }
        if (labelParts.isNotEmpty()) items.add(Item(0, listOf(fitOneLine(labelParts.joinToString("  ·  "), pLabel, textW)), pLabel, 32f * u))
        var hasDate = false
        if (options.showDate && data.dateLabel.isNotBlank()) {
            hasDate = true
            items.add(Item(1, wrapText(data.dateLabel, pDate, textW, 1), pDate, 70f * u))
        }
        items.add(Item(2, emptyList(), pStats, 26f * u)) // 디바이더 자리
        val hasTypes = options.showTypes && data.typeLabels.isNotEmpty()
        if (hasTypes) items.add(Item(3, wrapText(data.typeLabels.joinToString("  ·  "), pTypes, textW, 2), pTypes, 46f * u))
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        if (hasMemo) items.add(Item(3, wrapText(data.memo.trim(), pMemo, textW, 2), pMemo, 38f * u))
        if (!hasTypes && !hasMemo && data.emptyDayLabel.isNotBlank()) {
            items.add(Item(3, wrapText(data.emptyDayLabel, pMemo, textW, 2), pMemo, 38f * u))
        }
        if (options.showStats && data.statsLabel.isNotBlank()) items.add(Item(3, listOf(fitOneLine(data.statsLabel, pStats, textW)), pStats, 34f * u))
        if (options.showBody && data.bodyLabels.isNotEmpty()) {
            items.add(Item(3, wrapText(data.bodyLabels.joinToString("  ·  "), pBody, textW, 2), pBody, 32f * u))
        }
        items.add(Item(4, listOf(data.watermark), pMark, 28f * u))

        val gap = 12f * u
        val dividerH = 22f * u
        var total = 0f
        items.forEachIndexed { i, it ->
            total += when (it.kind) {
                2 -> dividerH
                0 -> it.lines.size * it.lineH + gap
                4 -> 24f * u + it.lineH
                else -> it.lines.size * it.lineH + gap
            }
        }
        val bottomMargin = if (options.ratio == ShareRatio.STORY) 130f * u else 58f * u
        var y = (hf - bottomMargin) - total
        if (y < hf * 0.36f) y = hf * 0.36f
        for (it in items) {
            when (it.kind) {
                2 -> {
                    canvas.drawRect(cx - 36f * u, y + dividerH / 2f, cx + 36f * u, y + dividerH / 2f + 2f * u, Paint().apply { color = Color.argb(150, 255, 255, 255) })
                    y += dividerH
                }
                4 -> {
                    y += 24f * u
                    it.paint.textAlign = Paint.Align.CENTER
                    canvas.drawText(it.lines.first(), cx, baselineForTop(it.paint, y), it.paint)
                    it.paint.textAlign = Paint.Align.LEFT
                    y += it.lineH
                }
                else -> {
                    it.paint.textAlign = Paint.Align.CENTER
                    for (line in it.lines) {
                        canvas.drawText(line, cx, baselineForTop(it.paint, y), it.paint)
                        y += it.lineH
                    }
                    it.paint.textAlign = Paint.Align.LEFT
                    y += gap
                }
            }
        }
    }

    // ───────────────────────── 10. 골든 아워 ─────────────────────────

    private fun drawGolden(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val wf = w.toFloat()
        val hf = h.toFloat()
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, wf, hf, filter = effectFilter(options.tone, goldenGrade()), focusY = options.photoFocusY)
        } else {
            verticalGradient(
                canvas, 0f, 0f, wf, hf,
                intArrayOf(0xFF241A34.toInt(), 0xFF7C3B3E.toInt(), 0xFFD4833F.toInt(), 0xFFF2C27B.toInt()),
                floatArrayOf(0f, 0.35f, 0.72f, 1f), effectFilter(options.tone),
            )
        }
        // 햇살 플레어 (우상단) + 골든 워시
        val flare = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                wf * 0.80f, hf * 0.14f, wf * 0.66f,
                intArrayOf(Color.argb(115, 255, 226, 170), Color.argb(46, 255, 180, 110), Color.argb(0, 255, 180, 110)),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, wf, hf, flare)
        verticalGradient(canvas, 0f, hf * 0.42f, wf, hf, intArrayOf(Color.argb(0, 40, 18, 10), Color.argb(180, 40, 18, 10)), null)
        drawVignette(canvas, w, h, 130)
        drawGrain(canvas, w, h, u, 28, seed = 5521L)

        val margin = 62f * u
        val textW = wf - margin * 2
        val iso = parseIsoDate(data.isoDate)
        val dotted = iso?.let { String.format(Locale.US, "%04d.%02d.%02d", it.year, it.month, it.day) }

        val gold = 0xFFFFD08A.toInt()
        val pLabel = textPaint(22f * u, Color.argb(232, 255, 214, 154), bold = true, letterSpacingEm = 0.28f)
        val pDate = textPaint(62f * u, Color.WHITE, bold = true, family = "serif")
        val pTypes = textPaint(34f * u, Color.argb(242, 255, 255, 255), letterSpacingEm = 0.03f)
        val pMemo = textPaint(27f * u, Color.argb(212, 255, 244, 226))
        val pStats = textPaint(23f * u, gold, bold = true, letterSpacingEm = 0.06f)
        val pBody = textPaint(22f * u, Color.argb(190, 255, 255, 255), letterSpacingEm = 0.03f)

        class Item(val lines: List<String>, val paint: Paint, val lineH: Float, val gap: Float)
        val items = ArrayList<Item>()
        val labelParts = ArrayList<String>()
        if (data.journalLabel.isNotBlank()) labelParts.add(data.journalLabel.uppercase(Locale.ROOT))
        if (options.showDate) {
            if (dotted != null) labelParts.add(dotted) else if (data.dateLabel.isNotBlank()) labelParts.add(data.dateLabel)
        }
        if (labelParts.isNotEmpty()) items.add(Item(listOf(fitOneLine(labelParts.joinToString("  ·  "), pLabel, textW)), pLabel, 32f * u, 16f * u))
        items.add(Item(emptyList(), pStats, 0f, 14f * u)) // 골드 디바이더 자리
        if (options.showDate && data.dateLabel.isNotBlank()) items.add(Item(wrapText(data.dateLabel, pDate, textW, 1), pDate, 74f * u, 12f * u))
        val hasTypes = options.showTypes && data.typeLabels.isNotEmpty()
        if (hasTypes) items.add(Item(wrapText(data.typeLabels.joinToString("  ·  "), pTypes, textW, 2), pTypes, 46f * u, 10f * u))
        val hasMemo = options.showMemo && data.memo.isNotBlank()
        if (hasMemo) items.add(Item(wrapText(data.memo.trim(), pMemo, textW, 2), pMemo, 38f * u, 10f * u))
        if (!hasTypes && !hasMemo && data.emptyDayLabel.isNotBlank()) items.add(Item(wrapText(data.emptyDayLabel, pMemo, textW, 2), pMemo, 38f * u, 10f * u))
        if (options.showStats && data.statsLabel.isNotBlank()) items.add(Item(listOf(fitOneLine(data.statsLabel, pStats, textW)), pStats, 34f * u, 10f * u))
        if (options.showBody && data.bodyLabels.isNotEmpty()) items.add(Item(wrapText(data.bodyLabels.joinToString("  ·  "), pBody, textW, 2), pBody, 32f * u, 8f * u))

        var contentH = 0f
        items.forEachIndexed { i, it ->
            contentH += if (it.lines.isEmpty()) 2f * u + it.gap else it.lines.size * it.lineH + if (i < items.size - 1) it.gap else 0f
        }
        val bottomMargin = if (options.ratio == ShareRatio.STORY) 130f * u else 86f * u
        var y = (hf - bottomMargin) - contentH
        if (y < hf * 0.34f) y = hf * 0.34f
        for (it in items) {
            if (it.lines.isEmpty()) {
                // 골드 디바이더
                canvas.drawRect(margin, y + it.gap / 2f, margin + 46f * u, y + it.gap / 2f + 3f * u, Paint().apply { color = gold })
                y += 2f * u + it.gap
                continue
            }
            for (line in it.lines) {
                canvas.drawText(line, margin + 3f * u, baselineForTop(it.paint, y) + 3f * u, Paint(it.paint).apply { color = Color.argb(90, 0, 0, 0) })
                canvas.drawText(line, margin, baselineForTop(it.paint, y), it.paint)
                y += it.lineH
            }
            y += it.gap
        }

        // 워터마크 (우하단)
        val pMark = textPaint(20f * u, Color.argb(165, 255, 255, 255), bold = true, letterSpacingEm = 0.12f)
        pMark.textAlign = Paint.Align.RIGHT
        canvas.drawText(data.watermark, wf - margin, hf - 40f * u, pMark)
        pMark.textAlign = Paint.Align.LEFT
    }
}
