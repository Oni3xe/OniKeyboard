package com.oni3xe.cybrkeyboard.ime

/** Where the press bubble sits, in the keyboard's own coordinates. Pure, so it can be tested. */
object PreviewBubble {
    /** Character keys only. Shift, backspace, space, enter and the layer keys stay quiet. */
    fun showsFor(role: KeyRole): Boolean = role == KeyRole.Character

/**
 * Top-left of a bubble centered on the key. Its bottom edge is [gap] above the key.
 * [x] stays inside the keyboard. [y] is never above the keyboard, so a top-row bubble
 * overlaps the suggestion strip instead of floating over the app.
 */
fun offset(
    keyLeft: Float,
    keyTop: Float,
    keyWidth: Float,
    bubbleWidth: Float,
    bubbleHeight: Float,
    gap: Float,
    deckWidth: Float,
): Pair<Float, Float> {
    val rawX = keyLeft + keyWidth / 2f - bubbleWidth / 2f
    val maxX = (deckWidth - bubbleWidth).coerceAtLeast(0f)
    val x = rawX.coerceIn(0f, maxX)
    val y = (keyTop - gap - bubbleHeight).coerceAtLeast(0f)
    return x to y
}
}
