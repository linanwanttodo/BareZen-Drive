package com.linan.barezen_drive.platform

import androidx.core.view.WindowCompat
import com.linan.barezen_drive.AndroidContext

actual fun applySystemBars(dark: Boolean) {
    val activity = AndroidContext.activity ?: return
    activity.runOnUiThread {
        val window = activity.window
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}