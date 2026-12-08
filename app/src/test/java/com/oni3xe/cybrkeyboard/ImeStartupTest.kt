package com.oni3xe.cybrkeyboard

import android.app.Activity
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.oni3xe.cybrkeyboard.ime.CybrInputMethodService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * Opening the keyboard attaches the input view under the IME window. Compose then builds its
 * recomposer from that window's content root, which walks up to the decor view for a lifecycle
 * owner. Owners set only on the ComposeView are not visible from there.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ImeStartupTest {
    @Test fun openingTheKeyboardComposesOnTheImeWindow() {
        val controller = Robolectric.buildService(CybrInputMethodService::class.java).create()
        val service = controller.get()
        val info = EditorInfo().apply {
            packageName = "com.example.field"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        service.onStartInput(info, false)
        val input = service.onCreateInputView()
        val dialog = service.window!!
        dialog.show()
        val decor = dialog.window!!.decorView as ViewGroup
        val content = decor.findViewById<ViewGroup>(android.R.id.content)
        // The framework's input-method root sits between android.R.id.content and our view.
        // Compose asks that root for a lifecycle owner and walks up, never down into the ComposeView.
        val host = FrameLayout(service)
        content.addView(
            host,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        host.addView(
            input,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        ShadowLooper.idleMainLooper()
        service.onStartInputView(info, false)
        service.onWindowShown()
        ShadowLooper.idleMainLooper()

        assertSame(service, decor.findViewTreeLifecycleOwner())
        assertEquals(Lifecycle.State.RESUMED, service.lifecycle.currentState)
        service.onFinishInputView(false)
        assertEquals(Lifecycle.State.STARTED, service.lifecycle.currentState)
        controller.destroy()
    }

    @Test
    @Config(sdk = [30])
    fun navigationBarInsetAddsToTheKeyboardHeight() {
        val service = Robolectric.buildService(CybrInputMethodService::class.java).create().get()
        val input = service.onCreateInputView()
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val content = activity.findViewById<ViewGroup>(android.R.id.content)
        content.addView(
            input,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
        )
        ShadowLooper.idleMainLooper()
        val width = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        input.measure(width, height)
        val base = input.measuredHeight
        val nav = 96
        input.dispatchApplyWindowInsets(navigationBar(nav))
        input.measure(width, height)
        assertEquals(base + nav, input.measuredHeight)
    }

    @Test
    @Config(sdk = [30])
    fun navigationBarIsTransparentAndTheGroundCanShowThrough() {
        val controller = Robolectric.buildService(CybrInputMethodService::class.java).create()
        val service = controller.get()
        val window = service.window!!.window!!
        assertEquals(Color.TRANSPARENT, window.navigationBarColor)
        assertFalse(window.isNavigationBarContrastEnforced)
        window.navigationBarColor = Color.BLACK
        window.isNavigationBarContrastEnforced = true
        service.onWindowShown()
        assertEquals(Color.TRANSPARENT, window.navigationBarColor)
        assertFalse(window.isNavigationBarContrastEnforced)
        val flags = window.attributes.flags
        assertEquals(0, flags and WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        assertTrue(flags and WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS != 0)
        assertEquals(PixelFormat.OPAQUE, window.attributes.format)
        assertEquals(0, flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        controller.destroy()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun navigationBar(bottom: Int): WindowInsets =
        WindowInsets.Builder()
            .setInsets(WindowInsets.Type.navigationBars(), android.graphics.Insets.of(0, 0, 0, bottom))
            .build()
}
