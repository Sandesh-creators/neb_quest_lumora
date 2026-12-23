package com.lumora.learning.data.supabase

import android.util.Log
import com.lumora.learning.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Minimal Supabase REST client using HttpURLConnection (no extra deps).
 * All calls are synchronous - call from a background thread.
 */
object SupabaseClient {
    private const val TAG = "SupabaseClient"

    private val baseUrl: String get() = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey: String get() = BuildConfig.SUPABASE_ANON_KEY

    data class ApiResult(val code: Int, val body: String) {
        val ok: Boolean get() = code in 200..299
        fun json(): JSONObject? = try { JSONObject(body) } catch (_: Exception) { null }
        fun jsonArray(): JSONArray? = try { JSONArray(body) } catch (_: Exception) { null }
    }

    private fun open(url: String, method: String, token: String? = null): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("apikey", anonKey)
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Authorization", "Bearer ${token ?: anonKey}")
        return conn
    }

    private fun read(conn: HttpURLConnection): ApiResult {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use(BufferedReader::readText) ?: ""
        conn.disconnect()
        return ApiResult(code, body)
    }

    private fun write(conn: HttpURLConnection, payload: String): ApiResult {
        conn.doOutput = true
        OutputStreamWriter(conn.outputStream).use { it.write(payload) }
        return read(conn)
    }

    // ----------------------- Auth -----------------------
    fun signUp(email: String, password: String, data: JSONObject): ApiResult {
        val conn = open("$baseUrl/auth/v1/signup", "POST")
        val body = JSONObject().apply {
            put("email", email)
            put("password", password)
            put("data", data)
        }
        return write(conn, body.toString())
    }

    fun signIn(email: String, password: String): ApiResult {
        val conn = open("$baseUrl/auth/v1/token?grant_type=password", "POST")
        val body = JSONObject().apply {
            put("email", email)
            put("password", password)
        }
        return write(conn, body.toString())
    }

    fun refresh(refreshToken: String): ApiResult {
        val conn = open("$baseUrl/auth/v1/token?grant_type=refresh_token", "POST")
        return write(conn, JSONObject().put("refresh_token", refreshToken).toString())
    }

    fun getUser(token: String): ApiResult {
        val conn = open("$baseUrl/auth/v1/user", "GET", token)
        return read(conn)
    }

    fun signOut(token: String): ApiResult {
        val conn = open("$baseUrl/auth/v1/logout", "POST", token)
        conn.doOutput = true
        OutputStreamWriter(conn.outputStream).use { it.write("{}") }
        return read(conn)
    }

    // --------------------- PostgREST --------------------
    fun select(table: String, query: String = "select=*", token: String): ApiResult {
        val sep = if (query.startsWith("?") || query.startsWith("select")) "?" else "?"
        val q = if (query.startsWith("select")) query else "select=*&$query"
        val conn = open("$baseUrl/rest/v1/$table?$q", "GET", token)
        return read(conn)
    }

    fun insert(table: String, payload: Any, token: String, prefer: String = "return=representation"): ApiResult {
        val conn = open("$baseUrl/rest/v1/$table", "POST", token)
        conn.setRequestProperty("Prefer", prefer)
        val body = when (payload) {
            is JSONObject -> payload.toString()
            is JSONArray -> payload.toString()
            else -> payload.toString()
        }
        return write(conn, body)
    }

    fun upsert(table: String, payload: Any, token: String, onConflict: String): ApiResult {
        val conn = open("$baseUrl/rest/v1/$table?on_conflict=${URLEncoder.encode(onConflict,"UTF-8")}", "POST", token)
        conn.setRequestProperty("Prefer", "resolution=merge-duplicates,return=representation")
        val body = when (payload) {
            is JSONObject -> payload.toString()
            is JSONArray -> payload.toString()
            else -> payload.toString()
        }
        return write(conn, body)
    }

    fun update(table: String, filter: String, payload: JSONObject, token: String): ApiResult {
        val conn = open("$baseUrl/rest/v1/$table?$filter", "PATCH", token)
        conn.setRequestProperty("Prefer", "return=representation")
        return write(conn, payload.toString())
    }

    fun deleteWhere(table: String, filter: String, token: String): ApiResult {
        val conn = open("$baseUrl/rest/v1/$table?$filter", "DELETE", token)
        return read(conn)
    }

    // --------------------- Storage ----------------------
    fun upload(bucket: String, path: String, bytes: ByteArray, contentType: String, token: String): ApiResult {
        val safePath = path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+","%20") }
        val conn = URL("$baseUrl/storage/v1/object/$bucket/$safePath").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 30000
        conn.readTimeout = 30000
        conn.setRequestProperty("apikey", anonKey)
        conn.setRequestProperty("Authorization", "Bearer $token")
        conn.setRequestProperty("Content-Type", contentType)
        conn.setRequestProperty("x-upsert", "true")
        conn.doOutput = true
        conn.outputStream.use { it.write(bytes) }
        return read(conn)
    }

    fun download(bucket: String, path: String, token: String): ByteArray? {
        return try {
            val safePath = path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+","%20") }
            val conn = open("$baseUrl/storage/v1/object/$bucket/$safePath", "GET", token)
            val code = conn.responseCode
            if (code in 200..299) conn.inputStream.use { it.readBytes() } else { conn.disconnect(); null }
        } catch (e: Exception) {
            Log.e(TAG, "download failed", e); null
        }
    }

    fun deleteStorageObject(bucket: String, path: String, token: String): ApiResult {
        return try {
            val safePath = path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+","%20") }
            val conn = open("$baseUrl/storage/v1/object/$bucket/$safePath", "DELETE", token)
            read(conn)
        } catch (e: Exception) {
            Log.e(TAG, "deleteStorageObject failed", e)
            ApiResult(500, e.message ?: "error")
        }
    }

    fun publicStorageUrl(bucket: String, path: String): String = "$baseUrl/storage/v1/object/public/$bucket/$path"

    /** Invoke a Supabase Edge Function (synchronous, call from background thread). */
    fun invokeFunction(name: String, payload: JSONObject, token: String?, timeoutMs: Int = 130000): ApiResult {
        return try {
            val conn = URL("$baseUrl/functions/v1/$name").openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 15000
            conn.readTimeout = timeoutMs
            conn.setRequestProperty("apikey", anonKey)
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Authorization", "Bearer ${token?.takeIf { it.isNotBlank() } ?: anonKey}")
            conn.doOutput = true
            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }
            read(conn)
        } catch (e: Exception) {
            ApiResult(500, JSONObject().put("error", e.message ?: "Network error").toString())
        }
    }
}
