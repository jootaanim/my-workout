package com.jootaanim.myworkout

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupCodecTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun roundTrip_preservesRecordsCustomTypesAndSettings() {
        val custom = WorkoutType("c_1", "클라이밍", "🧗", 4, builtIn = false)
        val data = WorkoutData(
            records = mapOf(
                LocalDate.of(2026, 12, 25) to DayRecord(
                    LocalDate.of(2026, 12, 25),
                    listOf("pilates", "running", "c_1"),
                    "크리스마스 운동",
                    72.4, 18.2, 33.1,
                ),
                LocalDate.of(2026, 12, 26) to DayRecord(LocalDate.of(2026, 12, 26), emptyList(), "", 72.1, null, null),
            ),
            settings = WorkoutSettings(
                usePounds = true,
                alarmEnabled = true,
                alarmHour = 6,
                alarmMinute = 30,
                alarmDays = setOf(1, 3, 5),
                alarmTitle = "운동 가자",
                alarmBody = "오늘은 하체",
                customTypes = listOf(custom),
                hiddenTypeIds = setOf("pullup", "tennis"),
                shareRatio = "story",
                shareTemplate = "badge",
                shareShowDate = false,
                shareShowTypes = true,
                shareShowMemo = false,
                shareShowStats = true,
                shareShowBody = true,
            ),
        )

        val json = WorkoutJson.encode(data)
        val back = WorkoutJson.decode(json)
        assertEquals(2, back.records.size)
        val r = back.records[LocalDate.of(2026, 12, 25)]!!
        assertEquals(listOf("pilates", "running", "c_1"), r.typeIds)
        assertEquals("크리스마스 운동", r.memo)
        assertEquals(72.4, r.weightKg!!, 0.0001)
        assertEquals(18.2, r.bodyFat!!, 0.0001)
        assertEquals(33.1, r.muscleKg!!, 0.0001)
        val r2 = back.records[LocalDate.of(2026, 12, 26)]!!
        assertNull(r2.bodyFat)
        assertNull(r2.muscleKg)
        assertEquals(72.1, r2.weightKg!!, 0.0001)

        val s = back.settings
        assertTrue(s.usePounds)
        assertTrue(s.alarmEnabled)
        assertEquals(6, s.alarmHour)
        assertEquals(30, s.alarmMinute)
        assertEquals(setOf(1, 3, 5), s.alarmDays)
        assertEquals("운동 가자", s.alarmTitle)
        assertEquals("오늘은 하체", s.alarmBody)
        assertEquals(listOf(custom), s.customTypes)
        assertEquals(setOf("pullup", "tennis"), s.hiddenTypeIds)
        assertEquals("story", s.shareRatio)
        assertEquals("badge", s.shareTemplate)
        assertTrue(!s.shareShowDate)
        assertTrue(s.shareShowBody)
        assertTrue(!s.shareShowMemo)

        // 백업 파일 형식(마크 포함)으로도 그대로 읽힌다
        val backup = WorkoutJson.encodeBackup(data, 1700000000000)
        val fromBackup = WorkoutJson.decodeBackup(backup)
        assertEquals(json, WorkoutJson.encode(fromBackup))
    }

    @Test
    fun emptyDayRecord_isNotStored() {
        val data = WorkoutData(
            records = mapOf(
                LocalDate.of(2026, 12, 27) to DayRecord(LocalDate.of(2026, 12, 27)),
                LocalDate.of(2026, 12, 28) to DayRecord(LocalDate.of(2026, 12, 28), listOf("walking")),
            )
        )
        val back = WorkoutJson.decode(WorkoutJson.encode(data))
        assertEquals(1, back.records.size)
        assertNotNull(back.records[LocalDate.of(2026, 12, 28)])
    }

    @Test
    fun decodeBackup_rejectsForeignOrBrokenFiles() {
        assertThrows(BackupFormatException::class.java) { WorkoutJson.decodeBackup("not json at all") }
        assertThrows(BackupFormatException::class.java) { WorkoutJson.decodeBackup("{\"app\":\"other-app\",\"records\":[]}") }
        assertThrows(BackupFormatException::class.java) { WorkoutJson.decodeBackup("{\"records\":[]}") }
        assertThrows(BackupFormatException::class.java) { WorkoutJson.decodeBackup("{\"app\":\"simple-workout-calendar\",\"schema\":99}") }
        // 저장용 decode 는 마크 없는 예전/내부 데이터도 받아 준다
        val plain = WorkoutJson.decode("{\"records\":[{\"date\":\"2026-12-27\",\"types\":[\"running\"]}]}")
        assertEquals(listOf("running"), plain.records[LocalDate.of(2026, 12, 27)]!!.typeIds)
        // 알 수 없는 종목·빈 항목은 무시
        val weird = WorkoutJson.decode("{\"records\":[{\"date\":\"bad-date\",\"types\":[\"running\"]},{\"date\":\"2026-12-27\",\"types\":[\"a\",\"a\",\"\"]}],\"settings\":{\"alarmDays\":[1,9],\"customTypes\":[{\"id\":\"\",\"name\":\"x\"},{\"id\":\"c_2\",\"name\":\"요가\",\"emoji\":\"🧘\",\"colorIndex\":99}]}}")
        assertEquals(1, weird.records.size)
        assertEquals(listOf("a"), weird.records[LocalDate.of(2026, 12, 27)]!!.typeIds)
        assertEquals(setOf(1), weird.settings.alarmDays)
        assertEquals(1, weird.settings.customTypes.size)
        assertEquals("요가", weird.settings.customTypes[0].name)
        assertEquals(3, weird.settings.customTypes[0].colorIndex) // 99 % 8 = 3
    }

    @Test
    fun goals_roundTripAndSurviveBackup() {
        val settings = WorkoutSettings(
            goals = mapOf(
                GoalUnit.MONTH to mapOf("running" to 12, "pilates" to 8, "c_1" to 4),
                GoalUnit.QUARTER to mapOf("running" to 36),
                GoalUnit.YEAR to mapOf("running" to 150, "weights" to 120),
            ),
        )
        val data = WorkoutData(settings = settings)
        val json = WorkoutJson.encode(data)
        val back = WorkoutJson.decode(json)
        assertEquals(mapOf("running" to 12, "pilates" to 8, "c_1" to 4), back.settings.goals[GoalUnit.MONTH])
        assertEquals(mapOf("running" to 36), back.settings.goals[GoalUnit.QUARTER])
        assertEquals(mapOf("running" to 150, "weights" to 120), back.settings.goals[GoalUnit.YEAR])

        // 백업 파일로 내보냈다가 되살려도 그대로
        val fromBackup = WorkoutJson.decodeBackup(WorkoutJson.encodeBackup(data, 1700000000000))
        assertEquals(settings.goals, fromBackup.settings.goals)

        // 목표가 없으면 goals 키를 쓰지 않는다(예전 백업과 같은 형식)
        val plain = WorkoutJson.encode(WorkoutData())
        assertTrue(!plain.contains("\"goals\""))
        // 이상한 값(0·음수·상한 초과·모르는 단위)은 정리해서 읽는다
        val odd = WorkoutJson.decode("{\"settings\":{\"goals\":{\"month\":{\"running\":0,\"pilates\":-3,\"walking\":5000,\"\":4},\"week\":{\"running\":3},\"year\":{\"tennis\":2}}}}")
        assertEquals(mapOf("walking" to MAX_GOAL_COUNT), odd.settings.goals[GoalUnit.MONTH])
        assertEquals(mapOf("tennis" to 2), odd.settings.goals[GoalUnit.YEAR])
        assertTrue(!odd.settings.goals.containsKey(GoalUnit.QUARTER))
    }

    @Test
    fun storeRoundTrip_viaSharedPreferences() {
        val store = WorkoutStore(ctx)
        store.clear()
        val data = WorkoutData(
            records = mapOf(LocalDate.of(2026, 12, 27) to DayRecord(LocalDate.of(2026, 12, 27), listOf("running"), "5km", 72.4)),
            settings = WorkoutSettings(alarmEnabled = true, alarmDays = emptySet()),
        )
        store.save(data)
        val loaded = store.load()
        assertEquals(1, loaded.records.size)
        assertTrue(loaded.settings.alarmEnabled)
        assertTrue(loaded.settings.alarmDays.isEmpty())
        // 알 수 없는 문자열이 들어가도 앱은 빈 데이터로 안전하게 시작
        ctx.getSharedPreferences(WorkoutStore.PREFS_NAME, Context.MODE_PRIVATE).edit().putString(WorkoutStore.KEY_DATA, "{broken").commit()
        assertTrue(store.load().records.isEmpty())
        assertEquals(WorkoutSettings(), store.load().settings)
        store.clear()
    }
}
