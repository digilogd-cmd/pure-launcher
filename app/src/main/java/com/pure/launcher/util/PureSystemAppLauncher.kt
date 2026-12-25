package com.pure.launcher.util

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.util.Log

/**
 * Launches the device's default clock/calendar app. Standard launcher pattern: tapping the
 * home-screen time opens the clock app's alarms/timer/stopwatch/world-clock tabs; tapping the
 * date opens the calendar. Both fail silently (log-only) since these taps are a convenience,
 * never a critical path -- they must never crash the home screen.
 */
private const val TAG = "PureSystemAppLauncher"

fun launchClockApp(context: Context) {
    val showAlarms = Intent(AlarmClock.ACTION_SHOW_ALARMS)
    if (context.tryStart(showAlarms)) return

    // The alarms screen can be refused even though a clock app exists (OEM-specific permission
    // checks), so open that same app's main screen instead.
    val clockPackage = context.packageManager.resolveActivity(showAlarms, 0)?.activityInfo?.packageName ?: return
    context.packageManager.getLaunchIntentForPackage(clockPackage)?.let { context.tryStart(it) }
}

fun launchCalendarApp(context: Context) {
    context.tryStart(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR))
}

// Catches every exception, not just ActivityNotFoundException: a target app that guards its
// activity with a permission throws SecurityException, which used to take the launcher down.
private fun Context.tryStart(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: Exception) {
    Log.w(TAG, "Could not open $intent", e)
    false
}
