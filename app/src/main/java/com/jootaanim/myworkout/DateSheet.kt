package com.jootaanim.myworkout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateSheetOverlay(
    date: LocalDate,
    record: DayRecord?,
    types: List<WorkoutType>,
    usePounds: Boolean,
    customTypeCount: Int = 0,
    onDismiss: () -> Unit,
    onSave: (DayRecord?) -> Unit,
    onMakeShare: (LocalDate) -> Unit,
    onCreateType: (name: String, emoji: String, colorIndex: Int) -> String,
    onOpenTypeManage: () -> Unit,
) {
    val context = LocalContext.current
    val res = context.resources

    var selected by remember(date, record) { mutableStateOf(record?.typeIds?.toSet() ?: emptySet()) }
    var memo by remember(date, record) { mutableStateOf(record?.memo ?: "") }
    var weightText by remember(date, record) {
        mutableStateOf(record?.weightKg?.let { Units.format(Units.toDisplay(it, usePounds)) } ?: "")
    }
    var bodyFatText by remember(date, record) {
        mutableStateOf(record?.bodyFat?.let { Units.format(it) } ?: "")
    }
    var muscleText by remember(date, record) {
        mutableStateOf(record?.muscleKg?.let { Units.format(Units.toDisplay(it, usePounds)) } ?: "")
    }
    // '+ 추가' 칩으로 여는 새 운동 종목 다이얼로그 — 시트는 그대로 두어 메모·체성분 입력값을 잃지 않는다.
    var showAddType by remember(date) { mutableStateOf(false) }

    fun numericFilter(input: String): String =
        if (input.isEmpty() || input.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) input else ""
    fun parse(text: String): Double? = text.trim().toDoubleOrNull()

    Box(modifier = Modifier.fillMaxSize().testTag("date_sheet")) {
        // 어두운 배경 (누르면 닫기)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.38f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(TossColors.Card)
                .consumeTaps()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp),
        ) {
            Box(
                modifier = Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp)
                    .clip(RoundedCornerShape(999.dp)).background(TossColors.Line),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = DateLabels.fullDate(res, date),
                    color = TossColors.Text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).testTag("sheet_date_title"),
                )
                Box(
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(999.dp)).background(TossColors.Chip)
                        .testTag("btn_close_sheet").clickable { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "✕", color = TossColors.Sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(18.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(res.getString(R.string.sheet_workout_types), modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .testTag("btn_sheet_edit_types")
                        .clickable { onOpenTypeManage() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = res.getString(R.string.sheet_edit_types),
                        color = TossColors.Blue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                types.forEach { type ->
                    val isSelected = type.id in selected
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) TossColors.Blue else TossColors.Chip)
                            .testTag("chip_${type.id}")
                            .clickable {
                                selected = if (isSelected) selected - type.id else selected + type.id
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = type.emoji, fontSize = 15.sp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = type.name,
                            color = if (isSelected) Color.White else TossColors.Text,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
                // 운동 종목 맨 끝 — 바로 새 종목을 만들어 오늘 기록에 선택해 준다.
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(TossColors.BlueSoft)
                        .testTag("chip_add_type")
                        .clickable { showAddType = true }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = res.getString(R.string.sheet_add_type_chip),
                        color = TossColors.Blue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel(res.getString(R.string.sheet_memo))
            Spacer(Modifier.height(8.dp))
            TossTextField(
                value = memo,
                onValueChange = { memo = it },
                hint = res.getString(R.string.sheet_memo_hint),
                modifier = Modifier.fillMaxWidth(),
                testTag = "memo_input",
            )

            Spacer(Modifier.height(12.dp))
            SectionLabel(res.getString(R.string.sheet_body_section))
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(
                    label = res.getString(R.string.field_weight),
                    unit = Units.unitLabel(usePounds),
                    value = weightText,
                    onChange = { weightText = numericFilter(it) },
                    tag = "weight_input",
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    label = res.getString(R.string.field_body_fat),
                    unit = "%",
                    value = bodyFatText,
                    onChange = { bodyFatText = numericFilter(it) },
                    tag = "bodyfat_input",
                    modifier = Modifier.weight(1f),
                )
                NumberField(
                    label = res.getString(R.string.field_muscle),
                    unit = Units.unitLabel(usePounds),
                    value = muscleText,
                    onChange = { muscleText = numericFilter(it) },
                    tag = "muscle_input",
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))
            TossButton(
                text = res.getString(R.string.btn_share_from_sheet),
                onClick = { onMakeShare(date) },
                style = ButtonStyle.OUTLINE,
                modifier = Modifier.fillMaxWidth().testTag("btn_sheet_share"),
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (record != null && !record.isEmpty) {
                    TossButton(
                        text = res.getString(R.string.btn_delete),
                        onClick = { onSave(null) },
                        style = ButtonStyle.DANGER,
                        modifier = Modifier.weight(0.42f).testTag("btn_delete"),
                    )
                }
                TossButton(
                    text = res.getString(R.string.btn_save),
                    onClick = {
                        val rec = DayRecord(
                            date = date,
                            typeIds = types.filter { it.id in selected }.map { it.id },
                            memo = memo.trim(),
                            weightKg = parse(weightText)?.let { Units.toKg(it, usePounds) },
                            bodyFat = parse(bodyFatText),
                            muscleKg = parse(muscleText)?.let { Units.toKg(it, usePounds) },
                        )
                        onSave(if (rec.isEmpty) null else rec)
                    },
                    style = ButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f).testTag("btn_save"),
                )
            }
        }

        // 새 운동 종목 추가 — 날짜 바텀시트 위에 뜨고, 추가하면 이 날짜에 자동 선택된다.
        if (showAddType) {
            AddTypeOverlay(
                existingCount = customTypeCount,
                onDismiss = { showAddType = false },
                onAdd = { name, emoji, colorIndex ->
                    val newId = onCreateType(name, emoji, colorIndex)
                    selected = selected + newId
                    showAddType = false
                },
            )
        }
    }
}

@Composable
private fun NumberField(label: String, unit: String, value: String, onChange: (String) -> Unit, tag: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = "$label ($unit)",
            color = TossColors.Muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Spacer(Modifier.height(4.dp))
        TossTextField(
            value = value,
            onValueChange = onChange,
            hint = label,
            modifier = Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Decimal,
            textSize = 15,
            testTag = tag,
        )
    }
}
