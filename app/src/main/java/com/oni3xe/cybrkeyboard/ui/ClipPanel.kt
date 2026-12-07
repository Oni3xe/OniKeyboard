package com.oni3xe.cybrkeyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.cybrkeyboard.ime.ClipActions
import com.oni3xe.cybrkeyboard.ime.ClipEntry

/**
 * Clips over the whole key grid. The fill is the opaque theme ground, so keys do not show
 * through in glass mode. The parent sizes this to the key grid.
 */
@Composable
fun ClipPanel(
    entries: List<ClipEntry>,
    confirmClear: Boolean,
    recording: Boolean,
    onPaste: (ClipEntry) -> Unit,
    onPin: (ClipEntry) -> Unit,
    onDelete: (ClipEntry) -> Unit,
    onAskClear: () -> Unit,
    onConfirmClear: () -> Unit,
    onCancelClear: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = CybrTheme.tokens
    Column(
        modifier.panelFrame(),
        verticalArrangement = Arrangement.spacedBy(t.spacing.s),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "CLIPS",
                style = t.type.header,
                color = t.colors.red,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
            if (confirmClear) {
                ClipTextAction(ClipActions.CONFIRM_CLEAR, onConfirmClear)
                ClipTextAction(ClipActions.CANCEL_CLEAR, onCancelClear)
            } else if (entries.isNotEmpty()) {
                ClipTextAction(ClipActions.CLEAR_ALL, onAskClear)
            }
            ClipTextAction(ClipActions.CLOSE, onDismiss)
        }
        if (!recording) {
            Text("NOT RECORDED FROM THIS FIELD", style = t.type.caption, color = t.colors.textMuted, maxLines = 1, softWrap = false)
        }
        if (confirmClear) {
            Text("CLEAR ALL CLIPS", style = t.type.caption, color = t.colors.red, maxLines = 1, softWrap = false)
        }
        if (entries.isEmpty()) {
            Text("EMPTY", style = t.type.data, color = t.colors.textMuted, maxLines = 1, softWrap = false)
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                entries.forEach { entry ->
                    ClipRow(entry, onPaste, onPin, onDelete)
                }
            }
        }
    }
}

@Composable
private fun ClipRow(
    entry: ClipEntry,
    onPaste: (ClipEntry) -> Unit,
    onPin: (ClipEntry) -> Unit,
    onDelete: (ClipEntry) -> Unit,
) {
    val labels = ClipActions.labels(entry.pinned)
    val clicks = listOf<() -> Unit>({ onDelete(entry) }, { onPin(entry) }, { onPaste(entry) })
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ClipLine(entry.text, Modifier.weight(1f))
        Spacer(Modifier.width(ClipActions.TEXT_GAP_DP.dp))
        labels.forEachIndexed { index, label ->
            ClipTextAction(label, clicks[index])
        }
    }
}

/** One line in the space left of the actions. Overflow ends in "..". */
@Composable
private fun ClipLine(text: String, modifier: Modifier = Modifier) {
    val t = CybrTheme.tokens
    val measurer = rememberTextMeasurer()
    val style = t.type.body
    val color = t.colors.text
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val shown = ClipActions.fit(text) { candidate ->
            measurer.measure(candidate, style = style, softWrap = false, maxLines = 1).size.width <= width
        }
        Text(shown, style = style, color = color, maxLines = 1, softWrap = false)
    }
}

/** Plain text, no frame. The touch area stays at least the kit's 48dp target. */
@Composable
private fun ClipTextAction(label: String, onClick: () -> Unit) {
    val t = CybrTheme.tokens
    val click = rememberUpdatedState(onClick)
    val target = Tokens.Layout.BUTTON_TOUCH_HEIGHT_DP.dp
    Box(
        Modifier
            .widthIn(min = target)
            .heightIn(min = target)
            .pointerInput(label) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (waitForUpOrCancellation() != null) click.value()
                }
            }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = t.type.label, color = t.colors.text, maxLines = 1, softWrap = false)
    }
}

/** Empty parts of a panel keep the touch, so the keys underneath do not see it. */
/** The opaque, framed ground the clipboard and emoji panels share over the keys. */
@Composable
internal fun Modifier.panelFrame(): Modifier {
    val t = CybrTheme.tokens
    return fillMaxSize()
        .background(t.colors.bg)
        .border(Tokens.Shape.BORDER_DP.dp, t.colors.redDim)
        .holdTouches()
        .padding(t.spacing.s)
}

internal fun Modifier.holdTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false).consume()
        while (true) {
            val event = awaitPointerEvent()
            event.changes.forEach { it.consume() }
            if (event.changes.none { it.pressed }) break
        }
    }
}
