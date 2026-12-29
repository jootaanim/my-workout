package com.jootaanim.myworkout

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

private val EMOJI_CHOICES = listOf(
    "💪", "🏃", "🚶", "🚴", "🏊", "🧘", "🤸", "🏋️", "🥾", "🎾",
    "⚽", "🏀", "🏐", "🏓", "🏸", "⛳", "🥊", "🕺", "🧗", "⛷️",
    "🤾", "🏇", "🤿", "🩰", "💃", "🚣", "🤼", "🏹",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    data: WorkoutData,
    onDataChange: (WorkoutData) -> Unit,
    onMessage: (String?) -> Unit,
    message: String?,
    billingState: BillingManager.State? = null,
    billingEnabled: Boolean = false,
    onBuy: () -> Unit = {},
    onRestore: () -> Unit = {},
) {
    val context = LocalContext.current
    val res = context.resources
    val settings = data.settings
    var showAddType by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Android 13+ 알림 권한 요청 (스위치를 켤 때)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    // 백업 내보내기 / 가져오기 (SAF — 저장소 권한 불필요)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = try {
                val json = WorkoutJson.encodeBackup(data, System.currentTimeMillis())
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) } != null
            } catch (e: Exception) {
                false
            }
            onMessage(res.getString(if (ok) R.string.backup_done else R.string.backup_failed))
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            } catch (e: Exception) {
                null
            }
            if (text == null) {
                onMessage(res.getString(R.string.restore_failed))
            } else {
                try {
                    val restored = WorkoutJson.decodeBackup(text)
                    onDataChange(restored)
                    onMessage(res.getString(R.string.restore_done))
                } catch (e: BackupFormatException) {
                    onMessage(res.getString(R.string.backup_invalid))
                } catch (e: Exception) {
                    onMessage(res.getString(R.string.restore_failed))
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("settings_screen"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
            Text(
                text = res.getString(R.string.settings_title),
                color = TossColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.testTag("settings_title"),
            )
            Spacer(Modifier.height(16.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── 광고 제거 (인앱 결제 · 1회성 ₩2,900 · v1.0.4) ──
            if (billingEnabled) {
                RemoveAdsCard(
                    adFree = billingState?.adFree == true,
                    priceText = billingState?.priceText?.takeIf { it.isNotBlank() } ?: AdFreeStore.DEFAULT_PRICE,
                    status = billingState?.status ?: BillingManager.Status.IDLE,
                    onBuy = onBuy,
                    onRestore = onRestore,
                )
            }

            // ── 운동 알람 ──
            TossCard(corner = 26.dp, padding = 20.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(text = res.getString(R.string.alarm_title), color = TossColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(text = res.getString(R.string.alarm_desc), color = TossColors.Sub, fontSize = 12.sp)
                    }
                    TossSwitch(
                        checked = settings.alarmEnabled,
                        onCheckedChange = { on ->
                            if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !WorkoutReminder.hasNotificationPermission(context)) {
                                try {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } catch (e: Exception) {
                                    // 테스트/특수 환경 — 권한 요청을 못 해도 예약은 그대로 진행
                                }
                            }
                            onDataChange(data.copy(settings = settings.copy(alarmEnabled = on)))
                        },
                        modifier = Modifier.testTag("alarm_switch"),
                    )
                }

                if (settings.alarmEnabled) {
                    Spacer(Modifier.height(16.dp))
                    SectionLabel(res.getString(R.string.alarm_time))
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StepButton("−", "alarm_hour_minus") {
                            val h = (settings.alarmHour + 23) % 24
                            onDataChange(data.copy(settings = settings.copy(alarmHour = h)))
                        }
                        Text(
                            text = "%02d".format(settings.alarmHour),
                            color = TossColors.Text,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(52.dp).testTag("alarm_hour_label"),
                        )
                        StepButton("+", "alarm_hour_plus") {
                            val h = (settings.alarmHour + 1) % 24
                            onDataChange(data.copy(settings = settings.copy(alarmHour = h)))
                        }
                        Text(text = ":", color = TossColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                        StepButton("−", "alarm_min_minus") {
                            val m = (settings.alarmMinute + 55) % 60
                            onDataChange(data.copy(settings = settings.copy(alarmMinute = m)))
                        }
                        Text(
                            text = "%02d".format(settings.alarmMinute),
                            color = TossColors.Text,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(52.dp).testTag("alarm_minute_label"),
                        )
                        StepButton("+", "alarm_min_plus") {
                            val m = (settings.alarmMinute + 5) % 60
                            onDataChange(data.copy(settings = settings.copy(alarmMinute = m)))
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    SectionLabel(res.getString(R.string.alarm_days))
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (iso in 1..7) {
                            val day = iso // 1=월 … 7=일
                            val selected = day in settings.alarmDays
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) TossColors.Blue else TossColors.Chip)
                                    .testTag("day_chip_$day")
                                    .clickable {
                                        val next = if (selected) settings.alarmDays - day else settings.alarmDays + day
                                        onDataChange(data.copy(settings = settings.copy(alarmDays = next)))
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = DateLabels.weekdayShortForIso(res, day),
                                    color = if (selected) Color.White else TossColors.Sub,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    if (settings.alarmDays.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = res.getString(R.string.alarm_no_days),
                            color = TossColors.Red,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("alarm_no_days"),
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    SectionLabel(res.getString(R.string.alarm_notif_title))
                    Spacer(Modifier.height(6.dp))
                    TossTextField(
                        value = settings.alarmTitle,
                        onValueChange = { onDataChange(data.copy(settings = settings.copy(alarmTitle = it))) },
                        hint = res.getString(R.string.alarm_title_default),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "alarm_title_input",
                    )
                    Spacer(Modifier.height(10.dp))
                    SectionLabel(res.getString(R.string.alarm_notif_body))
                    Spacer(Modifier.height(6.dp))
                    TossTextField(
                        value = settings.alarmBody,
                        onValueChange = { onDataChange(data.copy(settings = settings.copy(alarmBody = it))) },
                        hint = res.getString(R.string.alarm_body_default),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "alarm_body_input",
                    )
                }
            }

            // ── 운동 종목 관리 ──
            TossCard(corner = 26.dp, padding = 20.dp) {
                CardTitle(res.getString(R.string.types_manage_title))
                Spacer(Modifier.height(4.dp))
                Text(text = res.getString(R.string.types_manage_desc), color = TossColors.Sub, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                visibleTypes(res, settings).forEach { type ->
                    val palette = paletteFor(type.colorIndex)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).testTag("type_row_${type.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(TossColors.Chip)
                                .testTag("type_delete_${type.id}")
                                .clickable {
                                    val newSettings = if (type.builtIn) {
                                        settings.copy(hiddenTypeIds = settings.hiddenTypeIds + type.id)
                                    } else {
                                        settings.copy(customTypes = settings.customTypes.filter { it.id != type.id })
                                    }
                                    onDataChange(data.copy(settings = newSettings))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = "✕", color = TossColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                TossButton(
                    text = res.getString(R.string.btn_add_type),
                    onClick = { showAddType = true },
                    style = ButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth().testTag("btn_add_type"),
                )
            }

            // ── 단위 ──
            TossCard(corner = 26.dp, padding = 20.dp) {
                CardTitle(res.getString(R.string.unit_title))
                Spacer(Modifier.height(4.dp))
                Text(text = res.getString(R.string.unit_desc), color = TossColors.Sub, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                SegmentedControl(
                    options = listOf("kg" to "kg", "lb" to "lb"),
                    selectedKey = if (settings.usePounds) "lb" else "kg",
                    onSelect = { key -> onDataChange(data.copy(settings = settings.copy(usePounds = key == "lb"))) },
                    tagPrefix = "unit",
                )
            }

            // ── 데이터 ──
            TossCard(corner = 26.dp, padding = 20.dp) {
                CardTitle(res.getString(R.string.data_title))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TossButton(
                        text = res.getString(R.string.btn_export),
                        onClick = {
                            try {
                                exportLauncher.launch("my-workout-backup-${LocalDate.now()}.json")
                            } catch (e: Exception) {
                                onMessage(res.getString(R.string.backup_failed))
                            }
                        },
                        style = ButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f).testTag("btn_export"),
                    )
                    TossButton(
                        text = res.getString(R.string.btn_import),
                        onClick = {
                            try {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            } catch (e: Exception) {
                                onMessage(res.getString(R.string.restore_failed))
                            }
                        },
                        style = ButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f).testTag("btn_import"),
                    )
                }
                Spacer(Modifier.height(10.dp))
                TossButton(
                    text = res.getString(R.string.btn_reset),
                    onClick = { showResetConfirm = true },
                    style = ButtonStyle.DANGER,
                    modifier = Modifier.fillMaxWidth().testTag("btn_reset"),
                )
            }

            // ── 정보 ──
            TossCard(corner = 26.dp, padding = 20.dp) {
                CardTitle(res.getString(R.string.about_title))
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TossColors.Chip)
                        .testTag("btn_privacy")
                        .clickable {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://jootaanim.github.io/my-workout/privacy-policy.html"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                // 브라우저가 없는 환경
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = res.getString(R.string.privacy_policy), color = TossColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(text = "›", color = TossColors.Muted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text = res.getString(R.string.app_version), color = TossColors.Sub, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    Text(
                        text = res.getString(R.string.app_version_label),
                        color = TossColors.Text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("app_version"),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = res.getString(R.string.local_only_notice),
                    color = TossColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.testTag("local_only_notice"),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = res.getString(R.string.admob_notice),
                    color = TossColors.Muted,
                    fontSize = 12.sp,
                    modifier = Modifier.testTag("admob_notice"),
                )
            }

            message?.let {
                Text(
                    text = it,
                    color = TossColors.Blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().testTag("settings_message"),
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }

    if (showAddType) {
        AddTypeOverlay(
            existingCount = settings.customTypes.size,
            onDismiss = { showAddType = false },
            onAdd = { name, emoji, colorIndex ->
                val id = "c_${System.currentTimeMillis()}_${settings.customTypes.size}"
                val type = WorkoutType(id = id, name = name, emoji = emoji, colorIndex = colorIndex, builtIn = false)
                onDataChange(data.copy(settings = settings.copy(customTypes = settings.customTypes + type)))
                showAddType = false
            },
        )
    }

    if (showResetConfirm) {
        Box(modifier = Modifier.fillMaxSize().testTag("reset_dialog")) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f)).clickable { showResetConfirm = false },
            )
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(TossColors.Card)
                    .consumeTaps()
                    .padding(22.dp),
            ) {
                Text(text = res.getString(R.string.reset_confirm_title), color = TossColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(text = res.getString(R.string.reset_confirm_body), color = TossColors.Sub, fontSize = 14.sp)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TossButton(
                        text = res.getString(R.string.btn_cancel),
                        onClick = { showResetConfirm = false },
                        style = ButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f).testTag("btn_reset_cancel"),
                    )
                    TossButton(
                        text = res.getString(R.string.reset_confirm_yes),
                        onClick = {
                            onDataChange(WorkoutData(settings = WorkoutSettings()))
                            showResetConfirm = false
                            onMessage(null)
                        },
                        style = ButtonStyle.DANGER,
                        modifier = Modifier.weight(1f).testTag("btn_reset_confirm"),
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoveAdsCard(
    adFree: Boolean,
    priceText: String,
    status: BillingManager.Status,
    onBuy: () -> Unit,
    onRestore: () -> Unit,
) {
    val res = LocalContext.current.resources
    TossCard(corner = 26.dp, padding = 20.dp, modifier = Modifier.testTag("remove_ads_card")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = res.getString(R.string.remove_ads_title),
                color = TossColors.Text,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (adFree) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(TossColors.BlueSoft)
                        .testTag("remove_ads_badge")
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = res.getString(R.string.remove_ads_done_badge),
                        color = TossColors.Blue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = res.getString(if (adFree) R.string.remove_ads_done_sub else R.string.remove_ads_sub),
            color = TossColors.Sub,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        if (!adFree) {
            Spacer(Modifier.height(14.dp))
            TossButton(
                text = res.getString(R.string.remove_ads_button, priceText),
                onClick = onBuy,
                enabled = status != BillingManager.Status.PURCHASING,
                modifier = Modifier.fillMaxWidth().testTag("btn_remove_ads_buy"),
            )
        }
        Spacer(Modifier.height(8.dp))
        TossButton(
            text = res.getString(R.string.remove_ads_restore),
            onClick = onRestore,
            style = ButtonStyle.SECONDARY,
            enabled = status != BillingManager.Status.PURCHASING && status != BillingManager.Status.CONNECTING,
            modifier = Modifier.fillMaxWidth().testTag("btn_remove_ads_restore"),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = res.getString(R.string.remove_ads_play_note),
            color = TossColors.Muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        removeAdsStatusText(res, status)?.let { msg ->
            Spacer(Modifier.height(8.dp))
            Text(
                text = msg,
                color = when (status) {
                    BillingManager.Status.PURCHASED,
                    BillingManager.Status.RESTORED,
                    BillingManager.Status.CONNECTED -> TossColors.Blue
                    BillingManager.Status.CANCELED,
                    BillingManager.Status.RESTORE_EMPTY -> TossColors.Sub
                    else -> TossColors.Muted
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("remove_ads_status"),
            )
        }
    }
}

private fun removeAdsStatusText(res: android.content.res.Resources, status: BillingManager.Status): String? = when (status) {
    BillingManager.Status.IDLE -> null
    BillingManager.Status.CONNECTING -> res.getString(R.string.remove_ads_status_connecting)
    BillingManager.Status.CONNECTED -> res.getString(R.string.remove_ads_status_connected)
    BillingManager.Status.UNAVAILABLE -> res.getString(R.string.remove_ads_status_unavailable)
    BillingManager.Status.PRODUCT_UNAVAILABLE -> res.getString(R.string.remove_ads_status_product_unavailable)
    BillingManager.Status.PURCHASING -> res.getString(R.string.remove_ads_status_purchasing)
    BillingManager.Status.PENDING -> res.getString(R.string.remove_ads_status_pending)
    BillingManager.Status.PURCHASED -> res.getString(R.string.remove_ads_status_purchased)
    BillingManager.Status.RESTORED -> res.getString(R.string.remove_ads_status_restored)
    BillingManager.Status.RESTORE_EMPTY -> res.getString(R.string.remove_ads_status_restore_empty)
    BillingManager.Status.CANCELED -> res.getString(R.string.remove_ads_status_canceled)
    BillingManager.Status.FAILED -> res.getString(R.string.remove_ads_status_failed)
    BillingManager.Status.ALREADY_OWNED -> res.getString(R.string.remove_ads_status_already_owned)
}

@Composable
private fun StepButton(label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(TossColors.Chip)
            .testTag(tag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = TossColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTypeOverlay(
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until COLOR_PALETTE_SIZE) {
                    val palette = paletteFor(i)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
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
