package com.oni3xe.cybrkeyboard.ui

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.oni3xe.chromekit.LocalReduceMotion
import com.oni3xe.chromekit.Tokens
import com.oni3xe.chromekit.theme.BackgroundMode
import com.oni3xe.chromekit.theme.CybrTheme
import com.oni3xe.chromekit.theme.chromekitGlassBackground
import com.oni3xe.chromekit.theme.chromekitGlassGlow
import com.oni3xe.chromekit.theme.rememberChromekitThemeState
import com.oni3xe.cybrkeyboard.ime.Accents
import com.oni3xe.cybrkeyboard.ime.KeyBounds
import com.oni3xe.cybrkeyboard.ime.KeyHitTest
import com.oni3xe.cybrkeyboard.ime.KeyTouchRouter
import com.oni3xe.cybrkeyboard.ime.IdleTicker
import com.oni3xe.cybrkeyboard.ime.WallpaperPlate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import com.oni3xe.cybrkeyboard.ime.BackspaceRepeat
import com.oni3xe.cybrkeyboard.ime.ClipEntry
import com.oni3xe.cybrkeyboard.ime.KeyDef
import com.oni3xe.cybrkeyboard.ime.KeyboardGlass
import com.oni3xe.cybrkeyboard.ime.KeyRole
import com.oni3xe.cybrkeyboard.ime.KeyRow
import com.oni3xe.cybrkeyboard.ime.Layouts
import com.oni3xe.cybrkeyboard.ime.NavBarInsets
import com.oni3xe.cybrkeyboard.ime.PreviewBubble
import com.oni3xe.cybrkeyboard.ime.SuggestLanguage
import com.oni3xe.cybrkeyboard.ime.Suggestion
import com.oni3xe.cybrkeyboard.ime.Suggestions
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

private data class AccentPopup(val keyId: String, val options: List<String>, val selected: Int?)

/**
 * The deck. The suggestion row, emoji button and CLIP sit at the top of the keyboard.
 * A preview sits just above its key, over the strip when the key is on the top row.
 * Panels replace the key grid on an opaque ground.
 */
@Composable
fun KeyboardDeck(
    rows: List<KeyRow>,
    nav: NavBarInsets,
    clips: List<ClipEntry>,
    clipOpen: Boolean,
    emojiOpen: Boolean,
    confirmClear: Boolean,
    recordingClips: Boolean,
    drafting: Boolean,
    wallpaper: Boolean,
    tickerRunning: Boolean,
    language: SuggestLanguage,
    suggestions: List<Suggestion>,
    onKey: (KeyDef) -> Unit,
    onText: (String) -> Unit,
    onSuggestion: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onBackspace: () -> Unit,
    onToggleClips: () -> Unit,
    onToggleEmoji: () -> Unit,
    onPaste: (ClipEntry) -> Unit,
    onPin: (ClipEntry) -> Unit,
    onDelete: (ClipEntry) -> Unit,
    onAskClear: () -> Unit,
    onConfirmClear: () -> Unit,
    onCancelClear: () -> Unit,
) {
    val t = CybrTheme.tokens
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val repeat = remember { mutableStateOf<Job?>(null) }
    var pressedId by remember { mutableStateOf<String?>(null) }
    var accent by remember { mutableStateOf<AccentPopup?>(null) }
    var deckOrigin by remember { mutableStateOf(Offset.Zero) }
    var deckWidth by remember { mutableFloatStateOf(0f) }
    var anchors by remember { mutableStateOf(emptyMap<String, Rect>()) }
    val anchorState = rememberUpdatedState(anchors)
    val deckWidthState = rememberUpdatedState(deckWidth)
    val input = remember { KeyInput() }
    DisposableEffect(Unit) {
        onDispose { repeat.value?.cancel() }
    }
    fun press(key: KeyDef) {
        repeat.value?.cancel()
        repeat.value = null
        pressedId = key.id
        accent = null
        if (key.role == KeyRole.Backspace) {
            onBackspace()
            repeat.value = scope.launch {
                delay(BackspaceRepeat.INITIAL_DELAY_MS)
                var interval = BackspaceRepeat.START_INTERVAL_MS
                while (isActive) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onBackspace()
                    delay(interval)
                    interval = (interval * 4 / 5).coerceAtLeast(BackspaceRepeat.MIN_INTERVAL_MS)
                }
            }
        } else {
            onKey(key)
        }
    }
    val liveIds = rows.flatMap { row -> row.keys.map { it.id } }.toSet()
    if (anchors.keys.any { it !in liveIds }) {
        anchors = anchors.filterKeys { it in liveIds }
    }
    input.deckOrigin = deckOrigin
    input.anchors = anchors
    input.liveIds = liveIds
    input.keyOf = { id -> rows.asSequence().flatMap { it.keys.asSequence() }.firstOrNull { it.id == id } }
    input.deckWidth = { deckWidthState.value }
    input.anchorOf = { id -> anchorState.value[id] }
    input.onAnchor = { id, rect ->
        if (input.anchors[id] != rect) {
            input.anchors = input.anchors + (id to rect)
            anchors = input.anchors
        }
    }
    input.applyEvent = { event ->
        event.commits.forEach(onText)
        if (event.haptic) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        event.showId?.let { id ->
            pressedId = id
            if (accent?.keyId != id) accent = null
        }
        event.clearId?.let { id ->
            if (pressedId == id) pressedId = null
            if (accent?.keyId == id) accent = null
        }
        event.popup?.let { accent = AccentPopup(it.keyId, it.options, it.selected) }
        event.functionKey?.let { press(it) }
        if (event.functionUp) {
            repeat.value?.cancel()
            repeat.value = null
        }
    }
    val pressed = rows.asSequence().flatMap { it.keys.asSequence() }.firstOrNull { it.id == pressedId }
    val anchor = pressedId?.let { anchors[it] }
    val navStart = with(density) { nav.left.toDp() }
    val navEnd = with(density) { nav.right.toDp() }
    val navBottom = with(density) { nav.bottom.toDp() }
    val panelOpen = clipOpen || emojiOpen
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                deckOrigin = it.positionInRoot()
                deckWidth = it.size.width.toFloat()
            },
    ) {
        KeyboardGround(wallpaper)
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = navStart, end = navEnd, bottom = navBottom)
                .padding(horizontal = Layouts.padDp.dp)
                .padding(bottom = Layouts.padDp.dp),
        ) {
            SuggestionToolbar(
                drafting = drafting,
                tickerRunning = tickerRunning,
                language = language,
                suggestions = suggestions,
                clipOpen = clipOpen,
                emojiOpen = emojiOpen,
                onSuggestion = onSuggestion,
                onToggleLanguage = onToggleLanguage,
                onToggleEmoji = onToggleEmoji,
                onToggleClips = onToggleClips,
            )
            Spacer(Modifier.height(Layouts.gapDp.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(Layouts.keyGridDp().dp)
                    .onGloballyPositioned { coords ->
                        input.gridRoot = coords.positionInRoot()
                    }
                    .then(if (!panelOpen) Modifier.keyGridPointer(input) else Modifier),
            ) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(Layouts.gapDp.dp),
                ) {
                    rows.forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().height(Layouts.rowDp.dp),
                            horizontalArrangement = Arrangement.spacedBy(Layouts.gapDp.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KeyLine(
                                row = row,
                                pressedId = pressedId,
                                deckOrigin = deckOrigin,
                                input = input,
                            )
                        }
                    }
                }
                if (emojiOpen) {
                    EmojiPanel(onCommit = onText, modifier = Modifier.fillMaxSize())
                } else if (clipOpen) {
                    ClipPanel(
                        entries = clips,
                        confirmClear = confirmClear,
                        recording = recordingClips,
                        onPaste = onPaste,
                        onPin = onPin,
                        onDelete = onDelete,
                        onAskClear = onAskClear,
                        onConfirmClear = onConfirmClear,
                        onCancelClear = onCancelClear,
                        onDismiss = onToggleClips,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        val shown = pressed?.takeIf { PreviewBubble.showsFor(it.role) && accent == null && !panelOpen }
        val place = anchor
        if (shown != null && place != null && deckWidth > 0f) {
            PreviewBubbleBox(shown.label, place, deckWidth)
        }
        val popup = accent?.takeIf { !panelOpen }
        val popupAnchor = popup?.let { anchors[it.keyId] }
        if (popup != null && popupAnchor != null && deckWidth > 0f) {
            AccentRow(popup, popupAnchor, deckWidth)
        }
    }
}

@Composable
private fun SuggestionToolbar(
    drafting: Boolean,
    tickerRunning: Boolean,
    language: SuggestLanguage,
    suggestions: List<Suggestion>,
    clipOpen: Boolean,
    emojiOpen: Boolean,
    onSuggestion: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleEmoji: () -> Unit,
    onToggleClips: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(Layouts.toolbarDp.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SuggestionFrame(
            language.label,
            suggestions,
            showTicker = tickerRunning && suggestions.isEmpty() && !drafting,
            onToggleLanguage,
            onSuggestion,
        )
        Spacer(Modifier.width(Layouts.gapDp.dp))
        EmojiToggle(open = emojiOpen, onClick = onToggleEmoji)
        Spacer(Modifier.width(Layouts.gapDp.dp))
        ClipToggle(open = clipOpen, onClick = onToggleClips)
    }
}

/**
 * One square-cornered frame from the left of the strip to just before emoji.
 * The language cell is the left square of that same rectangle. No chamfer.
 */
@Composable
private fun RowScope.SuggestionFrame(
    code: String,
    suggestions: List<Suggestion>,
    showTicker: Boolean,
    onToggleLanguage: () -> Unit,
    onSuggestion: (String) -> Unit,
) {
    val t = CybrTheme.tokens
    val stroke = Tokens.Shape.BORDER_DP.dp
    val cell = Layouts.toolbarDp.dp - stroke * 2
    Box(
        Modifier
            .weight(1f)
            .height(Layouts.toolbarDp.dp)
            .border(stroke, t.colors.redDim),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = stroke),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(cell)
                    .fillMaxHeight()
                    .tapCommit(onToggleLanguage)
                    .semantics { contentDescription = code },
                contentAlignment = Alignment.Center,
            ) {
                Text(code, style = t.type.label, color = t.colors.cyan, maxLines = 1, softWrap = false)
            }
            Box(
                Modifier
                    .width(stroke)
                    .fillMaxHeight()
                    .background(t.colors.redDim),
            )
            if (showTicker) {
                IdleLine(Modifier.weight(1f).fillMaxHeight())
            } else {
                Row(Modifier.weight(1f).fillMaxHeight()) {
                    repeat(Suggestions.SLOTS) { index ->
                        SuggestionSlot(
                            suggestions.getOrNull(index),
                            Modifier.weight(1f).fillMaxHeight(),
                            onSuggestion,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionSlot(
    suggestion: Suggestion?,
    modifier: Modifier,
    onSuggestion: (String) -> Unit,
) {
    val t = CybrTheme.tokens
    val shown = suggestion?.let { Suggestions.clipSlot(it) }
    Box(
        modifier.padding(start = Tokens.Space.S8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (suggestion != null && shown != null) {
            val secondary = t.colors.cyan
            val rest = t.colors.text
            val label = buildAnnotatedString {
                val cut = shown.highlight.coerceIn(0, shown.text.length)
                withStyle(SpanStyle(color = secondary)) { append(shown.text.take(cut)) }
                withStyle(SpanStyle(color = rest)) { append(shown.text.drop(cut)) }
            }
            Text(
                label,
                style = t.type.label,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .tapCommit { onSuggestion(suggestion.text) }
                    .semantics { contentDescription = suggestion.text },
            )
        }
    }
}

@Composable
private fun PreviewBubbleBox(label: String, place: Rect, deckWidth: Float) {
    val t = CybrTheme.tokens
    val density = LocalDensity.current
    val bubbleW = with(density) { place.width.toDp() }.coerceAtLeast(Layouts.previewDp.dp)
    val bubbleH = Layouts.previewDp.dp
    val (x, y) = bubbleOrigin(place, with(density) { bubbleW.toPx() }, with(density) { bubbleH.toPx() }, deckWidth)
    val shape = t.shapes.chamfer
    Box(
        Modifier
            .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .width(bubbleW)
            .height(bubbleH)
            .clearAndSetSemantics { }
            .clip(shape)
            .background(t.colors.surface2)
            .border(Tokens.Shape.BORDER_DP.dp, t.colors.cyan, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = t.type.header, color = t.colors.text, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun AccentRow(popup: AccentPopup, place: Rect, deckWidth: Float) {
    val t = CybrTheme.tokens
    val density = LocalDensity.current
    val bubble = with(density) { Layouts.previewDp.dp.toPx() }
    val gap = with(density) { Layouts.gapDp.dp.toPx() }
    val left = Accents.rowLeft(place.left, place.width, popup.options.size, bubble, gap, deckWidth)
    val (_, y) = bubbleOrigin(place, bubble, bubble, deckWidth)
    val shape = t.shapes.chamfer
    popup.options.forEachIndexed { index, label ->
        val selected = index == popup.selected
        val x = left + index * (bubble + gap)
        Box(
            Modifier
                .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                .width(Layouts.previewDp.dp)
                .height(Layouts.previewDp.dp)
                .clearAndSetSemantics { }
                .clip(shape)
                .background(if (selected) t.colors.red else t.colors.surface2)
                .border(Tokens.Shape.BORDER_DP.dp, if (selected) t.colors.redBright else t.colors.cyan, shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = t.type.header,
                color = if (selected) t.colors.bg else t.colors.text,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun bubbleOrigin(place: Rect, bubbleW: Float, bubbleH: Float, deckWidth: Float): Pair<Float, Float> {
    val density = LocalDensity.current
    val gap = with(density) { Layouts.gapDp.dp.toPx() }
    return PreviewBubble.offset(
        keyLeft = place.left,
        keyTop = place.top,
        keyWidth = place.width,
        bubbleWidth = bubbleW,
        bubbleHeight = bubbleH,
        gap = gap,
        deckWidth = deckWidth,
    )
}

@Composable
private fun RowScope.KeyLine(
    row: KeyRow,
    pressedId: String?,
    deckOrigin: Offset,
    input: KeyInput,
) {
    if (row.inset > 0f) Spacer(Modifier.weight(row.inset))
    row.keys.forEach { key ->
        KeyCap(
            key,
            pressed = key.id == pressedId,
            deckOrigin = deckOrigin,
            input = input,
        )
    }
    if (row.inset > 0f) Spacer(Modifier.weight(row.inset))
}

@Composable
private fun RowScope.KeyCap(
    key: KeyDef,
    pressed: Boolean,
    deckOrigin: Offset,
    input: KeyInput,
) {
    val t = CybrTheme.tokens
    val shape = t.shapes.chamfer
    val keyAlpha = KeyboardGlass.keyFillAlpha(t.glass)
    val fill = when {
        pressed -> t.colors.red.copy(alpha = keyAlpha)
        key.selected -> t.colors.cyanDeep.copy(alpha = keyAlpha)
        else -> KeyboardGlass.restingCap(t.colors).copy(alpha = keyAlpha)
    }
    val frame = when {
        pressed -> t.colors.redBright
        key.selected -> t.colors.cyan
        else -> t.colors.redDim
    }
    val ink = when {
        pressed -> t.colors.bg
        key.selected -> t.colors.cyan
        else -> t.colors.red
    }
    val hint = Accents.hint(key.label)
    val onPlaced = remember(key.id) {
        { origin: Offset, width: Float, height: Float ->
            input.onAnchor(key.id, Rect(origin.x, origin.y, origin.x + width, origin.y + height))
        }
    }
    Box(
        Modifier
            .weight(key.weight)
            .height(Layouts.rowDp.dp)
            .onGloballyPositioned { coords ->
                val origin = coords.positionInRoot()
                onPlaced(Offset(origin.x - deckOrigin.x, origin.y - deckOrigin.y), coords.size.width.toFloat(), coords.size.height.toFloat())
            }
            .then(if (pressed) Modifier.chromekitGlassGlow(t) else Modifier)
            .clip(shape)
            .background(fill)
            .border(Tokens.Shape.BORDER_DP.dp, frame, shape)
            .semantics {
                role = Role.Button
                contentDescription = key.description
                if (key.role == KeyRole.Shift) selected = key.selected
                onClick {
                    input.a11yClick(key)
                    true
                }
            },
    ) {
        Text(key.label, style = t.type.label, color = ink, maxLines = 1, softWrap = false, modifier = Modifier.align(Alignment.Center))
        if (hint != null) {
            Text(
                hint,
                style = t.type.caption,
                color = t.colors.textMuted,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.align(Alignment.TopEnd).padding(2.dp),
            )
        }
    }
}

@Composable
private fun KeyboardGround(wallpaper: Boolean) {
    val t = CybrTheme.tokens
    val theme = rememberChromekitThemeState()
    val background = theme.background
    val wash = t.glass ?: if (wallpaper) theme.active.glass else null
    val keysAlpha = KeyboardGlass.backgroundAlpha(wash)
    val barAlpha = KeyboardGlass.toolbarGroundAlpha(wash)
    val keysColor = when (background) {
        BackgroundMode.NONE -> androidx.compose.ui.graphics.Color.Black.copy(alpha = keysAlpha)
        else -> t.colors.bg.copy(alpha = keysAlpha)
    }
    val barColor = when {
        wash == null -> keysColor
        background == BackgroundMode.NONE -> androidx.compose.ui.graphics.Color.Black.copy(alpha = barAlpha)
        else -> KeyboardGlass.deepestGround(t.colors).copy(alpha = barAlpha)
    }
    val plate = wallpaperPlate(wallpaper, theme.wallpaperUri, theme.active.id, theme)
    Box(Modifier.fillMaxSize()) {
        val image = plate
        if (image != null) {
            Image(
                image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
        }
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(Layouts.toolbarDp.dp)
                    .background(barColor)
                    .chromekitGlassBackground(t),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(keysColor)
                    .chromekitGlassBackground(t),
            )
        }
    }
}

@Composable
private fun wallpaperPlate(
    enabled: Boolean,
    uri: String?,
    themeId: String,
    theme: com.oni3xe.chromekit.theme.ChromekitThemeState,
): androidx.compose.ui.graphics.ImageBitmap? {
    var plate by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        LaunchedEffect(enabled, uri, width, height, themeId) {
            if (!WallpaperPlate.shouldDraw(enabled, uri) || width < 8 || height < 8) {
                plate = null
                return@LaunchedEffect
            }
            val bitmap = withContext(Dispatchers.IO) {
                WallpaperPlate.load({ theme.openSharedWallpaper() }, uri.orEmpty(), width, height, themeId)
            }
            plate = bitmap?.asImageBitmap()
        }
    }
    return plate
}

@Composable
private fun IdleLine(modifier: Modifier) {
    val t = CybrTheme.tokens
    val reduce = LocalReduceMotion.current
    var index by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf(IdleTicker.reveal(IdleTicker.line(0), 0, reduce)) }
    LaunchedEffect(reduce) {
        if (reduce) {
            shown = IdleTicker.fit(IdleTicker.line(index))
            return@LaunchedEffect
        }
        while (isActive) {
            val line = IdleTicker.fit(IdleTicker.line(index))
            for (step in 1..line.length) {
                shown = IdleTicker.reveal(line, step, reduceMotion = false)
                kotlinx.coroutines.delay(IdleTicker.CHAR_MS)
            }
            kotlinx.coroutines.delay(IdleTicker.HOLD_MS)
            index = (index + 1) % IdleTicker.LINES.size
        }
    }
    Box(
        modifier.padding(horizontal = Tokens.Space.S8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(shown, style = t.type.label, color = t.colors.textMuted, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun EmojiToggle(open: Boolean, onClick: () -> Unit) {
    ToolbarToggle(open, Layouts.emojiDp, "Emoji", onClick) {
        Text("😀", style = CybrTheme.tokens.type.label, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun ClipToggle(open: Boolean, onClick: () -> Unit) {
    ToolbarToggle(open, Layouts.clipButtonDp, "Clipboard", onClick) {
        val t = CybrTheme.tokens
        val ink = if (open) t.colors.cyan else t.colors.red
        Text("CLIP", style = t.type.label, color = ink, maxLines = 1, softWrap = false)
    }
}

/** A toolbar button that opens a panel over the keys: cyan while [open]. */
@Composable
private fun ToolbarToggle(
    open: Boolean,
    widthDp: Int,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val t = CybrTheme.tokens
    val shape = t.shapes.chamfer
    val fill = if (open) t.colors.cyanDeep else t.colors.surface1
    val frame = if (open) t.colors.cyan else t.colors.redDim
    Box(
        Modifier
            .width(widthDp.dp)
            .height(Layouts.toolbarDp.dp)
            .clip(shape)
            .background(fill.copy(alpha = KeyboardGlass.toolbarFillAlpha(t.glass)))
            .border(Tokens.Shape.BORDER_DP.dp, frame, shape)
            .tapCommit(onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun Modifier.tapCommit(onClick: () -> Unit): Modifier {
    val click = rememberUpdatedState(onClick)
    val view = LocalView.current
    return pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            val up = waitForUpOrCancellation()
            if (up != null) click.value()
        }
    }
}


@Composable
private fun Modifier.keyGridPointer(input: KeyInput): Modifier {
    return pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop
        val gap = Layouts.gapDp.dp.toPx()
        val pad = gap / 2f
        val bubble = Layouts.previewDp.dp.toPx()
        awaitPointerEventScope {
            try {
            while (true) {
                val now = SystemClock.uptimeMillis()
                val wait = input.router.msUntilLongPress(now)
                val event = if (wait != null) {
                    withTimeoutOrNull(wait) { awaitPointerEvent() }
                } else {
                    awaitPointerEvent()
                }
                if (event == null) {
                    input.router.fireLongPress(SystemClock.uptimeMillis())?.let(input.applyEvent)
                    continue
                }
                val origin = Offset(
                    input.gridRoot.x - input.deckOrigin.x,
                    input.gridRoot.y - input.deckOrigin.y,
                )
                event.changes.forEach { change ->
                    val x = change.position.x + origin.x
                    val y = change.position.y + origin.y
                    val anchor = { id: String ->
                        input.anchorOf(id)?.let { KeyBounds(it.left, it.top, it.right, it.bottom) }
                    }
                    when {
                        change.changedToDown() -> {
                            val id = KeyHitTest.keyAt(x, y, input.bounds(), pad, input.liveIds) ?: return@forEach
                            val key = input.keyOf(id) ?: return@forEach
                            input.applyEvent(input.router.down(change.id.value, key, x, SystemClock.uptimeMillis()))
                            change.consume()
                        }
                        change.changedToUp() -> {
                            if (!input.router.held(change.id.value)) return@forEach
                            val fingerAnchor = input.routerAnchor(change.id.value, anchor)
                            input.applyEvent(
                                input.router.up(
                                    change.id.value,
                                    x,
                                    fingerAnchor?.left ?: 0f,
                                    fingerAnchor?.let { it.right - it.left } ?: 0f,
                                    bubble,
                                    gap,
                                    input.deckWidth(),
                                ),
                            )
                            change.consume()
                        }
                        !change.pressed -> {
                            if (!input.router.held(change.id.value)) return@forEach
                            input.applyEvent(input.router.cancel(change.id.value))
                            change.consume()
                        }
                        change.positionChanged() -> {
                            if (!input.router.held(change.id.value)) return@forEach
                            val fingerAnchor = input.routerAnchor(change.id.value, anchor)
                            input.applyEvent(
                                input.router.move(
                                    change.id.value,
                                    x,
                                    slop,
                                    fingerAnchor?.left ?: 0f,
                                    fingerAnchor?.let { it.right - it.left } ?: 0f,
                                    bubble,
                                    gap,
                                    input.deckWidth(),
                                ),
                            )
                        }
                    }
                }
            }
            } finally {
                input.router.cancelAll().forEach(input.applyEvent)
            }
        }
    }
}

private class KeyInput {
    val router = KeyTouchRouter()
    var applyEvent: (KeyTouchRouter.Event) -> Unit = {}
    var keyOf: (String) -> KeyDef? = { null }
    var liveIds: Set<String> = emptySet()
    var anchors: Map<String, Rect> = emptyMap()
    var anchorOf: (String) -> Rect? = { null }
    var deckWidth: () -> Float = { 0f }
    var deckOrigin: Offset = Offset.Zero
    var gridRoot: Offset = Offset.Zero
    var onAnchor: (String, Rect) -> Unit = { _, _ -> }

    fun bounds(): Map<String, KeyBounds> =
        KeyHitTest.live(
            anchors.mapValues { (_, rect) -> KeyBounds(rect.left, rect.top, rect.right, rect.bottom) },
            liveIds,
        )

    fun routerAnchor(pointerId: Long, lookup: (String) -> KeyBounds?): KeyBounds? =
        router.heldKeyId(pointerId)?.let(lookup)

    fun a11yClick(key: KeyDef) {
        val now = SystemClock.uptimeMillis()
        applyEvent(router.down(A11Y_POINTER, key, 0f, now))
        applyEvent(router.up(A11Y_POINTER, 0f, 0f, 0f, 40f, 4f, deckWidth()))
    }

    private companion object {
        const val A11Y_POINTER = Long.MIN_VALUE
    }
}
