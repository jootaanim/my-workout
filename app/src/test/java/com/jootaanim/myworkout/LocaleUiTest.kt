package com.jootaanim.myworkout

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocaleUiTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = LocalDate.of(2026, 12, 27)
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        // 규칙이 먼저 Activity 를 띄우므로 고정한 '오늘'(2026-12-27)로 다시 구성한다
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    @Config(sdk = [35], qualifiers = "en-rUS-w360dp-h640dp-xxhdpi")
    fun englishUi_showsEnglishLabelsAndDates() {
        compose.onNodeWithTag("cal_month_label").assertTextContains("2026 · December")
        compose.onNodeWithTag("month_done_days").assertTextContains("0 days done")
        compose.onNodeWithText("Calendar").assertIsDisplayed()
        compose.onNodeWithText("Graph").assertIsDisplayed()
        compose.onNodeWithText("Share Card").assertIsDisplayed()
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithText("Today").assertIsDisplayed()
        compose.onNodeWithTag("day_2026-12-27").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sheet_date_title").assertTextContains("Dec 27 (Sun)")
        compose.onNodeWithTag("btn_sheet_share").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("share_date_label").assertTextContains("Dec 27 (Sun)")
    }

    @Test
    @Config(sdk = [35], qualifiers = "ja-w360dp-h640dp-xxhdpi")
    fun japaneseUi_showsJapaneseLabelsAndDates() {
        compose.onNodeWithTag("cal_month_label").assertTextContains("2026 · 12月")
        compose.onNodeWithTag("month_done_days").assertTextContains("0日 完了")
        compose.onNodeWithText("カレンダー").assertIsDisplayed()
        compose.onNodeWithText("グラフ").assertIsDisplayed()
        compose.onNodeWithText("共有カード").assertIsDisplayed()
        compose.onNodeWithText("設定").assertIsDisplayed()
        compose.onNodeWithText("今日").assertIsDisplayed()
        compose.onNodeWithTag("day_2026-12-27").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("sheet_date_title").assertTextContains("12月27日 (日)")
    }

    @Test
    @Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
    fun koreanUi_showsKoreanLabelsAndDates() {
        compose.onNodeWithTag("cal_month_label").assertTextContains("2026 · 12월")
        compose.onNodeWithText("달력").assertIsDisplayed()
        compose.onNodeWithText("그래프").assertIsDisplayed()
        compose.onNodeWithText("인증샷").assertIsDisplayed()
        compose.onNodeWithText("설정").assertIsDisplayed()
    }
}
