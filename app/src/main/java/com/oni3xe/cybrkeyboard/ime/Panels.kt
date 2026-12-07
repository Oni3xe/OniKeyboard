package com.oni3xe.cybrkeyboard.ime

/**
 * Which key-grid panel is open. The toolbar buttons are the only controls:
 * tapping the open panel's button closes it, and tapping the other button switches.
 */
object Panels {
    data class Open(val clips: Boolean = false, val emoji: Boolean = false)

    fun toggleClips(open: Open): Open = if (open.clips) Open() else Open(clips = true)

    fun toggleEmoji(open: Open): Open = if (open.emoji) Open() else Open(emoji = true)

    /** Nothing open. Clipboard entries and the language choice live elsewhere. */
    fun closed(): Open = Open()
}
