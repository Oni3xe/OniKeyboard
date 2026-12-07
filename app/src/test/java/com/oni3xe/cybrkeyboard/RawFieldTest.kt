package com.oni3xe.cybrkeyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.KeyEvent
import com.oni3xe.cybrkeyboard.ime.KeyDef
import com.oni3xe.cybrkeyboard.ime.KeyRole
import com.oni3xe.cybrkeyboard.ime.RawField
import com.oni3xe.cybrkeyboard.ime.Suggestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RawFieldTest {
    private val text = InputType.TYPE_CLASS_TEXT
    private val typeNull = InputType.TYPE_NULL
    private val noSuggestions = text or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
    private val visiblePassword = text or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
    private val password = text or InputType.TYPE_TEXT_VARIATION_PASSWORD
    private val email = text or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS

    @Test fun typeNullNoSuggestionsAndVisiblePasswordAreRaw() {
        assertTrue(RawField.isTypeNull(typeNull))
        assertTrue(RawField.isTypeNull(0))
        assertTrue(RawField.isRaw(typeNull))
        assertTrue(RawField.isRaw(0))
        assertTrue(RawField.isRaw(noSuggestions))
        assertTrue(RawField.isRaw(visiblePassword))
        assertFalse(RawField.isRaw(text))
        assertFalse(RawField.isRaw(email))
        assertFalse(RawField.isRaw(text or InputType.TYPE_TEXT_FLAG_MULTI_LINE))
        assertFalse(RawField.isTypeNull(text))
        assertFalse(RawField.isTypeNull(noSuggestions))
    }

    @Test fun rawFieldsHideSuggestionsAndDoNotCompose() {
        listOf(typeNull, 0, noSuggestions, visiblePassword).forEach { type ->
            assertFalse(Suggestions.allowed(type))
            assertEquals(Suggestions.FieldStrip.Chrome, Suggestions.fieldStrip(type))
        }
        assertTrue(Suggestions.allowed(text))
        assertEquals(Suggestions.FieldStrip.Words, Suggestions.fieldStrip(text))
        assertFalse(Suggestions.allowed(password))
        assertFalse(RawField.isRaw(password))
    }

    @Test fun backspaceOnARawFieldSendsDelEvenIfAStaleWordIsHeld() {
        val del = RawField.Stroke.Key(KeyEvent.KEYCODE_DEL)
        assertEquals(del, RawField.backspace(typeNull, composing = null))
        assertEquals(del, RawField.backspace(typeNull, composing = ""))
        assertEquals(del, RawField.backspace(typeNull, composing = "ls"))
        assertEquals(del, RawField.backspace(noSuggestions, composing = null))
        assertEquals(del, RawField.backspace(visiblePassword, composing = "secret"))
    }

    @Test fun backspaceOnANormalFieldKeepsTheComposingAndSurroundingPaths() {
        assertEquals(
            RawField.Stroke.SurroundingDelete(1),
            RawField.backspace(text, composing = "a"),
        )
        assertEquals(
            RawField.Stroke.SurroundingDelete(1),
            RawField.backspace(text, composing = "hello"),
        )
        assertEquals(RawField.Stroke.PlannedDelete, RawField.backspace(text, composing = null))
        assertEquals(RawField.Stroke.PlannedDelete, RawField.backspace(text, composing = ""))
        assertEquals(RawField.Stroke.PlannedDelete, RawField.backspace(email, composing = null))
    }

    @Test fun enterAndArrowsUseKeyEventsOnlyOnTypeNull() {
        assertEquals(RawField.Stroke.Key(KeyEvent.KEYCODE_ENTER), RawField.enter(typeNull))
        assertEquals(RawField.Stroke.Key(KeyEvent.KEYCODE_ENTER), RawField.enter(0))
        assertNull(RawField.enter(text))
        assertNull(RawField.enter(noSuggestions))
        assertNull(RawField.enter(visiblePassword))

        val left = KeyDef("arrow-left", KeyRole.Character, "<-")
        val right = KeyDef("dpad-right", KeyRole.Character, "->")
        val up = KeyDef("arrow-up", KeyRole.Character, "^")
        val down = KeyDef("arrow-down", KeyRole.Character, "v")
        val letter = KeyDef("c-0-0", KeyRole.Character, "a", output = "a")
        assertEquals(KeyEvent.KEYCODE_DPAD_LEFT, RawField.dpad(typeNull, left))
        assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, RawField.dpad(typeNull, right))
        assertEquals(KeyEvent.KEYCODE_DPAD_UP, RawField.dpad(typeNull, up))
        assertEquals(KeyEvent.KEYCODE_DPAD_DOWN, RawField.dpad(typeNull, down))
        assertNull(RawField.dpad(typeNull, letter))
        assertNull(RawField.dpad(text, left))
        assertNull(RawField.dpad(noSuggestions, left))
    }

    @Test fun charactersStayImmediateCommitsOnEveryField() {
        // The IME always calls InputConnection.commitText for letters and space.
        // Raw fields must simply not start a composing word afterward.
        assertFalse(Suggestions.allowed(typeNull))
        assertFalse(Suggestions.allowed(noSuggestions))
        assertTrue(Suggestions.allowed(text))
    }

    @Test fun oniShellTerminalFlagsAreRaw() {
        // OniShell reports these exact EditorInfo values.
        val inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        val imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or
            EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or
            EditorInfo.IME_FLAG_NO_FULLSCREEN
        assertEquals(0x80091, inputType)
        assertEquals(0x13000000, imeOptions)
        assertTrue(RawField.isRaw(inputType))
        assertFalse(RawField.isTypeNull(inputType))
        assertFalse(Suggestions.allowed(inputType))
        assertEquals(Suggestions.FieldStrip.Chrome, Suggestions.fieldStrip(inputType))
        val del = RawField.Stroke.Key(KeyEvent.KEYCODE_DEL)
        assertEquals(del, RawField.backspace(inputType, composing = null))
        assertEquals(del, RawField.backspace(inputType, composing = ""))
        assertEquals(del, RawField.backspace(inputType, composing = "ls"))
        // Enter key events stay TYPE_NULL-only (Termux). This field still commits a newline.
        assertNull(RawField.enter(inputType))
    }
}
