package com.sdau.campuskit

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.ProtocolException
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

internal object PocketBaseBackend {
    const val BASE_URL = "http://129.225.141.137"

    fun fetchRecords(
        collection: String,
        filter: String? = null,
        sort: String? = null,
        perPage: Int = 50,
        connectTimeoutMs: Int = 6000,
        readTimeoutMs: Int = 8000
    ): JSONArray {
        val query = buildString {
            append("perPage=").append(perPage)
            if (!filter.isNullOrBlank()) {
                append("&filter=").append(URLEncoder.encode(filter, "UTF-8"))
            }
            if (!sort.isNullOrBlank()) {
                append("&sort=").append(URLEncoder.encode(sort, "UTF-8"))
            }
        }
        val url = "$BASE_URL/api/collections/$collection/records?$query"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            requestMethod = "GET"
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SDAU-ClassSchedule-Android/2.0")
        }
        return try {
            if (connection.responseCode !in 200..299) {
                connection.errorStream?.close()
                throw IllegalStateException("PocketBase HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(body).optJSONArray("items") ?: JSONArray()
        } finally {
            connection.disconnect()
        }
    }

    fun createRecord(
        collection: String,
        payload: JSONObject,
        authToken: String? = null,
        connectTimeoutMs: Int = 5000,
        readTimeoutMs: Int = 6000
    ): Int = createRecordReturningId(collection, payload, authToken, connectTimeoutMs, readTimeoutMs).first

    fun createRecordReturningId(
        collection: String,
        payload: JSONObject,
        authToken: String? = null,
        connectTimeoutMs: Int = 5000,
        readTimeoutMs: Int = 6000
    ): Pair<Int, String?> {
        val url = "$BASE_URL/api/collections/$collection/records"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            requestMethod = "POST"
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SDAU-ClassSchedule-Android/2.0")
            if (!authToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $authToken")
        }
        return try {
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            val body = (if (code >= 400) connection.errorStream else connection.inputStream)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                .orEmpty()
            val id = if (code in 200..299 && body.isNotBlank()) {
                runCatching { JSONObject(body).optString("id", "").ifBlank { null } }.getOrNull()
            } else null
            code to id
        } finally {
            connection.disconnect()
        }
    }

    fun createMultipartRecord(
        collection: String,
        fields: Map<String, String>,
        fileFieldName: String,
        files: List<Pair<String, ByteArray>>,
        authToken: String? = null,
        connectTimeoutMs: Int = 8000,
        readTimeoutMs: Int = 20000
    ): Int {
        return sendMultipart(
            url = "$BASE_URL/api/collections/$collection/records",
            isPatch = false,
            fields = fields,
            fileFieldName = fileFieldName,
            files = files,
            authToken = authToken,
            connectTimeoutMs = connectTimeoutMs,
            readTimeoutMs = readTimeoutMs
        )
    }

    fun patchMultipartRecord(
        collection: String,
        recordId: String,
        fields: Map<String, String>,
        fileFieldName: String,
        files: List<Pair<String, ByteArray>>,
        queryParams: Map<String, String> = emptyMap(),
        authToken: String? = null,
        connectTimeoutMs: Int = 8000,
        readTimeoutMs: Int = 20000
    ): Int {
        val query = if (queryParams.isEmpty()) "" else "?" + queryParams.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        return sendMultipart(
            url = "$BASE_URL/api/collections/$collection/records/$recordId$query",
            isPatch = true,
            fields = fields,
            fileFieldName = fileFieldName,
            files = files,
            authToken = authToken,
            connectTimeoutMs = connectTimeoutMs,
            readTimeoutMs = readTimeoutMs
        )
    }

    private fun sendMultipart(
        url: String,
        isPatch: Boolean,
        fields: Map<String, String>,
        fileFieldName: String,
        files: List<Pair<String, ByteArray>>,
        authToken: String?,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): Int {
        val boundary = "----WeSDAU${UUID.randomUUID().toString().replace("-", "")}"
        val bodyStream = ByteArrayOutputStream()
        fun writeAscii(text: String) { bodyStream.write(text.toByteArray(Charsets.UTF_8)) }

        fields.forEach { (key, value) ->
            writeAscii("--$boundary\r\n")
            writeAscii("Content-Disposition: form-data; name=\"$key\"\r\n\r\n")
            writeAscii("$value\r\n")
        }
        files.forEach { (fileName, bytes) ->
            val safeName = fileName.replace("\"", "_")
            writeAscii("--$boundary\r\n")
            writeAscii("Content-Disposition: form-data; name=\"$fileFieldName\"; filename=\"$safeName\"\r\n")
            writeAscii("Content-Type: image/jpeg\r\n\r\n")
            bodyStream.write(bytes)
            writeAscii("\r\n")
        }
        writeAscii("--$boundary--\r\n")
        val bodyBytes = bodyStream.toByteArray()

        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            if (isPatch) setPatchMethod(this) else requestMethod = "POST"
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SDAU-ClassSchedule-Android/2.0")
            if (!authToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $authToken")
        }
        return try {
            connection.setFixedLengthStreamingMode(bodyBytes.size)
            connection.outputStream.use { it.write(bodyBytes) }
            val code = connection.responseCode
            (if (code >= 400) connection.errorStream else connection.inputStream)?.close()
            code
        } finally {
            connection.disconnect()
        }
    }

    fun deleteRecord(
        collection: String,
        recordId: String,
        queryParams: Map<String, String> = emptyMap(),
        authToken: String? = null,
        connectTimeoutMs: Int = 5000,
        readTimeoutMs: Int = 6000
    ): Int {
        val query = if (queryParams.isEmpty()) "" else "?" + queryParams.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val url = "$BASE_URL/api/collections/$collection/records/$recordId$query"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            requestMethod = "DELETE"
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SDAU-ClassSchedule-Android/2.0")
            if (!authToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $authToken")
        }
        return try {
            val code = connection.responseCode
            (if (code >= 400) connection.errorStream else connection.inputStream)?.close()
            code
        } finally {
            connection.disconnect()
        }
    }

    fun patchRecord(
        collection: String,
        recordId: String,
        payload: JSONObject,
        authToken: String? = null,
        queryParams: Map<String, String> = emptyMap(),
        connectTimeoutMs: Int = 5000,
        readTimeoutMs: Int = 6000
    ): Int {
        val query = if (queryParams.isEmpty()) "" else "?" + queryParams.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        val url = "$BASE_URL/api/collections/$collection/records/$recordId$query"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SDAU-ClassSchedule-Android/2.0")
            if (!authToken.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $authToken")
            setPatchMethod(this)
        }
        return try {
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            val code = connection.responseCode
            (if (code >= 400) connection.errorStream else connection.inputStream)?.close()
            code
        } finally {
            connection.disconnect()
        }
    }

    fun authenticateSuperuser(email: String, password: String): String? {
        val url = "$BASE_URL/api/collections/_superusers/auth-with-password"
        val payload = JSONObject().apply {
            put("identity", email.trim())
            put("password", password)
        }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 8000
            requestMethod = "POST"
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SDAU-ClassSchedule-Android/2.0")
        }
        return try {
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }
            if (connection.responseCode !in 200..299) {
                connection.errorStream?.close()
                return null
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(body).optString("token").takeIf { it.isNotBlank() }
        } finally {
            connection.disconnect()
        }
    }

    private fun setPatchMethod(connection: HttpURLConnection) {
        try {
            connection.requestMethod = "PATCH"
        } catch (_: ProtocolException) {
            runCatching {
                val field = HttpURLConnection::class.java.getDeclaredField("method")
                field.isAccessible = true
                field.set(connection, "PATCH")
            }
        }
    }

    fun fileUrl(record: JSONObject, fileName: String): String {
        val cleanName = fileName.trim()
        if (cleanName.isEmpty()) return ""
        val collectionId = record.optString("collectionId").ifBlank { record.optString("collectionName") }
        val recordId = record.optString("id")
        if (collectionId.isBlank() || recordId.isBlank()) return ""
        val encodedFile = URLEncoder.encode(cleanName, "UTF-8").replace("+", "%20")
        return "$BASE_URL/api/files/$collectionId/$recordId/$encodedFile"
    }
}
