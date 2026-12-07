package com.oni3xe.cybrkeyboard.ime

import android.text.InputType
import java.util.Locale

enum class SuggestLanguage(val asset: String, val label: String) {
    English("words/en.txt", "EN"),
    French("words/fr.txt", "FR"),
    ;

    /** The other list. The box shows only [label], then this one's label after a tap. */
    fun other(): SuggestLanguage = if (this == English) French else English

    companion object {
        fun fromTag(tag: String?): SuggestLanguage =
            if (tag != null && tag.lowercase(Locale.US).startsWith("fr")) French else English

        /** A saved tap wins. Otherwise the subtype tag decides. */
        fun resolve(saved: SuggestLanguage?, subtypeTag: String?): SuggestLanguage =
            saved ?: fromTag(subtypeTag)
    }
}

/** One completion. [highlight] is how many leading characters match the typed prefix. */
data class Suggestion(val text: String, val highlight: Int)

/**
 * Offline prefix suggestions. Nothing here is written to disk or to a log.
 * There is no personal learning.
 */
object Suggestions {
    const val SLOTS = 3
    const val SLOT_CHARS = 12
    const val DEBOUNCE_MS = 45L
    /** Words fill the strip, or the strip stays as chrome with no lookup. */
    enum class FieldStrip { Words, Chrome }

    fun fieldStrip(inputType: Int): FieldStrip = if (allowed(inputType)) FieldStrip.Words else FieldStrip.Chrome

    fun allowed(inputType: Int): Boolean {
        if (RawField.isRaw(inputType)) return false
        if (ClipPolicy.isPasswordField(inputType)) return false
        val cls = inputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) return false
        if (cls == InputType.TYPE_CLASS_DATETIME) return false
        if (inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS != 0) return false
        return true
    }

    /** The letters being typed, after the last space or apostrophe. Empty when there is no word. */
    fun currentWord(before: CharSequence?): String {
        if (before.isNullOrEmpty()) return ""
        var start = before.length
        while (start > 0 && isWordChar(before[start - 1])) start--
        return before.subSequence(start, before.length).toString()
    }

    /**
     * Up to [limit] words, most frequent first, whose folded form starts with the folded prefix.
     * An empty prefix yields nothing. Accent folding makes "ete" match "été".
     */
    fun rank(words: List<String>, prefix: String, limit: Int = SLOTS): List<Suggestion> =
        Lexicon.build(words, words.size).suggest(prefix, limit)

    /**
     * Visual form of a suggestion for a fixed slot. Too-long words end in ".." .
     * The inserted text stays the full word. The highlight stops before the dots.
     */
    fun clipSlot(suggestion: Suggestion, maxChars: Int = SLOT_CHARS): Suggestion {
        if (suggestion.text.length <= maxChars) return suggestion
        val body = maxChars - 2
        if (body <= 0) return Suggestion("..", 0)
        return Suggestion(
            suggestion.text.take(body) + "..",
            suggestion.highlight.coerceAtMost(body),
        )
    }

    /** How many characters of [word] cover [foldedPrefix]. */
    fun highlightEnd(word: String, foldedPrefix: String): Int {
        var folded = 0
        var index = 0
        while (index < word.length && folded < foldedPrefix.length) {
            folded += fold(word[index].toString()).length
            index++
        }
        return index
    }

    fun fold(text: String): String = buildString(text.length) {
        text.forEach { append(foldChar(it)) }
    }

    private fun isWordChar(ch: Char): Boolean = ch.isLetter()

    private fun foldChar(ch: Char): String = when (ch.lowercaseChar()) {
        'à', 'á', 'â', 'ä', 'ã', 'å' -> "a"
        'æ' -> "ae"
        'ç' -> "c"
        'é', 'è', 'ê', 'ë' -> "e"
        'î', 'ï', 'ì', 'í' -> "i"
        'ô', 'ö', 'ò', 'ó', 'õ' -> "o"
        'œ' -> "oe"
        'ù', 'û', 'ü', 'ú' -> "u"
        'ÿ', 'ý' -> "y"
        'ñ' -> "n"
        else -> ch.lowercaseChar().toString()
    }
}
