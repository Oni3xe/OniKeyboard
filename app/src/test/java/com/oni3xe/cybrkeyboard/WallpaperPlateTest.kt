package com.oni3xe.cybrkeyboard

import com.oni3xe.chromekit.theme.BackgroundMode
import com.oni3xe.chromekit.theme.LauncherThemeContract
import com.oni3xe.chromekit.theme.resolveTheme
import com.oni3xe.cybrkeyboard.ime.Crop
import com.oni3xe.cybrkeyboard.ime.WallpaperPlate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperPlateTest {
    @Test fun defaultBackgroundWithAWallpaperUriFeedsTheKeyboardPlate() {
        val uri = "content://${LauncherThemeContract.AUTHORITY}/wallpaper/katana_tower"
        val shared = LauncherThemeContract.parse("red", 1, 1, 0, uri, "default")
        assertEquals(uri, shared!!.wallpaperUri)
        assertEquals(BackgroundMode.IMPORT, shared.background)
        assertTrue(WallpaperPlate.shouldDraw(enabled = true, uri = shared.wallpaperUri))
        val resolved = resolveTheme("red", followLauncher = true, shared = shared)
        assertEquals(uri, resolved.wallpaperUri)
        val bare = LauncherThemeContract.parse("red", 1, 0, 0, null, "default")!!
        assertEquals(BackgroundMode.DEFAULT, bare.background)
        assertFalse(WallpaperPlate.shouldDraw(enabled = true, uri = bare.wallpaperUri))
    }

    @Test fun wallpaperIsSkippedWhenOffOrMissing() {
        assertFalse(WallpaperPlate.shouldDraw(enabled = false, uri = "content://x"))
        assertFalse(WallpaperPlate.shouldDraw(enabled = true, uri = null))
        assertFalse(WallpaperPlate.shouldDraw(enabled = true, uri = ""))
        assertTrue(WallpaperPlate.shouldDraw(enabled = true, uri = "content://com.oni3xe.cybrlauncher.chromekit.theme/wallpaper/a"))
    }

    @Test fun cacheKeyBindsUriSizeAndTheme() {
        val key = WallpaperPlate.cacheKey("content://wall/1", 1080, 640, "noir")
        assertTrue(key.contains("content://wall/1"))
        assertTrue(key.contains("1080"))
        assertTrue(key.contains("640"))
        assertTrue(key.contains("noir"))
        assertFalse(key == WallpaperPlate.cacheKey("content://wall/1", 1080, 640, "red"))
    }

    @Test fun cropTakesTheBottomBandThatFillsTheKeyboard() {
        assertEquals(Crop(0, 150, 100, 200), WallpaperPlate.cropBottom(100, 200, 100, 50))
        assertEquals(Crop(0, 120, 100, 200), WallpaperPlate.cropBottom(100, 200, 50, 40))
        assertEquals(Crop(0, 0, 100, 200), WallpaperPlate.cropBottom(100, 200, 100, 500))
    }

    @Test fun sampleSizeKeepsTheDecodeNearTheTargetWidth() {
        assertEquals(1, WallpaperPlate.sampleSize(400, 480))
        assertEquals(8, WallpaperPlate.sampleSize(4000, 480))
    }
}
