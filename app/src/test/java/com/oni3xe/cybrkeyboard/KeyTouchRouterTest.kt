package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.Accents
import com.oni3xe.cybrkeyboard.ime.KeyDef
import com.oni3xe.cybrkeyboard.ime.KeyRole
import com.oni3xe.cybrkeyboard.ime.KeyTouchRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyTouchRouterTest {
    private val letterA = KeyDef("c-1-0", KeyRole.Character, "a", output = "a")
    private val letterB = KeyDef("c-1-1", KeyRole.Character, "b", output = "b")
    private val letterF = KeyDef("c-1-3", KeyRole.Character, "f", output = "f")
    private val space = KeyDef("space", KeyRole.Space, "SPACE", output = " ")
    private val enter = KeyDef("enter", KeyRole.Enter, "Enter")
    private val backspace = KeyDef("backspace", KeyRole.Backspace, "Backspace")

    private fun KeyTouchRouter.up(pointerId: Long) =
        up(pointerId, x = 0f, keyLeft = 0f, keyWidth = 40f, bubble = 40f, gap = 4f, deckWidth = 400f)

    @Test fun overlappingLetterThenSpaceCommitsAsLetterSpace() {
        val keys = KeyTouchRouter()
        val typed = ArrayList<String>()
        typed += keys.down(1, letterA, x = 10f, nowMs = 0L).commits
        typed += keys.down(2, space, x = 80f, nowMs = 20L).commits
        typed += keys.up(1).commits
        typed += keys.up(2).commits
        assertEquals("a ", typed.joinToString(""))
        assertFalse(typed.joinToString("").startsWith(" "))
    }

    @Test fun rapidSequentialTapsAllRegisterInPressOrder() {
        val keys = KeyTouchRouter()
        val typed = ArrayList<String>()
        typed += keys.down(1, letterA, x = 10f, nowMs = 0L).commits
        typed += keys.up(1).commits
        typed += keys.down(2, letterB, x = 20f, nowMs = 30L).commits
        typed += keys.up(2).commits
        typed += keys.down(3, letterF, x = 30f, nowMs = 50L).commits
        typed += keys.up(3).commits
        typed += keys.down(4, space, x = 80f, nowMs = 70L).commits
        typed += keys.up(4).commits
        assertEquals("abf ", typed.joinToString(""))
    }

    @Test fun multiKeyOverlapCommitsInPressOrderAndDropsNone() {
        val keys = KeyTouchRouter()
        val typed = ArrayList<String>()
        typed += keys.down(1, letterA, x = 10f, nowMs = 0L).commits
        typed += keys.down(2, letterB, x = 20f, nowMs = 10L).commits
        typed += keys.down(3, letterF, x = 30f, nowMs = 15L).commits
        typed += keys.up(1).commits
        typed += keys.up(3).commits
        typed += keys.up(2).commits
        assertEquals("abf", typed.joinToString(""))
    }

    @Test fun aQuickTapCommitsTheLetterAndDoesNotOpenThePopup() {
        val keys = KeyTouchRouter()
        val down = keys.down(1, letterA, x = 10f, nowMs = 0L)
        assertEquals(emptyList<String>(), down.commits)
        assertNull(keys.fireLongPress(Accents.LONG_PRESS_MS - 1))
        val up = keys.up(1)
        assertEquals(listOf("a"), up.commits)
        assertNull(up.popup)
    }

    @Test fun aHoldPastTheThresholdOpensThePopupAndReleaseWithoutASlideCommitsNothing() {
        val keys = KeyTouchRouter()
        keys.down(1, letterA, x = 10f, nowMs = 0L)
        assertEquals(Accents.LONG_PRESS_MS, keys.msUntilLongPress(0L))
        val fired = keys.fireLongPress(Accents.LONG_PRESS_MS)
        val popup = fired?.popup
        assertNotNull(popup)
        assertEquals("c-1-0", popup?.keyId)
        assertTrue(popup?.options?.contains("@") == true)
        assertEquals(emptyList<String>(), keys.up(1).commits)
    }

    @Test fun enterFlushesAPendingLetterBeforeTheAction() {
        val keys = KeyTouchRouter()
        val pending = keys.down(1, letterA, x = 10f, nowMs = 0L)
        assertEquals(emptyList<String>(), pending.commits)
        val enterDown = keys.down(2, enter, x = 200f, nowMs = 10L)
        assertEquals(listOf("a"), enterDown.commits)
        assertEquals("enter", enterDown.functionKey?.id)
        assertEquals(emptyList<String>(), keys.up(1).commits)
        val enterUp = keys.up(2)
        assertTrue(enterUp.functionUp)
    }

    @Test fun aSecondFingerOnTheSameKeyIsIgnored() {
        val keys = KeyTouchRouter()
        keys.down(1, letterA, x = 10f, nowMs = 0L)
        val second = keys.down(2, letterA, x = 12f, nowMs = 5L)
        assertEquals(emptyList<String>(), second.commits)
        assertFalse(keys.held(2))
        assertEquals(listOf("a"), keys.up(1).commits)
        assertEquals(emptyList<String>(), keys.up(2).commits)
    }

    @Test fun backspaceIsAFunctionKeyAndDoesNotEmitText() {
        val keys = KeyTouchRouter()
        val down = keys.down(1, backspace, x = 0f, nowMs = 0L)
        assertEquals(emptyList<String>(), down.commits)
        assertEquals(KeyRole.Backspace, down.functionKey?.role)
        assertTrue(keys.up(1).functionUp)
    }
}
