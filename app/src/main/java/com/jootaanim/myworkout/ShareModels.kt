package com.jootaanim.myworkout

/** 인증샷 비율. */
enum class ShareRatio(val key: String, val width: Int, val height: Int) {
    FEED("feed", 1080, 1350),
    STORY("story", 1080, 1920);

    companion object {
        fun from(key: String?): ShareRatio = entries.firstOrNull { it.key == key } ?: FEED
    }
}

/** 인증샷 템플릿 3종. */
enum class ShareTemplate(val key: String) {
    GLASS("glass"),
    POLAROID("polaroid"),
    BADGE("badge");

    companion object {
        fun from(key: String?): ShareTemplate = entries.firstOrNull { it.key == key } ?: GLASS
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
)
