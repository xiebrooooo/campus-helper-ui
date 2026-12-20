package com.xiebro.campushelper

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class Platform(val label: String, val shortLabel: String) {
    XI("i西理签到", "西理"),
    CHAOXING("学习通", "学习通"),
    RAIN("雨课堂", "雨课堂"),
}

data class Account(
    val id: String = UUID.randomUUID().toString(),
    val platform: Platform,
    val name: String,
    val number: String,
    val note: String = "",
    val enabled: Boolean = true,
    val hasTicket: Boolean = false,
)

data class SignResult(
    val account: String,
    val ok: Boolean,
    val detail: String,
    val time: Long = System.currentTimeMillis(),
    val demo: Boolean = true,
)

data class Course(
    val id: String,
    val platform: Platform,
    val title: String,
    val teacher: String,
    val room: String,
    val time: String,
    val status: String,
)

object AccountStore {
    private const val PREF = "campus_helper_local"
    private const val KEY = "accounts"

    fun load(context: Context): List<Account> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val platform = runCatching {
                        Platform.valueOf(o.optString("platform", Platform.XI.name))
                    }.getOrDefault(Platform.XI)
                    val name = o.optString("name")
                    val number = o.optString("number")
                    if (name.isBlank() && number.isBlank()) continue
                    add(
                        Account(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            platform = platform,
                            name = name,
                            number = number,
                            note = o.optString("note"),
                            enabled = o.optBoolean("enabled", true),
                            hasTicket = o.optBoolean("hasTicket", false),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, accounts: List<Account>) {
        val arr = JSONArray()
        accounts.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("platform", a.platform.name)
                    .put("name", a.name)
                    .put("number", a.number)
                    .put("note", a.note)
                    .put("enabled", a.enabled)
                    .put("hasTicket", a.hasTicket)
            )
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }
}

val demoCourses: Map<Platform, List<Course>> = mapOf(
    Platform.CHAOXING to listOf(
        Course("cx-1", Platform.CHAOXING, "高等数学（上）", "张老师", "教1-302", "周一 08:00 - 09:40", "进行中"),
        Course("cx-2", Platform.CHAOXING, "大学物理实验", "李老师", "实验楼 204", "周三 14:00 - 15:40", "未开始"),
        Course("cx-3", Platform.CHAOXING, "大学英语读写", "王老师", "文1-115", "周五 10:00 - 11:40", "未开始"),
    ),
    Platform.RAIN to listOf(
        Course("rc-1", Platform.RAIN, "数据结构与算法", "陈老师", "计1-201", "周二 10:00 - 11:40", "进行中"),
        Course("rc-2", Platform.RAIN, "计算机网络", "赵老师", "计2-305", "周四 08:00 - 09:40", "未开始"),
        Course("rc-3", Platform.RAIN, "概率论与数理统计", "刘老师", "理1-108", "周五 14:00 - 15:40", "未开始"),
    ),
    Platform.XI to emptyList(),
)
