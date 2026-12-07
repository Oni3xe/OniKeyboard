package com.oni3xe.cybrkeyboard

import com.oni3xe.cybrkeyboard.ime.ImeWindowBlur
import org.junit.Assert.assertEquals
import org.junit.Test

class ImeWindowBlurTest {
    @Test
    fun solidModeAndDisabledBlurAndOldApisStayClear() {
        assertEquals(0, ImeWindowBlur.radiusPx(sdk = 30, glass = true, crossWindowBlurEnabled = true))
        assertEquals(0, ImeWindowBlur.radiusPx(sdk = 34, glass = false, crossWindowBlurEnabled = true))
        assertEquals(0, ImeWindowBlur.radiusPx(sdk = 34, glass = true, crossWindowBlurEnabled = false))
    }

    @Test
    fun glassOnApi31UsesTheAospMaximum() {
        assertEquals(ImeWindowBlur.MAX_PX, ImeWindowBlur.radiusPx(31, glass = true, crossWindowBlurEnabled = true))
        assertEquals(150, ImeWindowBlur.MAX_PX)
        assertEquals(ImeWindowBlur.MAX_PX, ImeWindowBlur.radiusPx(34, glass = true, crossWindowBlurEnabled = true))
    }
}
