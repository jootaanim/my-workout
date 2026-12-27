package com.jootaanim.myworkout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    data: WorkoutData,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    onDateClick: (LocalDate) -> Unit,
) {
    val context = LocalContext.current
    val res = context.resources
    val today = WorkoutClock.today()
    val grid = buildMonthGrid(month)
    val records = data.records

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("calendar_screen"),
    ) {
        // ── 포스터 헤더 ──
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = month.monthValue.toString(),
                color = TossColors.Text,
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-2).sp,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DateLabels.monthYear(res, month),
                    color = TossColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.testTag("cal_month_label"),
                )
                Text(
                    text = res.getString(R.string.calendar_subtitle),
                    color = TossColors.Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
            PillChip(
                text = res.getString(R.string.today),
                selected = false,
                onClick = { onMonthChange(YearMonth.from(today)) },
                selectedColor = TossColors.Blue,
                unselectedColor = TossColors.Card,
                unselectedTextColor = TossColors.Text,
                modifier = Modifier.testTag("btn_today"),
            )
            Spacer(Modifier.width(6.dp))
            RoundIconButton("‹", res.getString(R.string.prev_month), "btn_prev_month") {
                onMonthChange(month.minusMonths(1))
            }
            Spacer(Modifier.width(6.dp))
            RoundIconButton("›", res.getString(R.string.next_month), "btn_next_month") {
                onMonthChange(month.plusMonths(1))
            }
        }

        // ── 달력 카드 ──
        TossCard(modifier = Modifier.padding(horizontal = 14.dp), corner = 26.dp, padding = 12.dp) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                for (i in 0 until 7) {
                    val color = when (i) {
                        0 -> TossColors.Red
                        6 -> TossColors.Blue
                        else -> TossColors.Sub
                    }
                    Text(
                        text = DateLabels.weekdayShort(res, i),
                        color = color,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                grid.cells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { date ->
                            Box(modifier = Modifier.weight(1f)) {
                                if (date != null) {
                                    DayCell(
                                        date = date,
                                        record = records[date],
                                        types = data.settings.let { visibleTypes(res, it) },
                                        isToday = date == today,
                                        onClick = { onDateClick(date) },
                                    )
                                } else {
                                    Spacer(Modifier.height(60.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 월간 요약 카드 ──
        val monthCounts = WorkoutCalculator.monthlyTypeCounts(records, month)
        val doneDays = WorkoutCalculator.monthlyWorkoutDays(records, month)
        TossCard(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), corner = 26.dp, padding = 20.dp) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = res.getString(R.string.month_record_title, DateLabels.monthName(res, month.monthValue)),
                    color = TossColors.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).testTag("month_record_title"),
                )
                Text(
                    text = res.getString(R.string.days_completed, doneDays),
                    color = TossColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("month_done_days"),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (monthCounts.isEmpty()) {
                Text(
                    text = res.getString(R.string.no_records_month),
                    color = TossColors.Muted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 8.dp).testTag("month_record_empty"),
                )
            } else {
                val visible = visibleTypes(res, data.settings).filter { monthCounts.containsKey(it.id) }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    visible.forEach { type ->
                        val count = monthCounts[type.id] ?: 0
                        val palette = paletteFor(type.colorIndex)
                        Column(
                            modifier = Modifier
                                .width(88.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.bg)
                                .testTag("summary_${type.id}")
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(palette.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = type.emoji, fontSize = 19.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = type.name,
                                color = TossColors.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = res.getString(R.string.count_times, count),
                                color = palette.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = res.getString(R.string.calendar_hint),
            color = TossColors.Muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).testTag("calendar_hint"),
        )
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun RoundIconButton(label: String, desc: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(TossColors.Card)
            .testTag(tag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = TossColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    record: DayRecord?,
    types: List<WorkoutType>,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    val res = LocalContext.current.resources
    val hasWorkout = record?.hasWorkout == true
    val typeIds = record?.typeIds ?: emptyList()
    val shown = typeIds.take(2).mapNotNull { id -> types.firstOrNull { it.id == id } }
    val extra = typeIds.size - shown.size

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (hasWorkout) TossColors.BlueSoft else Color.Transparent)
            .testTag("day_$date")
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (isToday) TossColors.Blue else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    color = when {
                        isToday -> Color.White
                        date.dayOfWeek.value == 7 -> TossColors.Blue
                        date.dayOfWeek.value == 6 -> TossColors.Red
                        else -> TossColors.Text
                    },
                    fontSize = 14.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
            if (hasWorkout && shown.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    shown.forEach { t ->
                        Text(text = t.emoji, fontSize = 12.sp, maxLines = 1)
                    }
                    if (extra > 0) {
                        Text(
                            text = res.getString(R.string.more_badge, extra),
                            color = TossColors.Blue,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
