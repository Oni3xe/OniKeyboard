package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.Backspace
import com.oni3xe.cybrkeyboard.ime.BackspacePlan
import com.oni3xe.cybrkeyboard.ime.BackspaceRepeat
import com.oni3xe.cybrkeyboard.ime.BackspaceTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackspaceTest {
    @Test fun selectionIsDeletedWhole() {
        val plan = Backspace.plan(selected = "hello", before = "x")
        assertTrue(plan is BackspacePlan.DeleteSelection)
        val target = FakeTarget()
        Backspace.apply(plan, target)
        assertEquals(listOf("selection"), target.calls)
    }

    @Test fun emptySelectionDeletesOneCodeUnit() {
        assertEquals(BackspacePlan.DeleteBefore(1), Backspace.plan(selected = "", before = "a"))
        assertEquals(BackspacePlan.DeleteBefore(1), Backspace.plan(selected = null, before = "a"))
    }

    @Test fun nothingBeforeTheCursorIsANoOp() {
        val target = FakeTarget()
        Backspace.apply(Backspace.plan(null, ""), target)
        Backspace.apply(Backspace.plan(null, null), target)
        assertTrue(target.calls.isEmpty())
    }

    @Test fun aSurrogatePairIsOneDelete() {
        val emoji = "\uD83D\uDE00"
        assertEquals(2, Backspace.codeUnits(emoji))
        assertEquals(BackspacePlan.DeleteBefore(2), Backspace.plan(null, "a$emoji"))
        val lone = "\uDE00"
        assertEquals(BackspacePlan.DeleteBefore(1), Backspace.plan(null, lone))
        val target = FakeTarget()
        Backspace.apply(BackspacePlan.DeleteBefore(2), target)
        assertEquals(listOf("before:2"), target.calls)
    }

    @Test fun repeatSpeedsUpAndStaysPositive() {
        assertTrue(BackspaceRepeat.MIN_INTERVAL_MS > 0)
        assertTrue(BackspaceRepeat.MIN_INTERVAL_MS <= BackspaceRepeat.START_INTERVAL_MS)
        assertTrue(BackspaceRepeat.START_INTERVAL_MS <= BackspaceRepeat.INITIAL_DELAY_MS)
    }

    private class FakeTarget : BackspaceTarget {
        val calls = mutableListOf<String>()
        override fun replaceSelection() {
            calls += "selection"
        }

        override fun deleteBefore(codeUnits: Int) {
            calls += "before:$codeUnits"
        }
    }
}
