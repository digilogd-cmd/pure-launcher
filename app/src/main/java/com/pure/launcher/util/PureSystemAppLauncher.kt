package com.pure.launcher.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.util.Log

/**
 * Launches the device's default clock/calendar app. Standard launcher pattern: tapping the
 * home-screen time opens the clock app's alarms/timer/stopwatch/world-clock tabs; tapping the
 * date opens the calendar. Both fail silently (log-only) since these taps are a convenience,
 * never a critical path -- a device with no clock/calendar app installed should not crash.
 */
private const val TAG = "PureSystemAppLauncher"

fun launchClockApp(context: Context) {
    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "No clock app available to handle ACTION_SHOW_ALARMS", e)
    }
}

fun launchCalendarApp(context: Context) {
    val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_APP_CALENDAR)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.w(TAG, "No calendar app available to handle CATEGORY_APP_CALENDAR", e)
    }
}
