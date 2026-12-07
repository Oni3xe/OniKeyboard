package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.KeySequence
import org.junit.Assert.assertEquals
import org.junit.Test

class KeySequenceTest {
    @Test fun overlappingPressesCommitInOrder() {
        val keys = KeySequence()
        assertEquals(emptyList<String>(), keys.down("a", "a", defer = true))
        assertEquals(listOf("a"), keys.down("b", "b", defer = true))
        assertEquals(emptyList<String>(), keys.up("a", alternate = null))
        assertEquals(listOf("b"), keys.up("b", alternate = null))

        val plain = KeySequence()
        assertEquals(listOf("q"), plain.down("q", "q", defer = false))
        assertEquals(listOf("w"), plain.down("w", "w", defer = false))
        assertEquals(emptyList<String>(), plain.up("q", null))
        assertEquals(emptyList<String>(), plain.up("w", null))
    }

    @Test fun shiftChangingTheLabelDoesNotDropThePress() {
        val keys = KeySequence()
        assertEquals(emptyList<String>(), keys.down("c-0-0", "a", defer = true))
        assertEquals(listOf("a"), keys.up("c-0-0", alternate = null))
        assertEquals(emptyList<String>(), keys.up("c-0-0", alternate = null))
    }

    @Test fun aCancelledPressCommitsOnce() {
        val keys = KeySequence()
        keys.down("a", "a", defer = true)
        assertEquals(listOf("a"), keys.cancel("a"))
        assertEquals(emptyList<String>(), keys.cancel("a"))
    }

    @Test fun accentPopupCommitsTheAlternateNotTheLetter() {
        val keys = KeySequence()
        keys.down("e", "e", defer = true)
        keys.popup("e")
        assertEquals(emptyList<String>(), keys.down("a", "a", defer = true))
        assertEquals(listOf("é"), keys.up("e", alternate = "é"))
        assertEquals(listOf("a"), keys.up("a", alternate = null))

        val cancelled = KeySequence()
        cancelled.down("e", "e", defer = true)
        cancelled.popup("e")
        assertEquals(emptyList<String>(), cancelled.cancel("e"))
        assertEquals(emptyList<String>(), cancelled.up("e", alternate = "é"))
    }

    @Test fun spaceDownCommitsAPendingLetterFirst() {
        val keys = KeySequence()
        assertEquals(emptyList<String>(), keys.down("a", "a", defer = true))
        assertEquals(listOf("a", " "), keys.down("space", " ", defer = false))
        assertEquals(emptyList<String>(), keys.up("a", alternate = null))
        assertEquals(emptyList<String>(), keys.up("space", alternate = null))
    }

    @Test fun flushPendingCommitsHeldLettersButLeavesAnOpenPopup() {
        val keys = KeySequence()
        keys.down("a", "a", defer = true)
        keys.down("e", "e", defer = true) // flushes "a"
        keys.popup("e")
        assertEquals(emptyList<String>(), keys.flushPending())
        keys.down("b", "b", defer = true)
        assertEquals(listOf("b"), keys.flushPending())
        assertEquals(listOf("é"), keys.up("e", alternate = "é"))
    }
}
