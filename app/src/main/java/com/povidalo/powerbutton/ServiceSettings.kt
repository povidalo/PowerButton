package com.povidalo.powerbutton

import android.content.Context

/**
 * Small persisted settings shared between the activity (which owns the toggle)
 * and the accessibility service (which reads it when promoting itself to the
 * foreground).
 */
object ServiceSettings {

    private const val PREFS = "power_button_prefs"
    private const val KEY_FOREGROUND = "foreground_notification_enabled"

    fun isForegroundEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FOREGROUND, true)

    fun setForegroundEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FOREGROUND, enabled).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}