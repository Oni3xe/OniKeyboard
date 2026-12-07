package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.CaseMode
import com.oni3xe.cybrkeyboard.ime.KeyBounds
import com.oni3xe.cybrkeyboard.ime.KeyDef
import com.oni3xe.cybrkeyboard.ime.KeyHitTest
import com.oni3xe.cybrkeyboard.ime.KeyRole
import com.oni3xe.cybrkeyboard.ime.KeyTouchRouter
import com.oni3xe.cybrkeyboard.ime.KeyboardModel
import com.oni3xe.cybrkeyboard.ime.Layer
import com.oni3xe.cybrkeyboard.ime.Layouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Round-trips layer and shift keys through [KeyTouchRouter] the way the IME does,
 * including leftover anchors from the previous layer (the PR #4 regression:
 * ABC sat on top of a stale `layer-symbols` frame and the tap was dropped).
 */
class LayerToggleTest {
    private val layerSlot = KeyBounds(0f, 144f, 60f, 192f)
    private val moreSlot = KeyBounds(0f, 96f, 60f, 144f)
    private val pad = 2f

    private class Board {
        var model = KeyboardModel()
        val router = KeyTouchRouter()
        val anchors = LinkedHashMap<String, KeyBounds>()
        private var nextPointer = 1L

        fun liveIds(): Set<String> =
            Layouts.rows(model).flatMap { row -> row.keys.map { it.id } }.toSet()

        fun key(id: String): KeyDef =
            Layouts.rows(model).asSequence().flatMap { it.keys.asSequence() }.first { it.id == id }

        fun keyOrNull(id: String): KeyDef? =
            Layouts.rows(model).asSequence().flatMap { it.keys.asSequence() }.firstOrNull { it.id == id }

        fun syncAnchors() {
            for (row in Layouts.rows(model)) {
                for (key in row.keys) {
                    val slot = when (key.id) {
                        "layer-symbols", "layer-letters" -> KeyBounds(0f, 144f, 60f, 192f)
                        "shift", "layer-more" -> KeyBounds(0f, 96f, 60f, 144f)
                        else -> continue
                    }
                    anchors[key.id] = slot
                }
            }
        }

        fun tapSlot(slot: KeyBounds, filterLive: Boolean = true): KeyDef? {
            val live = if (filterLive) liveIds() else null
            val id = KeyHitTest.keyAt(slot.centerX, slot.centerY, anchors, 2f, live) ?: return null
            val key = keyOrNull(id) ?: return null
            return tap(key)
        }

        fun tap(key: KeyDef): KeyDef? {
            val pointer = nextPointer++
            val down = router.down(pointer, key, 0f, 0L)
            router.up(pointer, 0f, 0f, 0f, 40f, 4f, 400f)
            val action = down.functionKey ?: return key
            model = when (action.role) {
                KeyRole.Shift -> model.shift()
                KeyRole.LayerSymbols, KeyRole.LayerMore, KeyRole.LayerLetters -> model.layerKey(action.role)
                else -> model
            }
            syncAnchors()
            return action
        }
    }

    @Test fun lettersToSymbolsAndBack() {
        val board = Board()
        board.syncAnchors()
        assertEquals(Layer.Letters, board.model.layer)
        assertEquals("layer-symbols", board.tapSlot(layerSlot)?.id)
        assertEquals(Layer.Symbols, board.model.layer)
        assertNotNull(board.keyOrNull("layer-letters"))
        assertNull(board.keyOrNull("layer-symbols"))
        assertEquals("layer-letters", board.tapSlot(layerSlot)?.id)
        assertEquals(Layer.Letters, board.model.layer)
        assertEquals("?123", board.key("layer-symbols").label)
    }

    @Test fun symbolsToMoreSymbolsToLetters() {
        val board = Board()
        board.syncAnchors()
        board.tapSlot(layerSlot)
        assertEquals(Layer.Symbols, board.model.layer)
        assertEquals("layer-more", board.tapSlot(moreSlot)?.id)
        assertEquals(Layer.SymbolsMore, board.model.layer)
        assertEquals("123", board.key("layer-more").label)
        assertEquals("layer-more", board.tapSlot(moreSlot)?.id)
        assertEquals(Layer.Symbols, board.model.layer)
        assertEquals("#+=", board.key("layer-more").label)
        assertEquals("layer-letters", board.tapSlot(layerSlot)?.id)
        assertEquals(Layer.Letters, board.model.layer)
    }

    @Test fun shiftAndCapsSurviveATripThroughSymbols() {
        val board = Board()
        board.syncAnchors()
        assertEquals("shift", board.tapSlot(moreSlot)?.id)
        assertEquals(CaseMode.Shifted, board.model.caseMode)
        board.tapSlot(layerSlot)
        assertEquals(Layer.Symbols, board.model.layer)
        assertEquals(CaseMode.Shifted, board.model.caseMode)
        board.tapSlot(layerSlot)
        assertEquals(Layer.Letters, board.model.layer)
        assertEquals(CaseMode.Shifted, board.model.caseMode)

        board.tapSlot(moreSlot)
        assertEquals(CaseMode.Caps, board.model.caseMode)
        board.tap(board.key("layer-symbols"))
        board.tap(board.key("layer-more"))
        assertEquals(Layer.SymbolsMore, board.model.layer)
        board.tap(board.key("layer-letters"))
        assertEquals(Layer.Letters, board.model.layer)
        assertEquals(CaseMode.Caps, board.model.caseMode)

        board.tap(board.key("shift"))
        assertEquals(CaseMode.Lower, board.model.caseMode)
    }

    @Test fun aStaleSymbolsAnchorMustNotDropTheAbcTap() {
        val board = Board()
        board.syncAnchors()
        board.tapSlot(layerSlot)
        assertEquals(Layer.Symbols, board.model.layer)
        assertEquals(setOf("layer-symbols", "layer-letters", "layer-more"), board.anchors.keys.filter { it.startsWith("layer-") }.toSet())

        // The bug: hit-testing the stale map without a live filter resolved ABC to
        // layer-symbols, which is not on this layout, so the press was ignored.
        val staleId = KeyHitTest.keyAt(layerSlot.centerX, layerSlot.centerY, board.anchors, pad)
        assertEquals("layer-symbols", staleId)
        assertNull(board.keyOrNull(staleId!!))

        val hit = board.tapSlot(layerSlot, filterLive = true)
        assertEquals("layer-letters", hit?.id)
        assertEquals(Layer.Letters, board.model.layer)
    }

    @Test fun aStaleShiftAnchorMustNotDropTheMoreSymbolsTap() {
        val board = Board()
        board.syncAnchors()
        board.tapSlot(layerSlot)
        assertEquals(Layer.Symbols, board.model.layer)
        assertEquals("shift", KeyHitTest.keyAt(moreSlot.centerX, moreSlot.centerY, board.anchors, pad))
        assertNull(board.keyOrNull("shift"))
        assertEquals("layer-more", board.tapSlot(moreSlot, filterLive = true)?.id)
        assertEquals(Layer.SymbolsMore, board.model.layer)
    }
}
