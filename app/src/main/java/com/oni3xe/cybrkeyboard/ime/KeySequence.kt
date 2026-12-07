package com.oni3xe.cybrkeyboard.ime

/**
 * Order of letter commits. Runs on the main thread, in event order.
 * A key with no alternates commits on down. A key that can pop accents waits,
 * but a later key going down commits it immediately so rollover cannot reorder it.
 * A cancelled press that never opened the popup still commits once. The popup
 * commits only the chosen alternate.
 */
class KeySequence {
    private class Press(
        val output: String,
        var committed: Boolean,
        var popup: Boolean,
    )

    private val active = LinkedHashMap<String, Press>()

    /** @param defer true when a long-press popup is possible */
    fun down(id: String, output: String, defer: Boolean): List<String> {
        val commits = ArrayList<String>(2)
        for ((other, press) in active) {
            if (other == id || press.committed || press.popup) continue
            commits.add(press.output)
            press.committed = true
        }
        if (active[id] != null) return commits
        if (!defer) {
            commits.add(output)
            active[id] = Press(output, committed = true, popup = false)
        } else {
            active[id] = Press(output, committed = false, popup = false)
        }
        return commits
    }

    fun popup(id: String) {
        active[id]?.let { if (!it.committed) it.popup = true }
    }

    /** Commit every held key that is still waiting and not in an accent popup. */
    fun flushPending(): List<String> {
        val commits = ArrayList<String>(active.size)
        for ((_, press) in active) {
            if (press.committed || press.popup) continue
            commits.add(press.output)
            press.committed = true
        }
        return commits
    }

    fun up(id: String, alternate: String?): List<String> = finish(id, alternate, released = true)

    fun cancel(id: String): List<String> = finish(id, alternate = null, released = false)

    private fun finish(id: String, alternate: String?, released: Boolean): List<String> {
        val press = active.remove(id) ?: return emptyList()
        if (press.committed) return emptyList()
        if (press.popup) {
            return if (released && !alternate.isNullOrEmpty()) listOf(alternate) else emptyList()
        }
        return listOf(press.output)
    }
}
