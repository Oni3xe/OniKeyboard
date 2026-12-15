package com.oni3xe.cybrkeyboard.ui

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.oni3xe.chromekit.HudDock
import com.oni3xe.chromekit.HudDockEnd
import com.oni3xe.chromekit.HudForm
import com.oni3xe.chromekit.HudFormRow
import com.oni3xe.chromekit.HudHeader
import com.oni3xe.chromekit.HudTextField
import com.oni3xe.chromekit.HudWindowButton
import com.oni3xe.chromekit.rememberHudBackGuard
import com.oni3xe.chromekit.theme.ChromekitSection
import com.oni3xe.chromekit.theme.ChromekitSettingsContent
import com.oni3xe.chromekit.theme.ChromekitToggleRow
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.chromekitSolidSurface
import com.oni3xe.cybrkeyboard.ime.KeyboardPrefs
import com.oni3xe.cybrkeyboard.ime.ImeStatus
import com.oni3xe.cybrkeyboard.ime.openInputMethodSettings
import com.oni3xe.cybrkeyboard.ime.readImeStatus
import com.oni3xe.cybrkeyboard.ime.showInputMethodPicker

/**
 * The OniKeyboard settings screen, Layout v2 (ChromeKit 1.5.2). A tab-less page that is already the
 * Settings screen: header, the Settings content (THEME first, then the keyboard's own sections), and a
 * dock holding only `[ BACK ]` in the far-right slot. There is nothing to save here, so Back never asks.
 */
@Composable
fun SettingsRoot() {
    val context = LocalContext.current
    CybrChrome {
        SyncBars()
        Box(Modifier.fillMaxSize()) {
            ThemeBackdrop()
            // Status bar, cutout and the keyboard shrink the page; the dock owns the navigation-bar inset.
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                            .union(WindowInsets.ime),
                    )
                    .chromekitSolidSurface(CybrTheme.tokens),
            ) {
                SettingsPage(Modifier.weight(1f))
                HudDock(
                    end = HudDockEnd.Back(
                        rememberHudBackGuard(dirty = false, onBack = { (context as? Activity)?.finish() }),
                    ),
                )
            }
        }
    }
}

@Composable
private fun SettingsPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val t = CybrTheme.tokens
    var status by remember { mutableStateOf(readImeStatus(context)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) status = readImeStatus(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    Column(modifier) {
        HudHeader(
            title = {
                Text("// ONIKEYBOARD", style = t.type.header, color = t.colors.red, maxLines = 1, softWrap = false)
            },
            status = {
                Text(
                    if (status.selected) "ON" else "OFF",
                    style = t.type.header,
                    color = if (status.selected) t.colors.cyan else t.colors.red,
                    maxLines = 1,
                    softWrap = false,
                )
            },
        )
        ChromekitSettingsContent(
            appOptions = {
                KeyboardSetup(status)
                KeyboardOptions()
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ColumnScope.KeyboardSetup(status: ImeStatus) {
    val context = LocalContext.current
    val t = CybrTheme.tokens
    var draft by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    ChromekitSection("Keyboard") {
        HudForm {
            HudFormRow("Enable") {
                StepField("enable", if (status.enabled) "ENABLED" else "NOT ENABLED", status.enabled, "Enable") {
                    note = if (openInputMethodSettings(context)) null else "Could not open settings"
                }
            }
            HudFormRow("Switch") {
                StepField("switch", if (status.selected) "SELECTED" else "NOT SELECTED", status.selected, "Switch") {
                    note = if (showInputMethodPicker(context)) null else "Could not open the keyboard list"
                }
            }
            HudFormRow("Test") {
                HudTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = "Type here",
                    modifier = Modifier.fillMaxWidth().testTag("field-test"),
                )
            }
        }
        Text(
            "Enable the keyboard in system settings, switch to it, then focus the test field. Test text is not saved.",
            style = t.type.caption,
            color = t.colors.textMuted,
        )
        val problem = note
        if (problem != null) {
            Text("!! $problem", style = t.type.caption, color = t.colors.error, maxLines = 1, softWrap = false)
        }
    }
}

/** State word on the start, the in-window button on the end, both inside one form field. */
@Composable
private fun StepField(tag: String, state: String, on: Boolean, button: String, onClick: () -> Unit) {
    val t = CybrTheme.tokens
    Row(Modifier.fillMaxWidth().testTag("field-$tag"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            state,
            style = t.type.label,
            color = if (on) t.colors.cyan else t.colors.red,
            maxLines = 1,
            softWrap = false,
        )
        HudWindowButton(button, onClick = onClick)
    }
}

@Composable
private fun ColumnScope.KeyboardOptions() {
    val context = LocalContext.current
    val t = CybrTheme.tokens
    var wallpaper by remember { mutableStateOf(KeyboardPrefs.wallpaper(context)) }
    var ticker by remember { mutableStateOf(KeyboardPrefs.ticker(context)) }
    ChromekitSection("Options") {
        ChromekitToggleRow("Background: launcher wallpaper", wallpaper) {
            wallpaper = it
            KeyboardPrefs.setWallpaper(context, it)
        }
        Text(
            "Off uses the solid theme ground. On draws the trusted launcher wallpaper under the keys.",
            style = t.type.caption,
            color = t.colors.textMuted,
        )
        ChromekitToggleRow("Idle strip", ticker) {
            ticker = it
            KeyboardPrefs.setTicker(context, it)
        }
        Text(
            "Short lines in the suggestion row when it has nothing to show.",
            style = t.type.caption,
            color = t.colors.textMuted,
        )
    }
}
