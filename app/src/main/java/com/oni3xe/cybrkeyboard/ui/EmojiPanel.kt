package com.oni3xe.cybrkeyboard.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.cybrkeyboard.ime.EmojiData
import com.oni3xe.cybrkeyboard.ime.Layouts

/** Emoji over the whole key grid, on the same opaque ground as the clipboard. */
@Composable
fun EmojiPanel(
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = CybrTheme.tokens
    var category by rememberSaveable { mutableIntStateOf(0) }
    val page = EmojiData.categories[category.coerceIn(0, EmojiData.categories.lastIndex)]
    Column(
        modifier.panelFrame(),
        verticalArrangement = Arrangement.spacedBy(t.spacing.s),
    ) {
        Row(
            Modifier.fillMaxWidth().height(Layouts.toolbarDp.dp),
            horizontalArrangement = Arrangement.spacedBy(t.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmojiData.categories.forEachIndexed { index, item ->
                CategoryChip(
                    glyph = item.glyph,
                    name = item.name,
                    selected = index == category,
                    onClick = { category = index },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(t.spacing.s),
        ) {
            page.emoji.chunked(8).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(t.spacing.s)) {
                    row.forEach { glyph ->
                        EmojiCell(glyph, onCommit, Modifier.weight(1f))
                    }
                    repeat(8 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    glyph: String,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = CybrTheme.tokens
    val frame = if (selected) t.colors.cyan else t.colors.redDim
    Box(
        modifier
            .height(Layouts.toolbarDp.dp)
            .border(Tokens.Shape.BORDER_DP.dp, frame)
            .tap(onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, style = t.type.label, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun EmojiCell(glyph: String, onCommit: (String) -> Unit, modifier: Modifier = Modifier) {
    val t = CybrTheme.tokens
    Box(
        modifier
            .height(Layouts.rowDp.dp)
            .tap { onCommit(glyph) }
            .semantics { contentDescription = glyph },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, style = t.type.header, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier {
    val click = rememberUpdatedState(onClick)
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            val up = waitForUpOrCancellation()
            if (up != null) click.value()
        }
    }
}
