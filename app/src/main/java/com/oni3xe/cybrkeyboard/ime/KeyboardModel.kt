package com.oni3xe.cybrkeyboard.ime

enum class Layer { Letters, Symbols, SymbolsMore }

/** Lower, one-shot shift, or caps lock. A second shift press while one-shot latches caps. */
enum class CaseMode { Lower, Shifted, Caps }

/**
 * Layout and shift for one editor session. Holds no typed text.
 * Shift: Lower, then one-shot, then caps lock, then Lower. One-shot clears after a commit.
 */
data class KeyboardModel(
    val layer: Layer = Layer.Letters,
    val caseMode: CaseMode = CaseMode.Lower,
    val enter: EnterKey = EnterKey.Newline,
) {
    fun shift(): KeyboardModel = copy(
        caseMode = when (caseMode) {
            CaseMode.Lower -> CaseMode.Shifted
            CaseMode.Shifted -> CaseMode.Caps
            CaseMode.Caps -> CaseMode.Lower
        },
    )

    /** A committed character, space or newline. Caps lock stays; one-shot shift does not. */
    fun afterCommit(): KeyboardModel =
        if (caseMode == CaseMode.Shifted) copy(caseMode = CaseMode.Lower) else this

    /** The keyboard hid. Letters come back. Shift, caps and the enter key stay. */
    fun retracted(): KeyboardModel = if (layer == Layer.Letters) this else copy(layer = Layer.Letters)

    fun layerKey(role: KeyRole): KeyboardModel = when (role) {
        KeyRole.LayerSymbols -> copy(layer = Layer.Symbols)
        KeyRole.LayerLetters -> copy(layer = Layer.Letters)
        KeyRole.LayerMore -> copy(layer = if (layer == Layer.SymbolsMore) Layer.Symbols else Layer.SymbolsMore)
        else -> this
    }

    /**
     * A new field resets case and picks letters or symbols. [restarting] keeps case and layer and
     * only refreshes the enter key (the same field updated its options).
     */
    fun bindField(
        inputType: Int,
        imeOptions: Int,
        actionId: Int,
        actionLabel: String?,
        restarting: Boolean,
    ): KeyboardModel {
        val next = EnterActions.resolve(imeOptions, inputType, actionId, actionLabel)
        if (restarting) return copy(enter = next)
        val nextLayer = if (EnterActions.preferSymbols(inputType)) Layer.Symbols else Layer.Letters
        return copy(enter = next, caseMode = CaseMode.Lower, layer = nextLayer)
    }
}
