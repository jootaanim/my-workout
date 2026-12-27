package com.jootaanim.myworkout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun Metric.key(): String = when (this) {
    Metric.WEIGHT -> "weight"
    Metric.BODY_FAT -> "bodyfat"
    Metric.MUSCLE -> "muscle"
}

fun Metric.labelRes(): Int = when (this) {
    Metric.WEIGHT -> R.string.field_weight
    Metric.BODY_FAT -> R.string.field_body_fat
    Metric.MUSCLE -> R.string.field_muscle
}

@Composable
fun GraphScreen(
    data: WorkoutData,
    metric: Metric,
    range: GraphRange,
    onMetricChange: (Metric) -> Unit,
    onRangeChange: (GraphRange) -> Unit,
    onGoCalendar: () -> Unit,
) {
    val context = LocalContext.current
    val res = context.resources
    val today = WorkoutClock.today()
    val from = WorkoutCalculator.rangeStart(today, range)
    val usePounds = data.settings.usePounds
    val stats = WorkoutCalculator.metricStats(data.records, metric, from, today, usePounds)
    val unit = if (metric == Metric.BODY_FAT) "%" else Units.unitLabel(usePounds)
    val metricName = res.getString(metric.labelRes())

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("graph_screen"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
            Text(
                text = res.getString(R.string.graph_title),
                color = TossColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.testTag("graph_title"),
            )
            Spacer(Modifier.height(16.dp))

            // 지표 칩
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Metric.entries.forEach { m ->
                    PillChip(
                        text = res.getString(m.labelRes()),
                        selected = m == metric,
                        onClick = { onMetricChange(m) },
                        modifier = Modifier.testTag("metric_${m.key()}"),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            // 기간 필터
            val rangeOptions = listOf(
                GraphRange.M1.key to res.getString(R.string.period_1m),
                GraphRange.M3.key to res.getString(R.string.period_3m),
                GraphRange.M6.key to res.getString(R.string.period_6m),
                GraphRange.ALL.key to res.getString(R.string.period_all),
            )
            SegmentedControl(
                options = rangeOptions,
                selectedKey = range.key,
                onSelect = { onRangeChange(GraphRange.from(it)) },
                tagPrefix = "range",
            )
            Spacer(Modifier.height(14.dp))
        }

        // ── 그래프 카드 ──
        TossCard(modifier = Modifier.padding(horizontal = 14.dp), corner = 26.dp, padding = 20.dp) {
            if (stats.points.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(text = "📈", fontSize = 34.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = res.getString(R.string.graph_empty_title, metricName),
                        color = TossColors.Text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("graph_empty_title"),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = res.getString(R.string.graph_empty_body),
                        color = TossColors.Sub,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    TossButton(
                        text = res.getString(R.string.graph_go_record),
                        onClick = onGoCalendar,
                        modifier = Modifier.testTag("btn_go_record"),
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = metricName, color = TossColors.Sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        val change = stats.change
                        val changeText = when {
                            change == null -> "—"
                            else -> {
                                val rounded = Math.round(change * 10.0) / 10.0
                                val sign = if (rounded > 0) "+" else ""
                                "$sign${Units.format(rounded)} $unit"
                            }
                        }
                        Text(
                            text = changeText,
                            color = TossColors.Text,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("graph_change"),
                        )
                    }
                    Text(text = res.getString(R.string.graph_change), color = TossColors.Muted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(14.dp))

                LineChart(
                    stats = stats,
                    unit = unit,
                    modifier = Modifier.fillMaxWidth().height(176.dp).testTag("graph_chart"),
                )
                Spacer(Modifier.height(8.dp))

                // 최저 / 최고 / 평균
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(
                        label = res.getString(R.string.graph_min),
                        value = stats.min?.let { "${Units.format(it)} $unit" } ?: "—",
                        tag = "graph_stat_min",
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = res.getString(R.string.graph_max),
                        value = stats.max?.let { "${Units.format(it)} $unit" } ?: "—",
                        tag = "graph_stat_max",
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = res.getString(R.string.graph_avg),
                        value = stats.avg?.let { "${Units.format(it)} $unit" } ?: "—",
                        tag = "graph_stat_avg",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // ── 종목별 횟수 ──
        val counts = WorkoutCalculator.rangeTypeCounts(data.records, from, today)
        TossCard(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), corner = 26.dp, padding = 20.dp) {
            CardTitle(res.getString(R.string.graph_type_counts))
            Spacer(Modifier.height(14.dp))
            if (counts.isEmpty()) {
                Text(
                    text = res.getString(R.string.graph_counts_empty),
                    color = TossColors.Muted,
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("graph_counts_empty"),
                )
            } else {
                val max = counts.maxOf { it.second }.coerceAtLeast(1)
                val all = allTypes(res, data.settings)
                counts.forEach { (typeId, count) ->
                    val type = all.firstOrNull { it.id == typeId } ?: return@forEach
                    val palette = paletteFor(type.colorIndex)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("graph_count_$typeId"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${type.emoji} ${type.name}",
                            color = TossColors.Text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(96.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(999.dp)).background(TossColors.Chip),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(count.toFloat() / max.toFloat())
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.accent),
                            )
                        }
                        Text(
                            text = res.getString(R.string.count_times, count),
                            color = TossColors.Sub,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(52.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun StatTile(label: String, value: String, tag: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(TossColors.Chip).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = label, color = TossColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = TossColors.Text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun LineChart(stats: MetricStats, unit: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val res = context.resources
    val points = stats.points
    val lineColor = TossColors.Blue
    val labelColor = TossColors.Muted
    val gridColor = TossColors.Line

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leftPad = 34.dp.toPx()
        val rightPad = 10.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 22.dp.toPx()
        val chartW = w - leftPad - rightPad
        val chartH = h - topPad - bottomPad

        val values = points.map { it.value }
        val dataMin = values.minOrNull() ?: 0.0
        val dataMax = values.maxOrNull() ?: 1.0
        var minV = dataMin
        var maxV = dataMax
        if (maxV - minV < 0.0001) {
            // 값이 하나거나 모두 같을 때 위아래 여유
            val pad = if (minV == 0.0) 1.0 else Math.abs(minV) * 0.05
            minV -= pad
            maxV += pad
        } else {
            val pad = (maxV - minV) * 0.15
            minV -= pad
            maxV += pad
        }
        val rangeV = maxV - minV

        fun xAt(i: Int): Float =
            if (points.size == 1) leftPad + chartW / 2f
            else leftPad + chartW * i / (points.size - 1).toFloat()

        fun yAt(v: Double): Float = topPad + chartH * (1f - ((v - minV) / rangeV)).toFloat()

        // 가로 그리드 3줄
        for (i in 0..2) {
            val y = topPad + chartH * i / 2f
            drawLine(color = gridColor, start = Offset(leftPad, y), end = Offset(w - rightPad, y), strokeWidth = 1.dp.toPx())
        }

        // 점 좌표
        val offsets = points.mapIndexed { i, p -> Offset(xAt(i), yAt(p.value)) }

        // 영역 그라디언트
        if (offsets.size >= 2) {
            val area = Path().apply {
                moveTo(offsets.first().x, topPad + chartH)
                offsets.forEach { lineTo(it.x, it.y) }
                lineTo(offsets.last().x, topPad + chartH)
                close()
            }
            drawPath(
                path = area,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.30f), lineColor.copy(alpha = 0.02f)),
                    startY = topPad,
                    endY = topPad + chartH,
                ),
            )
            val line = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                for (i in 1 until offsets.size) lineTo(offsets[i].x, offsets[i].y)
            }
            drawPath(
                path = line,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        // 도트
        offsets.forEach { o ->
            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = o)
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = o)
        }

        // 축 라벨 (Canvas 위 텍스트)
        val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#8B95A1")
            textSize = 10.sp.toPx()
        }

        // y축 최대/최소 (실제 데이터 값) — 차트 왼쪽 여백에 그린다
        tp.textAlign = android.graphics.Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText(Units.format(dataMax), 0f, yAt(dataMax) + tp.textSize * 0.35f, tp)
        if (points.size > 1 || dataMax != dataMin) {
            drawContext.canvas.nativeCanvas.drawText(Units.format(dataMin), 0f, yAt(dataMin) + tp.textSize * 0.35f, tp)
        }

        // x축 첫/마지막 날짜
        val first = DateLabels.shortDate(res, points.first().date)
        val last = DateLabels.shortDate(res, points.last().date)
        val baseY = h - 4f
        tp.textAlign = android.graphics.Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText(first, leftPad, baseY, tp)
        if (points.size > 1) {
            tp.textAlign = android.graphics.Paint.Align.RIGHT
            drawContext.canvas.nativeCanvas.drawText(last, w - rightPad, baseY, tp)
        }
    }
}
