package com.oni3xe.cybrkeyboard

import com.oni3xe.chromekit.theme.ChromekitThemes
import com.oni3xe.cybrkeyboard.ime.KeyboardGlass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardGlassTest {
    @Test fun solidModeIsOpaque() {
        assertEquals(1f, KeyboardGlass.backgroundAlpha(null))
        assertEquals(1f, KeyboardGlass.keyFillAlpha(null))
    }

    @Test fun glassKeysAreFirmerThanTheGroundAndClearerThanTheSurface() {
        ChromekitThemes.all.forEach { theme ->
            val ground = KeyboardGlass.backgroundAlpha(theme.glass)
            val keys = KeyboardGlass.keyFillAlpha(theme.glass)
            val strip = KeyboardGlass.toolbarGroundAlpha(theme.glass)
            val toolbar = KeyboardGlass.toolbarFillAlpha(theme.glass)
            assertEquals(theme.glass.borderAlpha, ground)
            assertEquals((theme.glass.surfaceAlpha + theme.glass.borderAlpha) / 2f, keys)
            assertTrue("${theme.label} caps are more opaque than the ground", keys > ground)
            assertTrue("${theme.label} caps stay translucent", keys < theme.glass.surfaceAlpha && keys < 1f)
            assertTrue(ground > 0f && ground < 0.5f)
            assertEquals(theme.glass.borderAlpha + KeyboardGlass.TOOLBAR_LIFT, strip)
            assertTrue("${theme.label} toolbar is a little darker than the keys", strip > ground)
            assertTrue("${theme.label} toolbar blur stays visible", strip < 0.5f)
            assertEquals(keys, toolbar)
            assertTrue(toolbar > strip)
        }
    }

    @Test fun toolbarTintUsesTheDarkestGroundToken() {
        val chopper = ChromekitThemes.byId("noir")
        assertEquals(chopper.tokens.colors.surface1, KeyboardGlass.deepestGround(chopper.tokens.colors))
        val katana = ChromekitThemes.byId("red")
        assertEquals(katana.tokens.colors.bg, KeyboardGlass.deepestGround(katana.tokens.colors))
    }

    @Test fun chopperCapsUseTheFrameColour() {
        val chopper = ChromekitThemes.byId("noir")
        assertEquals("CHOPPER", chopper.label)
        assertEquals(chopper.tokens.colors.redDim, KeyboardGlass.restingCap(chopper.tokens.colors))
        ChromekitThemes.all.filter { it.id != "noir" }.forEach { theme ->
            assertEquals(theme.tokens.colors.surface1, KeyboardGlass.restingCap(theme.tokens.colors))
        }
    }
}
