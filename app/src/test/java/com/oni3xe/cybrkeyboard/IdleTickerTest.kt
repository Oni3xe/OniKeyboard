package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.IdleTicker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleTickerTest {
    @Test fun reduceMotionShowsTheWholeLine() {
        val line = IdleTicker.line(0)
        assertEquals(line, IdleTicker.reveal(line, steps = 1, reduceMotion = true))
        assertTrue(line.isNotEmpty())
    }

    @Test fun typingRevealsOneCharacterAtATime() {
        val line = "abcd"
        assertEquals("", IdleTicker.reveal(line, 0, reduceMotion = false))
        assertEquals("ab", IdleTicker.reveal(line, 2, reduceMotion = false))
        assertEquals(line, IdleTicker.reveal(line, 9, reduceMotion = false))
    }

    @Test fun linesAreAFixedLocalList() {
        assertTrue(IdleTicker.LINES.size >= 24)
        assertEquals(IdleTicker.LINES.size, IdleTicker.LINES.toSet().size)
        assertEquals(IdleTicker.LINES[0], IdleTicker.line(IdleTicker.LINES.size))
        assertTrue(IdleTicker.LINES.all { it.length <= IdleTicker.MAX_CHARS })
        assertEquals(72L, IdleTicker.CHAR_MS)
        assertEquals(2400L, IdleTicker.HOLD_MS)
    }

    @Test fun aLineThatOverrunsTheStripEndsInTwoDots() {
        val long = "a".repeat(IdleTicker.MAX_CHARS + 4)
        val fitted = IdleTicker.fit(long)
        assertEquals(IdleTicker.MAX_CHARS, fitted.length)
        assertTrue(fitted.endsWith(".."))
        assertFalse(fitted.contains("…"))
        assertEquals("short", IdleTicker.fit("short"))
    }
}
