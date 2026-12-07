package com.oni3xe.cybrkeyboard.ime

import android.text.InputType
import android.view.inputmethod.EditorInfo
import java.util.Locale

/** What the enter key does for the current field. */
sealed class EnterKey {
    abstract val label: String

    /** Insert a newline. Label is ENTER. */
    data object Newline : EnterKey() {
        override val label = "ENTER"
    }

    /** [InputConnection.performEditorAction] with [actionId]. */
    data class Action(val actionId: Int, override val label: String) : EnterKey()
}

object EnterActions {
    /**
     * Maps imeOptions and inputType to the enter key.
     *
     * [EditorInfo.IME_FLAG_NO_ENTER_ACTION] always inserts a newline.
     * GO, SEARCH, SEND, NEXT, DONE and PREVIOUS call [EditorInfo] performEditorAction, including on a
     * multiline field. A custom [actionLabel] replaces the word when [actionId] or one of those
     * actions is set. Multiline with no named action inserts a newline. A single-line field with no
     * named action calls performEditorAction (NONE or UNSPECIFIED) and is labelled ENTER.
     */
    fun resolve(imeOptions: Int, inputType: Int, actionId: Int, actionLabel: String?): EnterKey {
        if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return EnterKey.Newline
        val masked = imeOptions and EditorInfo.IME_MASK_ACTION
        val named = labelFor(masked)
        val custom = actionLabel?.trim()?.takeIf { it.isNotEmpty() }?.uppercase(Locale.US)
        if (custom != null && (actionId != 0 || named != null)) {
            val id = if (actionId != 0) actionId else masked
            return EnterKey.Action(id, custom)
        }
        if (named != null) return EnterKey.Action(masked, named)
        val multiline = inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
        if (multiline) return EnterKey.Newline
        val id = if (masked == EditorInfo.IME_ACTION_NONE) {
            EditorInfo.IME_ACTION_NONE
        } else {
            EditorInfo.IME_ACTION_UNSPECIFIED
        }
        return EnterKey.Action(id, "ENTER")
    }

    /** Number and phone fields open on the symbols layer. */
    fun preferSymbols(inputType: Int): Boolean {
        val cls = inputType and InputType.TYPE_MASK_CLASS
        return cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE
    }

    private fun labelFor(masked: Int): String? = when (masked) {
        EditorInfo.IME_ACTION_GO -> "GO"
        EditorInfo.IME_ACTION_SEARCH -> "SEARCH"
        EditorInfo.IME_ACTION_SEND -> "SEND"
        EditorInfo.IME_ACTION_NEXT -> "NEXT"
        EditorInfo.IME_ACTION_DONE -> "DONE"
        EditorInfo.IME_ACTION_PREVIOUS -> "PREV"
        else -> null
    }
}
