package com.jootaanim.myworkout

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/** 인증샷 탭 안의 두 번째 서브 탭. */
enum class ShareSubTab(val key: String) {
    CARD("card"),
    TIMELAPSE("timelapse"),
}

/**
 * 인증샷 → 템플릿 가로 썸네일 설정.
 * 사용자가 아직 자기 사진을 고르지 않았으면 번들 샘플 사진(실내 덤벨 운동 여성)을 넣어
 * 템플릿 10종을 모두 보여 주고, 사용자가 사진을 고르면 그 사진으로 바꾼다.
 */
internal object ShareSampleThumb {
    /** 샘플 사진처럼 얼굴이 위쪽에 있는 인물 사진의 세로 크롭 기준 (0 = 맨 위, 0.5 = 가운데). */
    const val SAMPLE_FOCUS_Y = 0.2f
    /** 썸네일 렌더 배율 — 1080×1350 기준 0.22 → 238×297px (94dp 카드에서도 얼굴이 또렷). */
    const val THUMB_SCALE = 0.22f

    fun photoFor(userPhoto: Bitmap?, samplePhoto: Bitmap?): Bitmap? = userPhoto ?: samplePhoto

    fun optionsFor(base: ShareCardOptions, usingSample: Boolean): ShareCardOptions = base.copy(
        template = ShareTemplate.GLASS,
        ratio = ShareRatio.FEED,
        photoFocusY = if (usingSample) SAMPLE_FOCUS_Y else 0.5f,
    )
}

@Composable
fun ShareScreen(
    data: WorkoutData,
    shareDate: LocalDate,
    onShareDateChange: (LocalDate) -> Unit,
    onSettingsChange: (WorkoutSettings) -> Unit,
    onGoCalendar: () -> Unit,
) {
    val res = LocalContext.current.resources
    var subTab by remember { mutableStateOf(ShareSubTab.CARD) }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("share_screen"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
            Text(
                text = res.getString(R.string.share_title),
                color = TossColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.testTag("share_title"),
            )
            Spacer(Modifier.height(12.dp))
            SegmentedControl(
                options = listOf(
                    ShareSubTab.CARD.key to res.getString(R.string.share_subtab_card),
                    ShareSubTab.TIMELAPSE.key to res.getString(R.string.share_subtab_timelapse),
                ),
                selectedKey = subTab.key,
                onSelect = { key ->
                    subTab = if (key == ShareSubTab.TIMELAPSE.key) ShareSubTab.TIMELAPSE else ShareSubTab.CARD
                },
                tagPrefix = "share_subtab",
            )
            Spacer(Modifier.height(2.dp))
        }
        when (subTab) {
            ShareSubTab.CARD -> ShareCardSection(
                data = data,
                shareDate = shareDate,
                onShareDateChange = onShareDateChange,
                onSettingsChange = onSettingsChange,
            )
            ShareSubTab.TIMELAPSE -> TimelapseSection(
                data = data,
                shareDate = shareDate,
                onShareDateChange = onShareDateChange,
                onSettingsChange = onSettingsChange,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShareCardSection(
    data: WorkoutData,
    shareDate: LocalDate,
    onShareDateChange: (LocalDate) -> Unit,
    onSettingsChange: (WorkoutSettings) -> Unit,
) {
    val context = LocalContext.current
    val res = context.resources
    val settings = data.settings
    val options = ShareExport.optionsFrom(settings)
    val cardData = ShareExport.buildCardData(context, data, shareDate)

    var photo by remember { mutableStateOf<Bitmap?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun doSaveToGallery() {
        val full = ShareCardRenderer.render(cardData, options, photo, scale = 1f)
        message = if (ShareExport.saveToGallery(context, full, shareDate)) {
            res.getString(R.string.share_saved)
        } else {
            res.getString(R.string.share_save_failed)
        }
    }

    // Android 9 이하: 갤러리 저장에 WRITE_EXTERNAL_STORAGE 런타임 권한이 필요
    val legacyStorageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) doSaveToGallery() else message = res.getString(R.string.share_save_failed)
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bmp = ShareExport.loadBitmapFromUri(context, uri)
            if (bmp != null) {
                photo = bmp
                message = null
            }
        }
    }

    val preview = remember(cardData, options, photo) {
        ShareCardRenderer.render(cardData, options, photo, scale = 0.75f)
    }
    // 가로 스크롤 템플릿 미리보기 썸네일 — 템플릿 선택만 바뀔 때는 다시 그리지 않는다.
    // 사용자가 사진을 아직 고르지 않았으면 번들 샘플 사진으로 10종을 모두 보여 준다.
    val samplePhoto = remember(context) { ShareExport.loadSamplePhoto(context) }
    val usingSample = photo == null
    val thumbPhoto = ShareSampleThumb.photoFor(photo, samplePhoto)
    val thumbOptions = remember(options.ratio, options.tone, options.showDate, options.showTypes, options.showMemo, options.showStats, options.showBody, usingSample) {
        ShareSampleThumb.optionsFor(options, usingSample)
    }
    val thumbs = remember(cardData, thumbPhoto, thumbOptions) {
        ShareTemplate.entries.associateWith { t ->
            ShareCardRenderer.render(cardData, thumbOptions.copy(template = t), thumbPhoto, scale = ShareSampleThumb.THUMB_SCALE)
        }
    }

    Column(modifier = Modifier.fillMaxWidth().testTag("share_card_section")) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
            // 날짜 선택
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                SmallRoundButton("‹", "share_prev_day") { onShareDateChange(shareDate.minusDays(1)) }
                Text(
                    text = DateLabels.fullDate(res, shareDate),
                    color = TossColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp).testTag("share_date_label"),
                )
                SmallRoundButton("›", "share_next_day") { onShareDateChange(shareDate.plusDays(1)) }
            }
            Spacer(Modifier.height(14.dp))
        }

        // 미리보기
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = res.getString(R.string.share_title),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(options.ratio.width.toFloat() / options.ratio.height.toFloat())
                    .clip(RoundedCornerShape(20.dp))
                    .background(TossColors.Chip)
                    .testTag("share_preview"),
            )
        }
        Spacer(Modifier.height(12.dp))

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TossButton(
                    text = res.getString(if (photo == null) R.string.share_photo_pick else R.string.share_photo_change),
                    onClick = {
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    style = ButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f).testTag("btn_pick_photo"),
                )
                if (photo != null) {
                    TossButton(
                        text = res.getString(R.string.share_photo_remove),
                        onClick = { photo = null },
                        style = ButtonStyle.DANGER,
                        modifier = Modifier.weight(1f).testTag("btn_remove_photo"),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = res.getString(R.string.share_photo_hint),
                color = TossColors.Muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))

            // 비율 + 템플릿 + 색감
            TossCard(corner = 22.dp, padding = 18.dp, modifier = Modifier.testTag("share_style_card")) {
                SectionLabel(res.getString(R.string.share_ratio))
                Spacer(Modifier.height(8.dp))
                SegmentedControl(
                    options = listOf(
                        ShareRatio.FEED.key to res.getString(R.string.ratio_feed),
                        ShareRatio.STORY.key to res.getString(R.string.ratio_story),
                    ),
                    selectedKey = options.ratio.key,
                    onSelect = { onSettingsChange(settings.copy(shareRatio = it)) },
                    tagPrefix = "ratio",
                )
                Spacer(Modifier.height(16.dp))
                SectionLabel(res.getString(R.string.share_template))
                Spacer(Modifier.height(10.dp))
                // 템플릿 카드 — 실제 렌더링 썸네일을 가로로 훑어보고 탭 한 번으로 전환
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("template_row"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ShareTemplate.entries.forEach { t ->
                        val selected = options.template == t
                        val name = res.getString(t.nameRes)
                        Column(
                            modifier = Modifier
                                .width(94.dp)
                                .testTag("template_${t.key}")
                                .clickable { onSettingsChange(settings.copy(shareTemplate = t.key)) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box {
                                Image(
                                    bitmap = thumbs.getValue(t).asImageBitmap(),
                                    contentDescription = name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 5f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(TossColors.Chip)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) TossColors.Blue else TossColors.Line,
                                            shape = RoundedCornerShape(14.dp),
                                        ),
                                )
                                if (t.isNew) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(TossColors.Blue)
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = res.getString(R.string.template_new),
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = name,
                                color = if (selected) TossColors.Blue else TossColors.Sub,
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                lineHeight = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("template_name_${t.key}"),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                SectionLabel(res.getString(R.string.share_tone))
                Spacer(Modifier.height(8.dp))
                SegmentedControl(
                    options = ShareTone.entries.map { it.key to res.getString(it.labelRes) },
                    selectedKey = options.tone.key,
                    onSelect = { onSettingsChange(settings.copy(shareTone = ShareTone.from(it).key)) },
                    tagPrefix = "tone",
                )
            }
            Spacer(Modifier.height(12.dp))

            // 표시할 정보 토글
            TossCard(corner = 22.dp, padding = 18.dp) {
                SectionLabel(res.getString(R.string.share_show))
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillChip(
                        text = res.getString(R.string.toggle_date),
                        selected = settings.shareShowDate,
                        onClick = { onSettingsChange(settings.copy(shareShowDate = !settings.shareShowDate)) },
                        modifier = Modifier.testTag("toggle_date"),
                    )
                    PillChip(
                        text = res.getString(R.string.toggle_types),
                        selected = settings.shareShowTypes,
                        onClick = { onSettingsChange(settings.copy(shareShowTypes = !settings.shareShowTypes)) },
                        modifier = Modifier.testTag("toggle_types"),
                    )
                    PillChip(
                        text = res.getString(R.string.toggle_memo),
                        selected = settings.shareShowMemo,
                        onClick = { onSettingsChange(settings.copy(shareShowMemo = !settings.shareShowMemo)) },
                        modifier = Modifier.testTag("toggle_memo"),
                    )
                    PillChip(
                        text = res.getString(R.string.toggle_stats),
                        selected = settings.shareShowStats,
                        onClick = { onSettingsChange(settings.copy(shareShowStats = !settings.shareShowStats)) },
                        modifier = Modifier.testTag("toggle_stats"),
                    )
                    PillChip(
                        text = res.getString(R.string.toggle_body),
                        selected = settings.shareShowBody,
                        onClick = { onSettingsChange(settings.copy(shareShowBody = !settings.shareShowBody)) },
                        modifier = Modifier.testTag("toggle_body"),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TossButton(
                    text = res.getString(R.string.share_save),
                    onClick = {
                        val needsLegacyPermission = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
                            androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (needsLegacyPermission) {
                            try {
                                legacyStorageLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            } catch (e: Exception) {
                                doSaveToGallery()
                            }
                        } else {
                            doSaveToGallery()
                        }
                    },
                    style = ButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f).testTag("btn_save_gallery"),
                )
                TossButton(
                    text = res.getString(R.string.share_share),
                    onClick = {
                        val full = ShareCardRenderer.render(cardData, options, photo, scale = 1f)
                        message = if (ShareExport.shareBitmap(context, full, shareDate)) null else res.getString(R.string.share_no_app)
                    },
                    style = ButtonStyle.OUTLINE,
                    modifier = Modifier.weight(1f).testTag("btn_share"),
                )
            }
            message?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = it,
                    color = TossColors.Blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().testTag("share_message"),
                )
            }
            if (data.records[shareDate]?.isEmpty != false) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = res.getString(R.string.share_empty_day),
                    color = TossColors.Muted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
internal fun SmallRoundButton(label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(TossColors.Card)
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = TossColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}
