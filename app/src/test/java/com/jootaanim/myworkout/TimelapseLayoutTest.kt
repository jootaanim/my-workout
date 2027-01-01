package com.jootaanim.myworkout

import android.content.Context
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * v1.0.7 — 타임랩스 옵션의 `기간` 칩 4개와 `전환 속도` 3개가 한 줄에 나란히 놓이는지 검증.
 * 한국어·영어·독일어(긴 라벨) 360dp 폭에서 모두 확인한다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TimelapseLayoutTest {

    private val today = LocalDate.of(2026, 12, 27)

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = today
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        AdBannerTestOverride.reset()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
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

    private fun openTimelapseOptions() {
        click("tab_share")
        click("share_subtab_timelapse")
        scrollTo("timelapse_options")
        scrollTo("tl_range_row")
    }

    private fun assertOneLine(label: String, tags: List<String>, rootWidth: Dp) {
        val bounds = tags.map { tag ->
            scrollTo(tag)
            compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()
        }
        val top0 = bounds.first().top
        val bottom0 = bounds.first().bottom
        bounds.forEachIndexed { i, b ->
            assertEquals("$label ${tags[i]} 줄바꿈 없음(top)", top0.value, b.top.value, 0.6f)
            assertEquals("$label ${tags[i]} 줄바꿈 없음(bottom)", bottom0.value, b.bottom.value, 0.6f)
            val width = b.right.value - b.left.value
            assertTrue("$label ${tags[i]} 폭 ${width}dp 충분", width >= 40f)
            assertTrue("$label ${tags[i]} 오른쪽 경계 ${b.right} <= $rootWidth", b.right.value <= rootWidth.value + 1f)
            assertTrue("$label ${tags[i]} 왼쪽 경계", b.left.value >= 0f)
            if (i > 0) {
                assertTrue("$label ${tags[i]} 왼쪽→오른쪽 순서", b.left.value >= bounds[i - 1].left.value)
            }
        }
    }

    private fun verifyOneLineLabels() {
        openTimelapseOptions()
        val rootWidth = compose.onNodeWithTag("root_column").getUnclippedBoundsInRoot().right
        assertOneLine(
            "기간",
            listOf("tl_range_all", "tl_range_30", "tl_range_90", "tl_range_custom"),
            rootWidth,
        )
        val rangeBottom = compose.onNodeWithTag("tl_range_all").getUnclippedBoundsInRoot().bottom
        assertOneLine(
            "전환 속도",
            listOf("tlspeed_slow", "tlspeed_normal", "tlspeed_fast"),
            rootWidth,
        )
        val speedTop = compose.onNodeWithTag("tlspeed_slow").getUnclippedBoundsInRoot().top
        val speedBottom = compose.onNodeWithTag("tlspeed_slow").getUnclippedBoundsInRoot().bottom
        assertTrue("기간 줄 아래에 전환 속도 줄", speedTop.value > rangeBottom.value)
        // 세그먼트 컨트롤 자체도 한 줄 높이(약 40dp) 안에 들어온다
        assertTrue("전환 속도 한 줄 높이 ${speedBottom.value - speedTop.value}", speedBottom.value - speedTop.value < 52f)
    }

    @Test
    @Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
    fun korean_rangeAndSpeed_onOneLineEach_at360dp() {
        assertEquals("ko", ctx.resources.configuration.locales[0].language)
        verifyOneLineLabels()
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w360dp-h640dp-xxhdpi")
    fun english_rangeAndSpeed_onOneLineEach_at360dp() {
        assertEquals("en", ctx.resources.configuration.locales[0].language)
        verifyOneLineLabels()
    }

    @Test
    @Config(sdk = [35], qualifiers = "de-w360dp-h640dp-xxhdpi")
    fun german_rangeAndSpeed_onOneLineEach_at360dp() {
        assertEquals("de", ctx.resources.configuration.locales[0].language)
        verifyOneLineLabels()
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-w412dp-h915dp-xxhdpi")
    fun english_widePhone_onOneLineEach_at412dp() {
        verifyOneLineLabels()
    }
}
