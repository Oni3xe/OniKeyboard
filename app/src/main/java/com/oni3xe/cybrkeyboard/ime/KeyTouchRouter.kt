package com.oni3xe.cybrkeyboard.ime

/**
 * Multi-pointer key dispatcher. One object tracks every finger so two-thumb
 * typing keeps press order: a Space (or any later key) going down commits a
 * still-held letter first. Per-key Compose gesture detectors cannot do this,
 * and they also drop taps that land in the gap or get cancelled when a sibling
 * pointer starts.
 */
class KeyTouchRouter(
    val sequence: KeySequence = KeySequence(),
) {
    data class Popup(val keyId: String, val options: List<String>, val selected: Int?)

    data class Event(
        val commits: List<String> = emptyList(),
        val functionKey: KeyDef? = null,
        val functionUp: Boolean = false,
        val showId: String? = null,
        val clearId: String? = null,
        val popup: Popup? = null,
        val haptic: Boolean = false,
    )

    private class Finger(
        val key: KeyDef,
        val output: String,
        val defer: Boolean,
        val options: List<String>,
        val downX: Float,
        val downTimeMs: Long,
        var popup: Boolean = false,
        var armed: Boolean = options.size <= 1,
        var selected: Int? = if (options.size == 1) 0 else null,
    )

    private val fingers = LinkedHashMap<Long, Finger>()

    fun down(pointerId: Long, key: KeyDef, x: Float, nowMs: Long): Event {
        if (fingers.containsKey(pointerId)) return Event()
        if (fingers.values.any { it.key.id == key.id }) return Event()
        val output = key.output
        val options = if (key.role == KeyRole.Character) Accents.options(output) else emptyList()
        val defer = options.isNotEmpty()
        val commits = when (key.role) {
            KeyRole.Character, KeyRole.Space -> sequence.down(key.id, if (key.role == KeyRole.Space) " " else output, defer)
            else -> sequence.flushPending()
        }
        fingers[pointerId] = Finger(key, output, defer, options, x, nowMs)
        val function = if (key.role != KeyRole.Character && key.role != KeyRole.Space) key else null
        return Event(
            commits = commits,
            functionKey = function,
            showId = key.id,
            haptic = true,
        )
    }

    fun move(
        pointerId: Long,
        x: Float,
        slop: Float,
        keyLeft: Float,
        keyWidth: Float,
        bubble: Float,
        gap: Float,
        deckWidth: Float,
    ): Event {
        val finger = fingers[pointerId] ?: return Event()
        if (!finger.popup || finger.options.size <= 1) return Event()
        if (Accents.slideArmed(finger.downX, x, slop)) finger.armed = true
        if (!finger.armed) return Event()
        val left = Accents.rowLeft(keyLeft, keyWidth, finger.options.size, bubble, gap, deckWidth)
        finger.selected = Accents.indexAt(x, left, bubble, gap, finger.options.size)
        return Event(popup = Popup(finger.key.id, finger.options, finger.selected))
    }

    fun up(pointerId: Long, x: Float, keyLeft: Float, keyWidth: Float, bubble: Float, gap: Float, deckWidth: Float): Event {
        val finger = fingers.remove(pointerId) ?: return Event()
        if (finger.popup && finger.options.size > 1 && finger.armed) {
            val left = Accents.rowLeft(keyLeft, keyWidth, finger.options.size, bubble, gap, deckWidth)
            finger.selected = Accents.indexAt(x, left, bubble, gap, finger.options.size)
        }
        val alternate = when {
            !finger.popup -> null
            finger.options.size == 1 -> finger.options.first()
            else -> finger.selected?.let { finger.options[it] }
        }
        val commits = sequence.up(finger.key.id, alternate)
        val functionUp = finger.key.role != KeyRole.Character && finger.key.role != KeyRole.Space
        return Event(commits = commits, functionUp = functionUp, clearId = finger.key.id)
    }

    fun cancel(pointerId: Long): Event {
        val finger = fingers.remove(pointerId) ?: return Event()
        val commits = sequence.cancel(finger.key.id)
        val functionUp = finger.key.role != KeyRole.Character && finger.key.role != KeyRole.Space
        return Event(commits = commits, functionUp = functionUp, clearId = finger.key.id)
    }

    fun cancelAll(): List<Event> = fingers.keys.toList().map { cancel(it) }

    fun msUntilLongPress(nowMs: Long): Long? {
        var wait: Long? = null
        for (finger in fingers.values) {
            if (!finger.defer || finger.popup) continue
            val remain = finger.downTimeMs + Accents.LONG_PRESS_MS - nowMs
            if (wait == null || remain < wait) wait = remain
        }
        return wait?.coerceAtLeast(0L)
    }

    fun fireLongPress(nowMs: Long): Event? {
        val finger = fingers.values.firstOrNull { it.defer && !it.popup && nowMs - it.downTimeMs >= Accents.LONG_PRESS_MS }
            ?: return null
        finger.popup = true
        sequence.popup(finger.key.id)
        return Event(
            popup = Popup(finger.key.id, finger.options, finger.selected),
            haptic = true,
        )
    }

    fun held(pointerId: Long): Boolean = fingers.containsKey(pointerId)

    fun heldKeyId(pointerId: Long): String? = fingers[pointerId]?.key?.id
}
