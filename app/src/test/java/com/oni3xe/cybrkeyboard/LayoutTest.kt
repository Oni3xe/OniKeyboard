package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.CaseMode
import com.oni3xe.cybrkeyboard.ime.EnterKey
import com.oni3xe.cybrkeyboard.ime.KeyRole
import com.oni3xe.cybrkeyboard.ime.KeyboardModel
import com.oni3xe.cybrkeyboard.ime.Layer
import com.oni3xe.cybrkeyboard.ime.Layouts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    @Test fun deckHeightMatchesTheRowsGapsAndPadding() {
        val expected = Layouts.toolbarDp + Layouts.gapDp * 4 + Layouts.rowDp * 4 + Layouts.padDp
        assertEquals(256, expected)
        assertEquals(expected, Layouts.contentDp())
        assertEquals(Layouts.toolbarDp + Layouts.gapDp, Layouts.keysTopDp())
        assertEquals(Layouts.rowDp * 4 + Layouts.gapDp * 3, Layouts.keyGridDp())
    }

    @Test fun coveredInsetsAreTheStripAndTheKeys() {
        assertEquals(0, Layouts.coveredTopDp())
        assertEquals(0, Layouts.toolbarTopDp())
        assertTrue(Layouts.keysTopDp() > Layouts.coveredTopDp())
        assertEquals(Layouts.toolbarDp + Layouts.gapDp, Layouts.keysTopDp())
        assertEquals(Layouts.contentDp(), Layouts.toolbarDp + Layouts.gapDp + Layouts.keyGridDp() + Layouts.padDp)
    }

    @Test fun windowHeightAddsTheNavigationBar() {
        assertEquals(512, Layouts.windowHeightPx(2f, 0))
        assertEquals(512 + 96, Layouts.windowHeightPx(2f, 96))
        assertEquals(512, Layouts.windowHeightPx(2f, -4))
    }

    @Test fun everyRowHasTheSameWeight() {
        val models = listOf(
            KeyboardModel(),
            KeyboardModel(caseMode = CaseMode.Shifted),
            KeyboardModel(caseMode = CaseMode.Caps),
            KeyboardModel(layer = Layer.Symbols, enter = EnterKey.Action(0, "SEARCH")),
            KeyboardModel(layer = Layer.SymbolsMore),
        )
        models.forEach { model ->
            val rows = Layouts.rows(model)
            assertEquals(4, rows.size)
            rows.forEach { row ->
                assertEquals(Layouts.ROW_WEIGHT, Layouts.weightOf(row), 0.01f)
            }
        }
    }

    @Test fun lettersAreQwertyAndFollowCase() {
        val lower = keys(KeyboardModel())
        assertEquals("qwertyuiopasdfghjklzxcvbnm", lower.filter { it.role == KeyRole.Character && it.output.length == 1 && it.output[0].isLetter() }.joinToString("") { it.output })
        val shifted = keys(KeyboardModel(caseMode = CaseMode.Shifted))
        assertEquals("Q", shifted.first { it.output.equals("q", ignoreCase = true) }.output)
        assertEquals("I", shifted.first { it.label == "I" }.output)
        val caps = keys(KeyboardModel(caseMode = CaseMode.Caps))
        assertTrue(caps.filter { it.role == KeyRole.Character && it.label.length == 1 && it.label[0].isLetter() }.all { it.label[0].isUpperCase() })
    }

    @Test fun shiftKeyShowsTheMode() {
        val off = keys(KeyboardModel()).first { it.role == KeyRole.Shift }
        val once = keys(KeyboardModel(caseMode = CaseMode.Shifted)).first { it.role == KeyRole.Shift }
        val locked = keys(KeyboardModel(caseMode = CaseMode.Caps)).first { it.role == KeyRole.Shift }
        assertEquals("⇧", off.label)
        assertEquals(false, off.selected)
        assertEquals("Shift", off.description)
        assertEquals("⇧", once.label)
        assertEquals(true, once.selected)
        assertEquals("Shift on", once.description)
        assertEquals("⇪", locked.label)
        assertEquals(true, locked.selected)
        assertEquals("Caps lock", locked.description)
    }

    @Test fun symbolPagesHaveNoLettersAndKeepEnterSpaceAndBackspace() {
        listOf(Layer.Symbols, Layer.SymbolsMore).forEach { layer ->
            val row = keys(KeyboardModel(layer = layer, enter = EnterKey.Action(0, "SEND")))
            assertTrue(row.none { it.role == KeyRole.Character && it.output.any { ch -> ch.isLetter() } })
            assertEquals(1, row.count { it.role == KeyRole.Backspace })
            assertEquals(1, row.count { it.role == KeyRole.Space })
            assertEquals("SEND", row.first { it.role == KeyRole.Enter }.label)
            assertEquals("ABC", row.first { it.role == KeyRole.LayerLetters }.label)
        }
        assertEquals("?123", keys(KeyboardModel()).first { it.role == KeyRole.LayerSymbols }.label)
        assertEquals("#+=", keys(KeyboardModel(layer = Layer.Symbols)).first { it.role == KeyRole.LayerMore }.label)
        assertEquals("123", keys(KeyboardModel(layer = Layer.SymbolsMore)).first { it.role == KeyRole.LayerMore }.label)
    }

    @Test fun punctuationDoesNotChangeWithShift() {
        val comma = keys(KeyboardModel(caseMode = CaseMode.Caps)).first { it.id == "comma" }
        assertEquals(",", comma.output)
    }

    private fun keys(model: KeyboardModel) = Layouts.rows(model).flatMap { it.keys }
}
