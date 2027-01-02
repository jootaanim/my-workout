package com.jootaanim.myworkout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

enum class AppTab(val key: String, val labelRes: Int) {
    CALENDAR("calendar", R.string.tab_calendar),
    GRAPH("graph", R.string.tab_graph),
    GOAL("goal", R.string.tab_goal),
    SHARE("share", R.string.tab_share),
    SETTINGS("settings", R.string.tab_settings),
}

@Composable
fun WorkoutApp(store: WorkoutStore) {
    val context = LocalContext.current
    val res = context.resources
    var data by remember { mutableStateOf(store.load()) }
    var tab by remember { mutableStateOf(AppTab.CALENDAR) }
    var calendarMonth by remember { mutableStateOf(YearMonth.from(WorkoutClock.today())) }
    var sheetDate by remember { mutableStateOf<LocalDate?>(null) }
    var shareDate by remember { mutableStateOf(WorkoutClock.today()) }
    var metric by remember { mutableStateOf(Metric.WEIGHT) }
    var range by remember { mutableStateOf(GraphRange.M1) }
    var settingsMessage by remember { mutableStateOf<String?>(null) }
    // 목표 탭 상태 — 기간 단위(월/분기/연)와 그 단위 안에서 보고 있는 날짜
    var goalUnit by remember { mutableStateOf(GoalUnit.MONTH) }
    var goalAnchor by remember { mutableStateOf(WorkoutClock.today()) }
    var showGoalSettings by remember { mutableStateOf(false) }
    // 날짜 바텀시트의 `편집`을 누를 때마다 +1 — 설정 탭이 운동 종목 관리 카드로 스크롤하게 한다.
    var settingsFocusTypes by remember { mutableStateOf(0) }

    fun updateData(new: WorkoutData) {
        data = new
        store.save(new)
        WorkoutReminder.schedule(context, new.settings)
    }

    MyWorkoutTheme {
        Box(modifier = Modifier.fillMaxSize().background(TossColors.Ground)) {
            // 세로 3단 구조 — [본문(weight 1)] / [AdMob 배너 슬롯(wrapContent)] / [하단 탭바(wrapContent)]
            // 배너가 로드되면 그 높이만큼 본문만 줄어들고, 본문·탭바를 절대 가리지 않는다.
            Column(modifier = Modifier.fillMaxSize().testTag("root_column")) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .testTag("content_host"),
                ) {
                    when (tab) {
                        AppTab.CALENDAR -> CalendarScreen(
                            data = data,
                            month = calendarMonth,
                            onMonthChange = { calendarMonth = it },
                            onDateClick = { sheetDate = it },
                        )
                        AppTab.GRAPH -> GraphScreen(
                            data = data,
                            metric = metric,
                            range = range,
                            onMetricChange = { metric = it },
                            onRangeChange = { range = it },
                            onGoCalendar = { tab = AppTab.CALENDAR },
                        )
                        AppTab.GOAL -> GoalScreen(
                            data = data,
                            unit = goalUnit,
                            anchor = goalAnchor,
                            onUnitChange = {
                                goalUnit = it
                                // 단위를 바꿔도 지금 기간(이번 달/분기/연도)에서 시작한다
                                goalAnchor = WorkoutClock.today()
                            },
                            onAnchorChange = { goalAnchor = it },
                            onEditGoals = { showGoalSettings = true },
                        )
                        AppTab.SHARE -> ShareScreen(
                            data = data,
                            shareDate = shareDate,
                            onShareDateChange = { shareDate = it },
                            onSettingsChange = { newSettings -> updateData(data.copy(settings = newSettings)) },
                            onGoCalendar = { tab = AppTab.CALENDAR },
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            data = data,
                            onDataChange = { updateData(it) },
                            onMessage = { settingsMessage = it },
                            message = settingsMessage,
                            focusTypesToken = settingsFocusTypes,
                        )
                    }
                }
                // 2) AdMob 적응형 배너 슬롯 — 로드 전·실패 시 높이 0(접힘).
                AdBannerSlot()
                // 3) 하단 탭바 — 본문·배너 아래 전용 줄.
                BottomBar(current = tab, onSelect = { next ->
                    // 탭을 직접 옮길 때는 연동 스크롤을 다시 하지 않는다.
                    settingsFocusTypes = 0
                    tab = next
                })
            }

            // 날짜 바텀시트 (모달 오버레이)
            sheetDate?.let { d ->
                DateSheetOverlay(
                    date = d,
                    record = data.records[d],
                    types = visibleTypes(res, data.settings),
                    usePounds = data.settings.usePounds,
                    customTypeCount = data.settings.customTypes.size,
                    onDismiss = { sheetDate = null },
                    onSave = { rec ->
                        val updated = data.records.toMutableMap()
                        if (rec == null) updated.remove(d) else updated[d] = rec
                        updateData(data.copy(records = updated))
                        sheetDate = null
                    },
                    onMakeShare = { date ->
                        shareDate = date
                        tab = AppTab.SHARE
                        sheetDate = null
                    },
                    onCreateType = { name, emoji, colorIndex ->
                        val id = "c_${System.currentTimeMillis()}_${data.settings.customTypes.size}"
                        val type = WorkoutType(id = id, name = name, emoji = emoji, colorIndex = colorIndex, builtIn = false)
                        updateData(data.copy(settings = data.settings.copy(customTypes = data.settings.customTypes + type)))
                        id
                    },
                    onOpenTypeManage = {
                        // 날짜 시트를 닫고 설정 탭의 `운동 종목 관리` 카드로 바로 이동한다.
                        sheetDate = null
                        settingsFocusTypes += 1
                        tab = AppTab.SETTINGS
                    },
                )
            }

            // 목표 설정 바텀시트 (모달 오버레이) — 지금 고른 단위의 운동별 목표 횟수
            if (showGoalSettings) {
                GoalSettingOverlay(
                    unit = goalUnit,
                    types = visibleTypes(res, data.settings),
                    goals = data.settings.goals[goalUnit].orEmpty(),
                    onDismiss = { showGoalSettings = false },
                    onSave = { saved ->
                        updateData(
                            data.copy(
                                settings = GoalCalculator.withGoals(data.settings, goalUnit, saved),
                            ),
                        )
                        showGoalSettings = false
                    },
                )
            }
        }
    }
}

@Composable
private fun BottomBar(current: AppTab, onSelect: (AppTab) -> Unit) {
    val res = LocalContext.current.resources
    Column(modifier = Modifier.fillMaxWidth().background(TossColors.Card).testTag("bottom_bar")) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TossColors.Line))
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 10.dp),
        ) {
            AppTab.entries.forEach { t ->
                val selected = t == current
                val tint = if (selected) TossColors.Blue else TossColors.Muted
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tab_${t.key}")
                        .clickable { onSelect(t) }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TabIcon(tab = t, tint = tint)
                    Spacer(Modifier.height(3.dp))
                    TabLabel(
                        text = res.getString(t.labelRes),
                        color = tint,
                        selected = selected,
                    )
                }
            }
        }
    }
}

/** 하단 탭 라벨 — 탭이 5개가 되면서 긴 현지어(예: Configurações)는 칸 너비에 맞춰 글씨를 줄인다. */
@Composable
private fun TabLabel(text: String, color: Color, selected: Boolean) {
    val measurer = rememberTextMeasurer()
    val baseSize = 11.sp
    val weight = if (selected) FontWeight.Bold else FontWeight.Medium
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = constraints.maxWidth
        val baseStyle = TextStyle(fontSize = baseSize, fontWeight = weight)
        val measured = measurer.measure(text = text, style = baseStyle, maxLines = 1, softWrap = false)
        val fitted = if (maxWidthPx > 0 && measured.size.width > maxWidthPx) {
            (baseSize.value * maxWidthPx / measured.size.width).coerceAtLeast(8f).sp
        } else {
            baseSize
        }
        Text(
            text = text,
            color = color,
            fontSize = fitted,
            fontWeight = weight,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun TabIcon(tab: AppTab, tint: Color) {
    when (tab) {
        AppTab.SETTINGS -> Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
        else -> Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val s = w / 24f
            val stroke = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (tab) {
                AppTab.CALENDAR -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(3f * s, 5f * s),
                        size = Size(18f * s, 16f * s),
                        cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
                        style = stroke,
                    )
                    drawLine(tint, Offset(8f * s, 2.5f * s), Offset(8f * s, 6f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
                    drawLine(tint, Offset(16f * s, 2.5f * s), Offset(16f * s, 6f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
                    drawLine(tint, Offset(3.5f * s, 10f * s), Offset(20.5f * s, 10f * s), strokeWidth = 1.6f * s)
                    for (x in listOf(8f, 12f, 16f)) {
                        for (y in listOf(13.5f, 17f)) {
                            drawCircle(tint, radius = 1.15f * s, center = Offset(x * s, y * s))
                        }
                    }
                }
                AppTab.GRAPH -> {
                    val p = Path().apply {
                        moveTo(3f * s, 17f * s)
                        lineTo(9f * s, 11f * s)
                        lineTo(13.5f * s, 14.5f * s)
                        lineTo(21f * s, 6f * s)
                    }
                    drawPath(p, tint, style = stroke)
                    drawCircle(tint, radius = 2f * s, center = Offset(21f * s, 6f * s))
                    drawLine(tint, Offset(3f * s, 21f * s), Offset(21f * s, 21f * s), strokeWidth = 2f * s, cap = StrokeCap.Round)
                }
                AppTab.GOAL -> {
                    // 과녁(목표) 아이콘
                    drawCircle(tint, radius = 8.5f * s, center = Offset(12f * s, 12f * s), style = Stroke(width = 2f * s))
                    drawCircle(tint, radius = 4.5f * s, center = Offset(12f * s, 12f * s), style = Stroke(width = 2f * s))
                    drawCircle(tint, radius = 1.9f * s, center = Offset(12f * s, 12f * s))
                }
                AppTab.SHARE -> {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(3f * s, 7f * s),
                        size = Size(18f * s, 13f * s),
                        cornerRadius = CornerRadius(3.5f * s, 3.5f * s),
                        style = stroke,
                    )
                    drawPath(
                        Path().apply {
                            moveTo(8f * s, 7f * s)
                            lineTo(9.5f * s, 4.5f * s)
                            lineTo(14.5f * s, 4.5f * s)
                            lineTo(16f * s, 7f * s)
                        },
                        tint, style = stroke,
                    )
                    drawCircle(tint, radius = 3.3f * s, center = Offset(12f * s, 13.5f * s), style = Stroke(width = 2f * s))
                }
                AppTab.SETTINGS -> Unit
            }
        }
    }
}
