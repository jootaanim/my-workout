package com.jootaanim.myworkout

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

/**
 * 가이드 14번 — 설정 탭 최상단 '앱 공유하기' · '개발자의 다른 앱 보기'.
 *
 * - 두 버튼이 설정 탭의 가장 위(운동 알람 카드보다 위)에 표시된다.
 * - 앱 공유하기: ACTION_SEND(text/plain) 시스템 공유 시트 + 앱 이름·소개·Play 스토어 링크.
 * - 개발자의 다른 앱 보기: ACTION_VIEW 로 https://jootaanim.github.io/ 열기.
 * - 처리할 앱이 없을 때(ActivityNotFoundException) 앱이 죽지 않는다.
 * - 10개 언어 문자열이 모두 채워져 있고 금지어가 없다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppShareRule14Test {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = LocalDate.of(2026, 12, 27)
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun openSettings() {
        compose.onNodeWithTag("tab_settings").performClick()
        compose.waitForIdle()
    }

    private fun scrollTo(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.waitForIdle()
    }

    private fun ctxFor(tag: String): Context {
        val locale = when (tag) {
            "zh-TW" -> Locale.forLanguageTag("zh-TW")
            "pt-BR" -> Locale.forLanguageTag("pt-BR")
            "id" -> Locale("in", "ID") // Android 리소스 qualifier values-in
            else -> Locale(tag)
        }
        val config = Configuration(ctx.resources.configuration).apply { setLocale(locale) }
        return ctx.createConfigurationContext(config)
    }

    @Test
    fun settingsTab_shareAndDeveloperApps_areAtTheVeryTop() {
        openSettings()
        // 설정 탭 첫 화면에서 스크롤 없이 두 버튼이 보인다.
        compose.onNodeWithTag("btn_share_app").assertIsDisplayed()
        compose.onNodeWithTag("btn_developer_apps").assertIsDisplayed()
        compose.onNodeWithText("앱 공유하기").assertIsDisplayed()
        compose.onNodeWithText("개발자의 다른 앱 보기").assertIsDisplayed()

        // 스크롤 전 레이아웃 좌표 기준으로, 두 버튼 카드가 설정 제목 아래 · 운동 알람 카드 위에 있다.
        val title = compose.onNodeWithTag("settings_title").getUnclippedBoundsInRoot()
        val share = compose.onNodeWithTag("btn_share_app").getUnclippedBoundsInRoot()
        val dev = compose.onNodeWithTag("btn_developer_apps").getUnclippedBoundsInRoot()
        val alarm = compose.onNodeWithTag("alarm_switch").getUnclippedBoundsInRoot()
        assertTrue("앱 공유하기가 설정 제목 아래: title=${title.bottom}, share=${share.top}", share.top.value >= title.bottom.value - 0.5f)
        assertTrue("앱 공유하기가 개발자 앱 보기보다 위: share=${share.top}, dev=${dev.top}", share.top < dev.top)
        assertTrue("개발자 앱 보기가 운동 알람 스위치보다 위: dev=${dev.bottom}, alarm=${alarm.top}", dev.bottom <= alarm.top)
    }

    @Test
    fun shareButton_opensSystemShareSheet_withAppInfoAndPlayStoreLink() {
        openSettings()
        compose.onNodeWithTag("btn_share_app").performClick()
        compose.waitForIdle()

        val started = shadowOf(compose.activity).nextStartedActivity
        assertNotNull("공유 시트 인텐트가 시작되지 않음", started)
        assertEquals(Intent.ACTION_CHOOSER, started!!.action)
        @Suppress("DEPRECATION")
        val send = started.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull("공유 시트 안에 ACTION_SEND 가 없음", send)
        assertEquals(Intent.ACTION_SEND, send!!.action)
        assertEquals("text/plain", send.type)
        assertEquals("초간단운동달력", send.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = send.getStringExtra(Intent.EXTRA_TEXT)
        assertNotNull(text)
        assertTrue("앱 이름 포함: $text", text!!.contains("초간단운동달력"))
        assertTrue("간단 소개 포함: $text", text.contains("간단하고 깔끔한 운동 기록 달력"))
        assertTrue("Play 스토어 링크 포함: $text", text.contains("https://play.google.com/store/apps/details?id=com.jootaanim.myworkout"))
    }

    @Test
    fun developerAppsButton_opensDeveloperPage() {
        openSettings()
        scrollTo("btn_developer_apps")
        compose.onNodeWithTag("btn_developer_apps").performClick()
        compose.waitForIdle()

        val started = shadowOf(compose.activity).nextStartedActivity
        assertNotNull("개발자 페이지 인텐트가 시작되지 않음", started)
        assertEquals(Intent.ACTION_VIEW, started!!.action)
        assertEquals(Uri.parse("https://jootaanim.github.io/"), started.data)
        assertEquals("https://jootaanim.github.io/", started.dataString)
    }

    @Test
    fun intentBuilders_useExactUrlsAndPayload() {
        val send = AppShare.shareAppIntent(ctx)
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals("초간단운동달력", send.getStringExtra(Intent.EXTRA_SUBJECT))
        val text = send.getStringExtra(Intent.EXTRA_TEXT)!!
        assertEquals(
            "초간단운동달력 — 간단하고 깔끔한 운동 기록 달력\nhttps://play.google.com/store/apps/details?id=com.jootaanim.myworkout",
            text,
        )

        val view = AppShare.developerAppsIntent()
        assertEquals(Intent.ACTION_VIEW, view.action)
        assertEquals(Uri.parse("https://jootaanim.github.io/"), view.data)
    }

    @Test
    fun launchHelpers_swallowActivityNotFound() {
        val throwing = object : ContextWrapper(ctx) {
            override fun startActivity(intent: Intent?) {
                throw ActivityNotFoundException("no activity can handle this intent")
            }
        }
        assertFalse("공유 시트 처리 앱이 없어도 예외 없이 false", AppShare.shareApp(throwing))
        assertFalse("브라우저가 없어도 예외 없이 false", AppShare.openDeveloperApps(throwing))
    }

    @Test
    fun rule14Strings_allTenLanguages_includePlayStoreLink() {
        val locales = listOf("en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi")
        val forbidden = listOf("토스", "Toss", "トス", "피클", "Pickle", "remove_ads")
        val english = ctxFor("en").resources
        for (tag in locales) {
            val res = ctxFor(tag).resources
            for (id in listOf(R.string.btn_share_app, R.string.btn_developer_apps, R.string.share_app_tagline)) {
                val value = res.getString(id)
                assertTrue("빈 문자열 ${res.getResourceEntryName(id)} [$tag]", value.isNotBlank())
                for (word in forbidden) {
                    assertFalse("금지어 '$word' [$tag]: $value", value.contains(word, ignoreCase = true))
                }
            }
            val message = AppShare.shareText(ctxFor(tag))
            assertTrue("앱 이름 [$tag]: $message", message.contains(res.getString(R.string.app_name)))
            assertTrue("소개 [$tag]: $message", message.contains(res.getString(R.string.share_app_tagline)))
            assertTrue("스토어 링크 [$tag]: $message", message.contains("https://play.google.com/store/apps/details?id=com.jootaanim.myworkout"))
            if (tag != "en") {
                assertTrue(
                    "번역 확인 [$tag]: ${res.getString(R.string.btn_share_app)}",
                    res.getString(R.string.btn_share_app) != english.getString(R.string.btn_share_app),
                )
                assertTrue(
                    "번역 확인 [$tag]: ${res.getString(R.string.btn_developer_apps)}",
                    res.getString(R.string.btn_developer_apps) != english.getString(R.string.btn_developer_apps),
                )
            }
        }
    }
}
