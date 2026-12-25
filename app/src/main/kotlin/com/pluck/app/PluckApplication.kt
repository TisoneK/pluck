package com.pluck.app

import android.app.Application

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
        // TODO: initialise the service locator (logbook database, card registry,
        //  notification channels for the foreground service).
    }
}
