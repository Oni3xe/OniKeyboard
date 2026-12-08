package com.oni3xe.cybrkeyboard.ime

import android.os.Build
import android.view.Window
import android.view.WindowManager

/**
 * Glass-only blur of the app behind the keyboard.
 *
 * [Window.setBackgroundBlurRadius] blurs inside this window. The IME window is
 * [WindowManager.LayoutParams.TYPE_INPUT_METHOD], which has no task. AOSP
 * TransitionController.canApplyDim returns true for a null task
 * ("Always allow non-activity window"). [WindowManager.LayoutParams.FLAG_BLUR_BEHIND]
 * is not set: that flag blurs the whole screen, including the app above the keyboard.
 *
 * Radius is 0 below API 31, in solid mode, and while cross-window blur is off.
 * Glass uses the AOSP maximum, a fixed 150 px.
 */
object ImeWindowBlur {
    /** AOSP asks apps to stay at or under this radius. Glass uses it. */
    const val MAX_PX = 150

    /**
     * Always 0. The window blur samples the app behind the keyboard, which showed stale app
     * frames on GrapheneOS. The glass look comes from the in-process wallpaper plate and tints.
     */
    fun radiusPx(sdk: Int, glass: Boolean, crossWindowBlurEnabled: Boolean): Int = 0

    fun apply(window: Window, glass: Boolean) {
        if (Build.VERSION.SDK_INT < 31) return
        val enabled = window.context.getSystemService(WindowManager::class.java)
            ?.isCrossWindowBlurEnabled == true
        val radius = radiusPx(Build.VERSION.SDK_INT, glass, enabled)
        window.setBackgroundBlurRadius(radius)
    }
}
