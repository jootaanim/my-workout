package com.jootaanim.myworkout

/** 인증샷 비율. */
enum class ShareRatio(val key: String, val width: Int, val height: Int) {
    FEED("feed", 1080, 1350),
    STORY("story", 1080, 1920);

    companion object {
        fun from(key: String?): ShareRatio = entries.firstOrNull { it.key == key } ?: FEED
    }
}

/**
 * 인증샷 템플릿.
 * 기본 3종(글래스·폴라로이드·미니멀 뱃지) 위에 감성·시네마틱·매거진 계열 7종을 더했다.
 */
enum class ShareTemplate(val key: String, val isNew: Boolean = false) {
    GLASS("glass"),
    POLAROID("polaroid"),
    BADGE("badge"),
    CINEMATIC("cinematic", true),
    FILM("film", true),
    EDITORIAL("editorial", true),
    FROST("frost", true),
    SWISS("swiss", true),
    MOOD("mood", true),
    GOLDEN("golden", true);

    val nameRes: Int
        get() = when (this) {
            GLASS -> R.string.template_glass
            POLAROID -> R.string.template_polaroid
            BADGE -> R.string.template_badge
            CINEMATIC -> R.string.template_cinematic
            FILM -> R.string.template_film
            EDITORIAL -> R.string.template_editorial
            FROST -> R.string.template_frost
            SWISS -> R.string.template_swiss
            MOOD -> R.string.template_mood
            GOLDEN -> R.string.template_golden
        }

    companion object {
        fun from(key: String?): ShareTemplate = entries.firstOrNull { it.key == key } ?: GLASS
    }
}

/** 사진·배경에 입히는 색감(톤). 템플릿 고유 색보정 위에 한 겹 더 얹는다. */
enum class ShareTone(val key: String) {
    ORIGINAL("original"),
    CINEMATIC("cinematic"),
    MONO("mono");

    val labelRes: Int
        get() = when (this) {
            ORIGINAL -> R.string.tone_original
            CINEMATIC -> R.string.tone_cinematic
            MONO -> R.string.tone_mono
        }

    companion object {
        fun from(key: String?): ShareTone = entries.firstOrNull { it.key == key } ?: ORIGINAL
    }
}

/** 인증샷에 그릴 내용 — 화면에서 현재 언어로 준비해 렌더러에 넘긴다. */
data class ShareCardData(
    val dateLabel: String,
    val typeLabels: List<String>,      // "🤸 철봉" 형태
    val memo: String,
    val statsLabel: String,            // "이번 달 8일 완료 · 연속 3일"
    val bodyLabels: List<String>,      // "몸무게 72.4 kg", "체지방률 18.2 %", "근력량 33.1 kg"
    val watermark: String,             // "초간단운동달력"
    val emptyDayLabel: String,         // 기록이 없을 때 안내
    // ── 디자이너급 템플릿(시네마틱·필름·매거진 등)용 구조화 데이터 (없으면 기본값으로 안전하게 생략) ──
    val isoDate: String = "",          // "2026-12-27"
    val monthDays: Int = 0,            // 이번 달 운동일 수
    val streakDays: Int = 0,           // 연속 운동일 수
    val monthName: String = "",        // 현지어 월 이름 ("12월", "December")
    val weekdayLabel: String = "",     // 현지어 요일 약칭 ("일", "Sun")
    val journalLabel: String = "",     // "WORKOUT LOG" 계열 짧은 라벨
    val editorialTitle: String = "",   // 매거진 마스트헤드 ("운동 일지")
    val editorialIssue: String = "",   // "ISSUE 12 · 2026"
    val monthStatLabel: String = "",   // "이번 달"
    val streakStatLabel: String = "",  // "연속"
)
