package com.oni3xe.cybrkeyboard.ime

/** How one backspace press edits the target. The text itself is not kept. */
sealed class BackspacePlan {
    /** A selection exists: replace it with nothing. */
    data object DeleteSelection : BackspacePlan()

    /** No selection: delete this many UTF-16 code units before the cursor. Zero is a no-op. */
    data class DeleteBefore(val codeUnits: Int) : BackspacePlan()
}

/** Where a plan is applied. The service adapts an input connection; tests use a fake. */
interface BackspaceTarget {
    fun replaceSelection()
    fun deleteBefore(codeUnits: Int)
}

object Backspace {
    /**
     * Selection wins, even when [before] is non-empty. Otherwise delete one code point, which is
     * two code units when the cursor sits on a surrogate pair.
     */
    fun plan(selected: CharSequence?, before: CharSequence?): BackspacePlan {
        if (!selected.isNullOrEmpty()) return BackspacePlan.DeleteSelection
        return BackspacePlan.DeleteBefore(codeUnits(before))
    }

    fun codeUnits(before: CharSequence?): Int {
        if (before.isNullOrEmpty()) return 0
        val last = before.length - 1
        val tail = before[last]
        if (last >= 1 && Character.isLowSurrogate(tail) && Character.isHighSurrogate(before[last - 1])) {
            return 2
        }
        return 1
    }

    fun apply(plan: BackspacePlan, target: BackspaceTarget) {
        when (plan) {
            BackspacePlan.DeleteSelection -> target.replaceSelection()
            is BackspacePlan.DeleteBefore -> if (plan.codeUnits > 0) target.deleteBefore(plan.codeUnits)
        }
    }
}

/** Press-and-hold repeat. The first delete is immediate; these delays cover the rest. */
object BackspaceRepeat {
    const val INITIAL_DELAY_MS = 400L
    const val START_INTERVAL_MS = 80L
    const val MIN_INTERVAL_MS = 30L
}
