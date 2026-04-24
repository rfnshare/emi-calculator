package com.faroque.emicalculator.utils

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLogger {

    private const val LOGCAT_TAG = "EMICalc"
    private const val MAX_FILE_BYTES = 512_000L   // 512 KB → rotate at this size

    private var logFile: File? = null
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    fun init(context: Context) {
        val dir = context.filesDir
        logFile = File(dir, "emi_calc.log")

        // If the current log is too large, archive it and start fresh
        logFile?.let { f ->
            if (f.exists() && f.length() > MAX_FILE_BYTES) {
                f.copyTo(File(dir, "emi_calc_prev.log"), overwrite = true)
                f.delete()
            }
        }
        i("AppLogger", "Logger initialised — log file: ${logFile?.absolutePath}")
    }

    fun d(tag: String, msg: String) {
        Log.d(LOGCAT_TAG, "[$tag] $msg")
        write("D", tag, msg)
    }

    fun i(tag: String, msg: String) {
        Log.i(LOGCAT_TAG, "[$tag] $msg")
        write("I", tag, msg)
    }

    fun w(tag: String, msg: String) {
        Log.w(LOGCAT_TAG, "[$tag] $msg")
        write("W", tag, msg)
    }

    fun e(tag: String, msg: String, throwable: Throwable? = null) {
        Log.e(LOGCAT_TAG, "[$tag] $msg", throwable)
        write("E", tag, msg + (throwable?.let { "\n${it.stackTraceToString()}" } ?: ""))
    }

    /** Returns the log file path — useful to show/share in a debug screen. */
    fun logFilePath(): String? = logFile?.absolutePath

    private fun write(level: String, tag: String, msg: String) {
        try {
            val ts = dateFmt.format(Date())
            logFile?.appendText("$ts $level/$tag: $msg\n")
        } catch (_: Exception) {
            // Never let the logger itself crash the app
        }
    }
}
