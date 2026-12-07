package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.StoredTheme
import com.oni3xe.cybrkeyboard.ime.planThemeReload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeReloadTest {
    private val local = StoredTheme(themeId = "katana", glass = false, shadow = false, follow = false)

    @Test fun matchingMemoryIsANoOp() {
        assertTrue(planThemeReload(local, local).isEmpty)
    }

    @Test fun aLocalChangeAppliesThemeGlassAndShadowOnly() {
        val disk = local.copy(themeId = "phantom", glass = true, shadow = true)
        val plan = planThemeReload(local, disk)
        assertEquals("phantom", plan.themeId)
        assertEquals(true, plan.glass)
        assertEquals(true, plan.shadow)
        assertEquals(false, plan.refreshLauncher)
        assertNull(plan.follow)
    }

    @Test fun followingRefreshesTheLauncherAndDoesNotCopyLocalFields() {
        val memory = local.copy(follow = true, themeId = "ember")
        val disk = local.copy(follow = true, themeId = "phantom", glass = true, shadow = true)
        val plan = planThemeReload(memory, disk)
        assertTrue(plan.refreshLauncher)
        assertNull(plan.themeId)
        assertNull(plan.glass)
        assertNull(plan.shadow)
    }

    @Test fun breakingAwayAppliesTheLocalLook() {
        val memory = local.copy(follow = true)
        val disk = local.copy(follow = false, themeId = "icebreaker", glass = true)
        val plan = planThemeReload(memory, disk)
        assertEquals(false, plan.follow)
        assertEquals("icebreaker", plan.themeId)
        assertEquals(true, plan.glass)
        assertEquals(false, plan.refreshLauncher)
    }
}
