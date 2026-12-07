package com.oni3xe.cybrkeyboard.ime

import java.util.Locale
import kotlin.math.abs

/**
 * Long-press alternates for letter keys.
 * A short tap still commits the key. Once the popup is open, a slide picks an alternate and
 * release commits it. Release without a slide, or outside the row, commits nothing.
 * A key whose only alternate is its number commits that number on release.
 */
object Accents {
    const val LONG_PRESS_MS = 300L

    private val accents = mapOf(
        'a' to "àâæ",
        'c' to "ç",
        'e' to "éèêë",
        'i' to "îï",
        'o' to "ôœ",
        'u' to "ùûü",
        'y' to "ÿ",
    )
    private const val TOP = "qwertyuiop"
    private const val NUMBERS = "1234567890"
    private val symbols = mapOf(
        'a' to "@",
        's' to "$",
        'd' to "&",
        'z' to "*",
        'x' to "?",
        'n' to "%",
    )

    /** Corner hint: the top-row number, or a symbol on a lower-row letter. */
    fun hint(label: String): String? {
        val base = baseLetter(label) ?: return null
        val number = number(base)
        if (number != null) return number.toString()
        return symbols[base]
    }

    /** Popup entries. Numbers stay digits. Accents follow shift. */
    fun options(output: String): List<String> {
        val base = baseLetter(output) ?: return emptyList()
        val shifted = output.length == 1 && output[0].isUpperCase()
        val number = number(base)?.toString()
        val marks = accents[base].orEmpty().map { ch ->
            if (shifted) ch.toString().uppercase(Locale.FRENCH) else ch.toString()
        }
        val symbol = symbols[base]
        return listOfNotNull(number) + marks + listOfNotNull(symbol)
    }

    fun rowLeft(
        keyLeft: Float,
        keyWidth: Float,
        count: Int,
        bubble: Float,
        gap: Float,
        deckWidth: Float,
    ): Float {
        if (count <= 0) return 0f
        val rowW = count * bubble + (count - 1) * gap
        val raw = keyLeft + keyWidth / 2f - rowW / 2f
        return raw.coerceIn(0f, (deckWidth - rowW).coerceAtLeast(0f))
    }

    /**
     * Which bubble [fingerX] is over. Null when the finger is outside the row.
     * A single bubble is selected whenever the finger is within it.
     */
    fun indexAt(fingerX: Float, rowLeft: Float, bubble: Float, gap: Float, count: Int): Int? {
        if (count <= 0 || bubble <= 0f) return null
        val width = count * bubble + (count - 1).coerceAtLeast(0) * gap
        val x = fingerX - rowLeft
        if (x < 0f || x > width) return null
        if (count == 1) return 0
        val span = bubble + gap
        val index = (x / span).toInt().coerceIn(0, count - 1)
        val into = x - index * span
        if (into <= bubble) return index
        val next = index + 1
        if (next >= count) return index
        return if (into - bubble < gap / 2f) index else next
    }

    fun slideArmed(downX: Float, nowX: Float, slop: Float): Boolean = abs(nowX - downX) >= slop

    private fun baseLetter(label: String): Char? {
        if (label.length != 1 || !label[0].isLetter()) return null
        return label[0].lowercaseChar()
    }

    private fun number(base: Char): Char? {
        val index = TOP.indexOf(base)
        return if (index >= 0) NUMBERS[index] else null
    }
}
