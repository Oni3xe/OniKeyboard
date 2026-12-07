package com.oni3xe.cybrkeyboard.ime

import android.text.InputType
import android.view.KeyEvent

/**
 * Terminals and other raw editors (OniShell, Termux, and similar).
 * They report [InputType.TYPE_NULL], a visible-password variation, or
 * [InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS]. The IME must not keep a composing
 * word or predict against getTextBeforeCursor: those connections are often
 * stale or empty, and deleteSurroundingText is ignored.
 */
object RawField {
    fun isTypeNull(inputType: Int): Boolean = inputType == InputType.TYPE_NULL

    fun isRaw(inputType: Int): Boolean {
        if (isTypeNull(inputType)) return true
        if (inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS != 0) return true
        val cls = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return cls == InputType.TYPE_CLASS_TEXT &&
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
    }

    sealed class Stroke {
        /** Delete [units] UTF-16 code units from the IME's composing word via the connection. */
        data class SurroundingDelete(val units: Int) : Stroke()

        /** Use [Backspace.plan] on the connection (normal text fields, nothing composing). */
        data object PlannedDelete : Stroke()

        /** Send a down/up key event. */
        data class Key(val keyCode: Int) : Stroke()
    }

    fun backspace(inputType: Int, composing: String?): Stroke {
        if (isRaw(inputType)) return Stroke.Key(KeyEvent.KEYCODE_DEL)
        if (!composing.isNullOrEmpty()) return Stroke.SurroundingDelete(Backspace.codeUnits(composing))
        return Stroke.PlannedDelete
    }

    fun enter(inputType: Int): Stroke? =
        if (isTypeNull(inputType)) Stroke.Key(KeyEvent.KEYCODE_ENTER) else null

    /** Arrow keys, when the keyboard has them, go out as DPAD events on TYPE_NULL. */
    fun dpad(inputType: Int, key: KeyDef): Int? {
        if (!isTypeNull(inputType)) return null
        return dpadCode(key)
    }

    fun dpadCode(key: KeyDef): Int? = when (key.id) {
        "arrow-left", "dpad-left" -> KeyEvent.KEYCODE_DPAD_LEFT
        "arrow-right", "dpad-right" -> KeyEvent.KEYCODE_DPAD_RIGHT
        "arrow-up", "dpad-up" -> KeyEvent.KEYCODE_DPAD_UP
        "arrow-down", "dpad-down" -> KeyEvent.KEYCODE_DPAD_DOWN
        else -> null
    }
}
