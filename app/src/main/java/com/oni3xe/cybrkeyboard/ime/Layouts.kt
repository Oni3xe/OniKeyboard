package com.oni3xe.cybrkeyboard.ime

import com.oni3xe.chromekit.Tokens
import java.util.Locale

enum class KeyRole {
    Character,
    Shift,
    Backspace,
    Space,
    Enter,
    LayerSymbols,
    LayerMore,
    LayerLetters,
}

data class KeyDef(
    val id: String,
    val role: KeyRole,
    val label: String,
    val output: String = "",
    val weight: Float = 1f,
    val selected: Boolean = false,
    val description: String = label,
)

data class KeyRow(val keys: List<KeyDef>, val inset: Float = 0f)

/** QWERTY, two symbol pages, and the dp height of the deck. Labels are US-ASCII. */
object Layouts {
    const val ROW_WEIGHT = 10f

    val rowDp: Int = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP
    val gapDp: Int = Tokens.Space.S4
    val padDp: Int = Tokens.Space.S8
    val previewDp: Int = Tokens.Layout.BUTTON_VISUAL_HEIGHT_DP
    val clipButtonDp: Int = Tokens.Layout.MENU_SLOT_DP

    /** Suggestion strip, emoji button and CLIP. This row is part of the covered, touchable keyboard. */
    val toolbarDp: Int = previewDp

    /** Square emoji control. Same height as the toolbar, so it stays square. */
    val emojiDp: Int = previewDp

    private const val WIDE = 1.5f
    private const val SPACE = 5f
    private const val INSET = 0.5f

    /**
     * Suggestion toolbar, four key rows, the gaps between them, and the bottom padding.
     * The navigation-bar inset is not included; the window adds it. There is no headroom above
     * the strip: previews overlap the strip instead of the app.
     */
    fun contentDp(): Int = toolbarDp + gapDp * 4 + rowDp * 4 + padDp

    /** Top of the suggestion row. It is the top of the keyboard. */
    fun toolbarTopDp(): Int = 0

    /** Distance from the top of the deck to the first key row: the toolbar, then one gap. */
    fun keysTopDp(): Int = toolbarDp + gapDp

    /** Height of the four key rows and the gaps between them. Panels fill exactly this block. */
    fun keyGridDp(): Int = rowDp * 4 + gapDp * 3

    /** Where app content stops: the top of the strip. The strip and the keys are covered. */
    fun coveredTopDp(): Int = toolbarTopDp()

    /** Key deck plus the navigation-bar inset the window draws behind. */
    fun windowHeightPx(density: Float, navBottomPx: Int): Int {
        val content = (contentDp() * density).toInt().coerceAtLeast(1)
        return content + navBottomPx.coerceAtLeast(0)
    }

    fun rows(model: KeyboardModel): List<KeyRow> = when (model.layer) {
        Layer.Letters -> letters(model.caseMode, model.enter)
        Layer.Symbols -> symbols(page2 = false, model.enter)
        Layer.SymbolsMore -> symbols(page2 = true, model.enter)
    }

    fun weightOf(row: KeyRow): Float = row.keys.sumOf { it.weight.toDouble() }.toFloat() + row.inset * 2f

    private fun letters(mode: CaseMode, enter: EnterKey): List<KeyRow> {
        val upper = mode != CaseMode.Lower
        return listOf(
            KeyRow(line(0, "qwertyuiop", upper)),
            KeyRow(line(1, "asdfghjkl", upper), inset = INSET),
            KeyRow(listOf(shift(mode)) + line(2, "zxcvbnm", upper) + backspace()),
            KeyRow(bottom(enter, letters = true)),
        )
    }

    private fun symbols(page2: Boolean, enter: EnterKey): List<KeyRow> {
        val top = if (page2) "~`|\\^_={}[" else "1234567890"
        val mid = if (page2) "]<>\"':;!?/" else "@#\$%&-+()/"
        val low = if (page2) "+*&%\$#-" else "*\"':;!?"
        val lead = if (page2) {
            KeyDef("layer-more", KeyRole.LayerMore, "123", weight = WIDE, description = "Numbers")
        } else {
            KeyDef("layer-more", KeyRole.LayerMore, "#+=", weight = WIDE, description = "More symbols")
        }
        return listOf(
            KeyRow(line(0, top, upper = false)),
            KeyRow(line(1, mid, upper = false)),
            KeyRow(listOf(lead) + line(2, low, upper = false) + backspace()),
            KeyRow(bottom(enter, letters = false)),
        )
    }

    private fun line(row: Int, chars: String, upper: Boolean): List<KeyDef> =
        chars.mapIndexed { index, glyph ->
            val text = if (upper && glyph.isLetter()) glyph.uppercase(Locale.US) else glyph.toString()
            KeyDef(
                id = "c-$row-$index",
                role = KeyRole.Character,
                label = text,
                output = text,
                description = text,
            )
        }

    private fun shift(mode: CaseMode): KeyDef {
        val (label, description) = when (mode) {
            CaseMode.Lower -> "⇧" to "Shift"
            CaseMode.Shifted -> "⇧" to "Shift on"
            CaseMode.Caps -> "⇪" to "Caps lock"
        }
        return KeyDef(
            id = "shift",
            role = KeyRole.Shift,
            label = label,
            weight = WIDE,
            selected = mode != CaseMode.Lower,
            description = description,
        )
    }

    private fun backspace() = KeyDef(
        id = "backspace",
        role = KeyRole.Backspace,
        label = "⌫",
        weight = WIDE,
        description = "Backspace",
    )

    private fun bottom(enter: EnterKey, letters: Boolean): List<KeyDef> {
        val layer = if (letters) {
            KeyDef("layer-symbols", KeyRole.LayerSymbols, "?123", weight = WIDE, description = "Symbols")
        } else {
            KeyDef("layer-letters", KeyRole.LayerLetters, "ABC", weight = WIDE, description = "Letters")
        }
        return listOf(
            layer,
            KeyDef("comma", KeyRole.Character, ",", output = ",", description = "Comma"),
            KeyDef("space", KeyRole.Space, "SPACE", output = " ", weight = SPACE, description = "Space"),
            KeyDef("period", KeyRole.Character, ".", output = ".", description = "Period"),
            KeyDef("enter", KeyRole.Enter, enter.label, weight = WIDE, description = enter.label),
        )
    }
}
