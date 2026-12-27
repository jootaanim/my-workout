package com.jootaanim.myworkout

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

data class ShareCardOptions(
    val ratio: ShareRatio = ShareRatio.FEED,
    val template: ShareTemplate = ShareTemplate.GLASS,
    val showDate: Boolean = true,
    val showTypes: Boolean = true,
    val showMemo: Boolean = true,
    val showStats: Boolean = true,
    val showBody: Boolean = false,
)

/**
 * 인증샷 이미지 렌더러 — Android Canvas 로 1080×1350(피드) / 1080×1920(스토리) 비트맵을 그린다.
 * 템플릿 3종(글래스 오버레이 / 폴라로이드 / 미니멀 뱃지), 사진 없이도 토스 블루 그라디언트 배경으로 그려진다.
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
        }
        return bmp
    }

    // ───────────────────────── 공통 그리기 도우미 ─────────────────────────

    private class Theme(val primary: Int, val sub: Int, val accent: Int)

    private val LIGHT = Theme(TEXT_DARK, SUB_DARK, TOSS_BLUE)
    private val DARK = Theme(0xFFFFFFFF.toInt(), 0xFFD1D6DB.toInt(), 0xFF8AB4FF.toInt())

    private fun textPaint(size: Float, color: Int, bold: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD)
            else Typeface.create("sans-serif", Typeface.NORMAL)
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
        blocks.forEachIndexed { index, b ->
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

    private fun drawGradientBackground(canvas: Canvas, width: Int, height: Int, u: Float) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF4B95FF.toInt(), TOSS_BLUE, TOSS_BLUE_DEEP),
                floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
            )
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

    private fun drawCoverPhoto(canvas: Canvas, photo: Bitmap, left: Float, top: Float, width: Float, height: Float, radius: Float = 0f) {
        val pw = photo.width.toFloat()
        val ph = photo.height.toFloat()
        val destRatio = width / height
        val srcW: Float
        val srcH: Float
        if (pw / ph > destRatio) {
            srcH = ph
            srcW = ph * destRatio
        } else {
            srcW = pw
            srcH = pw / destRatio
        }
        val src = android.graphics.Rect(
            Math.floor(((pw - srcW) / 2f).toDouble()).toInt(),
            Math.floor(((ph - srcH) / 2f).toDouble()).toInt(),
            Math.ceil(((pw + srcW) / 2f).toDouble()).toInt(),
            Math.ceil(((ph + srcH) / 2f).toDouble()).toInt(),
        )
        val dst = RectF(left, top, left + width, top + height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.save()
        if (radius > 0f) {
            val clip = Path().apply { addRoundRect(dst, radius, radius, Path.Direction.CW) }
            canvas.clipPath(clip)
        }
        canvas.drawBitmap(photo, src, dst, paint)
        canvas.restore()
    }

    private fun drawBackgroundFor(canvas: Canvas, width: Int, height: Int, u: Float, photo: Bitmap?) {
        if (photo != null) {
            drawCoverPhoto(canvas, photo, 0f, 0f, width.toFloat(), height.toFloat())
        } else {
            drawGradientBackground(canvas, width, height, u)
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

    // ───────────────────────── 1. 글래스 오버레이 ─────────────────────────

    private fun drawGlass(canvas: Canvas, w: Int, h: Int, u: Float, data: ShareCardData, options: ShareCardOptions, photo: Bitmap?) {
        val hasPhoto = photo != null
        drawBackgroundFor(canvas, w, h, u, photo)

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
            drawCoverPhoto(canvas, photo, photoLeft, photoTop, photoSide, photoSide, radius = 10f * u)
        } else {
            val grad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    photoLeft, photoTop, photoLeft + photoSide, photoTop + photoSide,
                    intArrayOf(0xFF4B95FF.toInt(), TOSS_BLUE_DEEP), null, Shader.TileMode.CLAMP,
                )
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
        drawBackgroundFor(canvas, w, h, u, photo)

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
}
