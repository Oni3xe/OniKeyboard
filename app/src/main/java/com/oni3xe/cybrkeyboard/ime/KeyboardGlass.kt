package com.oni3xe.cybrkeyboard.ime

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.oni3xe.chromekit.theme.CybrColors
import com.oni3xe.chromekit.theme.GlassStyle

/**
 * How see-through the keyboard is. Solid mode is fully opaque.
 *
 * Glass keys use [GlassStyle.borderAlpha] for the ground, so the platform blur shows through
 * the key grid. Caps sit halfway between that and [GlassStyle.surfaceAlpha]: firmer than the
 * ground, still translucent. The toolbar uses the same hairline plus [TOOLBAR_LIFT], painted
 * with [deepestGround], so the bar is a little darker than the keys and the blur still shows.
 */
object KeyboardGlass {
    /** Added to the glass hairline. Small enough that the toolbar blur stays visible. */
    const val TOOLBAR_LIFT = 0.08f

    /** Alpha of the theme ground over the blur, behind the keys. */
    fun backgroundAlpha(glass: GlassStyle?): Float = glass?.borderAlpha ?: OPAQUE

    /** Toolbar band. Slightly stronger than [backgroundAlpha], still well short of opaque. */
    fun toolbarGroundAlpha(glass: GlassStyle?): Float =
        if (glass == null) OPAQUE else (glass.borderAlpha + TOOLBAR_LIFT).coerceAtMost(0.4f)

    fun keyFillAlpha(glass: GlassStyle?): Float {
        glass ?: return OPAQUE
        return (glass.surfaceAlpha + glass.borderAlpha) / 2f
    }

    /** Emoji and CLIP. Same midpoint as the key caps. */
    fun toolbarFillAlpha(glass: GlassStyle?): Float = keyFillAlpha(glass)

    /** Darkest of the theme ground tokens: bg, surface 1, surface 2. */
    fun deepestGround(colors: CybrColors): Color =
        listOf(colors.bg, colors.surface1, colors.surface2).minBy { it.luminance() }

    /**
     * Resting key fill. CHOPPER inverts its surfaces (panels darker than the ground), so a
     * surface fill does not match the frame. Those caps use the frame colour. Other themes keep
     * surface 1.
     */
    fun restingCap(colors: CybrColors): Color =
        if (colors.surface1.luminance() < colors.bg.luminance()) colors.redDim else colors.surface1

    private const val OPAQUE = 1f
}
