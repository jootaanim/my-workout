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
            assertTrue("목표 없음 [$tag]", res.getString(R.string.goal_none_label).isNotBlank())
            assertTrue("빈 안내 [$tag]", res.getString(R.string.goal_empty_body).isNotBlank())
        }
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
