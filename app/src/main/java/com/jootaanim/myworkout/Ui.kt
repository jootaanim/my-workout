package com.jootaanim.myworkout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 빈 영역 탭이 뒤쪽 스크림으로 새지 않게 소비한다(시맨틱 병합 없음). */
fun Modifier.consumeTaps(): Modifier = this.pointerInput(Unit) { detectTapGestures { } }

@Composable
fun TossCard(
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    padding: Dp = 20.dp,
    color: Color = TossColors.Card,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(corner)).background(color).padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = TossColors.Sub) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    )
}

@Composable
fun CardTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = text, color = TossColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (trailing != null) trailing()
    }
}

/** 둥근 필 버튼(선택형 칩). */
@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = TossColors.Blue,
    unselectedColor: Color = TossColors.Chip,
    selectedTextColor: Color = Color.White,
    unselectedTextColor: Color = TossColors.Sub,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) selectedColor else unselectedColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) selectedTextColor else unselectedTextColor,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** 토스 스타일 입력 칸. */
@Composable
fun TossTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    textSize: Int = 15,
    backgroundColor: Color = TossColors.Chip,
    testTag: String? = null,
) {
    val tagged = if (testTag != null) modifier.testTag(testTag) else modifier
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = tagged,
        singleLine = singleLine,
        textStyle = TextStyle(color = TossColors.Text, fontSize = textSize.sp, fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(TossColors.Blue),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(backgroundColor)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(text = hint, color = TossColors.Muted, fontSize = textSize.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                inner()
            }
        },
    )
}

/** 기본 버튼 (파란 채움 / 회색 채움 / 테두리). */
@Composable
fun TossButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.PRIMARY,
    enabled: Boolean = true,
) {
    val bg = when (style) {
        ButtonStyle.PRIMARY -> if (enabled) TossColors.Blue else Color(0xFFB9D3FB)
        ButtonStyle.SECONDARY -> Color(0xFFE5E8EB)
        ButtonStyle.OUTLINE -> TossColors.Card
        ButtonStyle.DANGER -> TossColors.RedSoft
    }
    val fg = when (style) {
        ButtonStyle.PRIMARY -> Color.White
        ButtonStyle.SECONDARY -> TossColors.Sub
        ButtonStyle.OUTLINE -> TossColors.Blue
        ButtonStyle.DANGER -> TossColors.Red
    }
    val borderModifier = if (style == ButtonStyle.OUTLINE) Modifier.border(1.5.dp, TossColors.Blue, RoundedCornerShape(16.dp)) else Modifier
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(borderModifier)
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

enum class ButtonStyle { PRIMARY, SECONDARY, OUTLINE, DANGER }

/** 두 개 이상 항목을 고르는 세그먼트 컨트롤. */
@Composable
fun SegmentedControl(
    options: List<Pair<String, String>>, // (key, label)
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "seg",
) {
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TossColors.Chip).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (key, label) ->
            val selected = key == selectedKey
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) TossColors.Card else Color.Transparent)
                    .testTag("${tagPrefix}_$key")
                    .clickable { onSelect(key) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) TossColors.Text else TossColors.Muted,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

/** 켜기/끄기 스위치 (토스 스타일). */
@Composable
fun TossSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (checked) TossColors.Blue else Color(0xFFDDE1E6))
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(24.dp).clip(RoundedCornerShape(999.dp)).background(Color.White))
    }
}
