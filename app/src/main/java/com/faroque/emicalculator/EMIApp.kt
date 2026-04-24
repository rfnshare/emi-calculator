package com.faroque.emicalculator

import android.app.Application
import com.faroque.emicalculator.utils.AppLogger

class EMIApp : Application() {

    override fun onCreate() {
        super.onCreate()
        AppLogger.init(this)
        AppLogger.i("EMIApp", "Application started")
        installCrashHandler()
    }

    private fun installCrashHandler() {
        val systemHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLogger.e(
                "CRASH",
                "Uncaught exception on thread '${thread.name}'",
                throwable
            )
            // Delegate to the system handler so Android can show the crash dialog / restart
            systemHandler?.uncaughtException(thread, throwable)
        }
        AppLogger.d("EMIApp", "Crash handler installed")
    }
}
