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
    fun noPickleBranding_inAnyLocaleString() {
        val fields = R.string::class.java.declaredFields.filter { it.type == Int::class.javaPrimitiveType }
        for (tag in listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")) {
            val res = ctxFor(tag).resources
            fields.forEach { f ->
                val id = f.getInt(null)
                val value = res.getString(id)
                val hasBrand = value.contains("Pickle", ignoreCase = true) ||
                    value.contains("피클") || value.contains("ピクル")
                assertFalse("피클 표기 남아 있음: ${f.name} [$tag] = $value", hasBrand)
            }
        }
    }

    @Test
    fun removeAdsStrings_areLocalizedForAllTenLanguages() {
        val expectedTitles = mapOf(
            "en" to "Remove ads", "ko" to "광고 제거", "ja" to "広告を削除", "zh-TW" to "移除廣告",
            "es" to "Quitar anuncios", "pt-BR" to "Remover anúncios", "de" to "Werbung entfernen",
            "fr" to "Supprimer les publicités", "id" to "Hapus iklan", "vi" to "Xóa quảng cáo",
        )
        for ((tag, expected) in expectedTitles) {
            val res = ctxFor(tag).resources
            assertEquals("remove_ads_title [$tag]", expected, res.getString(R.string.remove_ads_title))
            assertTrue("remove_ads_button 가격 자리표시자 [$tag]", res.getString(R.string.remove_ads_button).contains("%1\$s"))
            assertTrue("완료 배지 [$tag]", res.getString(R.string.remove_ads_done_badge).isNotBlank())
            assertTrue("구매 복원 [$tag]", res.getString(R.string.remove_ads_restore).isNotBlank())
            for (id in listOf(
                R.string.remove_ads_sub,
                R.string.remove_ads_play_note,
                R.string.remove_ads_status_connecting,
                R.string.remove_ads_status_connected,
                R.string.remove_ads_status_unavailable,
                R.string.remove_ads_status_product_unavailable,
                R.string.remove_ads_status_purchasing,
                R.string.remove_ads_status_pending,
                R.string.remove_ads_status_purchased,
                R.string.remove_ads_status_restored,
                R.string.remove_ads_status_restore_empty,
                R.string.remove_ads_status_canceled,
                R.string.remove_ads_status_failed,
                R.string.remove_ads_status_already_owned,
            )) {
                assertTrue("광고 제거 문구 [$tag] ${res.getResourceEntryName(id)}", res.getString(id).isNotBlank())
            }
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
