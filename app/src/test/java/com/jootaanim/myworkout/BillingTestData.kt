package com.jootaanim.myworkout

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.Purchase

/** 결제 테스트용 공통 데이터 — 실제 Play 응답 JSON 형식의 Purchase 와 BillingResult 를 만든다. */

internal fun billingResult(code: Int = BillingClient.BillingResponseCode.OK): BillingResult =
    BillingResult.newBuilder()
        .setResponseCode(code)
        .setDebugMessage("test")
        .build()

internal fun testPurchase(
    productId: String = AdFreeStore.PRODUCT_ID,
    purchaseState: Int = Purchase.PurchaseState.PURCHASED,
    token: String = "tok-remove-ads-1",
    acknowledged: Boolean = false,
): Purchase {
    // Play 결제 응답 JSON 의 purchaseState 는 0=구매 완료, 4=승인 대기(PENDING) 형식이다.
    val wireState = if (purchaseState == Purchase.PurchaseState.PENDING) 4 else 0
    val json = buildString {
        append("{")
        append("\"orderId\":\"GPA.0000-0000-0000-00000\",")
        append("\"packageName\":\"com.jootaanim.myworkout\",")
        append("\"productId\":\"").append(productId).append("\",")
        append("\"purchaseTime\":1767000000000,")
        append("\"purchaseState\":").append(wireState).append(",")
        append("\"purchaseToken\":\"").append(token).append("\",")
        append("\"acknowledged\":").append(acknowledged).append(",")
        append("\"quantity\":1")
        append("}")
    }
    return Purchase(json, "test-signature")
}
