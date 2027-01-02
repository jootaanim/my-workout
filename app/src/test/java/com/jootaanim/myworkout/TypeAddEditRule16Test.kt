package com.jootaanim.myworkout

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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

/**
 * v1.0.10 — 날짜 바텀시트의 `+ 추가` 칩(인라인 종목 추가·자동 선택)과 `편집` 버튼(설정 > 운동 종목 관리 이동),
 * 그리고 가이드 16번(설정 화면의 불필요한 회색 설명 문구 제거).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "ko-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TypeAddEditRule16Test {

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

    private fun seed(data: WorkoutData) {
        WorkoutStore(ctx).save(data)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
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

    private fun openSheet() {
        click("day_2026-12-27")
        compose.onNodeWithTag("date_sheet").assertIsDisplayed()
    }

    @Test
    fun dateSheet_hasEditButtonInHeader_andAddChipRightAfterLastType() {
        val hidden = WorkoutType("c_1", "숨참기", "🏹", 5, builtIn = false)
        seed(WorkoutData(settings = WorkoutSettings(customTypes = listOf(hidden))))
        openSheet()

        // 운동 종목 제목 줄 오른쪽에 작은 `편집` 글자 버튼
        compose.onNodeWithTag("btn_sheet_edit_types").assertIsDisplayed()
        compose.onNodeWithText("편집").assertIsDisplayed()
        compose.onNodeWithText("운동 종목").assertIsDisplayed()

        // 마지막 종목(숨참기) 바로 다음에 `+ 추가` 칩
        scrollTo("chip_add_type")
        compose.onNodeWithTag("chip_add_type").assertIsDisplayed()
        compose.onNodeWithText("+ 추가").assertIsDisplayed()
        val lastChip = compose.onNodeWithTag("chip_c_1").getUnclippedBoundsInRoot()
        val addChip = compose.onNodeWithTag("chip_add_type").getUnclippedBoundsInRoot()
        val edit = compose.onNodeWithTag("btn_sheet_edit_types").getUnclippedBoundsInRoot()
        val firstChip = compose.onNodeWithTag("chip_pullup").getUnclippedBoundsInRoot()
        // 편집 버튼은 제목 줄(첫 종목 칩 위)에, 오른쪽 절반에 있다
        assertTrue("편집 버튼이 종목 칩 위에 있다: edit=${edit.bottom}, chip=${firstChip.top}", edit.bottom.value <= firstChip.top.value + 0.5f)
        assertTrue("편집 버튼이 오른쪽에 있다", edit.left.value > 180f)
        // + 추가 칩은 마지막 종목 칩보다 뒤(아래 줄이거나 같은 줄 오른쪽)에 있다
        val afterLast = addChip.top.value > lastChip.top.value + 0.5f ||
            (kotlin.math.abs(addChip.top.value - lastChip.top.value) <= 0.5f && addChip.left.value >= lastChip.right.value - 0.5f)
        assertTrue("+ 추가 칩이 마지막 종목(숨참기) 뒤에 있다: last=$lastChip, add=$addChip", afterLast)
        // 기존 종목 칩 9종 + 커스텀 1종 + 추가 칩 모두 그대로
        (DEFAULT_TYPE_IDS + "c_1").forEach { id ->
            compose.onAllNodesWithTag("chip_$id").assertCountEquals(1)
        }
    }

    @Test
    fun addTypeFromDateSheet_persistsSelectsForDate_andKeepsTypedInputs() {
        openSheet()
        // 기록하던 값을 먼저 입력해 둔다
        click("chip_running")
        compose.onNodeWithTag("memo_input").performTextInput("아침 5km")
        compose.onNodeWithTag("weight_input").performTextInput("72.4")
        compose.onNodeWithTag("bodyfat_input").performTextInput("18.2")
        compose.onNodeWithTag("muscle_input").performTextInput("33.1")

        // + 추가 → 인라인 다이얼로그가 날짜 시트 위에 뜬다 (시트는 그대로 유지)
        click("chip_add_type")
        compose.onNodeWithTag("add_type_dialog").assertIsDisplayed()
        compose.onAllNodesWithTag("date_sheet").assertCountEquals(1)

        // 이름 없이 추가하면 오류
        click("btn_add_type_confirm")
        compose.onNodeWithTag("add_type_error").assertIsDisplayed()

        // 이름 + 이모지(🏹 = 27번) + 색상 선택 후 추가
        compose.onNodeWithTag("add_type_name").performTextInput("숨참기")
        click("emoji_option_27")
        click("color_chip_5")
        click("btn_add_type_confirm")
        compose.waitForIdle()

        // 다이얼로그만 닫히고 날짜 시트는 그대로 — 입력해 둔 값이 남아 있다
        compose.onAllNodesWithTag("add_type_dialog").assertCountEquals(0)
        compose.onNodeWithTag("date_sheet").assertIsDisplayed()
        compose.onNodeWithTag("memo_input").assertTextContains("아침 5km")
        compose.onNodeWithTag("weight_input").assertTextContains("72.4")
        compose.onNodeWithTag("bodyfat_input").assertTextContains("18.2")
        compose.onNodeWithTag("muscle_input").assertTextContains("33.1")

        // 공용 운동 종목 목록(설정에 저장)에 커스텀 종목이 추가됐다
        val saved = WorkoutStore(ctx).load().settings
        assertEquals(1, saved.customTypes.size)
        val created = saved.customTypes[0]
        assertEquals("숨참기", created.name)
        assertEquals("🏹", created.emoji)
        assertEquals(5, created.colorIndex)
        assertTrue(!created.builtIn)

        // 날짜 시트 맨 끝에 새 칩이 생겨 자동 선택된 상태로 저장된다
        scrollTo("chip_${created.id}")
        compose.onNodeWithTag("chip_${created.id}").assertIsDisplayed()
        click("btn_save")
        compose.waitForIdle()

        val record = WorkoutStore(ctx).load().records[today]
        assertNotNull(record)
        assertEquals(listOf("running", created.id), record!!.typeIds)
        assertEquals("아침 5km", record.memo)
        assertEquals(72.4, record.weightKg!!, 0.001)
        assertEquals(18.2, record.bodyFat!!, 0.001)
        assertEquals(33.1, record.muscleKg!!, 0.001)
        // 달력 요약 카드에도 새 종목이 1회로 보인다
        compose.onNodeWithTag("summary_${created.id}").assertExists()
        compose.onNodeWithTag("summary_running").assertExists()
        compose.onNodeWithTag("month_done_days").assertTextContains("1일 완료")
    }

    @Test
    fun addTypeDialog_cancel_leavesSheetAndInputsUntouched() {
        openSheet()
        compose.onNodeWithTag("memo_input").performTextInput("저녁 산책")
        click("chip_add_type")
        compose.onNodeWithTag("add_type_dialog").assertIsDisplayed()
        click("btn_add_type_cancel")
        compose.waitForIdle()
        compose.onAllNodesWithTag("add_type_dialog").assertCountEquals(0)
        compose.onNodeWithTag("date_sheet").assertIsDisplayed()
        compose.onNodeWithTag("memo_input").assertTextContains("저녁 산책")
        assertTrue(WorkoutStore(ctx).load().settings.customTypes.isEmpty())
    }

    @Test
    fun editButtonInDateSheet_opensSettingsAtWorkoutTypeManagement() {
        seed(WorkoutData(settings = WorkoutSettings(customTypes = listOf(WorkoutType("c_1", "숨참기", "🏹", 5, builtIn = false)))))
        openSheet()
        click("btn_sheet_edit_types")
        compose.waitForIdle()

        // 날짜 시트는 닫히고 설정 탭으로 이동
        compose.onAllNodesWithTag("date_sheet").assertCountEquals(0)
        compose.onNodeWithTag("settings_screen").assertIsDisplayed()
        compose.onNodeWithTag("tab_settings").assertIsDisplayed()
        // 스크롤하지 않아도 `운동 종목 관리` 카드가 보이도록 자동 스크롤됐다
        compose.onNodeWithText("운동 종목 관리").assertIsDisplayed()
        compose.onNodeWithTag("type_row_pullup").assertIsDisplayed()
        compose.onNodeWithTag("type_row_c_1").assertExists()
        compose.onNodeWithTag("btn_add_type").assertExists()
        // 맨 위 앱 공유 카드는 화면 밖으로 밀려 있다
        compose.onNodeWithTag("btn_share_app").assertIsNotDisplayed()

        // 여기서 바로 종목 추가 다이얼로그로 이어진다
        click("btn_add_type")
        compose.onNodeWithTag("add_type_dialog").assertIsDisplayed()
    }

    @Test
    fun rule16_settings_conciseNoRedundantSubtitles_keepsHelpfulNotices() {
        click("tab_settings")
        compose.onNodeWithTag("settings_screen").assertIsDisplayed()
        // 자기 설명적인 항목의 회색 부제는 더 이상 표시하지 않는다
        compose.onAllNodesWithText("정한 요일과 시간에 운동 알림을 보내 드려요").assertCountEquals(0)
        compose.onAllNodesWithText("기본 종목을 지우거나 나만의 종목을 추가할 수 있어요").assertCountEquals(0)
        compose.onAllNodesWithText("몸무게·근력량 표시 단위").assertCountEquals(0)
        // 항목 자체는 그대로 남아 있다
        compose.onNodeWithText("운동 알람").assertExists()
        compose.onNodeWithText("운동 종목 관리").assertExists()
        compose.onNodeWithText("단위").assertExists()
        compose.onNodeWithTag("btn_share_app").assertIsDisplayed()
        compose.onNodeWithTag("btn_developer_apps").assertIsDisplayed()
        // 꼭 필요한 안내(기기 내 저장·광고 고지)는 유지
        compose.onNodeWithTag("local_only_notice").assertExists()
        compose.onNodeWithTag("admob_notice").assertExists()
    }
}
