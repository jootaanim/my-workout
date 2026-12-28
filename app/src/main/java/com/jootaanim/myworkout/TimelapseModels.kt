package com.jootaanim.myworkout

import java.io.File
import java.time.LocalDate

/** 타임랩스에 담을 기간. */
enum class TimelapseRange(val key: String) {
    ALL("all"),
    DAYS_30("30"),
    DAYS_90("90"),
    CUSTOM("custom");

    companion object {
        fun from(key: String?): TimelapseRange = entries.firstOrNull { it.key == key } ?: ALL
    }
}

/** 장당 전환 속도. */
enum class TimelapseSpeed(val key: String, val frameDurationMs: Long) {
    SLOW("slow", 1000L),
    NORMAL("normal", 500L),
    FAST("fast", 250L);

    /** 초당 프레임 수 — 1초/0.5초/0.25초 → 1/2/4 fps. */
    val fps: Int get() = (1000L / frameDurationMs).toInt().coerceAtLeast(1)

    companion object {
        fun from(key: String?): TimelapseSpeed = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

/** 영상 비율(해상도). */
enum class TimelapseRatio(val key: String, val width: Int, val height: Int) {
    SQUARE("square", 720, 720),
    PORTRAIT("portrait", 720, 1280);

    companion object {
        fun from(key: String?): TimelapseRatio = entries.firstOrNull { it.key == key } ?: SQUARE
    }
}

/** 앱 내부 저장소에 날짜별로 보관하는 운동 사진 한 장. */
data class TimelapsePhoto(val date: LocalDate, val file: File) {
    val id: String get() = file.name
}

/** 타임랩스 생성 옵션. */
data class TimelapseOptions(
    val range: TimelapseRange = TimelapseRange.ALL,
    val customStart: LocalDate? = null,
    val customEnd: LocalDate? = null,
    val speed: TimelapseSpeed = TimelapseSpeed.NORMAL,
    val ratio: TimelapseRatio = TimelapseRatio.SQUARE,
    val showDate: Boolean = true,
    val showDay: Boolean = true,
    val showBody: Boolean = true,
)

/** 타임랩스 프레임 한 장 — 사진 + 그날의 기록. */
data class TimelapseFrame(
    val date: LocalDate,
    /** 선택된 프레임 중 몇 번째인지 (1부터 시작 → DAY 1, DAY 2 …). */
    val dayNumber: Int,
    val photo: TimelapsePhoto,
    val weightKg: Double? = null,
    val bodyFat: Double? = null,
    val muscleKg: Double? = null,
    val typeEmojis: List<String> = emptyList(),
)

/** 프레임에 그릴 오버레이 문구(현재 언어). */
data class TimelapseFrameLabels(
    /** "2026.12.28" */
    val dateText: String,
    /** "DAY 15" */
    val dayText: String,
    /** "몸무게 72.4 kg", "체지방률 18.2 %" … */
    val bodyLabels: List<String>,
    /** 그날 운동 종목 이모지 */
    val emojis: List<String>,
    /** 앱 이름 워터마크 */
    val watermark: String,
)
