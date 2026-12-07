package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.Accents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccentsTest {
    @Test fun lettersMapToAccentsAndShiftCapitalisesThem() {
        assertEquals(listOf("3", "é", "è", "ê", "ë"), Accents.options("e"))
        assertEquals(listOf("3", "É", "È", "Ê", "Ë"), Accents.options("E"))
        assertEquals(listOf("à", "â", "æ", "@"), Accents.options("a"))
        assertEquals(listOf("À", "Â", "Æ", "@"), Accents.options("A"))
        assertEquals(listOf("ç"), Accents.options("c"))
        assertEquals(listOf("Ç"), Accents.options("C"))
        assertEquals(listOf("9", "ô", "œ"), Accents.options("o"))
        assertEquals(listOf("9", "Ô", "Œ"), Accents.options("O"))
        assertEquals(listOf("7", "ù", "û", "ü"), Accents.options("u"))
        assertEquals(listOf("7", "Ù", "Û", "Ü"), Accents.options("U"))
        assertEquals(listOf("8", "î", "ï"), Accents.options("i"))
        assertEquals(listOf("8", "Î", "Ï"), Accents.options("I"))
        assertEquals(listOf("6", "ÿ"), Accents.options("y"))
        assertEquals(listOf("6", "Ÿ"), Accents.options("Y"))
    }

    @Test fun topRowHintsAreNumbersAndLongPressOffersThatNumber() {
        val letters = "qwertyuiop"
        val numbers = "1234567890"
        letters.forEachIndexed { index, letter ->
            assertEquals(numbers[index].toString(), Accents.hint(letter.toString()))
            assertEquals(numbers[index].toString(), Accents.options(letter.toString()).first())
        }
        assertEquals("$", Accents.hint("s"))
        assertNull(Accents.hint(","))
        assertEquals(emptyList<String>(), Accents.options("."))
    }

    @Test fun slideSelectsABubbleAndReleaseOutsideSelectsNothing() {
        val left = Accents.rowLeft(keyLeft = 100f, keyWidth = 40f, count = 4, bubble = 40f, gap = 4f, deckWidth = 400f)
        assertEquals(100f + 20f - (4 * 40f + 3 * 4f) / 2f, left)
        assertEquals(0, Accents.indexAt(left + 10f, left, 40f, 4f, 4))
        assertEquals(1, Accents.indexAt(left + 40f + 4f + 5f, left, 40f, 4f, 4))
        assertNull(Accents.indexAt(left - 1f, left, 40f, 4f, 4))
        assertNull(Accents.indexAt(left + 4 * 40f + 3 * 4f + 1f, left, 40f, 4f, 4))
        assertEquals(false, Accents.slideArmed(10f, 12f, 8f))
        assertEquals(true, Accents.slideArmed(10f, 20f, 8f))
    }
}
