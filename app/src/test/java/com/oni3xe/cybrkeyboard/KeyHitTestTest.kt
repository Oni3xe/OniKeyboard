package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.KeyBounds
import com.oni3xe.cybrkeyboard.ime.KeyHitTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyHitTestTest {
    private val gap = 4f
    private val pad = gap / 2f
    // Two 40x48 keys side by side with a 4px gutter: A [0,0-40,48], B [44,0-84,48].
    private val anchors = mapOf(
        "a" to KeyBounds(0f, 0f, 40f, 48f),
        "b" to KeyBounds(44f, 0f, 84f, 48f),
        "c" to KeyBounds(0f, 52f, 40f, 100f),
    )

    @Test fun aTouchInsideAKeyHitsThatKey() {
        assertEquals("a", KeyHitTest.keyAt(20f, 24f, anchors, pad))
        assertEquals("b", KeyHitTest.keyAt(60f, 24f, anchors, pad))
        assertEquals("c", KeyHitTest.keyAt(20f, 76f, anchors, pad))
    }

    @Test fun aTouchOnTheVisualEdgeStillHits() {
        assertEquals("a", KeyHitTest.keyAt(0f, 0f, anchors, pad))
        assertEquals("a", KeyHitTest.keyAt(40f, 24f, anchors, pad))
        assertEquals("a", KeyHitTest.keyAt(20f, 48f, anchors, pad))
        assertEquals("b", KeyHitTest.keyAt(44f, 24f, anchors, pad))
    }

    @Test fun aTouchInTheGutterHitsTheNearerKey() {
        assertEquals("a", KeyHitTest.keyAt(41f, 24f, anchors, pad))
        assertEquals("b", KeyHitTest.keyAt(43f, 24f, anchors, pad))
        assertEquals("a", KeyHitTest.keyAt(20f, 49f, anchors, pad))
        assertEquals("c", KeyHitTest.keyAt(20f, 51f, anchors, pad))
    }

    @Test fun aTouchFarOutsideHitsNothing() {
        assertNull(KeyHitTest.keyAt(-8f, 24f, anchors, pad))
        assertNull(KeyHitTest.keyAt(200f, 24f, anchors, pad))
        assertNull(KeyHitTest.keyAt(20f, -8f, anchors, pad))
        assertNull(KeyHitTest.keyAt(20f, 200f, anchors, pad))
        assertNull(KeyHitTest.keyAt(x = 20f, y = 24f, anchors = emptyMap(), pad = pad))
    }

    @Test fun aStaleLayerAnchorDoesNotStealTheTap() {
        val slot = KeyBounds(0f, 144f, 60f, 192f)
        val anchors = mapOf(
            "layer-symbols" to slot,
            "layer-letters" to slot,
        )
        val onSymbols = setOf("layer-letters", "space")
        // Without a live set the older id wins a tie, which dropped the ABC tap.
        assertEquals("layer-symbols", KeyHitTest.keyAt(30f, 168f, anchors, pad))
        assertEquals("layer-letters", KeyHitTest.keyAt(30f, 168f, anchors, pad, onSymbols))
        assertEquals(
            mapOf("layer-letters" to slot),
            KeyHitTest.live(anchors, onSymbols),
        )
    }
}
