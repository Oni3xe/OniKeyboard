package com.oni3xe.cybrkeyboard.ime

import android.os.PersistableBundle
import android.text.InputType

/** One saved clip. Text is kept only in the app's private no-backup file. */
data class ClipEntry(
    val id: String,
    val text: String,
    val pinned: Boolean,
    val savedAtMs: Long,
)

/**
 * Clipboard rules. Nothing here writes a log or talks to the network.
 * Unpinned clips live one hour. Pinned clips stay until deleted. The list holds at most ten.
 */
object ClipPolicy {
    const val MAX_CLIPS = 10
    const val MAX_CHARS = 2000
    const val UNPINNED_TTL_MS = 60L * 60L * 1000L

    /** Same string as [android.content.ClipDescription.EXTRA_IS_SENSITIVE], including before API 33. */
    const val SENSITIVE_EXTRA = "android.content.extra.IS_SENSITIVE"

    fun isPasswordField(inputType: Int): Boolean {
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val cls = inputType and InputType.TYPE_MASK_CLASS
        return when (cls) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    fun isSensitive(extras: PersistableBundle?): Boolean = extras?.getBoolean(SENSITIVE_EXTRA) == true

    /** Blank text is dropped. Longer text is cut to [MAX_CHARS]. */
    fun normalize(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return if (trimmed.length <= MAX_CHARS) trimmed else trimmed.take(MAX_CHARS)
    }

    fun expire(entries: List<ClipEntry>, nowMs: Long): List<ClipEntry> =
        entries.filter { it.pinned || nowMs - it.savedAtMs < UNPINNED_TTL_MS }

    /**
     * Record [raw] unless it is sensitive, the field is a password field, or it is not text.
     * Returns the same list when nothing was stored.
     */
    fun offer(
        entries: List<ClipEntry>,
        raw: String?,
        sensitive: Boolean,
        passwordField: Boolean,
        nowMs: Long,
        newId: String,
    ): List<ClipEntry> {
        if (sensitive || passwordField) return entries
        val text = normalize(raw) ?: return entries
        val live = expire(entries, nowMs)
        val previous = live.find { it.text == text }
        val without = live.filterNot { it.text == text }
        val fresh = ClipEntry(
            id = previous?.id ?: newId,
            text = text,
            pinned = previous?.pinned == true,
            savedAtMs = nowMs,
        )
        var trimmed = listOf(fresh) + without
        while (trimmed.size > MAX_CLIPS) {
            val victim = trimmed.filter { !it.pinned }.minByOrNull { it.savedAtMs } ?: return entries
            if (victim.id == fresh.id && trimmed.none { !it.pinned && it.id != fresh.id }) return live
            trimmed = trimmed.filterNot { it.id == victim.id }
        }
        return trimmed
    }

    fun pin(entries: List<ClipEntry>, id: String, pinned: Boolean): List<ClipEntry> =
        entries.map { if (it.id == id) it.copy(pinned = pinned) else it }

    fun delete(entries: List<ClipEntry>, id: String): List<ClipEntry> =
        entries.filterNot { it.id == id }

    fun clear(): List<ClipEntry> = emptyList()
}
