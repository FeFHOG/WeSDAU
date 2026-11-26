package com.sdau.campuskit

import android.app.Application

/**
 * Loads the cached school calendar before any activity, widget, alarm or worker
 * can ask for a week number, so those entry points never need a Context-aware
 * calendar lookup of their own.
 */
class CampusKitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SchoolCalendarConfig.initialize(this)
        DormPowerAuth.initialize(this)
        PocketBaseTelemetry.initialize(this)
        // Best effort and off the main thread: a cold start with no network keeps
        // the cached (or heuristic) dates instead of waiting for the server.
        SchoolCalendarConfig.refreshAsync(this)
    }
}
