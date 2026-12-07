package com.oni3xe.cybrkeyboard

import android.text.InputType
import com.oni3xe.cybrkeyboard.ime.ClipActions
import com.oni3xe.cybrkeyboard.ime.ClipEntry
import com.oni3xe.cybrkeyboard.ime.ClipPolicy
import com.oni3xe.cybrkeyboard.ime.ClipStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ClipPolicyTest {
    private val hour = ClipPolicy.UNPINNED_TTL_MS

    @Test fun passwordFieldsAreNotRecorded() {
        val passwords = listOf(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD,
        )
        passwords.forEach { type ->
            assertTrue(ClipPolicy.isPasswordField(type))
            val kept = ClipPolicy.offer(listOf(sample("keep")), "secret", sensitive = false, passwordField = true, nowMs = 0, newId = "n")
            assertEquals(listOf("keep"), kept.map { it.text })
        }
        assertFalse(ClipPolicy.isPasswordField(InputType.TYPE_CLASS_TEXT))
    }

    @Test fun sensitiveClipsAreSkipped() {
        assertEquals("android.content.extra.IS_SENSITIVE", ClipPolicy.SENSITIVE_EXTRA)
        assertFalse(ClipPolicy.isSensitive(null))
        val kept = ClipPolicy.offer(emptyList(), "secret", sensitive = true, passwordField = false, nowMs = 0, newId = "n")
        assertTrue(kept.isEmpty())
    }

    @Test fun blankAndNonTextAreDroppedAndLengthIsCapped() {
        assertNull(ClipPolicy.normalize(null))
        assertNull(ClipPolicy.normalize("   "))
        assertEquals("hi", ClipPolicy.normalize(" hi "))
        val long = "a".repeat(ClipPolicy.MAX_CHARS + 50)
        assertEquals(ClipPolicy.MAX_CHARS, ClipPolicy.normalize(long)?.length)
    }

    @Test fun oldestUnpinnedIsDroppedAndPinnedStay() {
        val pinned = (0 until 3).map { ClipEntry("p$it", "pin$it", pinned = true, savedAtMs = it.toLong()) }
        val loose = (0 until 8).map { ClipEntry("u$it", "loose$it", pinned = false, savedAtMs = 10L + it) }
        val next = ClipPolicy.offer(pinned + loose, "fresh", sensitive = false, passwordField = false, nowMs = 100, newId = "new")
        assertEquals(ClipPolicy.MAX_CLIPS, next.size)
        assertTrue(next.any { it.text == "fresh" })
        assertTrue(pinned.all { pin -> next.any { it.id == pin.id } })
        assertFalse(next.any { it.id == "u0" })
    }

    @Test fun aFullPinnedListRejectsANewClip() {
        val pinned = (0 until ClipPolicy.MAX_CLIPS).map { ClipEntry("p$it", "pin$it", pinned = true, savedAtMs = it.toLong()) }
        val next = ClipPolicy.offer(pinned, "fresh", sensitive = false, passwordField = false, nowMs = 50, newId = "new")
        assertEquals(pinned.map { it.id }, next.map { it.id })
    }

    @Test fun unpinnedClipsExpireAfterOneHourAndPinnedDoNot() {
        val entries = listOf(
            ClipEntry("old", "old", pinned = false, savedAtMs = 0),
            ClipEntry("pin", "pin", pinned = true, savedAtMs = 0),
            ClipEntry("new", "new", pinned = false, savedAtMs = hour),
        )
        val left = ClipPolicy.expire(entries, hour)
        assertEquals(listOf("pin", "new"), left.map { it.text })
    }

    @Test fun clearRemovesPinnedClips() {
        assertTrue(ClipPolicy.clear().isEmpty())
    }

    @Test fun storeRoundTripAndDelete() {
        val dir = File.createTempFile("clips", "dir")
        dir.delete()
        dir.mkdirs()
        val store = ClipStore(File(dir, "clips.dat"))
        val entries = listOf(ClipEntry("1", "line\none", pinned = true, savedAtMs = 5))
        store.write(entries)
        assertEquals(entries, store.read())
        store.write(emptyList())
        assertTrue(store.read().isEmpty())
        dir.deleteRecursively()
    }

    @Test fun clipRowActionsArePlainTextWithPasteOnTheRight() {
        assertEquals(listOf("[delete]", "[pin]", "[paste]"), ClipActions.labels(pinned = false))
        assertEquals(listOf("[delete]", "[unpin]", "[paste]"), ClipActions.labels(pinned = true))
        assertEquals("[paste]", ClipActions.labels(pinned = false).last())
        assertEquals("[ clear all ]", ClipActions.CLEAR_ALL)
        assertEquals("[ close ]", ClipActions.CLOSE)
        assertEquals("[ clear ]", ClipActions.CONFIRM_CLEAR)
        assertEquals("[ back ]", ClipActions.CANCEL_CLEAR)
        assertEquals(16, ClipActions.TEXT_GAP_DP)
        assertTrue(ClipActions.TEXT_GAP_DP in 12..16)
    }

    @Test fun clipTextStaysOneLineAndEndsLongLinesWithTwoDots() {
        assertEquals("one two", ClipActions.truncate("one\ntwo", 20))
        assertEquals("hello", ClipActions.truncate("hello", 5))
        assertEquals("hel..", ClipActions.truncate("hello!", 5))
        assertEquals("hel..", ClipActions.truncate("hello world", 5))
        assertEquals("..", ClipActions.truncate("hello", 2))
        assertEquals("hel lo", ClipActions.fit("hel\nlo") { it.length <= 8 })
        assertEquals("hel..", ClipActions.fit("hello world") { it.length <= 5 })
        assertEquals("..", ClipActions.fit("hello") { false })
    }

    @Test fun clipsFileIsOutsideBackup() {
        val source = File("src/main/java/com/oni3xe/cybrkeyboard/ime/CybrInputMethodService.kt").readText()
        assertTrue(source.contains("noBackupFilesDir"))
        assertEquals("android.content.extra.IS_SENSITIVE", ClipPolicy.SENSITIVE_EXTRA)
    }

    private fun sample(text: String) = ClipEntry(text, text, pinned = false, savedAtMs = 0)
}
