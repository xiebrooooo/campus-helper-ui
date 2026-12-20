package com.xiebro.campushelper

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val versionName: String,
    val downloadUrl: String,
    val notes: String,
    val size: Long,
)

object UpdateManager {
    private const val REPO = "xiebrooooo/campus-helper-ui"
    private const val API_URL = "https://api.github.com/repos/$REPO/releases/latest"

    fun currentVersion(context: Context): String {
        return try {
            val pm = context.packageManager
            val info = pm.getPackageInfo(context.packageName, 0)
            info.versionName ?: "0.0.0"
        } catch (_: Exception) {
            "0.0.0"
        }
    }

    private fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").split(Regex("[.+-]"))
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }

    private fun isNewer(newVersion: String, oldVersion: String): Boolean {
        val a = parts(newVersion)
        val b = parts(oldVersion)
        val n = maxOf(a.size, b.size)
        for (i in 0 until n) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** 查询 GitHub Release；没有新版本返回 null，网络/接口失败抛异常 */
    suspend fun check(context: Context): UpdateInfo? = withContext(Dispatchers.IO) {
        val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "CampusHelper-Android")
        }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code != 200) {
            throw IllegalStateException("GitHub 返回 HTTP $code")
        }
        val json = JSONObject(text)
        val tag = json.optString("tag_name").trim()
        if (tag.isEmpty()) return@withContext null

        val assets = json.optJSONArray("assets")
        var apkUrl = ""
        var apkSize = 0L
        if (assets != null) {
            // 优先 arm64-v8a 包，其次任意 apk
            var fallback: String? = null
            var fallbackSize = 0L
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                val url = a.optString("browser_download_url")
                if (!name.endsWith(".apk") || url.isEmpty()) continue
                if (name.contains("arm64", ignoreCase = true)) {
                    apkUrl = url
                    apkSize = a.optLong("size")
                    break
                }
                if (fallback == null) {
                    fallback = url
                    fallbackSize = a.optLong("size")
                }
            }
            if (apkUrl.isEmpty() && fallback != null) {
                apkUrl = fallback
                apkSize = fallbackSize
            }
        }
        if (apkUrl.isEmpty()) return@withContext null
        if (!isNewer(tag, currentVersion(context))) return@withContext null
        UpdateInfo(
            versionName = tag.removePrefix("v"),
            downloadUrl = apkUrl,
            notes = json.optString("body").trim(),
            size = apkSize,
        )
    }

    suspend fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (Long, Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "update")
        dir.mkdirs()
        val outFile = File(dir, "campus-helper-${info.versionName}.apk")
        if (outFile.exists()) outFile.delete()

        val conn = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "CampusHelper-Android")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            conn.disconnect()
            throw IllegalStateException("下载失败 HTTP $code")
        }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.size
        var received = 0L
        conn.inputStream.use { input ->
            outFile.outputStream().use { output ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    received += n
                    onProgress(received, total)
                }
            }
        }
        conn.disconnect()
        if (!outFile.exists() || outFile.length() <= 0L) {
            throw IllegalStateException("安装包下载失败")
        }
        outFile
    }

    fun canInstall(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun openInstallSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .setData(Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apk,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }
}
