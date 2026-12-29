package com.jootaanim.myworkout

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * 광고 제거 인앱 결제 UI 테스트 (remove_ads · ₩2,900 · v1.0.4).
 * - 설정 탭의 '광고 제거' 카드·기본 가격·구매 복원 버튼
 * - 구매 즉시 배너 숨김·여백 복구·'광고 제거 완료 ✓' 배지
 * - 캐시된 구매의 재시작 유지, Play 미연결 환경에서도 크래시 0건
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BillingUiTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        WorkoutClock.todayOverride = LocalDate.of(2026, 12, 27)
        AdBannerTestOverride.reset()
        BillingManager.latestForTest?.destroy()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @After
    fun tearDown() {
        WorkoutClock.todayOverride = null
        AdBannerTestOverride.reset()
        BillingManager.latestForTest?.destroy()
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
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

    private fun openSettings() {
        compose.onNodeWithTag("tab_settings").performClick()
        compose.waitForIdle()
        scrollTo("remove_ads_card")
    }

    @Test
    fun billingEnabled_resourceDefaultIsTrue() {
        assertTrue(ctx.resources.getBoolean(R.bool.billing_enabled))
    }

    @Test
    fun settings_showsRemoveAdsCard_withDefaultPrice_andRestoreButton() {
        openSettings()
        compose.onNodeWithTag("remove_ads_card").assertIsDisplayed()
        compose.onNodeWithTag("btn_remove_ads_buy").assertIsDisplayed()
        compose.onNodeWithTag("btn_remove_ads_buy").assertTextContains("광고 제거 · ₩2,900")
        compose.onNodeWithTag("btn_remove_ads_restore").assertIsDisplayed()
        compose.onNodeWithTag("btn_remove_ads_restore").assertTextContains("구매 복원")
        assertTrue(
            "구매 전에는 완료 배지가 없다",
            compose.onAllNodesWithTag("remove_ads_badge").fetchSemanticsNodes().isEmpty(),
        )
        assertFalse(AdFreeStore.isAdFree(ctx))
    }

    @Test
    fun connectedBilling_showsLiveFormattedPriceFromPlay() {
        openSettings()
        val mgr = BillingManager.latestForTest
        assertNotNull(mgr)
        mgr!!.simulateConnectedForTest("\$1.99")
        compose.waitForIdle()
        compose.onNodeWithTag("btn_remove_ads_buy").assertTextContains("광고 제거 · \$1.99")
        compose.onNodeWithTag("remove_ads_status").assertTextContains("Google Play 스토어에 연결됐어요.")
    }

    @Test
    fun simulatedPurchase_immediatelyHidesBanner_restoresSpace_andShowsDoneBadge() {
        // 배너가 로드된 상태를 흉내 낸다.
        AdBannerTestOverride.forceLoaded = true
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()

        val contentBefore = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        val slotBefore = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        val bar = compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot()
        val slotHeight = slotBefore.bottom - slotBefore.top
        assertTrue("구매 전에는 배너 슬롯이 배너 높이(60dp)만큼 차지: $slotHeight", slotHeight.value >= 60f)

        val mgr = BillingManager.latestForTest
        assertNotNull(mgr)
        mgr!!.simulatePurchasesUpdatedForTest(billingResult(), listOf(testPurchase(token = "tok-ui-1")))
        compose.waitForIdle()

        // 구매 즉시: 캐시 저장, 배너 숨김, 슬롯 높이 0(여백 복구), 재로드 차단.
        assertTrue("구매 토큰이 기기에 캐시된다", AdFreeStore.isAdFree(ctx))
        assertEquals("tok-ui-1", AdFreeStore.purchaseToken(ctx))
        val slotAfter = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        assertEquals("배너 슬롯 높이 0으로 복구", 0f, (slotAfter.bottom - slotAfter.top).value, 0.5f)
        assertTrue(
            "배너 구분선도 사라진다",
            compose.onAllNodesWithTag("banner_top_line").fetchSemanticsNodes().isEmpty(),
        )
        val contentAfter = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        assertTrue("본문이 배너 위에서 끝난다", contentAfter.bottom.value <= slotAfter.top.value + 0.5f)
        assertTrue("배너 슬롯이 탭바 위에서 끝난다", slotAfter.bottom.value <= bar.top.value + 0.5f)
        assertEquals(
            "배너가 차지한 높이만큼 본문 여백이 되살아난다",
            (contentBefore.bottom - contentBefore.top).value + slotHeight.value,
            (contentAfter.bottom - contentAfter.top).value,
            1f,
        )

        // 설정 탭: '광고 제거 완료 ✓' 배지 + 구매 버튼 숨김 + 완료 문구.
        openSettings()
        compose.onNodeWithTag("remove_ads_badge").assertIsDisplayed()
        compose.onNodeWithText("광고 제거 완료 ✓").assertIsDisplayed()
        compose.onNodeWithTag("btn_remove_ads_buy").assertDoesNotExist()
        compose.onNodeWithTag("remove_ads_status").assertTextContains("광고 제거가 완료됐어요.")
    }

    @Test
    fun cachedAdFree_atLaunch_hidesBannerEvenWhenAdWouldLoad_andShowsDoneBadge() {
        AdFreeStore.setAdFree(ctx, true, "tok-cached-ui")
        AdBannerTestOverride.forceLoaded = true
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()

        // Play 에 연결할 수 없는 Robolectric 환경에서도 캐시 덕분에 광고가 숨겨진다.
        val slot = compose.onNodeWithTag("banner_slot").getUnclippedBoundsInRoot()
        assertEquals("캐시된 광고 제거 — 배너 슬롯 높이 0", 0f, (slot.bottom - slot.top).value, 0.5f)
        assertTrue(
            compose.onAllNodesWithTag("banner_top_line").fetchSemanticsNodes().isEmpty(),
        )
        val content = compose.onNodeWithTag("content_host").getUnclippedBoundsInRoot()
        val bar = compose.onNodeWithTag("bottom_bar").getUnclippedBoundsInRoot()
        assertTrue("본문이 탭바 바로 위까지 이어진다", content.bottom.value <= bar.top.value + 0.5f)

        openSettings()
        compose.onNodeWithTag("remove_ads_badge").assertIsDisplayed()
        compose.onNodeWithText("광고 제거 완료 ✓").assertIsDisplayed()
        compose.onNodeWithTag("btn_remove_ads_buy").assertDoesNotExist()
        compose.onNodeWithTag("btn_remove_ads_restore").assertIsDisplayed()
        assertTrue(AdFreeStore.isAdFree(ctx))
    }

    @Test
    fun restoreButton_restoresCachedPurchase_andShowsStatus() {
        AdFreeStore.setAdFree(ctx, true, "tok-restore-ui")
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        openSettings()
        click("btn_remove_ads_restore")
        compose.onNodeWithTag("remove_ads_status").assertTextContains("기존 구매를 복원했어요.")
        compose.onNodeWithTag("remove_ads_badge").assertIsDisplayed()
    }

    @Test
    fun buyButton_inPlayLessEnvironment_showsUnavailableMessageWithoutCrash() {
        openSettings()
        click("btn_remove_ads_buy")
        compose.onNodeWithTag("remove_ads_status").assertIsDisplayed()
        compose.onNodeWithTag("remove_ads_status").assertTextContains("Google Play 스토어에 연결할 수 없어요", substring = true)
        assertFalse("Play 미연결 환경에서 구매가 완료 처리되지 않는다", AdFreeStore.isAdFree(ctx))
        compose.onNodeWithTag("remove_ads_badge").assertDoesNotExist()
    }

    @Test
    fun restoreButton_withoutPurchase_showsUnavailableMessage() {
        openSettings()
        click("btn_remove_ads_restore")
        compose.onNodeWithTag("remove_ads_status").assertTextContains("Google Play 스토어에 연결할 수 없어요", substring = true)
        assertFalse(AdFreeStore.isAdFree(ctx))
    }
}
