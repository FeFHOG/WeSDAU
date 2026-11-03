package com.sdau.campuskit

import android.content.Context
import android.net.Uri
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * The power system stopped accepting anonymous calls: every `/lwwaterpower` request needs
 * `Authorization: Bearer <token>`, issued by `vxauthentication/getTokenByAuthCode`.
 *
 * A native app cannot ask WeChat for a code, so the user pastes the page link once. The returned
 * token is kept until the server rejects it; only then is the user asked again.
 */
internal class DormPowerAuthRequiredException :
    IllegalStateException("供电系统需要重新认证，请粘贴学校公众号的用电页面链接")

internal object DormPowerAuth {
    private const val TAG = "DormPowerAuth"
    private const val PREFS_NAME = "dorm_power_auth"
    private const val KEY_TOKEN = "token"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val BASE_URL = "http://gysd.sdau.edu.cn/lwwaterpower"
    private const val CLIENT_ID = "428a8310cd442757ae699df5d894f051"
    private const val CONNECT_TIMEOUT_MILLIS = 12_000
    private const val READ_TIMEOUT_MILLIS = 20_000

    private val authCodePattern = Regex("""authCode=([A-Za-z0-9_-]{8,})""")
    private val codePattern = Regex("""(?:^|[?&#])code=([A-Za-z0-9_-]{8,})""")
    private val bareCodePattern = Regex("""[A-Za-z0-9_-]{16,}""")

    @Volatile
    private var token: String? = null

    @Volatile
    private var appContext: Context? = null

    fun initialize(context: Context) {
        appContext = context.applicationContext
        token = preferences(context).getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }
    }

    fun token(): String? = token

    fun save(context: Context, value: String) {
        token = value
        preferences(context).edit()
            .putString(KEY_TOKEN, value)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    /** The server rejected the token: drop it so the expired bearer is never reused. */
    fun clear() {
        token = null
        appContext?.let { preferences(it).edit().remove(KEY_TOKEN).apply() }
    }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Accepts the whole launch link (`...&authCode=xxx#/pages/...`), a bare code, or the
     * parameters after the hash.
     */
    fun extractAuthCode(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        if (!text.contains("://") && bareCodePattern.matches(text)) return text
        val uri = runCatching { Uri.parse(text) }.getOrNull()
        if (uri != null) {
            uri.getQueryParameter("authCode")?.takeIf { it.isNotBlank() }?.let { return it }
            uri.getQueryParameter("code")?.takeIf { it.isNotBlank() }?.let { return it }
            val fragmentQuery = uri.fragment.orEmpty().substringAfter('?', "")
            queryValue(fragmentQuery, "authCode")?.let { return it }
            queryValue(fragmentQuery, "code")?.let { return it }
        }
        authCodePattern.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        codePattern.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        return null
    }

    private fun queryValue(query: String, key: String): String? {
        if (query.isEmpty()) return null
        query.split('&').forEach { pair ->
            val index = pair.indexOf('=')
            if (index > 0 && pair.substring(0, index) == key) {
                val value = pair.substring(index + 1)
                return runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
            }
        }
        return null
    }

    /** One-shot exchange: the code may already be spent, so a failure must surface to the user. */
    fun exchange(authCode: String): String {
        val url = "$BASE_URL/vxauthentication/getTokenByAuthCode?authCode=" +
            URLEncoder.encode(authCode, "UTF-8")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            useCaches = false
            setRequestProperty("clientid", CLIENT_ID)
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "WeSDAU-Android")
        }
        val text = try {
            val status = connection.responseCode
            check(status in 200..299) { "供电系统认证失败（$status）" }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
        val json = runCatching { JSONObject(text) }.getOrElse {
            Log.w(TAG, "Unexpected token response: ${text.take(120)}")
            error("供电系统认证返回格式异常")
        }
        if (json.optString("returncode") != "0") {
            error(json.optString("message").ifBlank { "供电系统认证失败" })
        }
        val accessToken = json.optJSONObject("data")?.optString("access_token").orEmpty()
        check(accessToken.isNotBlank()) { "供电系统未返回认证凭据" }
        return accessToken
    }
}