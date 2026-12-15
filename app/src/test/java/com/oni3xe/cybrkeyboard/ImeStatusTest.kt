package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.imeStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ImeStatusTest {
    private val ids = setOf("com.oni3xe.onikeyboard/com.oni3xe.cybrkeyboard.ime.CybrInputMethodService")

    @Test fun enabledAndSelected() {
        val status = imeStatus(ids, ids, ids.first())
        assertEquals(true, status.enabled)
        assertEquals(true, status.selected)
    }

    @Test fun enabledButNotCurrent() {
        val status = imeStatus(ids, ids, "com.other/.ime.Other")
        assertEquals(true, status.enabled)
        assertEquals(false, status.selected)
    }

    @Test fun aStaleSelectionWithoutEnableDoesNotCount() {
        val status = imeStatus(ids, emptyList(), ids.first())
        assertEquals(false, status.enabled)
        assertEquals(false, status.selected)
    }
}
