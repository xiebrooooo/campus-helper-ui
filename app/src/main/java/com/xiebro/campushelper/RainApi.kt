package com.xiebro.campushelper

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class RainQrStart(val token: String, val qrImage: String)

data class RainUser(val uid: String, val name: String, val phone: String = "")

data class RainResult(val ok: Boolean, val detail: String)

/** 雨课堂本地登录态：按本地账号 id 保存 Cookie + uid，不涉及云端。 */
object RainSession {
    private const val PREF = "rain_sessions"

    data class Session(val cookies: Map<String, String>, val uid: String, val name: String)

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun load(context: Context, accountId: String): Session? {
        val raw = prefs(context).getString(accountId, null) ?: return null
        return try {
            val o = JSONObject(raw)
            val c = o.optJSONObject("cookies") ?: JSONObject()
            val map = buildMap {
                c.keys().forEach { k -> put(k, c.optString(k)) }
            }
            if (map["sessionid"].isNullOrEmpty()) return null
            Session(map, o.optString("uid"), o.optString("name"))
        } catch (_: Exception) {
            null
        }
    }

    fun has(context: Context, accountId: String): Boolean = load(context, accountId) != null

    fun save(context: Context, accountId: String, session: Session) {
        val c = JSONObject()
        session.cookies.forEach { (k, v) -> c.put(k, v) }
        val o = JSONObject()
            .put("cookies", c)
            .put("uid", session.uid)
            .put("name", session.name)
        prefs(context).edit().putString(accountId, o.toString()).apply()
    }

    fun clear(context: Context, accountId: String) {
        prefs(context).edit().remove(accountId).apply()
    }
}

/**
 * 雨课堂原版协议移植（对应 course_helper 的 RCLoginApi / RCCourseApi）：
 *  1. GET  /api/v3/user/login/pre-info         获取登录二维码 token + 图片
 *  2. POST /api/v3/user/login                 微信扫码后换 Cookie
 *  3. GET  /v/course_meta/user_info            取 uid/姓名
 *  4. POST /api/v3/app/scan                    扫签到二维码拿到 lessonId
 *  5. POST /api/v3/lesson/checkin              提交签到
 */
object RainClient {
    private const val BASE = "https://www.yuketang.cn"

    private val commonHeaders = mapOf(
        "user-agent" to "Android",
        "brand" to "google Pixel 9 Pro",
        "buildnumber" to "1610",
        "xtua" to "client=app&tag=1.3.3&platform=Android",
        "systemversion" to "16",
        "incremental" to "14624737",
        "accept" to "application/json",
        "isphysicaldevice" to "true",
        "xtbz" to "ykt",
        "x-client" to "app",
    )

    private data class Resp(val code: Int, val text: String, val cookies: Map<String, String>)

    private fun request(
        method: String,
        path: String,
        body: String? = null,
        cookies: Map<String, String> = emptyMap(),
        uid: String = "",
        readTimeoutMs: Int = 15_000,
    ): Resp {
        val cookieMap = cookies.toMutableMap()
        val conn = (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = readTimeoutMs
            instanceFollowRedirects = true
            commonHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
            if (method == "POST") {
                doOutput = true
                setRequestProperty("content-type", "application/json;charset=UTF-8")
            }
            if (cookieMap.isNotEmpty()) {
                setRequestProperty("Cookie", cookieMap.entries.joinToString("; ") { "${it.key}=${it.value}" })
            }
            cookieMap["csrftoken"]?.let { setRequestProperty("x-csrftoken", it) }
            cookieMap["sessionid"]?.let { setRequestProperty("sessionid", it) }
            if (uid.isNotEmpty()) setRequestProperty("x-uid", uid)
        }
        if (body != null) {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.headerFields?.forEach { (key, values) ->
            if (key != null && key.equals("Set-Cookie", true)) {
                values.forEach { raw ->
                    val nv = raw.substringBefore(';')
                    val i = nv.indexOf('=')
                    if (i > 0) cookieMap[nv.substring(0, i).trim()] = nv.substring(i + 1).trim()
                }
            }
        }
        conn.disconnect()
        return Resp(code, text, cookieMap)
    }

    private fun json(text: String): JSONObject? = try {
        JSONObject(text)
    } catch (_: Exception) {
        null
    }

    fun startQrLogin(): RainQrStart? {
        val r = request("GET", "/api/v3/user/login/pre-info")
        val j = json(r.text) ?: return null
        if (j.optInt("code", -1) != 0) return null
        val d = j.optJSONObject("data") ?: return null
        val token = d.optString("token")
        var image = d.optString("qrImage")
        if (image.startsWith("/")) image = BASE + image
        if (token.isEmpty()) return null
        return RainQrStart(token, image)
    }

    /** 轮询二维码登录；扫码成功返回用户信息和最新 Cookie，超时返回 null */
    fun pollQrLogin(token: String, oldCookies: Map<String, String> = emptyMap()): Pair<RainUser, Map<String, String>>? {
        val body = JSONObject().put("token", token).toString()
        val r = request("POST", "/api/v3/user/login", body, oldCookies, readTimeoutMs = 35_000)
        val j = json(r.text) ?: return null
        if (j.optInt("code", -1) != 0) return null
        if (r.cookies["sessionid"].isNullOrEmpty()) return null
        val user = fetchUser(r.cookies)
        if (user.uid.isEmpty() && user.name.isEmpty()) return null
        return user to r.cookies
    }

    private fun fetchUser(cookies: Map<String, String>): RainUser {
        val r = request("GET", "/v/course_meta/user_info", cookies = cookies)
        val j = json(r.text)
        val profile = j?.optJSONObject("data")?.optJSONObject("user_profile")
        return RainUser(
            uid = profile?.optString("user_id").orEmpty(),
            name = profile?.optString("name").orEmpty(),
            phone = profile?.optString("phone_number").orEmpty(),
        )
    }

    /** 扫描雨课堂签到二维码：/app/scan -> /lesson/checkin */
    fun scanAndCheckIn(cookies: Map<String, String>, uid: String, qrCode: String): RainResult {
        val scanBody = JSONObject().put("url", qrCode).toString()
        val scan = request("POST", "/api/v3/app/scan", scanBody, cookies, uid)
        val scanJson = json(scan.text)
        val scanCode = scanJson?.optInt("code", -1) ?: -1
        if (scanCode != 0) {
            val msg = scanJson?.optString("msg").orEmpty().ifEmpty { "扫码失败（HTTP ${scan.code}）" }
            return RainResult(false, msg)
        }
        val lessonId = scanJson?.optJSONObject("data")?.optString("value").orEmpty()
        if (lessonId.isEmpty()) return RainResult(false, "扫码成功但没有拿到 lessonId")

        val checkBody = JSONObject()
            .put("source", 21)
            .put("lessonId", lessonId)
            .put("joinIfNotIn", true)
            .toString()
        val check = request("POST", "/api/v3/lesson/checkin", checkBody, scan.cookies, uid)
        val checkJson = json(check.text)
        val code = checkJson?.optInt("code", -1) ?: -1
        if (code == 0) {
            val lessonToken = checkJson?.optJSONObject("data")?.optString("lessonToken").orEmpty()
            return RainResult(true, if (lessonToken.isEmpty()) "签到成功" else "签到成功（lessonToken 已获取）")
        }
        val msg = checkJson?.optString("msg").orEmpty().ifEmpty { "签到失败（HTTP ${check.code}）" }
        return RainResult(false, msg)
    }
}
