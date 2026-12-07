package com.oni3xe.cybrkeyboard.ime

/**
 * Words sorted by their folded spelling, with the frequency rank beside each one.
 * A lookup binary-searches the prefix range and keeps the best ranks in that range.
 * Folded spellings are stored, so a lookup does not walk the whole list or fold it again.
 */
class Lexicon private constructor(
    private val display: Array<String>,
    private val folded: Array<String>,
    private val rank: IntArray,
) {
    val size: Int get() = display.size

    fun suggest(prefix: String, limit: Int = Suggestions.SLOTS): List<Suggestion> {
        if (prefix.isEmpty() || limit <= 0 || size == 0) return emptyList()
        val key = Suggestions.fold(prefix)
        if (key.isEmpty()) return emptyList()
        val start = lower(key)
        val end = upper(key, start)
        if (start >= end) return emptyList()
        val best = IntArray(limit) { -1 }
        for (index in start until end) {
            insertBest(best, index)
        }
        val hits = ArrayList<Suggestion>(limit)
        for (index in best) {
            if (index < 0) continue
            hits.add(Suggestion(display[index], Suggestions.highlightEnd(display[index], key)))
        }
        return hits
    }

    /** First index whose folded spelling is at or after [key]. [size] when every spelling is before it. */
    fun lower(key: String): Int {
        var lo = 0
        var hi = size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (folded[mid] < key) lo = mid + 1 else hi = mid
        }
        return lo
    }

    /**
     * First index at or after [from] that is past every folded spelling starting with [key].
     * Spellings before [key] are skipped, so the search is valid from 0 as well as from [lower].
     */
    fun upper(key: String, from: Int = 0): Int {
        var lo = from
        var hi = size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (folded[mid] < key || folded[mid].startsWith(key)) lo = mid + 1 else hi = mid
        }
        return lo
    }

    private fun insertBest(best: IntArray, candidate: Int) {
        var slot = -1
        for (i in best.indices) {
            if (best[i] < 0 || rank[candidate] < rank[best[i]]) {
                slot = i
                break
            }
        }
        if (slot < 0) return
        for (i in best.lastIndex downTo slot + 1) best[i] = best[i - 1]
        best[slot] = candidate
    }

    companion object {
        val empty: Lexicon = Lexicon(emptyArray(), emptyArray(), IntArray(0))

        /** [frequencyOrder] is most common first. Only the first [keep] words are indexed. */
        fun build(frequencyOrder: List<String>, keep: Int): Lexicon {
            if (keep <= 0) return empty
            val taken = ArrayList<String>(keep.coerceAtMost(frequencyOrder.size))
            for (word in frequencyOrder) {
                if (word.isEmpty()) continue
                taken.add(word)
                if (taken.size == keep) break
            }
            val count = taken.size
            if (count == 0) return empty
            val folded = Array(count) { Suggestions.fold(taken[it]) }
            val order = MutableList(count) { it }
            order.sortWith(compareBy({ folded[it] }, { it }))
            val display = Array(count) { taken[order[it]] }
            val sortedFold = Array(count) { folded[order[it]] }
            val rank = IntArray(count) { order[it] }
            return Lexicon(display, sortedFold, rank)
        }
    }
}
