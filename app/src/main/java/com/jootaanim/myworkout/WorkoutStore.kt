package com.jootaanim.myworkout

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** 백업 파일이 우리 앱 형식이 아닐 때. */
class BackupFormatException(message: String) : Exception(message)

/**
 * 기기 내부 SharedPreferences 에 JSON 문자열 하나로 저장한다.
 * 같은 JSON 이 백업/복원 파일 형식이기도 하다. 외부 서버 전송은 없다.
 */
class WorkoutStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): WorkoutData {
        val raw = prefs.getString(KEY_DATA, null) ?: return WorkoutData()
        return try {
            WorkoutJson.decode(raw)
        } catch (e: Exception) {
            WorkoutData()
        }
    }

    fun save(data: WorkoutData) {
        prefs.edit().putString(KEY_DATA, WorkoutJson.encode(data)).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_DATA).apply()
    }

    companion object {
        const val PREFS_NAME = "workout_calendar_prefs"
        const val KEY_DATA = "workout_data_v1"
    }
}

/** 기록·설정을 JSON 으로 직렬화한다(저장과 백업 파일 공용). */
object WorkoutJson {
    const val APP_MARK = "simple-workout-calendar"
    const val SCHEMA = 1

    fun encode(data: WorkoutData): String = encodeToObject(data).toString()

    fun encodeToObject(data: WorkoutData): JSONObject {
        val root = JSONObject()
        root.put("app", APP_MARK)
        root.put("schema", SCHEMA)

        val records = JSONArray()
        data.records.values.sortedBy { it.date }.forEach { r ->
            val o = JSONObject()
            o.put("date", r.date.toString())
            o.put("types", JSONArray(r.typeIds))
            if (r.memo.isNotEmpty()) o.put("memo", r.memo)
            r.weightKg?.let { o.put("weightKg", it) }
            r.bodyFat?.let { o.put("bodyFat", it) }
            r.muscleKg?.let { o.put("muscleKg", it) }
            records.put(o)
        }
        root.put("records", records)
        root.put("settings", encodeSettings(data.settings))
        return root
    }

    private fun encodeSettings(s: WorkoutSettings): JSONObject {
        val o = JSONObject()
        o.put("usePounds", s.usePounds)
        o.put("alarmEnabled", s.alarmEnabled)
        o.put("alarmHour", s.alarmHour)
        o.put("alarmMinute", s.alarmMinute)
        o.put("alarmDays", JSONArray(s.alarmDays.sorted()))
        o.put("alarmTitle", s.alarmTitle)
        o.put("alarmBody", s.alarmBody)
        val custom = JSONArray()
        s.customTypes.forEach { t ->
            val ct = JSONObject()
            ct.put("id", t.id)
            ct.put("name", t.name)
            ct.put("emoji", t.emoji)
            ct.put("colorIndex", t.colorIndex)
            custom.put(ct)
        }
        o.put("customTypes", custom)
        o.put("hiddenTypeIds", JSONArray(s.hiddenTypeIds.sorted()))
        o.put("shareRatio", s.shareRatio)
        o.put("shareTemplate", s.shareTemplate)
        o.put("shareTone", s.shareTone)
        o.put("shareShowDate", s.shareShowDate)
        o.put("shareShowTypes", s.shareShowTypes)
        o.put("shareShowMemo", s.shareShowMemo)
        o.put("shareShowStats", s.shareShowStats)
        o.put("shareShowBody", s.shareShowBody)
        o.put("timelapseRange", s.timelapseRange)
        o.put("timelapseSpeed", s.timelapseSpeed)
        o.put("timelapseRatio", s.timelapseRatio)
        o.put("timelapseShowDate", s.timelapseShowDate)
        o.put("timelapseShowDay", s.timelapseShowDay)
        o.put("timelapseShowBody", s.timelapseShowBody)
        o.put("timelapseCustomStart", s.timelapseCustomStart)
        o.put("timelapseCustomEnd", s.timelapseCustomEnd)
        val goalsObj = JSONObject()
        GoalUnit.entries.forEach { unit ->
            val unitGoals = s.goals[unit].orEmpty().filterValues { it > 0 }
            if (unitGoals.isNotEmpty()) {
                val g = JSONObject()
                unitGoals.forEach { (typeId, count) -> g.put(typeId, count) }
                goalsObj.put(unit.key, g)
            }
        }
        if (goalsObj.length() > 0) o.put("goals", goalsObj)
        return o
    }

    /** 저장용(마크 없이도 읽음)과 백업 파일용(마크 검증) 공용 디코더. */
    fun decode(raw: String, requireMark: Boolean = false): WorkoutData {
        val root = try {
            JSONObject(raw)
        } catch (e: Exception) {
            throw BackupFormatException("invalid json")
        }
        val mark = root.optString("app", "")
        if (requireMark && mark != APP_MARK) throw BackupFormatException("not a backup file")
        if (mark.isNotEmpty() && mark != APP_MARK) throw BackupFormatException("not a backup file")
        val schema = root.optInt("schema", SCHEMA)
        if (schema > SCHEMA) throw BackupFormatException("newer schema")

        val records = LinkedHashMap<LocalDate, DayRecord>()
        val arr = root.optJSONArray("records") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val date = try {
                LocalDate.parse(o.getString("date"))
            } catch (e: Exception) {
                continue
            }
            val typesArr = o.optJSONArray("types") ?: JSONArray()
            val types = ArrayList<String>()
            for (j in 0 until typesArr.length()) {
                val id = typesArr.optString(j, "")
                if (id.isNotEmpty() && id !in types) types.add(id)
            }
            val rec = DayRecord(
                date = date,
                typeIds = types,
                memo = o.optString("memo", ""),
                weightKg = optDouble(o, "weightKg"),
                bodyFat = optDouble(o, "bodyFat"),
                muscleKg = optDouble(o, "muscleKg"),
            )
            if (!rec.isEmpty) records[date] = rec
        }

        val sObj = root.optJSONObject("settings")
        val settings = if (sObj == null) WorkoutSettings() else decodeSettings(sObj)
        return WorkoutData(records, settings)
    }

    private fun decodeSettings(o: JSONObject): WorkoutSettings {
        val days = HashSet<Int>()
        o.optJSONArray("alarmDays")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.optInt(i, 0)
                if (d in 1..7) days.add(d)
            }
        }
        val custom = ArrayList<WorkoutType>()
        o.optJSONArray("customTypes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val ct = arr.optJSONObject(i) ?: continue
                val id = ct.optString("id", "")
                val name = ct.optString("name", "")
                val emoji = ct.optString("emoji", "⭐")
                if (id.isBlank() || name.isBlank()) continue
                custom.add(
                    WorkoutType(
                        id = id, name = name, emoji = emoji,
                        colorIndex = ((ct.optInt("colorIndex", 0) % COLOR_PALETTE_SIZE) + COLOR_PALETTE_SIZE) % COLOR_PALETTE_SIZE,
                        builtIn = false,
                    )
                )
            }
        }
        val hidden = HashSet<String>()
        o.optJSONArray("hiddenTypeIds")?.let { arr ->
            for (i in 0 until arr.length()) arr.optString(i, "").takeIf { it.isNotEmpty() }?.let { hidden.add(it) }
        }
        return WorkoutSettings(
            usePounds = o.optBoolean("usePounds", false),
            alarmEnabled = o.optBoolean("alarmEnabled", false),
            alarmHour = o.optInt("alarmHour", 7).coerceIn(0, 23),
            alarmMinute = o.optInt("alarmMinute", 0).coerceIn(0, 59),
            alarmDays = if (days.isEmpty() && !o.has("alarmDays")) setOf(1, 2, 3, 4, 5, 6, 7) else days,
            alarmTitle = o.optString("alarmTitle", ""),
            alarmBody = o.optString("alarmBody", ""),
            customTypes = custom,
            hiddenTypeIds = hidden,
            shareRatio = o.optString("shareRatio", ShareRatio.FEED.key),
            shareTemplate = o.optString("shareTemplate", ShareTemplate.GLASS.key),
            shareTone = ShareTone.from(o.optString("shareTone", ShareTone.ORIGINAL.key)).key,
            shareShowDate = o.optBoolean("shareShowDate", true),
            shareShowTypes = o.optBoolean("shareShowTypes", true),
            shareShowMemo = o.optBoolean("shareShowMemo", true),
            shareShowStats = o.optBoolean("shareShowStats", true),
            shareShowBody = o.optBoolean("shareShowBody", false),
            timelapseRange = TimelapseRange.from(o.optString("timelapseRange", TimelapseRange.ALL.key)).key,
            timelapseSpeed = TimelapseSpeed.from(o.optString("timelapseSpeed", TimelapseSpeed.NORMAL.key)).key,
            timelapseRatio = TimelapseRatio.from(o.optString("timelapseRatio", TimelapseRatio.SQUARE.key)).key,
            timelapseShowDate = o.optBoolean("timelapseShowDate", true),
            timelapseShowDay = o.optBoolean("timelapseShowDay", true),
            timelapseShowBody = o.optBoolean("timelapseShowBody", true),
            timelapseCustomStart = o.optString("timelapseCustomStart", ""),
            timelapseCustomEnd = o.optString("timelapseCustomEnd", ""),
            goals = decodeGoals(o.optJSONObject("goals")),
        )
    }

    private fun decodeGoals(obj: JSONObject?): Map<GoalUnit, Map<String, Int>> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<GoalUnit, Map<String, Int>>()
        GoalUnit.entries.forEach { unit ->
            val g = obj.optJSONObject(unit.key) ?: return@forEach
            val map = LinkedHashMap<String, Int>()
            val keys = g.keys()
            while (keys.hasNext()) {
                val typeId = keys.next()
                val count = g.optInt(typeId, 0)
                if (typeId.isNotBlank() && count > 0) map[typeId] = count.coerceAtMost(MAX_GOAL_COUNT)
            }
            if (map.isNotEmpty()) out[unit] = map
        }
        return out
    }

    private fun optDouble(o: JSONObject, key: String): Double? {
        if (!o.has(key) || o.isNull(key)) return null
        val v = o.optDouble(key, Double.NaN)
        return if (v.isNaN()) null else v
    }

    /** 백업 파일(내보내기) 문자열. */
    fun encodeBackup(data: WorkoutData, exportedAtMillis: Long): String {
        val root = encodeToObject(data)
        root.put("exportedAt", exportedAtMillis)
        return root.toString(2)
    }

    /** 백업 파일 가져오기. 우리 앱 백업이 아니면 BackupFormatException. */
    fun decodeBackup(raw: String): WorkoutData = decode(raw, requireMark = true)
}
