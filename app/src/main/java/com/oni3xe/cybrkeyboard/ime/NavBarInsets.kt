package com.oni3xe.cybrkeyboard.ime

/** Navigation-bar and cutout insets that the keyboard must clear. Pixels, from the window. */
data class NavBarInsets(
    val left: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
)
