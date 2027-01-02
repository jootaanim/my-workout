package com.jootaanim.myworkout

import com.google.android.gms.ads.RequestConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * 가이드 13번 — 18세 이상 성인 광고 제외.
 *
 * - 전역 RequestConfiguration 의 최대 콘텐츠 등급이 전체이용가(G)인지 확인한다.
 * - 그 설정이 MobileAds.initialize(...) 호출 **직전에** 적용되는지 확인한다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdContentRatingRule13Test {

    private fun adBannerSource(): String {
        val f = File("src/main/java/com/jootaanim/myworkout/AdBanner.kt")
        assertTrue("AdBanner.kt 경로: ${f.absolutePath}", f.isFile)
        return f.readText()
    }

    /** 주석 줄을 뺀 실제 코드 줄 목록. */
    private fun codeLines(text: String): List<String> = text.lines().filter { line ->
        val t = line.trim()
        !(t.startsWith("//") || t.startsWith("*") || t.startsWith("/*") || t.startsWith("*/"))
    }

    @Test
    fun gRatedRequestConfiguration_limitsMaxAdContentRatingToG() {
        val config = gRatedRequestConfiguration()
        assertNotNull(config.maxAdContentRating)
        assertEquals("G", config.maxAdContentRating)
        assertEquals(RequestConfiguration.MAX_AD_CONTENT_RATING_G, config.maxAdContentRating)
        // 아동 대상 설정으로 잘못 덮지 않는다(운동 달력은 아동 전용 앱이 아니며 기본값 -1 = 미지정)
        assertTrue(
            "아동 대상 TRUE 로 설정되지 않음",
            config.tagForChildDirectedTreatment != RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE,
        )
    }

    @Test
    fun setRequestConfiguration_runsImmediatelyBeforeMobileAdsInitialize() {
        val lines = codeLines(adBannerSource())
        val initIdx = lines.indexOfFirst { it.contains("MobileAds.initialize(") }
        assertTrue("MobileAds.initialize 호출이 있어야 한다", initIdx >= 0)
        val setIdx = (initIdx - 1 downTo 0).firstOrNull { lines[it].contains("MobileAds.setRequestConfiguration(") }
        assertNotNull("MobileAds.setRequestConfiguration 호출이 initialize 앞에 있어야 한다", setIdx)
        assertEquals(
            "setRequestConfiguration 은 initialize 바로 직전 줄이어야 한다",
            initIdx - 1,
            setIdx,
        )
    }

    @Test
    fun setRequestConfiguration_usesGRatedBuilder_andOnlyAdBannerInitializesAds() {
        val text = adBannerSource()
        assertTrue(
            "MAX_AD_CONTENT_RATING_G 사용",
            text.contains("setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)"),
        )
        assertTrue(
            "setRequestConfiguration 에 G 등급 설정을 넘긴다",
            text.contains("MobileAds.setRequestConfiguration(gRatedRequestConfiguration())"),
        )
        assertFalse("성인 등급(MA) 허용 없음", text.contains("MAX_AD_CONTENT_RATING_MA"))
        assertFalse("PG 등급 허용 없음", text.contains("MAX_AD_CONTENT_RATING_PG"))

        // 앱 전체에서 광고 SDK 초기화·요청 설정은 AdBanner.kt 한 곳에서만 한다
        val mainDir = File("src/main/java/com/jootaanim/myworkout")
        val kt = mainDir.listFiles { f -> f.extension == "kt" }.orEmpty()
        assertTrue("main 소스 확인: ${mainDir.absolutePath}", kt.isNotEmpty())
        assertEquals(
            listOf("AdBanner.kt"),
            kt.filter { it.readText().contains("MobileAds.initialize(") }.map { it.name }.sorted(),
        )
        assertEquals(
            listOf("AdBanner.kt"),
            kt.filter { it.readText().contains("MobileAds.setRequestConfiguration(") }.map { it.name }.sorted(),
        )
    }
}
