package com.oni3xe.cybrkeyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.oni3xe.cybrkeyboard.ime.EnterActions
import com.oni3xe.cybrkeyboard.ime.EnterKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnterActionTest {
    @Test fun namedActionsKeepTheirLabelsOnSingleAndMultilineFields() {
        val text = InputType.TYPE_CLASS_TEXT
        val multi = text or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        mapOf(
            EditorInfo.IME_ACTION_GO to "GO",
            EditorInfo.IME_ACTION_SEARCH to "SEARCH",
            EditorInfo.IME_ACTION_SEND to "SEND",
            EditorInfo.IME_ACTION_NEXT to "NEXT",
            EditorInfo.IME_ACTION_DONE to "DONE",
            EditorInfo.IME_ACTION_PREVIOUS to "PREV",
        ).forEach { (action, label) ->
            assertAction(action, label, EnterActions.resolve(action, text, 0, null))
            assertAction(action, label, EnterActions.resolve(action, multi, 0, null))
        }
    }

    @Test fun noEnterActionForcesANewline() {
        val options = EditorInfo.IME_ACTION_SEND or EditorInfo.IME_FLAG_NO_ENTER_ACTION
        val key = EnterActions.resolve(options, InputType.TYPE_CLASS_TEXT, 0, "Send")
        assertTrue(key is EnterKey.Newline)
        assertEquals("ENTER", key.label)
    }

    @Test fun multilineWithoutANamedActionInsertsANewline() {
        val multi = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        assertTrue(EnterActions.resolve(EditorInfo.IME_ACTION_UNSPECIFIED, multi, 0, null) is EnterKey.Newline)
        assertTrue(EnterActions.resolve(EditorInfo.IME_ACTION_NONE, multi, 0, null) is EnterKey.Newline)
    }

    @Test fun singleLineWithoutANamedActionPerformsEnter() {
        val none = EnterActions.resolve(EditorInfo.IME_ACTION_NONE, InputType.TYPE_CLASS_TEXT, 0, null)
        val unspecified = EnterActions.resolve(0, InputType.TYPE_CLASS_TEXT, 0, null)
        assertAction(EditorInfo.IME_ACTION_NONE, "ENTER", none)
        assertAction(EditorInfo.IME_ACTION_UNSPECIFIED, "ENTER", unspecified)
    }

    @Test fun customLabelReplacesTheWordAndCustomIdWins() {
        val search = EnterActions.resolve(EditorInfo.IME_ACTION_SEARCH, InputType.TYPE_CLASS_TEXT, 0, " Find ")
        assertAction(EditorInfo.IME_ACTION_SEARCH, "FIND", search)
        val custom = EnterActions.resolve(EditorInfo.IME_ACTION_GO, InputType.TYPE_CLASS_TEXT, 42, "ok")
        assertAction(42, "OK", custom)
        val blank = EnterActions.resolve(EditorInfo.IME_ACTION_UNSPECIFIED, InputType.TYPE_CLASS_TEXT, 42, "  ")
        assertAction(EditorInfo.IME_ACTION_UNSPECIFIED, "ENTER", blank)
    }

    private fun assertAction(id: Int, label: String, key: EnterKey) {
        val action = key as EnterKey.Action
        assertEquals(id, action.actionId)
        assertEquals(label, action.label)
    }
}
