package com.pluck.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.pluck.app.settings.PluckPrefs
import java.io.File

/**
 * Pluck application entry point. Holds process-wide singletons (the logbook,
 * the card registry) so the UI, the engine and the services share one instance.
 *
 * Kept deliberately small — real wiring belongs in a DI container or a simple
 * service locator added later.
 */
class PluckApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Apply the owner's light/dark choice process-wide (default: follow system).
        AppCompatDelegate.setDefaultNightMode(PluckPrefs.nightMode(this))
        installCrashLogger()
        // TODO: initialise the service locator (logbook database, card registry,
        //  notification channels for the foreground service).
    }

    /**
     * Debug aid: write the last uncaught exception to a file the Setup screen
     * shows on next launch, so a crash in the (headless) capture service is
     * readable without a cable. Harmless in release; chains to the default
     * handler so the process still terminates normally.
     */
    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                crashFile(this).writeText(
                    "Thread: ${thread.name}\n\n" + throwable.stackTraceToString(),
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        fun crashFile(app: Application): File = File(app.filesDir, "last_crash.txt")
    }
}
