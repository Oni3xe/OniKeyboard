package com.oni3xe.cybrkeyboard.ime

/** Theme choices as stored on disk and as held in memory. No field text. */
data class StoredTheme(
    val themeId: String,
    val glass: Boolean,
    val shadow: Boolean,
    val follow: Boolean,
)

/**
 * What to push into the in-memory theme so it matches disk.
 * While [refreshLauncher] is set, local theme, glass and shadow are left alone: the launcher share
 * is the source, and it carries theme, glass, shadow and wallpaper only.
 */
data class ThemeReloadPlan(
    val follow: Boolean? = null,
    val themeId: String? = null,
    val glass: Boolean? = null,
    val shadow: Boolean? = null,
    val refreshLauncher: Boolean = false,
) {
    val isEmpty: Boolean
        get() = follow == null && themeId == null && glass == null && shadow == null && !refreshLauncher
}

fun planThemeReload(memory: StoredTheme, disk: StoredTheme): ThemeReloadPlan {
    if (memory == disk) return ThemeReloadPlan()
    val follow = disk.follow.takeIf { it != memory.follow }
    if (disk.follow) return ThemeReloadPlan(follow = follow, refreshLauncher = true)
    return ThemeReloadPlan(
        follow = follow,
        themeId = disk.themeId.takeIf { it != memory.themeId },
        glass = disk.glass.takeIf { it != memory.glass },
        shadow = disk.shadow.takeIf { it != memory.shadow },
    )
}
