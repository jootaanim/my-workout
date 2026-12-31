package com.jootaanim.myworkout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/**
 * 목표 탭 — 월/분기/연 단위를 골라 운동별 목표 횟수와 지금까지 몇 회 했는지(달성률·남은 횟수)를 보여 준다.
 */
@Composable
fun GoalScreen(
    data: WorkoutData,
    unit: GoalUnit,
    anchor: LocalDate,
    onUnitChange: (GoalUnit) -> Unit,
    onAnchorChange: (LocalDate) -> Unit,
    onEditGoals: () -> Unit,
) {
    val context = LocalContext.current
    val res = context.resources
    val today = WorkoutClock.today()
    val types = visibleTypes(res, data.settings)
    val progress = GoalCalculator.progress(data.records, data.settings, unit, anchor, types)
    val periodLabel = GoalCalculator.periodLabel(res, unit, anchor)

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("goal_screen"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
            Text(
                text = res.getString(R.string.goal_title),
                color = TossColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.testTag("goal_title"),
            )
            Spacer(Modifier.height(16.dp))

            // 기간 단위 — 월 | 분기 | 연
            SegmentedControl(
                options = listOf(
                    GoalUnit.MONTH.key to res.getString(R.string.goal_unit_month),
                    GoalUnit.QUARTER.key to res.getString(R.string.goal_unit_quarter),
                    GoalUnit.YEAR.key to res.getString(R.string.goal_unit_year),
                ),
                selectedKey = unit.key,
                onSelect = { onUnitChange(GoalUnit.from(it)) },
                tagPrefix = "goal_unit",
            )
            Spacer(Modifier.height(14.dp))

            // 기간 이동 — 이전 기간 / 기간 이름 / 이번 기간 / 다음 기간
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = periodLabel,
                    color = TossColors.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).testTag("goal_period_label"),
                )
                PillChip(
                    text = res.getString(R.string.goal_this_period),
                    selected = false,
                    onClick = { onAnchorChange(today) },
                    selectedColor = TossColors.Blue,
                    unselectedColor = TossColors.Card,
                    unselectedTextColor = TossColors.Text,
                    modifier = Modifier.testTag("goal_current"),
                )
                Spacer(Modifier.width(6.dp))
                GoalRoundButton("‹", res.getString(R.string.goal_prev_period), "goal_prev") {
                    onAnchorChange(GoalCalculator.shift(unit, anchor, -1))
                }
                Spacer(Modifier.width(6.dp))
                GoalRoundButton("›", res.getString(R.string.goal_next_period), "goal_next") {
                    onAnchorChange(GoalCalculator.shift(unit, anchor, 1))
                }
            }
            Spacer(Modifier.height(14.dp))

            // 목표 설정 — 스크롤하지 않고 바로 누를 수 있게 목표 탭 상단(요약 카드 바로 위)에 둔다.
            TossButton(
                text = res.getString(R.string.goal_set_button),
                onClick = onEditGoals,
                modifier = Modifier.fillMaxWidth().testTag("btn_goal_set"),
            )
        }
        Spacer(Modifier.height(14.dp))

        // ── 전체 요약 카드 ──
        TossCard(modifier = Modifier.padding(horizontal = 14.dp), corner = 26.dp, padding = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel(res.getString(R.string.goal_summary_title))
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = progress.percent?.let { "$it%" } ?: "—",
                            color = TossColors.Text,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("goal_overall_percent"),
                        )
                        if (progress.hasGoals) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = res.getString(R.string.goal_progress_format, progress.totalDone, progress.totalGoal),
                                color = TossColors.Sub,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 7.dp).testTag("goal_overall_counts"),
                            )
                        }
                    }
                }
                if (progress.allAchieved) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(TossColors.GreenSoft)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = res.getString(R.string.goal_all_done_badge),
                            color = TossColors.Green,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("goal_overall_badge"),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            GoalBar(
                fraction = progress.fraction,
                color = if (progress.allAchieved) TossColors.Green else TossColors.Blue,
                height = 12.dp,
                modifier = Modifier.fillMaxWidth().testTag("goal_overall_bar"),
            )
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoalStatTile(
                    label = res.getString(R.string.goal_total_done_label),
                    value = res.getString(R.string.count_times, progress.totalDone),
                    tag = "goal_total_done",
                    modifier = Modifier.weight(1f),
                )
                GoalStatTile(
                    label = res.getString(R.string.goal_total_goal_label),
                    value = res.getString(R.string.count_times, progress.totalGoal),
                    tag = "goal_total_goal",
                    modifier = Modifier.weight(1f),
                )
                GoalStatTile(
                    label = res.getString(R.string.goal_achieved_label),
                    value = res.getString(R.string.goal_type_count_format, progress.achievedCount),
                    tag = "goal_achieved",
                    modifier = Modifier.weight(1f),
                )
            }
            if (!progress.hasGoals) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = res.getString(R.string.goal_empty_body),
                    color = TossColors.Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.testTag("goal_empty_body"),
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ── 운동별 목표 카드 ──
        TossCard(modifier = Modifier.padding(horizontal = 14.dp), corner = 26.dp, padding = 20.dp) {
            CardTitle(res.getString(R.string.goal_by_type_title))
            Spacer(Modifier.height(14.dp))
            progress.items.forEachIndexed { index, item ->
                GoalTypeRow(item)
                if (index < progress.items.lastIndex) {
                    Spacer(Modifier.height(12.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TossColors.Line))
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun GoalRoundButton(label: String, desc: String, tag: String, onClick: () -> Unit) {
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
private fun GoalBar(fraction: Float, color: Color, height: Dp, modifier: Modifier = Modifier) {
    Box(modifier = modifier.height(height).clip(RoundedCornerShape(999.dp)).background(TossColors.Chip)) {
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(f)
                    .height(height)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun GoalStatTile(label: String, value: String, tag: String, modifier: Modifier = Modifier) {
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
private fun GoalTypeRow(item: GoalItem) {
    val res = LocalContext.current.resources
    val type = item.type
    val palette = paletteFor(type.colorIndex)
    Column(modifier = Modifier.fillMaxWidth().testTag("goal_row_${type.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(palette.bg),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = type.emoji, fontSize = 18.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = type.name,
                color = TossColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            if (item.hasGoal) {
                Text(
                    text = res.getString(R.string.goal_progress_format, item.done, item.goal),
                    color = if (item.achieved) TossColors.Green else TossColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("goal_count_${type.id}"),
                )
            } else {
                Text(
                    text = res.getString(R.string.count_times, item.done),
                    color = TossColors.Sub,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("goal_count_${type.id}"),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (item.hasGoal) {
            GoalBar(
                fraction = item.fraction,
                color = if (item.achieved) TossColors.Green else palette.accent,
                height = 8.dp,
                modifier = Modifier.fillMaxWidth().testTag("goal_bar_${type.id}"),
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.achieved) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(TossColors.GreenSoft)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = res.getString(R.string.goal_achieved_badge),
                            color = TossColors.Green,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("goal_badge_${type.id}"),
                        )
                    }
                } else {
                    Text(
                        text = res.getString(R.string.goal_remaining_format, item.remaining),
                        color = TossColors.Sub,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("goal_remaining_${type.id}"),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${item.percent ?: 0}%",
                    color = TossColors.Sub,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("goal_percent_${type.id}"),
                )
            }
        } else {
            Text(
                text = res.getString(R.string.goal_none_label),
                color = TossColors.Muted,
                fontSize = 12.sp,
                modifier = Modifier.testTag("goal_none_${type.id}"),
            )
        }
    }
}

/**
 * 목표 설정 바텀시트 — 지금 고른 단위(월/분기/연)의 운동별 목표 횟수를 정한다.
 * − / + 버튼 또는 숫자 직접 입력(0~999). 0 이면 그 운동은 목표 없음.
 */
@Composable
fun GoalSettingOverlay(
    unit: GoalUnit,
    types: List<WorkoutType>,
    goals: Map<String, Int>,
    onDismiss: () -> Unit,
    onSave: (Map<String, Int>) -> Unit,
) {
    val res = LocalContext.current.resources
    val unitLabel = res.getString(unit.labelRes())
    val values = remember(unit) {
        mutableStateMapOf<String, String>().apply {
            types.forEach { t -> put(t.id, (goals[t.id] ?: 0).toString()) }
        }
    }

    fun bump(id: String, delta: Int) {
        val current = values[id]?.toIntOrNull() ?: 0
        values[id] = (current + delta).coerceIn(0, MAX_GOAL_COUNT).toString()
    }

    Box(modifier = Modifier.fillMaxSize().testTag("goal_setting_dialog")) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable { onDismiss() },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(TossColors.Card)
                .consumeTaps()
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp)
                    .clip(RoundedCornerShape(999.dp)).background(TossColors.Line),
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = res.getString(R.string.goal_setting_title),
                        color = TossColors.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("goal_setting_title"),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = res.getString(R.string.goal_setting_desc, unitLabel),
                        color = TossColors.Sub,
                        fontSize = 12.sp,
                    )
                }
                Box(
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(999.dp)).background(TossColors.Chip)
                        .testTag("goal_setting_close").clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "✕", color = TossColors.Sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))

            // 운동 목록만 스크롤하고 저장/취소 버튼은 바텀시트 아래에 고정한다.
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(8.dp))
                types.forEach { type ->
                    val palette = paletteFor(type.colorIndex)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("goal_setting_row_${type.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(palette.bg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = type.emoji, fontSize = 17.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = type.name,
                            color = TossColors.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        GoalStepButton("−", "goal_minus_${type.id}") { bump(type.id, -1) }
                        Spacer(Modifier.width(6.dp))
                        BasicTextField(
                            value = values[type.id] ?: "0",
                            onValueChange = { input -> values[type.id] = input.filter { it.isDigit() }.take(3) },
                            modifier = Modifier.width(54.dp).testTag("goal_input_${type.id}"),
                            singleLine = true,
                            textStyle = TextStyle(
                                color = TossColors.Text,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            ),
                            cursorBrush = SolidColor(TossColors.Blue),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(TossColors.Chip).padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    inner()
                                }
                            },
                        )
                        Spacer(Modifier.width(6.dp))
                        GoalStepButton("+", "goal_plus_${type.id}") { bump(type.id, 1) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TossButton(
                    text = res.getString(R.string.btn_cancel),
                    onClick = onDismiss,
                    style = ButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f).testTag("goal_setting_cancel"),
                )
                TossButton(
                    text = res.getString(R.string.btn_save),
                    onClick = {
                        val out = LinkedHashMap<String, Int>()
                        types.forEach { t ->
                            val v = (values[t.id]?.toIntOrNull() ?: 0).coerceIn(0, MAX_GOAL_COUNT)
                            if (v > 0) out[t.id] = v
                        }
                        onSave(out)
                    },
                    style = ButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f).testTag("goal_setting_save"),
                )
            }
        }
    }
}

@Composable
private fun GoalStepButton(label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(TossColors.Chip)
            .testTag(tag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = TossColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}
