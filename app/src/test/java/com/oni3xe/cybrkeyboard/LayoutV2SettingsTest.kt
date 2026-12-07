package com.oni3xe.cybrkeyboard

import android.graphics.Bitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oni3xe.chromekit.Tokens
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Layout standard v2 (ChromeKit 1.5.2) for the OniKeyboard settings screen: tab-less, Settings page
 * with THEME first, form fields on one left edge, in-window buttons, dock = [ BACK ] only. Writes the
 * PNGs the report links to (env LV2_SHOTS = directory, LV2_PREFIX = before | after).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w360dp-h780dp-xxhdpi")
class LayoutV2SettingsTest {
    @get:Rule val rule = createAndroidComposeRule<SettingsActivity>()

    private fun shot(name: String) {
        val dir = System.getenv("LV2_SHOTS") ?: return
        val prefix = System.getenv("LV2_PREFIX") ?: "after"
        File(dir).mkdirs()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$prefix-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shotTopAndBottom(width: String) {
        rule.waitForIdle()
        shot("settings-$width-top")
        rule.onNode(hasScrollAction()).performTouchInput { swipeUp(startY = height * 0.9f, endY = height * 0.05f) }
        rule.waitForIdle()
        shot("settings-$width-bottom")
    }

    @Test fun settingsScreenShots360dp() = shotTopAndBottom("360dp")

    @Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
    @Test fun settingsScreenShots411dp() = shotTopAndBottom("411dp")

    @Test fun dockIsBackOnlyAtFarRight() {
        rule.waitForIdle()
        val back = rule.onNodeWithContentDescription("Back").getUnclippedBoundsInRoot()
        val rootW = rule.onRoot().getUnclippedBoundsInRoot().let { it.right - it.left }
        assertEquals(
            (rootW.value - Tokens.Layout.ACTION_GUTTER_DP).toDouble(),
            back.right.value.toDouble(), 0.6,
        )
        // One button: no Save, Create, More, Delete, Settings, Search or retired Cancel.
        for (other in listOf("Save", "Create", "More", "Delete", "Settings", "Search", "Cancel")) {
            rule.onAllNodesWithContentDescription(other).assertCountEquals(0)
        }
    }

    @Test fun themeLivesInSettingsAndThereIsNoCustomizationEntry() {
        rule.waitForIdle()
        rule.onAllNodesWithText("THEME").assertCountEquals(1)
        rule.onAllNodesWithText("Theme").assertCountEquals(0)
        rule.onAllNodesWithText("CUSTOMIZATION", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test fun formFieldsShareOneLeftEdge() {
        rule.waitForIdle()
        val xs = listOf("field-enable", "field-switch", "field-test").map {
            rule.onNodeWithTag(it).getUnclippedBoundsInRoot().left.value.toDouble()
        }
        assertEquals(xs[0], xs[1], 0.6)
        assertEquals(xs[0], xs[2], 0.6)
        assertTrue("fields sit right of the label column", xs[0] >= Tokens.Layout.ACTION_SLOT_DP)
    }

    @Test fun backLeavesWithoutAskingBecauseNothingIsEdited() {
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("DISCARD CHANGES?", ignoreCase = true).assertCountEquals(0)
        assertTrue(rule.activity.isFinishing)
    }

    @Test fun typingInTheTestFieldIsNotAnEdit() {
        rule.waitForIdle()
        rule.onNodeWithTag("field-test").performClick()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("DISCARD CHANGES?", ignoreCase = true).assertCountEquals(0)
        assertTrue(rule.activity.isFinishing)
    }

    @Test fun sourceUsesKitComponentsOnly() {
        val src = File("src/main/java/com/oni3xe/cybrkeyboard/ui/SettingsScreen.kt").readText()
        for (banned in listOf("HudButton(", "hudPanel", "ChromekitCustomizationScreen", "HudBottomBar", "HudBottomActions", "\"Cancel\"")) {
            assertFalse("SettingsScreen must not use $banned", src.contains(banned))
        }
        for (required in listOf("HudDock(", "HudDockEnd.Back", "rememberHudBackGuard", "ChromekitSettingsContent", "HudForm", "HudWindowButton(")) {
            assertTrue("SettingsScreen must use $required", src.contains(required))
        }
    }
}
