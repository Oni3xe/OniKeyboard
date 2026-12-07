package com.oni3xe.cybrkeyboard.ime

import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * The IME window draws its own ground through the navigation bar. The system bar is transparent,
 * with no contrast scrim, so that ground is the only colour behind the buttons.
 */
object ImeWindowBars {
    fun apply(window: Window) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setFormat(PixelFormat.TRANSLUCENT)
        window.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        window.decorView.setBackgroundColor(Color.TRANSPARENT)
        window.navigationBarColor = Color.TRANSPARENT
        window.statusBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 28) {
            window.navigationBarDividerColor = Color.TRANSPARENT
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightNavigationBars = false
    }
}
