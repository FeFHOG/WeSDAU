package com.sdau.campuskit

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject
import java.io.PrintWriter
import java.io.StringWriter
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

internal object PocketBaseTelemetry {
    private const val PREFS_NAME = "wesdau_telemetry"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_LAST_PING_DAY = "last_ping_day"
    private const val KEY_PENDING_CRASH = "pending_crash"
    private const val KEY_HEARTBEAT_RECORD_ID = "heartbeat_record_id"
    private const val ERROR_THROTTLE_MILLIS = 5L * 60L * 1000L
    private const val HEARTBEAT_INTERVAL_MILLIS = 90L * 1000L
    private const val HEARTBEAT_MIN_GAP_MILLIS = 30L * 1000L
    private const val MAX_ERRORS_PER_SESSION = 10

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "pb-telemetry").apply { isDaemon = true }
    }
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val recentErrors = ConcurrentHashMap<String, Long>()
    private val sessionErrorCount = AtomicInteger(0)
    @Volatile
    private var crashHandlerInstalled = false
    @Volatile
    private var lastHeartbeatMillis = 0L
    private var heartbeatAppContext: Context? = null
    private val heartbeatRunnable = object : Runnable {
        override fun run() {
            val ctx = heartbeatAppContext ?: return
            executor.execute { sendHeartbeat(ctx) }
            mainHandler.postDelayed(this, HEARTBEAT_INTERVAL_MILLIS)
        }
    }

    fun initialize(context: Context) {
        val appContext = context.applicationContext ?: return
        installCrashHandler(appContext)
        executor.execute {
            flushPendingCrash(appContext)
            pingDaily(appContext)
        }
    }

    fun onForeground(context: Context) {
        val appContext = context.applicationContext ?: return
        heartbeatAppContext = appContext
        mainHandler.removeCallbacks(heartbeatRunnable)
        val now = System.currentTimeMillis()
        if (now - lastHeartbeatMillis >= HEARTBEAT_MIN_GAP_MILLIS) {
            executor.execute { sendHeartbeat(appContext, force = false) }
        }
        mainHandler.postDelayed(heartbeatRunnable, HEARTBEAT_INTERVAL_MILLIS)
    }

    fun onBackground() {
        mainHandler.removeCallbacks(heartbeatRunnable)
        heartbeatAppContext = null
    }

    fun syncUserProfile(context: Context) {
        val appContext = context.applicationContext ?: return
        executor.execute { sendHeartbeat(appContext, force = true) }
    }

    private fun sendHeartbeat(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastHeartbeatMillis < HEARTBEAT_MIN_GAP_MILLIS) return
        lastHeartbeatMillis = now
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val appPrefs = context.getSharedPreferences("offline_login", Context.MODE_PRIVATE)
            val studentId = appPrefs.getString("account", "").orEmpty().trim()
            val studentName = appPrefs.getString("student_name", "").orEmpty().trim()
            val college = if (studentId.isNotBlank()) {
                appPrefs.getString("student_college", "").orEmpty().trim()
            } else {
                appPrefs.getString("public_last_college", "").orEmpty().trim()
            }
            val className = if (studentId.isNotBlank()) {
                appPrefs.getString("student_class", "").orEmpty().trim()
            } else {
                appPrefs.getString("public_last_class", "").orEmpty().trim()
            }
            val devId = deviceId(context)
            val (_, versionName) = appVersion(context)
            val payload = JSONObject().apply {
                put("device_id", devId)
                put("student_id", studentId)
                put("name", studentName)
                put("college", college)
                put("class_name", className)
                put("version_name", versionName)
                put("device_model", deviceModel())
                put("os_version", osVersion())
            }
            val cachedId = prefs.getString(KEY_HEARTBEAT_RECORD_ID, null)?.takeIf { it.isNotBlank() }
            if (cachedId != null) {
                val code = PocketBaseBackend.patchRecord(
                    collection = "online_heartbeats",
                    recordId = cachedId,
                    payload = payload,
                    queryParams = mapOf("device_id" to devId),
                )
                if (code in 200..299) return
                if (code == 404) {
                    prefs.edit().remove(KEY_HEARTBEAT_RECORD_ID).apply()
                } else {
                    return
                }
            }
            val (code, createdId) = PocketBaseBackend.createRecordReturningId("online_heartbeats", payload)
            if (code in 200..299 && !createdId.isNullOrBlank()) {
                prefs.edit().putString(KEY_HEARTBEAT_RECORD_ID, createdId).apply()
            }
        }
    }

    fun submitFeedback(
        context: Context,
        type: String,
        message: String,
        contact: String,
        onResult: (Boolean) -> Unit
    ) {
        val appContext = context.applicationContext ?: run {
            onResult(false)
            return
        }
        executor.execute {
            val ok = runCatching {
                val (versionCode, versionName) = appVersion(appContext)
                val payload = JSONObject().apply {
                    put("app_version", "$versionName ($versionCode)")
                    put("type", type.trim().take(40))
                    put("message", message.trim().take(1000))
                    put("contact", contact.trim().take(120))
                }
                PocketBaseBackend.createRecord("feedbacks", payload) in 200..299
            }.getOrDefault(false)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                onResult(ok)
            }
        }
    }

    fun reportError(context: Context, category: String, error: Throwable) {
        val appContext = context.applicationContext ?: return
        val rawMessage = error.message.orEmpty().trim()
        // Skip routine user-input validation messages to keep error logs actionable.
        if (
            rawMessage.contains("学号或密码错误") ||
            rawMessage.contains("密码错误") ||
            rawMessage.contains("账号不存在") ||
            rawMessage.startsWith("请输入")
        ) {
            return
        }
        val cleanMessage = sanitize(rawMessage.ifBlank { error.javaClass.simpleName }).take(300)
        val errorType = error.javaClass.simpleName
        val dedupeKey = "$category|$errorType|$cleanMessage"
        val now = System.currentTimeMillis()
        val previous = recentErrors[dedupeKey]
        if (previous != null && now - previous < ERROR_THROTTLE_MILLIS) return
        if (sessionErrorCount.incrementAndGet() > MAX_ERRORS_PER_SESSION) return
        recentErrors[dedupeKey] = now

        val trace = sanitize(stackTraceString(error)).take(1500)
        executor.execute {
            runCatching {
                val (versionCode, versionName) = appVersion(appContext)
                val payload = JSONObject().apply {
                    put("device_id", deviceId(appContext))
                    put("version_code", versionCode)
                    put("version_name", versionName)
                    put("os_version", osVersion())
                    put("device_model", deviceModel())
                    put("category", category)
                    put("error_type", errorType)
                    put("message", cleanMessage)
                    put("stack_trace", trace)
                }
                PocketBaseBackend.createRecord("error_reports", payload)
            }
        }
    }

    private fun pingDaily(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        if (prefs.getString(KEY_LAST_PING_DAY, "") == today) return
        runCatching {
            val (versionCode, versionName) = appVersion(context)
            val payload = JSONObject().apply {
                put("device_id", deviceId(context))
                put("active_day", today)
                put("version_code", versionCode)
                put("version_name", versionName)
                put("os_version", osVersion())
                put("device_model", deviceModel())
            }
            val code = PocketBaseBackend.createRecord("analytics_pings", payload)
            if (code in 200..299 || code == 400) {
                prefs.edit().putString(KEY_LAST_PING_DAY, today).apply()
            }
        }
    }

    private fun installCrashHandler(appContext: Context) {
        if (crashHandlerInstalled) return
        crashHandlerInstalled = true
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val (versionCode, versionName) = appVersion(appContext)
                val payload = JSONObject().apply {
                    put("device_id", deviceId(appContext))
                    put("version_code", versionCode)
                    put("version_name", versionName)
                    put("os_version", osVersion())
                    put("device_model", deviceModel())
                    put("category", "crash")
                    put("error_type", throwable.javaClass.simpleName)
                    put("message", sanitize(throwable.message ?: "Uncaught exception on ${thread.name}").take(300))
                    put("stack_trace", sanitize(stackTraceString(throwable)).take(1500))
                }
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_PENDING_CRASH, payload.toString())
                    .commit()
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun flushPendingCrash(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PENDING_CRASH, null) ?: return
        runCatching {
            val payload = JSONObject(raw)
            val code = PocketBaseBackend.createRecord("error_reports", payload)
            if (code in 200..299) {
                prefs.edit().remove(KEY_PENDING_CRASH).apply()
            }
        }
    }

    internal fun deviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    internal fun appVersionLabel(context: Context): String {
        val (code, name) = appVersion(context)
        return if (name.isBlank()) "V$code" else "V$name"
    }

    private fun appVersion(context: Context): Pair<Int, String> {
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        }.getOrNull() ?: return 0 to ""
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
        return code to info.versionName.orEmpty()
    }

    private fun osVersion(): String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

    private fun deviceModel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model".trim()
    }

    private fun stackTraceString(error: Throwable): String {
        val writer = StringWriter()
        error.printStackTrace(PrintWriter(writer))
        return writer.toString()
    }

    private fun sanitize(text: String): String {
        return text
            .replace(Regex("\\b20\\d{8}\\b"), "[ID]")
            .replace(Regex("(?i)(encoded|password|pwd)=[^&\\s]+"), "$1=***")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
