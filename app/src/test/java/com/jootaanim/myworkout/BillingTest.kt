package com.jootaanim.myworkout

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.Purchase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 인앱 결제(광고 제거 remove_ads · ₩2,900) 단위 테스트 (v1.0.4).
 * Robolectric 환경에서는 Play 스토어가 없으므로 BillingClient 를 호출하지 않고,
 * AdFreeStore 캐시·BillingManager 상태 전이·테스트 훅 경로를 검증한다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BillingTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val states = mutableListOf<BillingManager.State>()
    private var manager: BillingManager? = null

    @Before
    fun setUp() {
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        BillingManager.latestForTest?.destroy()
        BillingManager.latestForTest = null
        states.clear()
    }

    @After
    fun tearDown() {
        manager?.destroy()
        manager = null
        ctx.getSharedPreferences("billing_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun newManager(): BillingManager =
        BillingManager(ctx, object : BillingManager.Listener {
            override fun onBillingStateChanged(state: BillingManager.State) {
                states.add(state)
            }
        }).also { manager = it }

    @Test
    fun productId_andDefaultPrice_matchPlayConsoleItem() {
        assertEquals("remove_ads", AdFreeStore.PRODUCT_ID)
        assertEquals("₩2,900", AdFreeStore.DEFAULT_PRICE)
    }

    @Test
    fun adFreeStore_defaultsFalse_andPersistsPurchaseToken() {
        assertFalse(AdFreeStore.isAdFree(ctx))
        assertNull(AdFreeStore.purchaseToken(ctx))

        AdFreeStore.setAdFree(ctx, true, "tok-persist-1")
        assertTrue(AdFreeStore.isAdFree(ctx))
        assertEquals("tok-persist-1", AdFreeStore.purchaseToken(ctx))

        // 새 매니저(재시작)도 캐시를 그대로 읽는다.
        val fresh = newManager()
        assertTrue("캐시된 광고 제거 상태로 시작", fresh.state.adFree)
        assertEquals(AdFreeStore.DEFAULT_PRICE, fresh.state.priceText)

        AdFreeStore.setAdFree(ctx, false)
        assertFalse(AdFreeStore.isAdFree(ctx))
        assertNull("환불·취소 시 구매 토큰 제거", AdFreeStore.purchaseToken(ctx))
    }

    @Test
    fun manager_robolectricEnv_startDoesNotCrash_andReportsUnavailable() {
        val m = newManager()
        assertEquals(BillingManager.Status.IDLE, m.state.status)
        assertEquals("₩2,900", m.state.priceText)

        m.start()
        assertEquals(BillingManager.Status.UNAVAILABLE, m.state.status)
        assertFalse(m.state.connected)
        assertFalse(m.state.adFree)
        assertTrue(states.isNotEmpty())

        // Play 미연결 환경에서 복귀·복원·파괴 호출이 모두 크래시 없이 끝난다.
        m.onResume()
        m.restore()
        assertEquals(BillingManager.Status.UNAVAILABLE, m.state.status)
        m.destroy()
        manager = null
    }

    @Test
    fun manager_restore_usesCachedPurchase_whenPlayUnavailable() {
        AdFreeStore.setAdFree(ctx, true, "tok-cached")
        val m = newManager()
        assertTrue(m.state.adFree)
        m.start()
        m.restore()
        assertEquals(BillingManager.Status.RESTORED, m.state.status)
        assertTrue(m.state.adFree)
    }

    @Test
    fun manager_simulatedPurchase_setsAdFree_andCachesToken() {
        val m = newManager()
        m.start()
        m.simulatePurchasesUpdatedForTest(billingResult(), listOf(testPurchase(token = "tok-purchased")))
        assertEquals(BillingManager.Status.PURCHASED, m.state.status)
        assertTrue(m.state.adFree)
        assertTrue(AdFreeStore.isAdFree(ctx))
        assertEquals("tok-purchased", AdFreeStore.purchaseToken(ctx))
        assertTrue(states.any { it.status == BillingManager.Status.PURCHASED && it.adFree })
    }

    @Test
    fun manager_simulatedPending_doesNotRemoveAds() {
        val m = newManager()
        m.start()
        m.simulatePurchasesUpdatedForTest(
            billingResult(),
            listOf(testPurchase(purchaseState = Purchase.PurchaseState.PENDING, token = "tok-pending")),
        )
        assertEquals(BillingManager.Status.PENDING, m.state.status)
        assertFalse(m.state.adFree)
        assertFalse(AdFreeStore.isAdFree(ctx))
    }

    @Test
    fun manager_userCanceled_andError_setStatusWithoutAdFree() {
        val m = newManager()
        m.start()
        m.simulatePurchasesUpdatedForTest(billingResult(BillingClient.BillingResponseCode.USER_CANCELED), emptyList())
        assertEquals(BillingManager.Status.CANCELED, m.state.status)
        assertFalse(m.state.adFree)

        m.simulatePurchasesUpdatedForTest(billingResult(BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE), emptyList())
        assertEquals(BillingManager.Status.FAILED, m.state.status)
        assertFalse(m.state.adFree)
    }

    @Test
    fun manager_otherProductPurchase_isIgnored() {
        val m = newManager()
        m.start()
        m.simulatePurchasesUpdatedForTest(billingResult(), listOf(testPurchase(productId = "other_item")))
        assertEquals(BillingManager.Status.FAILED, m.state.status)
        assertFalse(m.state.adFree)
        assertFalse(AdFreeStore.isAdFree(ctx))
    }

    @Test
    fun manager_priceText_usesLiveFormattedPriceFromPlay() {
        val m = newManager()
        m.start()
        m.simulateProductPriceForTest("$1.99")
        assertEquals("$1.99", m.state.priceText)
        assertTrue(m.state.productReady)

        m.simulateConnectedForTest("₩2,900")
        assertEquals(BillingManager.Status.CONNECTED, m.state.status)
        assertEquals("₩2,900", m.state.priceText)
    }

    @Test
    fun manager_queryPurchases_withOwnedProduct_restoresAdFree() {
        val m = newManager()
        m.start()
        m.simulatePurchaseQueryForTest(billingResult(), listOf(testPurchase(token = "tok-restore")), manual = true)
        assertEquals(BillingManager.Status.RESTORED, m.state.status)
        assertTrue(m.state.adFree)
        assertEquals("tok-restore", AdFreeStore.purchaseToken(ctx))
    }

    @Test
    fun manager_queryPurchases_withEmptyList_afterRefundShowsAdsAgain() {
        AdFreeStore.setAdFree(ctx, true, "tok-old")
        val m = newManager()
        m.start()
        assertTrue(m.state.adFree)

        m.simulatePurchaseQueryForTest(billingResult(), emptyList(), manual = true)
        assertFalse("환불·취소 확인 시 광고 제거 해제", m.state.adFree)
        assertFalse(AdFreeStore.isAdFree(ctx))
        assertEquals(BillingManager.Status.RESTORE_EMPTY, m.state.status)
    }

    @Test
    fun manager_restoreWithoutCache_inTestEnv_reportsUnavailable() {
        val m = newManager()
        m.restore()
        assertEquals(BillingManager.Status.UNAVAILABLE, m.state.status)
        assertFalse(m.state.adFree)
    }

    @Test
    fun purchaseJson_parsesProductIdStateAndToken() {
        val p = testPurchase(token = "tok-parse")
        assertTrue(p.products.contains("remove_ads"))
        assertEquals(Purchase.PurchaseState.PURCHASED, p.purchaseState)
        assertEquals("tok-parse", p.purchaseToken)
        assertFalse(p.isAcknowledged)
    }

    @Test
    fun latestForTest_tracksCreatedManager_andClearsOnDestroy() {
        val m = newManager()
        assertTrue(BillingManager.latestForTest === m)
        assertNotNull(BillingManager.latestForTest)
        m.destroy()
        manager = null
        assertNull(BillingManager.latestForTest)
    }
}
