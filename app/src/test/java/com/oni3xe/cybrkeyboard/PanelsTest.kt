package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.Panels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PanelsTest {
    @Test fun toolbarButtonsToggleAndSwitch() {
        val closed = Panels.Open()
        val clips = Panels.toggleClips(closed)
        assertEquals(Panels.Open(clips = true), clips)
        assertEquals(closed, Panels.toggleClips(clips))

        val emoji = Panels.toggleEmoji(closed)
        assertEquals(Panels.Open(emoji = true), emoji)
        assertEquals(closed, Panels.toggleEmoji(emoji))

        assertEquals(Panels.Open(emoji = true), Panels.toggleEmoji(clips))
        assertEquals(Panels.Open(clips = true), Panels.toggleClips(emoji))
    }

    @Test fun panelsHaveNoCloseControl() {
        val clip = File("src/main/java/com/oni3xe/cybrkeyboard/ui/ClipPanel.kt").readText()
        val emoji = File("src/main/java/com/oni3xe/cybrkeyboard/ui/EmojiPanel.kt").readText()
        assertFalse(clip.contains("Close"))
        assertFalse(clip.contains("onClose"))
        assertFalse(emoji.contains("Close"))
        assertFalse(emoji.contains("ABC"))
        assertFalse(emoji.contains("onLetters"))
    }

    @Test fun clipActionsStayBesideTheTextAndMenusAreBracketText() {
        val clip = File("src/main/java/com/oni3xe/cybrkeyboard/ui/ClipPanel.kt").readText()
        val row = clip.substringAfter("private fun ClipRow").substringBefore("private fun ClipLine")
        assertFalse(clip.contains("HudButton"))
        assertTrue(clip.contains("ClipActions.CLEAR_ALL"))
        assertTrue(clip.contains("ClipActions.CLOSE"))
        assertTrue(clip.contains("ClipActions.CONFIRM_CLEAR"))
        val line = row.substringAfter("Row(")
        assertTrue(line.contains("TEXT_GAP_DP"))
        assertTrue(line.contains("ClipLine"))
        assertTrue(line.indexOf("ClipLine") < line.indexOf("TEXT_GAP_DP"))
        assertTrue(line.indexOf("TEXT_GAP_DP") < line.indexOf("forEachIndexed"))
    }

    @Test fun hidingClosesPanels() {
        assertEquals(Panels.Open(), Panels.closed())
        assertFalse(Panels.closed().clips)
        assertFalse(Panels.closed().emoji)
    }
}
