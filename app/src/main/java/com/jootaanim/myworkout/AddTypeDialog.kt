package com.jootaanim.myworkout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val EMOJI_CHOICES = listOf(
    "💪", "🏃", "🚶", "🚴", "🏊", "🧘", "🤸", "🏋️", "🥾", "🎾",
    "⚽", "🏀", "🏐", "🏓", "🏸", "⛳", "🥊", "🕺", "🧗", "⛷️",
    "🤾", "🏇", "🤿", "🩰", "💃", "🚣", "🤼", "🏹",
)

/**
 * 새 운동 종목 추가 바텀시트 — 이름·이모지(팔레트 또는 직접 입력)·색상을 고른다.
 * 설정 탭의 `운동 종목 관리`와 날짜 바텀시트의 `+ 추가` 칩에서 함께 쓴다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTypeOverlay(
    existingCount: Int,
    onDismiss: () -> Unit,
    onAdd: (name: String, emoji: String, colorIndex: Int) -> Unit,
) {
    val res = LocalContext.current.resources
    var name by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("💪") }
    var emojiInput by remember { mutableStateOf("") }
    var colorIndex by remember { mutableStateOf(existingCount % COLOR_PALETTE_SIZE) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize().testTag("add_type_dialog")) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)).clickable { onDismiss() })
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(TossColors.Card)
                .consumeTaps()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        ) {
            Text(text = res.getString(R.string.add_type_title), color = TossColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            SectionLabel(res.getString(R.string.add_type_name))
            Spacer(Modifier.height(6.dp))
            TossTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (error != null && it.isNotBlank()) error = null
                },
                hint = res.getString(R.string.add_type_name_hint),
                modifier = Modifier.fillMaxWidth(),
                testTag = "add_type_name",
            )
            Spacer(Modifier.height(14.dp))
            SectionLabel(res.getString(R.string.add_type_emoji))
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EMOJI_CHOICES.forEachIndexed { index, emoji ->
                    val chosen = emojiInput.isBlank() && selectedEmoji == emoji
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (chosen) TossColors.BlueSoft else TossColors.Chip)
                            .then(if (chosen) Modifier.border(1.5.dp, TossColors.Blue, RoundedCornerShape(12.dp)) else Modifier)
                            .testTag("emoji_option_$index")
                            .clickable {
                                selectedEmoji = emoji
                                emojiInput = ""
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = emoji, fontSize = 19.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            TossTextField(
                value = emojiInput,
                onValueChange = { if (it.length <= 8) emojiInput = it },
                hint = res.getString(R.string.add_type_emoji_hint),
                modifier = Modifier.fillMaxWidth(),
                testTag = "add_type_emoji_input",
            )
            Spacer(Modifier.height(14.dp))
            SectionLabel(res.getString(R.string.add_type_color))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until COLOR_PALETTE_SIZE) {
                    val palette = paletteFor(i)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.bg)
                            .then(if (i == colorIndex) Modifier.border(2.5.dp, palette.accent, CircleShape) else Modifier)
                            .testTag("color_chip_$i")
                            .clickable { colorIndex = i },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (i == colorIndex) Text(text = "✓", color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(text = it, color = TossColors.Red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.testTag("add_type_error"))
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TossButton(
                    text = res.getString(R.string.btn_cancel),
                    onClick = onDismiss,
                    style = ButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f).testTag("btn_add_type_cancel"),
                )
                TossButton(
                    text = res.getString(R.string.btn_add),
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            error = res.getString(R.string.type_name_required)
                        } else {
                            val emoji = emojiInput.trim().ifEmpty { selectedEmoji }
                            onAdd(trimmed, emoji, colorIndex)
                        }
                    },
                    style = ButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f).testTag("btn_add_type_confirm"),
                )
            }
        }
    }
}
