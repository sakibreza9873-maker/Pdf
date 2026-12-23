package com.example.core

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight, thread-safe in-app diagnostics & payment/auth lifecycle logger.
 * Writes directly to Android Logcat (without sensitive secrets/tokens) AND maintains
 * an in-memory ring buffer exposed inside Build & Feature Diagnostics for support debugging.
 */
object FasynqEventLogger {

    private const val MAX_ENTRIES = 120
    private val lock = Any()
    private val buffer = ArrayDeque<String>(MAX_ENTRIES)

    fun maskKey(raw: String): String {
        val clean = raw.trim()
        if (clean.length <= 8) return if (clean.isEmpty()) "(empty)" else "****"
        return "${clean.take(9)}****${clean.takeLast(4)}"
    }

    fun info(tag: String, message: String) {
        runCatching { Log.i(tag, message) }
        append("I", tag, message)
    }

    fun warn(tag: String, message: String, error: Throwable? = null) {
        runCatching { if (error != null) Log.w(tag, message, error) else Log.w(tag, message) }
        val suffix = error?.localizedMessage?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        append("W", tag, "$message$suffix")
    }

    fun error(tag: String, message: String, error: Throwable? = null) {
        runCatching { if (error != null) Log.e(tag, message, error) else Log.e(tag, message) }
        val suffix = error?.localizedMessage?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        append("E", tag, "$message$suffix")
    }

    fun recentLogs(): List<String> = synchronized(lock) {
        buffer.toList()
    }

    private fun append(level: String, tag: String, message: String) {
        val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "$ts $level/$tag: ${message.take(260)}"
        synchronized(lock) {
            if (buffer.size >= MAX_ENTRIES) {
                buffer.removeFirst()
            }
            buffer.addLast(line)
        }
    }
}
