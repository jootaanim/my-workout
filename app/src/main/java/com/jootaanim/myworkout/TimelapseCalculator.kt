package com.jootaanim.myworkout

import java.time.LocalDate

/** 타임랩스 기간 필터·프레임 목록·D-day 번호 계산. */
object TimelapseCalculator {

    /** 범위 안에 드는 사진만 골라 날짜 오름차순(같은 날은 저장 순)으로 돌려준다. */
    fun filterPhotos(
        photos: List<TimelapsePhoto>,
        range: TimelapseRange,
        today: LocalDate,
        customStart: LocalDate? = null,
        customEnd: LocalDate? = null,
    ): List<TimelapsePhoto> {
        val lower: LocalDate?
        val upper: LocalDate?
        when (range) {
            TimelapseRange.ALL -> {
                lower = null
                upper = null
            }
            // 최근 30일 = 오늘 포함 30일 (today-29 ~ today)
            TimelapseRange.DAYS_30 -> {
                lower = today.minusDays(29)
                upper = today
            }
            // 최근 90일 = 오늘 포함 90일 (today-89 ~ today)
            TimelapseRange.DAYS_90 -> {
                lower = today.minusDays(89)
                upper = today
            }
            TimelapseRange.CUSTOM -> {
                lower = customStart
                upper = customEnd
            }
        }
        return photos
            .filter { p ->
                (lower == null || !p.date.isBefore(lower)) && (upper == null || !p.date.isAfter(upper))
            }
            .sortedWith(compareBy<TimelapsePhoto> { it.date }.thenBy { it.file.name })
    }

    /**
     * 선택된 사진들을 프레임으로 만든다 — 날짜 오름차순으로 DAY 1…DAY N 번호를 붙이고
     * 그날의 몸무게·체지방률·근력량·운동 이모지 기록을 얹는다.
     */
    fun buildFrames(
        photos: List<TimelapsePhoto>,
        records: Map<LocalDate, DayRecord>,
        options: TimelapseOptions,
        today: LocalDate,
        types: List<WorkoutType>,
    ): List<TimelapseFrame> {
        val selected = filterPhotos(photos, options.range, today, options.customStart, options.customEnd)
        val typeEmoji = types.associate { it.id to it.emoji }
        return selected.mapIndexed { index, photo ->
            val rec = records[photo.date]
            TimelapseFrame(
                date = photo.date,
                dayNumber = index + 1,
                photo = photo,
                weightKg = rec?.weightKg,
                bodyFat = rec?.bodyFat,
                muscleKg = rec?.muscleKg,
                typeEmojis = rec?.typeIds?.mapNotNull { typeEmoji[it] }?.distinct() ?: emptyList(),
            )
        }
    }

    /** 사진이 2장 이상이어야 타임랩스 영상으로 만들 수 있다. */
    fun canEncode(frames: List<TimelapseFrame>): Boolean = frames.size >= 2

    /** 직접 선택 기간의 기본값 — 첫 사진 날짜 ~ 오늘(또는 마지막 사진 날짜 중 늦은 쪽). */
    fun defaultCustomRange(photos: List<TimelapsePhoto>, today: LocalDate): Pair<LocalDate, LocalDate> {
        val first = photos.minOfOrNull { it.date } ?: today.minusDays(13)
        val last = photos.maxOfOrNull { it.date }
        val end = if (last == null) today else maxOf(today, last)
        return if (first.isAfter(end)) end to first else first to end
    }
}
