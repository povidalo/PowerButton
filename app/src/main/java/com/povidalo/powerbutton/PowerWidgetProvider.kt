package com.povidalo.powerbutton

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class PowerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_power).apply {
                setOnClickPendingIntent(R.id.widget_root, buildActionPendingIntent(context))
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        super.onReceive(context, intent)
        if (intent?.action == ACTION_PERFORM_LOCK) {
            performLock(context)
        }
    }

    private fun buildActionPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, PowerWidgetProvider::class.java).apply {
            action = ACTION_PERFORM_LOCK
        }
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun performLock(context: Context) {
        val service = PowerAccessibilityService.instance
        if (service != null && service.lockScreen()) {
            return
        }
        val launch = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, MainActivity::class.java)
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
    }

    companion object {
        private const val ACTION_PERFORM_LOCK =
            "com.povidalo.powerbutton.action.PERFORM_LOCK"
    }
}
