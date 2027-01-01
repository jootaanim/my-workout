package com.jootaanim.myworkout

import android.content.res.Resources
import java.time.LocalDate

/** 테스트에서 '오늘'을 고정하기 위한 시계. */
object WorkoutClock {
    var todayOverride: LocalDate? = null
    fun today(): LocalDate = todayOverride ?: LocalDate.now()
}

/** 운동 종목. 기본 종목은 id 로 이름을 리소스에서 찾고, 커스텀 종목은 name 을 직접 저장한다. */
data class WorkoutType(
    val id: String,
    val name: String,
    val emoji: String,
    val colorIndex: Int,
    val builtIn: Boolean,
)

/** 기본 제공 운동 종목 9종. */
val DEFAULT_TYPE_IDS: List<String> = listOf(
    "pullup", "pilates", "running", "walking", "weights",
    "swimming", "cycling", "hiking", "tennis",
)

val DEFAULT_TYPE_EMOJI: Map<String, String> = linkedMapOf(
    "pullup" to "\uD83E\uDD38",   // 🤸
    "pilates" to "\uD83E\uDDD8",  // 🧘
    "running" to "\uD83C\uDFC3",  // 🏃
    "walking" to "\uD83D\uDEB6",  // 🚶
    "weights" to "\uD83C\uDFCB\uFE0F", // 🏋️
    "swimming" to "\uD83C\uDFCA", // 🏊
    "cycling" to "\uD83D\uDEB4",  // 🚴
    "hiking" to "\uD83E\uDD7E",   // 🥾
    "tennis" to "\uD83C\uDFBE",   // 🎾
)

/** 기본 종목 id → 이름 문자열 리소스. */
fun defaultTypeNameRes(id: String): Int = when (id) {
    "pullup" -> R.string.type_pullup
    "pilates" -> R.string.type_pilates
    "running" -> R.string.type_running
    "walking" -> R.string.type_walking
    "weights" -> R.string.type_weights
    "swimming" -> R.string.type_swimming
    "cycling" -> R.string.type_cycling
    "hiking" -> R.string.type_hiking
    "tennis" -> R.string.type_tennis
    else -> R.string.type_pullup
}

fun defaultTypes(res: Resources): List<WorkoutType> = DEFAULT_TYPE_IDS.mapIndexed { index, id ->
    WorkoutType(
        id = id,
        name = res.getString(defaultTypeNameRes(id)),
        emoji = DEFAULT_TYPE_EMOJI.getValue(id),
        colorIndex = index % COLOR_PALETTE_SIZE,
        builtIn = true,
    )
}

/** 목표 기간 단위 — 월 / 분기 / 연. 단위마다 운동별 목표 횟수를 따로 저장한다. */
enum class GoalUnit(val key: String) {
    MONTH("month"), QUARTER("quarter"), YEAR("year");

    companion object {
        fun from(key: String?): GoalUnit = entries.firstOrNull { it.key == key } ?: MONTH
    }
}

/** 하루 기록. 몸무게·근력량은 항상 kg 단위로 저장한다. */
data class DayRecord(
    val date: LocalDate,
    val typeIds: List<String> = emptyList(),
    val memo: String = "",
    val weightKg: Double? = null,
    val bodyFat: Double? = null,
    val muscleKg: Double? = null,
) {
    val hasWorkout: Boolean get() = typeIds.isNotEmpty()

    val isEmpty: Boolean
        get() = typeIds.isEmpty() && memo.isBlank() && weightKg == null && bodyFat == null && muscleKg == null
}

/** 알림·단위·공유 설정. 알림 시각/요일/문구와 종목 관리를 모두 담는다. */
data class WorkoutSettings(
    val usePounds: Boolean = false,
    val alarmEnabled: Boolean = false,
    val alarmHour: Int = 7,
    val alarmMinute: Int = 0,
    /** java.time.DayOfWeek 기준 1=월 … 7=일 */
    val alarmDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val alarmTitle: String = "",
    val alarmBody: String = "",
    val customTypes: List<WorkoutType> = emptyList(),
    val hiddenTypeIds: Set<String> = emptySet(),
    val shareRatio: String = ShareRatio.FEED.key,
    val shareTemplate: String = ShareTemplate.GLASS.key,
    /** 인증샷 색감(톤) — original / cinematic / mono */
    val shareTone: String = ShareTone.ORIGINAL.key,
    val shareShowDate: Boolean = true,
    val shareShowTypes: Boolean = true,
    val shareShowMemo: Boolean = true,
    val shareShowStats: Boolean = true,
    val shareShowBody: Boolean = false,
    // 타임랩스 옵션 (기간·속도·비율·오버레이)
    val timelapseRange: String = TimelapseRange.ALL.key,
    val timelapseSpeed: String = TimelapseSpeed.NORMAL.key,
    val timelapseRatio: String = TimelapseRatio.SQUARE.key,
    val timelapseShowDate: Boolean = true,
    val timelapseShowDay: Boolean = true,
    val timelapseShowBody: Boolean = true,
    /** 직접 선택 기간 — ISO 날짜 문자열(yyyy-MM-dd), 비어 있으면 미지정. */
    val timelapseCustomStart: String = "",
    val timelapseCustomEnd: String = "",
    /** 기간 단위별 운동 종목 목표 횟수(종목 id → 목표 횟수). 0 이거나 없는 종목은 목표 없음. */
    val goals: Map<GoalUnit, Map<String, Int>> = emptyMap(),
) {
    fun copyCustomTypes(types: List<WorkoutType>, hidden: Set<String> = hiddenTypeIds): WorkoutSettings =
        copy(customTypes = types, hiddenTypeIds = hidden)
}

data class WorkoutData(
    val records: Map<LocalDate, DayRecord> = emptyMap(),
    val settings: WorkoutSettings = WorkoutSettings(),
)

/** 모든 종목(기본 + 커스텀)을 사용자 순서대로 돌려준다. 기본 종목 이름은 리소스에서 현재 언어로 읽는다. */
fun allTypes(res: Resources, settings: WorkoutSettings): List<WorkoutType> =
    defaultTypes(res) + settings.customTypes

/** 삭제(숨김)하지 않은 종목만. */
fun visibleTypes(res: Resources, settings: WorkoutSettings): List<WorkoutType> =
    allTypes(res, settings).filter { it.id !in settings.hiddenTypeIds }

fun typeById(res: Resources, settings: WorkoutSettings, id: String): WorkoutType? =
    allTypes(res, settings).firstOrNull { it.id == id }

/** 표시 단위(kg/lb)로 변환. */
object Units {
    const val KG_TO_LB = 2.2046226218

    fun toDisplay(kg: Double, usePounds: Boolean): Double = if (usePounds) kg * KG_TO_LB else kg
    fun toKg(display: Double, usePounds: Boolean): Double = if (usePounds) display / KG_TO_LB else display

    fun format(value: Double): String {
        val rounded = Math.round(value * 10.0) / 10.0
        return if (rounded == Math.floor(rounded)) rounded.toLong().toString() else String.format(java.util.Locale.US, "%.1f", rounded)
    }

    fun unitLabel(usePounds: Boolean): String = if (usePounds) "lb" else "kg"
}
