package com.oni3xe.cybrkeyboard.ime

import com.oni3xe.chromekit.Tokens

/**
 * Clipboard controls, as compact bracket text. No framed buttons.
 * Item actions stay on the clip's line, paste on the right, with [TEXT_GAP_DP] before them.
 */
object ClipActions {
    const val CLEAR_ALL = "[ clear all ]"
    const val CLOSE = "[ close ]"
    const val CONFIRM_CLEAR = "[ clear ]"
    const val CANCEL_CLEAR = "[ back ]"

    /** Dead space between the clip text and its actions. Kit spacing, inside 12–16dp. */
    const val TEXT_GAP_DP = Tokens.Space.S16

    fun labels(pinned: Boolean): List<String> = listOf(
        "[delete]",
        if (pinned) "[unpin]" else "[pin]",
        "[paste]",
    )

    /** One line. Newlines become spaces. A line longer than [maxChars] ends in "..". */
    fun truncate(text: String, maxChars: Int): String {
        val flat = text.replace('\n', ' ')
        if (maxChars <= 0) return ""
        if (flat.length <= maxChars) return flat
        if (maxChars <= 2) return ".."
        return flat.take(maxChars - 2) + ".."
    }

    /** Longest [truncate] of [text] that [fits]. Overflow uses the same ".." ending. */
    fun fit(text: String, fits: (String) -> Boolean): String {
        val flat = text.replace('\n', ' ')
        if (fits(flat)) return flat
        var best = ".."
        var low = 0
        var high = flat.length
        while (low <= high) {
            val mid = (low + high) ushr 1
            val candidate = truncate(flat, mid)
            if (candidate.isNotEmpty() && fits(candidate)) {
                best = candidate
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return best
    }
}
