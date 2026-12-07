package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.KeyRole
import com.oni3xe.cybrkeyboard.ime.PreviewBubble
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewBubbleTest {
    @Test fun onlyCharacterKeysShowABubble() {
        assertTrue(PreviewBubble.showsFor(KeyRole.Character))
        assertFalse(PreviewBubble.showsFor(KeyRole.Shift))
        assertFalse(PreviewBubble.showsFor(KeyRole.Backspace))
        assertFalse(PreviewBubble.showsFor(KeyRole.Space))
        assertFalse(PreviewBubble.showsFor(KeyRole.Enter))
        assertFalse(PreviewBubble.showsFor(KeyRole.LayerSymbols))
        assertFalse(PreviewBubble.showsFor(KeyRole.LayerMore))
        assertFalse(PreviewBubble.showsFor(KeyRole.LayerLetters))
    }

    @Test fun bubbleSitsCenteredAboveTheKeyAndStaysInside() {
        val (x, y) = PreviewBubble.offset(
            keyLeft = 100f, keyTop = 80f, keyWidth = 40f,
            bubbleWidth = 40f, bubbleHeight = 36f, gap = 4f, deckWidth = 400f,
        )
        assertEquals(100f, x)
        assertEquals(40f, y)
        val (left, _) = PreviewBubble.offset(
            keyLeft = 0f, keyTop = 80f, keyWidth = 20f,
            bubbleWidth = 40f, bubbleHeight = 36f, gap = 4f, deckWidth = 400f,
        )
        assertEquals(0f, left)
        val (right, top) = PreviewBubble.offset(
            keyLeft = 380f, keyTop = 10f, keyWidth = 20f,
            bubbleWidth = 40f, bubbleHeight = 36f, gap = 4f, deckWidth = 400f,
        )
        assertEquals(360f, right)
        assertEquals(0f, top)
    }

    @Test fun everyRowSitsTheBubbleJustAboveItsKey() {
        val gap = 4f
        val height = 40f
        val topKey = 44f
        val middleKey = topKey + 48f + gap
        val bottomKey = topKey + (48f + gap) * 3f
        listOf(topKey, middleKey, bottomKey).forEach { keyTop ->
            val (_, y) = PreviewBubble.offset(
                keyLeft = 20f, keyTop = keyTop, keyWidth = 36f,
                bubbleWidth = 40f, bubbleHeight = height, gap = gap, deckWidth = 400f,
            )
            assertEquals(keyTop - gap - height, y)
            assertEquals(keyTop, y + height + gap)
            assertTrue(y >= 0f)
        }
    }

    @Test fun aTopRowBubbleOverlapsTheStripInsteadOfLeavingTheKeyboard() {
        val (_, y) = PreviewBubble.offset(
            keyLeft = 20f, keyTop = 44f, keyWidth = 36f,
            bubbleWidth = 40f, bubbleHeight = 40f, gap = 4f, deckWidth = 400f,
        )
        assertEquals(0f, y)
        assertTrue(y < 40f)
    }
}
