package com.jootaanim.myworkout

import android.content.Context
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** v1.0.7 — 인증샷 템플릿 카드(가로 썸네일 목록) · 색감 토글 · 선택 영속 저장 UI 검증. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareTemplateUiTest {

    private val today = LocalDate.of(2026, 12, 27)

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = today
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        val data = WorkoutData(
            records = mapOf(
                today to DayRecord(today, listOf("weights", "running"), "아침 5km + 웨이트", 72.0, 18.1, 33.2),
                LocalDate.of(2026, 12, 26) to DayRecord(LocalDate.of(2026, 12, 26), listOf("running")),
            ),
            settings = WorkoutSettings(),
        )
        WorkoutStore(ctx).save(data)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun openShare() {
        compose.onNodeWithTag("tab_share").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()
    }

    private fun scrollTo(tag: String) {
        runCatching { compose.onNodeWithTag(tag).performScrollTo() }
        compose.waitForIdle()
    }

    private fun click(tag: String) {
        scrollTo(tag)
        compose.onNodeWithTag(tag).performClick()
        compose.waitForIdle()
    }

    /** 템플릿 카드는 가로 스크롤 안에 있어 세로로 먼저 내린 뒤 가로로 스크롤해 누른다. */
    private fun clickTemplate(key: String) {
        scrollTo("template_row")
        runCatching { compose.onNodeWithTag("template_$key").performScrollTo() }
        compose.waitForIdle()
        compose.onNodeWithTag("template_$key").performClick()
        compose.waitForIdle()
    }

    private fun savedSettings(): WorkoutSettings = WorkoutStore(ctx).load().settings

    @Test
    fun templateRow_showsAllTenThumbnailCards_withNewBadges() {
        openShare()
        scrollTo("template_row")
        compose.onNodeWithTag("template_row").assertIsDisplayed()
        // 기본 3종 + 신규 7종 = 10장이 모두 가로 목록에 있다
        assertEquals(10, ShareTemplate.entries.size)
        for (t in ShareTemplate.entries) {
            scrollTo("template_row")
            runCatching { compose.onNodeWithTag("template_${t.key}").performScrollTo() }
            compose.waitForIdle()
            compose.onNodeWithTag("template_${t.key}").assertIsDisplayed()
            compose.onNodeWithTag("template_${t.key}").assert(hasText(ctx.getString(t.nameRes), substring = true))
        }
        // 신규 7종에는 NEW 배지가 붙는다
        scrollTo("template_row")
        compose.onAllNodesWithText("NEW").assertCountEquals(7)
    }

    @Test
    fun selectingNewTemplate_updatesPreviewAndIsSaved() {
        openShare()
        clickTemplate("cinematic")
        assertEquals(ShareTemplate.CINEMATIC.key, savedSettings().shareTemplate)
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()

        clickTemplate("golden")
        assertEquals(ShareTemplate.GOLDEN.key, savedSettings().shareTemplate)
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()

        clickTemplate("editorial")
        assertEquals(ShareTemplate.EDITORIAL.key, savedSettings().shareTemplate)

        // 화면을 다시 만들어도(앱 재시작) 마지막 선택이 유지된다
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        openShare()
        assertEquals(ShareTemplate.EDITORIAL.key, savedSettings().shareTemplate)
        scrollTo("template_row")
        runCatching { compose.onNodeWithTag("template_editorial").performScrollTo() }
        compose.waitForIdle()
        compose.onNodeWithTag("template_editorial").assertIsDisplayed()
    }

    @Test
    fun toneSelector_changesToneAndPersists() {
        openShare()
        click("tone_cinematic")
        assertEquals(ShareTone.CINEMATIC.key, savedSettings().shareTone)
        compose.onNodeWithTag("share_preview").fetchSemanticsNode()

        click("tone_mono")
        assertEquals(ShareTone.MONO.key, savedSettings().shareTone)

        click("tone_original")
        assertEquals(ShareTone.ORIGINAL.key, savedSettings().shareTone)

        click("tone_mono")
        clickTemplate("film")
        assertEquals(ShareTone.MONO.key, savedSettings().shareTone)
        assertEquals(ShareTemplate.FILM.key, savedSettings().shareTemplate)

        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        openShare()
        val s = savedSettings()
        assertEquals(ShareTone.MONO.key, s.shareTone)
        assertEquals(ShareTemplate.FILM.key, s.shareTemplate)
        assertNotNull(compose.onNodeWithTag("share_preview").fetchSemanticsNode())
    }

    @Test
    fun existingTemplatesStillSelectable() {
        openShare()
        for (t in listOf(ShareTemplate.POLAROID, ShareTemplate.BADGE, ShareTemplate.GLASS)) {
            clickTemplate(t.key)
            assertEquals(t.key, savedSettings().shareTemplate)
            compose.onNodeWithTag("share_preview").fetchSemanticsNode()
        }
        assertTrue(ShareTemplate.entries.map { it.key }.containsAll(listOf("glass", "polaroid", "badge")))
    }
}
