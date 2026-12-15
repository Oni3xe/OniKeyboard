package com.oni3xe.cybrkeyboard.ui

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import com.oni3xe.chromekit.LocalReduceMotion
import com.oni3xe.chromekit.systemReduceMotion
import com.oni3xe.chromekit.theme.ChromekitTheme
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.chromekitGlassBackground
import com.oni3xe.chromekit.theme.rememberChromekitThemeState
import com.oni3xe.cybrkeyboard.ime.WALLPAPER_MAX_BYTES
import com.oni3xe.cybrkeyboard.ime.readCapped
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Kit theme (eleven themes, glass, shadow, launcher sync) plus reduce-motion.
 * Release builds follow only the launcher's pinned release cert; an untrusted share is ignored.
 */
@Composable
fun CybrChrome(content: @Composable () -> Unit) {
    ChromekitTheme {
        CompositionLocalProvider(LocalReduceMotion provides systemReduceMotion(), content = content)
    }
}

/** Paints the activity window from the active theme so the bars follow the picker. */
@Composable
fun SyncBars() {
    val color = CybrTheme.tokens.colors.bg.toArgb()
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        window.statusBarColor = color
        window.navigationBarColor = color
        window.decorView.setBackgroundColor(color)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }
}

/**
 * Theme ground, then the launcher wallpaper when a trusted share provides one.
 * Glass blurs that layer on Android 12 and newer. Nothing here is typed text.
 */
@Composable
fun ThemeBackdrop() {
    val state = rememberChromekitThemeState()
    val tokens = CybrTheme.tokens
    val uri = state.wallpaperUri
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        image = withContext(Dispatchers.IO) {
            if (uri == null) {
                null
            } else {
                state.openSharedWallpaper()?.use { stream ->
                    val bytes = readCapped(stream, WALLPAPER_MAX_BYTES) ?: return@use null
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(tokens.colors.bg)) {
        val bmp = image
        if (bmp != null) {
            Image(
                bmp,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().chromekitGlassBackground(tokens),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
