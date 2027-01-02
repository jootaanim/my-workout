package com.jootaanim.myworkout

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocaleSwitchTest {

    private val app: Context get() = ApplicationProvider.getApplicationContext()

    private fun ctxFor(tag: String): Context {
        val locale = when (tag) {
            "zh-TW" -> Locale.forLanguageTag("zh-TW")
            "pt-BR" -> Locale.forLanguageTag("pt-BR")
            "id" -> Locale("in", "ID") // Android 리소스 qualifier values-in
            else -> Locale(tag)
        }
        val config = Configuration(app.resources.configuration).apply { setLocale(locale) }
        return app.createConfigurationContext(config)
    }

    @Test
    fun allTenLocales_resolveEveryStringKey_andHaveLocalizedAppName() {
        val expectedNames = mapOf(
            "en" to "Simple Workout Calendar",
            "ko" to "초간단운동달력",
            "ja" to "シンプル運動カレンダー",
            "zh-TW" to "簡單運動日曆",
            "es" to "Calendario de Ejercicio Simple",
            "pt-BR" to "Calendário de Treino Simples",
            "de" to "Einfacher Trainingskalender",
            "fr" to "Calendrier de Sport Simple",
            "id" to "Kalender Olahraga Sederhana",
            "vi" to "Lịch Tập Luyện Đơn Giản",
        )
        val fields = R.string::class.java.declaredFields.filter { it.type == Int::class.javaPrimitiveType }
        assertTrue("문자열 키가 충분히 있다: ${fields.size}", fields.size >= 120)

        for ((tag, expected) in expectedNames) {
            val res = ctxFor(tag).resources
            assertEquals("app_name [$tag]", expected, res.getString(R.string.app_name))
            fields.forEach { f ->
                val id = f.getInt(null)
                val value = res.getString(id)
                assertTrue("빈 문자열 ${f.name} [$tag]", value.isNotBlank())
            }
        }
    }

    @Test
    fun noTossBranding_inAnyLocaleString() {
        val fields = R.string::class.java.declaredFields.filter { it.type == Int::class.javaPrimitiveType }
        for (tag in listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")) {
            val res = ctxFor(tag).resources
            fields.forEach { f ->
                val id = f.getInt(null)
                val value = res.getString(id)
                val hasBrand = value.contains("Toss", ignoreCase = true) ||
                    value.contains("토스") || value.contains("トス")
                assertFalse("브랜드 표기 남아 있음: ${f.name} [$tag] = $value", hasBrand)
            }
        }
    }

    @Test
    fun goalStrings_areLocalizedForAllTenLanguages() {
        val expectedTitles = mapOf(
            "en" to "Workout goals", "ko" to "운동 목표", "ja" to "運動目標", "zh-TW" to "運動目標",
            "es" to "Metas de ejercicio", "pt-BR" to "Metas de treino", "de" to "Trainingsziele",
            "fr" to "Objectifs de sport", "id" to "Target olahraga", "vi" to "Mục tiêu tập luyện",
        )
        val expectedTabs = mapOf(
            "en" to "Goals", "ko" to "목표", "ja" to "目標", "zh-TW" to "目標",
            "es" to "Metas", "pt-BR" to "Metas", "de" to "Ziele",
            "fr" to "Objectifs", "id" to "Target", "vi" to "Mục tiêu",
        )
        val expectedMonths = mapOf(
            "en" to "Month", "ko" to "월", "ja" to "月", "zh-TW" to "月",
            "es" to "Mes", "pt-BR" to "Mês", "de" to "Monat",
            "fr" to "Mois", "id" to "Bulan", "vi" to "Tháng",
        )
        for ((tag, expected) in expectedTitles) {
            val res = ctxFor(tag).resources
            assertEquals("goal_title [$tag]", expected, res.getString(R.string.goal_title))
            assertEquals("tab_goal [$tag]", expectedTabs[tag], res.getString(R.string.tab_goal))
            assertEquals("goal_unit_month [$tag]", expectedMonths[tag], res.getString(R.string.goal_unit_month))
            assertTrue("분기 라벨 [$tag]", res.getString(R.string.goal_unit_quarter).isNotBlank())
            assertTrue("연 라벨 [$tag]", res.getString(R.string.goal_unit_year).isNotBlank())
            // 횟수·달성률·남은 횟수 자리표시자가 언어별로 살아 있다
            assertTrue("%1\$d / %2\$d [$tag]", res.getString(R.string.goal_progress_format, 3, 12).contains("3") && res.getString(R.string.goal_progress_format, 3, 12).contains("12"))
            assertTrue("남은 횟수 [$tag]", res.getString(R.string.goal_remaining_format, 5).contains("5"))
            assertTrue("분기 이름 [$tag]", res.getString(R.string.goal_period_quarter_format, 2026, 4).contains("2026"))
            assertTrue("연 이름 [$tag]", res.getString(R.string.goal_period_year_format, 2026).contains("2026"))
            assertTrue("설정 설명 [$tag]", res.getString(R.string.goal_setting_desc, expectedMonths[tag]).contains(expectedMonths[tag]!!))
            assertTrue("달성 배지 [$tag]", res.getString(R.string.goal_achieved_badge).isNotBlank())
            assertTrue("빈 목록 안내 [$tag]", res.getString(R.string.goal_by_type_empty).isNotBlank())
            assertTrue("빈 안내 [$tag]", res.getString(R.string.goal_empty_body).isNotBlank())
        }
    }

    @Test
    fun dateSheetTypeAddStrings_areLocalizedForAllTenLanguages() {
        val english = ctxFor("en").resources
        assertEquals("Edit", english.getString(R.string.sheet_edit_types))
        assertEquals("+ Add", english.getString(R.string.sheet_add_type_chip))
        assertEquals("편집", ctxFor("ko").resources.getString(R.string.sheet_edit_types))
        assertEquals("+ 추가", ctxFor("ko").resources.getString(R.string.sheet_add_type_chip))
        assertEquals("編集", ctxFor("ja").resources.getString(R.string.sheet_edit_types))
        assertEquals("+ 追加", ctxFor("ja").resources.getString(R.string.sheet_add_type_chip))
        for (tag in listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")) {
            val res = ctxFor(tag).resources
            listOf(R.string.sheet_edit_types, R.string.sheet_add_type_chip, R.string.goal_by_type_empty).forEach { id ->
                val value = res.getString(id)
                assertTrue("빈 문자열 ${res.getResourceEntryName(id)} [$tag]", value.isNotBlank())
                assertTrue("금지어 없음 [$tag]", !value.contains("토스") && !value.contains("Toss") && !value.contains("피클") && !value.contains("Pickle"))
                if (tag != "en") {
                    assertTrue(
                        "번역 확인 ${res.getResourceEntryName(id)} [$tag]: $value",
                        value != english.getString(id),
                    )
                }
            }
            assertTrue("+ 기호 유지 [$tag]", res.getString(R.string.sheet_add_type_chip).contains("+"))
        }
        // 더 이상 보여 주지 않는 '목표 없음' 문구는 리소스에서도 제거됐다
        assertTrue(
            "goal_none_label 제거",
            R.string::class.java.declaredFields.none { it.name == "goal_none_label" },
        )
    }

    @Test
    fun tabLabels_andTypeNames_areTranslated() {
        assertEquals("달력", ctxFor("ko").resources.getString(R.string.tab_calendar))
        assertEquals("Calendar", ctxFor("en").resources.getString(R.string.tab_calendar))
        assertEquals("カレンダー", ctxFor("ja").resources.getString(R.string.tab_calendar))
        assertEquals("日曆", ctxFor("zh-TW").resources.getString(R.string.tab_calendar))
        assertEquals("Calendario", ctxFor("es").resources.getString(R.string.tab_calendar))
        assertEquals("Calendário", ctxFor("pt-BR").resources.getString(R.string.tab_calendar))
        assertEquals("Kalender", ctxFor("de").resources.getString(R.string.tab_calendar))
        assertEquals("Calendrier", ctxFor("fr").resources.getString(R.string.tab_calendar))
        assertEquals("Kalender", ctxFor("id").resources.getString(R.string.tab_calendar))
        assertEquals("Lịch", ctxFor("vi").resources.getString(R.string.tab_calendar))

        assertEquals("철봉", ctxFor("ko").resources.getString(R.string.type_pullup))
        assertEquals("Pull-up bar", ctxFor("en").resources.getString(R.string.type_pullup))
        assertEquals("鉄棒", ctxFor("ja").resources.getString(R.string.type_pullup))
        assertEquals("單槓", ctxFor("zh-TW").resources.getString(R.string.type_pullup))
        assertEquals("Barra fija", ctxFor("es").resources.getString(R.string.type_pullup))
        assertEquals("Klimmzugstange", ctxFor("de").resources.getString(R.string.type_pullup))
        assertEquals("Xà đơn", ctxFor("vi").resources.getString(R.string.type_pullup))

        // 기본 종목 9개 모두 각 언어 이름으로 해석된다
        for (tag in listOf("en", "ko", "ja", "de", "vi")) {
            val types = defaultTypes(ctxFor(tag).resources)
            assertEquals(9, types.size)
            assertTrue(types.all { it.name.isNotBlank() && it.emoji.isNotBlank() })
        }
    }

    @Test
    fun dateFormats_followEachLocale() {
        val date = LocalDate.of(2026, 12, 27)
        val ym = YearMonth.of(2026, 12)

        val ko = ctxFor("ko").resources
        assertEquals("12월 27일 (일)", DateLabels.fullDate(ko, date))
        assertEquals("2026 · 12월", DateLabels.monthYear(ko, ym))
        assertEquals("12월", DateLabels.monthName(ko, 12))
        assertEquals("일", DateLabels.weekdayShort(ko, 0))
        assertEquals("수", DateLabels.weekdayShortForIso(ko, 3))

        val en = ctxFor("en").resources
        assertEquals("Dec 27 (Sun)", DateLabels.fullDate(en, date))
        assertEquals("2026 · December", DateLabels.monthYear(en, ym))
        assertEquals("December", DateLabels.monthName(en, 12))
        assertEquals("Sun", DateLabels.weekdayShort(en, 0))
        assertEquals("Mon", DateLabels.weekdayShortForIso(en, 1))

        val ja = ctxFor("ja").resources
        assertEquals("12月27日 (日)", DateLabels.fullDate(ja, date))
        assertEquals("2026 · 12月", DateLabels.monthYear(ja, ym))
        assertEquals("日", DateLabels.weekdayShort(ja, 0))

        // 나머지 언어도 날짜·월 이름이 그 언어로 바뀐다 (영어와 달라진다)
        for (tag in listOf("zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")) {
            val res = ctxFor(tag).resources
            val full = DateLabels.fullDate(res, date)
            assertTrue("$tag fullDate=$full", full.contains("27"))
            assertFalse("$tag fullDate=$full", full == DateLabels.fullDate(en, date))
            val month = DateLabels.monthName(res, 12)
            assertTrue("$tag month=$month", month.isNotBlank() && month != "December")
            assertTrue(DateLabels.monthYear(res, ym).contains("2026"))
        }
        // 숫자 포맷 문자열은 호출 인자와 함께 동작
        assertEquals("8일 완료", ctxFor("ko").resources.getString(R.string.days_completed, 8))
        assertEquals("8 days done", ctxFor("en").resources.getString(R.string.days_completed, 8))
        assertEquals("3회", ctxFor("ko").resources.getString(R.string.count_times, 3))
        assertEquals("이번 달 8일 운동 · 연속 3일", ctxFor("ko").resources.getString(R.string.share_stats_format, 8, 3))
        assertEquals("8 days this month · 3-day streak", ctxFor("en").resources.getString(R.string.share_stats_format, 8, 3))
    }

    @Test
    fun templateAndToneStrings_areLocalizedForAllTenLanguages() {
        val expectedKo = mapOf(
            R.string.template_cinematic to "시네마틱 레터박스",
            R.string.template_film to "아날로그 필름",
            R.string.template_editorial to "에디토리얼 매거진",
            R.string.template_frost to "프로스트 글래스",
            R.string.template_swiss to "스위스 그리드",
            R.string.template_mood to "소프트 무드",
            R.string.template_golden to "골든 아워",
            R.string.share_tone to "색감",
            R.string.tone_original to "원본",
            R.string.tone_cinematic to "시네마틱",
            R.string.tone_mono to "흑백",
            R.string.share_journal_label to "운동 기록",
            R.string.share_editorial_title to "운동 일지",
            R.string.share_stat_month_label to "이번 달",
            R.string.share_stat_streak_label to "연속",
        )
        val ko = ctxFor("ko").resources
        expectedKo.forEach { (id, expected) -> assertEquals(expected, ko.getString(id)) }
        val koIssue = ko.getString(R.string.share_issue_format, 12, 2027)
        assertTrue("ko issue=$koIssue", koIssue.contains("12") && koIssue.contains("2027"))

        val expectedEn = mapOf(
            R.string.template_cinematic to "Cinematic",
            R.string.template_film to "Analog film",
            R.string.template_editorial to "Editorial",
            R.string.template_frost to "Frosted glass",
            R.string.template_swiss to "Swiss grid",
            R.string.template_mood to "Soft mood",
            R.string.template_golden to "Golden hour",
            R.string.share_tone to "Color tone",
            R.string.tone_original to "Original",
            R.string.tone_cinematic to "Cinematic",
            R.string.tone_mono to "Black & white",
            R.string.share_journal_label to "WORKOUT LOG",
            R.string.share_editorial_title to "WORKOUT JOURNAL",
            R.string.share_stat_month_label to "This month",
            R.string.share_stat_streak_label to "Streak",
        )
        val en = ctxFor("en").resources
        expectedEn.forEach { (id, expected) -> assertEquals(expected, en.getString(id)) }
        assertTrue(en.getString(R.string.share_issue_format, 12, 2027).contains("12") && en.getString(R.string.share_issue_format, 12, 2027).contains("2027"))

        // 10개 언어 모두: 새 템플릿 이름·톤·구조화 라벨이 비어 있지 않고, 새 템플릿 7종 이름이 서로 겹치지 않는다
        val nameIds = listOf(
            R.string.template_glass, R.string.template_polaroid, R.string.template_badge,
            R.string.template_cinematic, R.string.template_film, R.string.template_editorial,
            R.string.template_frost, R.string.template_swiss, R.string.template_mood, R.string.template_golden,
        )
        val newIds = nameIds.drop(3)
        for (tag in listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")) {
            val res = ctxFor(tag).resources
            val names = nameIds.map { res.getString(it) }
            assertTrue("$tag 템플릿 이름 10개 모두 비어 있지 않음", names.all { it.isNotBlank() })
            assertEquals("$tag 템플릿 이름 중복 없음", names.size, names.toSet().size)
            val newNames = newIds.map { res.getString(it) }
            assertEquals("$tag 신규 7종 이름 중복 없음", 7, newNames.toSet().size)
            for (id in listOf(R.string.share_tone, R.string.tone_original, R.string.tone_cinematic, R.string.tone_mono,
                R.string.share_journal_label, R.string.share_editorial_title, R.string.share_stat_month_label,
                R.string.share_stat_streak_label, R.string.template_new)) {
                assertTrue("$tag ${res.getResourceEntryName(id)} 비어 있음", res.getString(id).isNotBlank())
            }
            val issue = res.getString(R.string.share_issue_format, 12, 2027)
            assertTrue("$tag issue=$issue", issue.contains("12") && issue.contains("2027"))
            // 영어가 아닌 언어는 신규 템플릿 이름이 영어와 달라야 한다 (번역 확인)
            if (tag != "en") {
                assertTrue("$tag 번역 확인: ${newNames.take(3)} vs ${expectedEn.values.take(7)}", newNames != expectedEn.values.take(7))
            }
        }
        // 10개 언어에서 모두 렌더러에 넘길 구조화 라벨이 번역되어 들어간다
        assertTrue(ko.getString(R.string.share_journal_label) != en.getString(R.string.share_journal_label))
        assertTrue(ko.getString(R.string.share_stat_month_label) != en.getString(R.string.share_stat_month_label))
    }

    @Test
    fun forbiddenTerms_zeroInAllLocaleStrings() {
        val forbidden = listOf("토스", "Toss", "トス", "피클", "Pickle", "remove_ads", "주환진", "박나연", "hjdandy3", "010-2532")
        val fields = R.string::class.java.declaredFields.filter { it.type == Int::class.javaPrimitiveType }
        for (tag in listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")) {
            val res = ctxFor(tag).resources
            fields.forEach { f ->
                val value = res.getString(f.getInt(null))
                for (word in forbidden) {
                    assertFalse("금지어 '$word' 발견: ${f.name} [$tag] = $value", value.contains(word, ignoreCase = true))
                }
            }
        }
    }

    @Test
    fun noInAppBilling_inManifestOrBuildConfig() {
        val manifest = java.io.File("src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml 경로 확인: ${manifest.absolutePath}", manifest.isFile)
        val manifestText = manifest.readText()
        assertFalse("매니페스트에 BILLING 없음", manifestText.contains("BILLING", ignoreCase = true))
        assertFalse("매니페스트에 vending 없음", manifestText.contains("com.android.vending"))
        assertFalse("매니페스트에 remove_ads 없음", manifestText.contains("remove_ads"))
        val gradle = java.io.File("build.gradle.kts")
        assertTrue("app/build.gradle.kts 경로 확인: ${gradle.absolutePath}", gradle.isFile)
        val gradleText = gradle.readText()
        assertFalse("billing 의존성 없음", gradleText.contains("billing", ignoreCase = true))
        assertFalse("remove_ads 없음", gradleText.contains("remove_ads"))
    }

    @Test
    fun localesConfig_listsTenSupportedLocales() {
        val parser = app.resources.getXml(R.xml.locales_config)
        val names = ArrayList<String>()
        var event = parser.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "locale") {
                val name = parser.getAttributeValue("http://schemas.android.com/apk/res/android", "name")
                if (name != null) names.add(name)
            }
            event = parser.next()
        }
        assertEquals(listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi"), names)
    }
}
