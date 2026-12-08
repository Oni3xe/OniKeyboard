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
 *
 * The window itself is opaque ([PixelFormat.OPAQUE], opaque black window background). A
 * translucent IME window makes SurfaceFlinger blend it with the app underneath, and on
 * GrapheneOS every keyboard redraw then showed a stale frame of that app.
 */
object ImeWindowBars {
    fun apply(window: Window) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setFormat(PixelFormat.OPAQUE)
        window.setBackgroundDrawable(Color.BLACK.toDrawable())
        window.decorView.setBackgroundColor(Color.BLACK)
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
