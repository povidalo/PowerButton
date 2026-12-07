package com.povidalo.powerbutton

import android.app.Activity
import android.os.Bundle

class TileLongPressActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PowerAccessibilityService.instance?.lockScreen()
        finishAndRemoveTask()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
