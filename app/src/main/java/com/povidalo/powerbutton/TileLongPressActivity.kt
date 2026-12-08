package com.povidalo.powerbutton

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * SystemUI launches this activity when the Quick Settings tile is long-pressed.
 * It shows the system power menu; a short tap on the tile still locks the screen.
 */
class TileLongPressActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val service = PowerAccessibilityService.instance
        if (service != null) {
            service.showPowerMenu()
        } else {
            openApp()
        }
        finishAndRemoveTask()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        startActivity(intent)
    }
}
