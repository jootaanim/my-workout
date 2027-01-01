package com.jootaanim.myworkout

import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * 인증샷 탭의 `타임랩스` 서브 탭 —
 * 날짜별 사진 추가/교체/삭제 → 미리보기 플레이어 → 날짜별 사진 목록 → 기간·속도·비율·오버레이 옵션 → MP4 저장·공유.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelapseSection(
    data: WorkoutData,
    shareDate: LocalDate,
    onShareDateChange: (LocalDate) -> Unit,
    onSettingsChange: (WorkoutSettings) -> Unit,
) {
    val context = LocalContext.current
    val res = context.resources
    val settings = data.settings
    val today = WorkoutClock.today()
    val options = remember(settings) { TimelapseExport.optionsFrom(settings) }
    val store = remember(context) { TimelapsePhotoStore.from(context) }

    var revision by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var selectedPhotoId by remember(shareDate) { mutableStateOf<String?>(null) }
    var replaceMode by remember { mutableStateOf(false) }
    var cameraTarget by remember { mutableStateOf<File?>(null) }

    var frameIndex by remember { mutableStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var encoding by remember { mutableStateOf(false) }
    var progressDone by remember { mutableStateOf(0) }
    var progressTotal by remember { mutableStateOf(0) }

    val allPhotos = remember(revision) { store.allPhotos() }
    val datePhotos = remember(revision, shareDate) { store.photosForDate(shareDate) }
    val types = remember(settings.customTypes, settings.hiddenTypeIds) { visibleTypes(res, settings) }
    val typesById = remember(types) { types.associateBy { it.id } }
    val frames = remember(allPhotos, data.records, options, today, types) {
        TimelapseCalculator.buildFrames(allPhotos, data.records, options, today, types)
    }
    val canEncode = TimelapseCalculator.canEncode(frames)

    // 기간·사진 수가 바뀌면 미리보기를 가장 최근 프레임으로 되돌린다.
    LaunchedEffect(options.range, options.customStart, options.customEnd, frames.size) {
        frameIndex = -1
    }
    // 재생 중이면 속도 간격으로 다음 프레임으로 넘어간다 (마지막 다음은 처음으로 순환).
    LaunchedEffect(playing, frames.size, options.speed) {
        if (frames.size < 2) {
            playing = false
            return@LaunchedEffect
        }
        if (playing) {
            while (true) {
                delay(options.speed.frameDurationMs)
                frameIndex = if (frameIndex in frames.indices) (frameIndex + 1) % frames.size else 0
            }
        }
    }

    val currentIndex = when {
        frames.isEmpty() -> 0
        frameIndex in frames.indices -> frameIndex
        else -> frames.lastIndex
    }
    val currentFrame = frames.getOrNull(currentIndex)

    // ── 사진 선택 (갤러리 Photo Picker) ──
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bmp = ShareExport.loadBitmapFromUri(context, uri, maxSide = 2048)
            if (bmp != null) {
                val saved = if (replaceMode) {
                    val target = store.photosForDate(shareDate).firstOrNull { it.id == selectedPhotoId }
                    if (target != null) store.replacePhoto(target, bmp) else store.addPhoto(shareDate, bmp)
                } else {
                    store.addPhoto(shareDate, bmp)
                }
                if (saved == null) message = res.getString(R.string.timelapse_photo_failed) else {
                    message = null
                    revision++
                }
            } else {
                message = res.getString(R.string.timelapse_photo_failed)
            }
        }
        replaceMode = false
    }

    // ── 카메라로 새로 찍기 (TakePicture + FileProvider) ──
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = cameraTarget
        if (ok && file != null && file.isFile) {
            val bmp = TimelapsePhotoStore.decodeSampled(file, maxSide = 2048)
            if (bmp != null && store.addPhoto(shareDate, bmp) != null) {
                message = null
                revision++
            } else {
                message = res.getString(R.string.timelapse_photo_failed)
            }
        }
        runCatching { file?.delete() }
        cameraTarget = null
    }

    fun launchCamera() {
        try {
            val dir = File(context.cacheDir, "timelapse_camera").apply { mkdirs() }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraTarget = file
            takePhoto.launch(uri)
        } catch (e: Exception) {
            cameraTarget = null
            message = res.getString(R.string.timelapse_photo_failed)
        }
    }

    fun startExport(toShare: Boolean) {
        if (encoding || !canEncode) return
        encoding = true
        progressDone = 0
        progressTotal = frames.size
        message = null
        playing = false
        val snapshotFrames = frames
        val snapshotOptions = options
        val usePounds = settings.usePounds
        scope.launch {
            val file = withContext(Dispatchers.IO) {
                TimelapseExport.encodeToCache(context, snapshotFrames, snapshotOptions, usePounds) { done, total ->
                    progressDone = done
                    progressTotal = total
                }
            }
            if (file == null) {
                message = res.getString(R.string.timelapse_encode_failed)
            } else if (toShare) {
                message = if (TimelapseExport.shareVideo(context, file)) null else res.getString(R.string.share_no_app)
            } else {
                val uri = TimelapseExport.saveVideoToGallery(context, file)
                message = if (uri != null) res.getString(R.string.share_saved) else res.getString(R.string.share_save_failed)
            }
            encoding = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp).testTag("timelapse_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ───────────── 1) 날짜별 사진 추가/교체/삭제 ─────────────
        TossCard(corner = 22.dp, padding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = res.getString(R.string.timelapse_photo_section),
                    color = TossColors.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = res.getString(R.string.timelapse_photo_count, datePhotos.size),
                    color = TossColors.Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                SmallRoundButton("‹", "tl_prev_day") { onShareDateChange(shareDate.minusDays(1)) }
                Text(
                    text = DateLabels.fullDate(res, shareDate),
                    color = TossColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp).testTag("tl_date_label"),
                )
                SmallRoundButton("›", "tl_next_day") { onShareDateChange(shareDate.plusDays(1)) }
            }
            // 그날의 체성분·운동 기록이 있으면 함께 보여 준다
            val record = data.records[shareDate]
            val summary = TimelapseExport.recordSummary(res, record, settings.usePounds)
            val dayEmojis = record?.typeIds?.mapNotNull { typesById[it]?.emoji }?.joinToString(" ") ?: ""
            if (summary.isNotBlank() || dayEmojis.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = listOf(summary, dayEmojis).filter { it.isNotBlank() }.joinToString("  "),
                    color = TossColors.Blue,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().testTag("tl_day_record"),
                )
            }
            Spacer(Modifier.height(10.dp))
            if (datePhotos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(14.dp)).background(TossColors.Chip),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = res.getString(R.string.timelapse_date_empty),
                        color = TossColors.Muted,
                        fontSize = 13.sp,
                        modifier = Modifier.testTag("tl_date_empty"),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    datePhotos.forEachIndexed { i, p ->
                        val thumb = remember(p.file.absolutePath, revision) { TimelapsePhotoStore.decodeSampled(p.file, 256) }
                        val selected = p.id == selectedPhotoId
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TossColors.Chip)
                                .then(
                                    if (selected) Modifier.border(2.5.dp, TossColors.Blue, RoundedCornerShape(14.dp))
                                    else Modifier
                                )
                                .testTag("tl_photo_$i")
                                .clickable { selectedPhotoId = if (selected) null else p.id },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TossButton(
                    text = res.getString(R.string.timelapse_photo_add),
                    onClick = {
                        replaceMode = false
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    style = ButtonStyle.PRIMARY,
                    modifier = Modifier.weight(1f).testTag("tl_photo_add"),
                )
                TossButton(
                    text = res.getString(R.string.timelapse_take_photo),
                    onClick = { launchCamera() },
                    style = ButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f).testTag("tl_photo_camera"),
                )
            }
            val selectedPhoto = datePhotos.firstOrNull { it.id == selectedPhotoId }
            if (selectedPhoto != null) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TossButton(
                        text = res.getString(R.string.timelapse_photo_replace),
                        onClick = {
                            replaceMode = true
                            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        style = ButtonStyle.OUTLINE,
                        modifier = Modifier.weight(1f).testTag("tl_photo_replace"),
                    )
                    TossButton(
                        text = res.getString(R.string.timelapse_photo_delete),
                        onClick = {
                            store.deletePhoto(selectedPhoto)
                            selectedPhotoId = null
                            revision++
                        },
                        style = ButtonStyle.DANGER,
                        modifier = Modifier.weight(1f).testTag("tl_photo_delete"),
                    )
                }
            }
        }

        // ───────────── 2) 타임랩스 미리보기 플레이어 ─────────────
        TossCard(corner = 22.dp, padding = 18.dp, modifier = Modifier.testTag("timelapse_preview_card")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = res.getString(R.string.timelapse_preview),
                    color = TossColors.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (canEncode) {
                    Text(
                        text = res.getString(R.string.timelapse_summary, frames.size, frames.map { it.date }.distinct().size),
                        color = TossColors.Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!canEncode) {
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("timelapse_empty"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(TossColors.BlueSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "🎬", fontSize = 28.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = res.getString(R.string.timelapse_empty_title),
                        color = TossColors.Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("timelapse_empty_title"),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = res.getString(R.string.timelapse_empty_body),
                        color = TossColors.Muted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (currentFrame != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val previewBitmap = remember(
                        currentFrame.photo.file.absolutePath, currentFrame.dayNumber, currentFrame.date,
                        options, settings.usePounds, revision,
                    ) {
                        renderTimelapsePreview(context, currentFrame, options, settings.usePounds)
                    }
                    val previewWidth = if (options.ratio == TimelapseRatio.PORTRAIT) 96.dp else 112.dp
                    Box(
                        modifier = Modifier
                            .width(previewWidth)
                            .aspectRatio(options.ratio.width.toFloat() / options.ratio.height.toFloat())
                            .clip(RoundedCornerShape(18.dp))
                            .background(TossColors.Chip)
                            .testTag("timelapse_preview"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = res.getString(R.string.timelapse_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DateLabels.fullDate(res, currentFrame.date)} · ${res.getString(R.string.timelapse_day_format, currentFrame.dayNumber)}",
                            color = TossColors.Text,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("timelapse_frame_label"),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = res.getString(R.string.timelapse_frame_counter, currentIndex + 1, frames.size),
                            color = TossColors.Muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.testTag("timelapse_frame_counter"),
                        )
                        Spacer(Modifier.height(8.dp))
                        TossButton(
                            text = res.getString(if (playing) R.string.timelapse_pause else R.string.timelapse_play),
                            onClick = { playing = !playing },
                            style = ButtonStyle.SECONDARY,
                            modifier = Modifier.fillMaxWidth().testTag("timelapse_play_pause"),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Slider(
                    value = currentIndex.toFloat(),
                    onValueChange = { frameIndex = it.roundToInt() },
                    valueRange = 0f..frames.lastIndex.toFloat(),
                    modifier = Modifier.fillMaxWidth().testTag("timelapse_slider"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TossButton(
                        text = res.getString(R.string.share_save),
                        onClick = { startExport(toShare = false) },
                        style = ButtonStyle.PRIMARY,
                        enabled = canEncode && !encoding,
                        modifier = Modifier.weight(1f).testTag("timelapse_save"),
                    )
                    TossButton(
                        text = res.getString(R.string.share_share),
                        onClick = { startExport(toShare = true) },
                        style = ButtonStyle.OUTLINE,
                        enabled = canEncode && !encoding,
                        modifier = Modifier.weight(1f).testTag("timelapse_share"),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = res.getString(R.string.timelapse_export_hint),
                    color = TossColors.Muted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (encoding) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = res.getString(R.string.timelapse_encoding, progressDone, progressTotal),
                        color = TossColors.Blue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().testTag("timelapse_progress"),
                    )
                }
            }
            message?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = it,
                    color = TossColors.Blue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().testTag("timelapse_message"),
                )
            }
        }

        // ───────────── 3) 날짜별 사진 목록 ─────────────
        TossCard(corner = 22.dp, padding = 18.dp, modifier = Modifier.testTag("timelapse_date_list")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = res.getString(R.string.timelapse_date_list_title),
                    color = TossColors.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (allPhotos.isNotEmpty()) {
                    Text(
                        text = res.getString(R.string.timelapse_summary, allPhotos.size, allPhotos.map { it.date }.distinct().size),
                        color = TossColors.Muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (allPhotos.isEmpty()) {
                Text(
                    text = res.getString(R.string.timelapse_list_empty),
                    color = TossColors.Muted,
                    fontSize = 13.sp,
                    modifier = Modifier.testTag("timelapse_list_empty"),
                )
            } else {
                val grouped = allPhotos.groupBy { it.date }.toSortedMap()
                grouped.forEach { (date, photos) ->
                    val record = data.records[date]
                    val summary = TimelapseExport.recordSummary(res, record, settings.usePounds)
                    val emojis = record?.typeIds?.mapNotNull { typesById[it]?.emoji }?.joinToString(" ") ?: ""
                    val isCurrent = date == shareDate
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isCurrent) TossColors.BlueSoft else Color.Transparent)
                            .testTag("tl_date_row_$date")
                            .clickable { onShareDateChange(date) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${TimelapseExport.overlayDate(date)} · ${DateLabels.weekdayShortForIso(res, date.dayOfWeek.value)}",
                                    color = TossColors.Text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = res.getString(R.string.timelapse_photo_count, photos.size),
                                    color = TossColors.Muted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (summary.isNotBlank() || emojis.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = listOf(summary, emojis).filter { it.isNotBlank() }.joinToString("  "),
                                    color = TossColors.Blue,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            photos.take(2).forEachIndexed { i, p ->
                                val thumb = remember(p.file.absolutePath, revision) { TimelapsePhotoStore.decodeSampled(p.file, 160) }
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(TossColors.Chip)
                                        .testTag("tl_date_thumb_${date}_$i"),
                                ) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
                            }
                            if (photos.size > 2) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(TossColors.Chip),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = res.getString(R.string.more_badge, photos.size - 2),
                                        color = TossColors.Sub,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ───────────── 4) 기간·속도·비율·오버레이 옵션 ─────────────
        TossCard(corner = 22.dp, padding = 18.dp, modifier = Modifier.testTag("timelapse_options")) {
            SectionLabel(res.getString(R.string.timelapse_range))
            Spacer(Modifier.height(8.dp))
            // 기간 칩 4개는 같은 폭으로 나눠 한 줄에 — 좁은 화면·긴 번역에서도 다음 줄로 넘어가지 않는다.
            Row(
                modifier = Modifier.fillMaxWidth().testTag("tl_range_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TimelapseRange.entries.forEach { r ->
                    val label = when (r) {
                        TimelapseRange.ALL -> R.string.timelapse_range_all
                        TimelapseRange.DAYS_30 -> R.string.timelapse_range_30
                        TimelapseRange.DAYS_90 -> R.string.timelapse_range_90
                        TimelapseRange.CUSTOM -> R.string.timelapse_range_custom
                    }
                    CompactPill(
                        text = res.getString(label),
                        selected = options.range == r,
                        onClick = {
                            var next = settings.copy(timelapseRange = r.key)
                            if (r == TimelapseRange.CUSTOM &&
                                (TimelapseExport.parseDate(settings.timelapseCustomStart) == null ||
                                    TimelapseExport.parseDate(settings.timelapseCustomEnd) == null)
                            ) {
                                val (s, e) = TimelapseCalculator.defaultCustomRange(allPhotos, today)
                                next = next.copy(timelapseCustomStart = s.toString(), timelapseCustomEnd = e.toString())
                            }
                            onSettingsChange(next)
                        },
                        modifier = Modifier.weight(1f).testTag("tl_range_${r.key}"),
                    )
                }
            }
            if (options.range == TimelapseRange.CUSTOM) {
                val cs = options.customStart ?: TimelapseCalculator.defaultCustomRange(allPhotos, today).first
                val ce = options.customEnd ?: TimelapseCalculator.defaultCustomRange(allPhotos, today).second
                Spacer(Modifier.height(10.dp))
                CustomRangeRow(
                    label = res.getString(R.string.timelapse_start_date),
                    date = cs,
                    tagPrefix = "tl_start",
                    onChange = { ns ->
                        val newEnd = if (ns.isAfter(ce)) ns else ce
                        onSettingsChange(settings.copy(timelapseCustomStart = ns.toString(), timelapseCustomEnd = newEnd.toString()))
                    },
                )
                Spacer(Modifier.height(6.dp))
                CustomRangeRow(
                    label = res.getString(R.string.timelapse_end_date),
                    date = ce,
                    tagPrefix = "tl_end",
                    onChange = { ne ->
                        val newStart = if (ne.isBefore(cs)) ne else cs
                        onSettingsChange(settings.copy(timelapseCustomEnd = ne.toString(), timelapseCustomStart = newStart.toString()))
                    },
                )
            }
            Spacer(Modifier.height(16.dp))
            SectionLabel(res.getString(R.string.timelapse_speed))
            Spacer(Modifier.height(8.dp))
            // 전환 속도 3개도 같은 폭으로 한 줄에 맞춘다 (긴 번역은 말줄임 대신 폭에 맞춰 축소).
            CompactSegmentedControl(
                options = listOf(
                    TimelapseSpeed.SLOW.key to res.getString(R.string.timelapse_speed_slow),
                    TimelapseSpeed.NORMAL.key to res.getString(R.string.timelapse_speed_normal),
                    TimelapseSpeed.FAST.key to res.getString(R.string.timelapse_speed_fast),
                ),
                selectedKey = options.speed.key,
                onSelect = { onSettingsChange(settings.copy(timelapseSpeed = it)) },
                tagPrefix = "tlspeed",
            )
            Spacer(Modifier.height(16.dp))
            SectionLabel(res.getString(R.string.timelapse_ratio))
            Spacer(Modifier.height(8.dp))
            SegmentedControl(
                options = listOf(
                    TimelapseRatio.SQUARE.key to res.getString(R.string.timelapse_ratio_square),
                    TimelapseRatio.PORTRAIT.key to res.getString(R.string.timelapse_ratio_portrait),
                ),
                selectedKey = options.ratio.key,
                onSelect = { onSettingsChange(settings.copy(timelapseRatio = it)) },
                tagPrefix = "tlratio",
            )
            Spacer(Modifier.height(16.dp))
            SectionLabel(res.getString(R.string.timelapse_overlay))
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(
                    text = res.getString(R.string.timelapse_overlay_date),
                    selected = settings.timelapseShowDate,
                    onClick = { onSettingsChange(settings.copy(timelapseShowDate = !settings.timelapseShowDate)) },
                    modifier = Modifier.testTag("tl_toggle_date"),
                )
                PillChip(
                    text = res.getString(R.string.timelapse_overlay_day),
                    selected = settings.timelapseShowDay,
                    onClick = { onSettingsChange(settings.copy(timelapseShowDay = !settings.timelapseShowDay)) },
                    modifier = Modifier.testTag("tl_toggle_day"),
                )
                PillChip(
                    text = res.getString(R.string.timelapse_overlay_body),
                    selected = settings.timelapseShowBody,
                    onClick = { onSettingsChange(settings.copy(timelapseShowBody = !settings.timelapseShowBody)) },
                    modifier = Modifier.testTag("tl_toggle_body"),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

/** 같은 폭으로 나뉘는 한 줄짜리 알약 칩 — 글자가 길면 한 줄 안에서 말줄임. */
@Composable
private fun CompactPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) TossColors.Blue else TossColors.Chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else TossColors.Sub,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** 세그먼트 컨트롤의 컴팩트 버전 — 글자 12sp·한 줄 고정으로 좁은 폭에서도 줄바꿈이 없다. */
@Composable
private fun CompactSegmentedControl(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    tagPrefix: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TossColors.Chip).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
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
                    .padding(vertical = 8.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) TossColors.Text else TossColors.Muted,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CustomRangeRow(
    label: String,
    date: LocalDate,
    tagPrefix: String,
    onChange: (LocalDate) -> Unit,
) {
    val res = LocalContext.current.resources
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = TossColors.Sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
        SmallRoundButton("‹", "${tagPrefix}_prev") { onChange(date.minusDays(1)) }
        Text(
            text = DateLabels.fullDate(res, date),
            color = TossColors.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).testTag("${tagPrefix}_label"),
        )
        SmallRoundButton("›", "${tagPrefix}_next") { onChange(date.plusDays(1)) }
    }
}

/** 미리보기용 프레임 렌더 — 사진을 축소해 읽고 오버레이를 입힌 0.5배 비트맵. */
private fun renderTimelapsePreview(
    context: Context,
    frame: TimelapseFrame,
    options: TimelapseOptions,
    usePounds: Boolean,
): Bitmap? {
    val photo = TimelapsePhotoStore.decodeSampled(frame.photo.file, 720) ?: return null
    val labels = TimelapseExport.buildLabels(context, frame, usePounds)
    return TimelapseRenderer.render(photo, options, labels, scale = 0.5f)
}
