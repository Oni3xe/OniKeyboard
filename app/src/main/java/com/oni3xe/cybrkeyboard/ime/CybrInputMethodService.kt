package com.oni3xe.cybrkeyboard.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import java.util.function.Consumer
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.oni3xe.chromekit.theme.ChromekitThemeState
import com.oni3xe.chromekit.theme.SharedPreferencesThemePrefs
import com.oni3xe.chromekit.theme.ThemeSettings
import com.oni3xe.cybrkeyboard.BuildConfig
import com.oni3xe.cybrkeyboard.ui.CybrChrome
import com.oni3xe.cybrkeyboard.ui.KeyboardDeck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * QWERTY input method. Theme comes from chromekit, including a trusted launcher share of theme,
 * glass, shadow and wallpaper. Typed text is committed and then dropped. It is not stored.
 */
class CybrInputMethodService : InputMethodService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore = ViewModelStore()
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var model by mutableStateOf(KeyboardModel())
    private var nav by mutableStateOf(NavBarInsets())
    private var inputRoot: ImeRoot? = null
    private var inputType: Int = 0
    private val clipStore by lazy { ClipStore(java.io.File(noBackupFilesDir, "clips.dat")) }
    private var clips by mutableStateOf(emptyList<ClipEntry>())
    private var clipOpen by mutableStateOf(false)
    private var emojiOpen by mutableStateOf(false)
    private var confirmClear by mutableStateOf(false)
    private var language by mutableStateOf(SuggestLanguage.English)
    private var suggestions by mutableStateOf(emptyList<Suggestion>())
    private val suggestScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val suggestMain = Handler(Looper.getMainLooper())
    private var lookupJob: Job? = null
    private var lookupGen = 0
    /** Letters the keyboard itself has committed since the last break. Null means the cursor moved. */
    private var composing: String? = null
    private var drafting by mutableStateOf(false)
    private var selfEdit = false
    private var deckShown by mutableStateOf(false)
    private var wallpaperOn by mutableStateOf(false)
    private var tickerOn by mutableStateOf(true)
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KeyboardPrefs.WALLPAPER) wallpaperOn = KeyboardPrefs.wallpaper(this)
        if (key == KeyboardPrefs.TICKER) tickerOn = KeyboardPrefs.ticker(this)
    }
    private val clipChanged = ClipboardManager.OnPrimaryClipChangedListener { captureClip() }
    private val blurListener = Consumer<Boolean> { applyImeBars() }
    private var blurListening = false

    override fun onCreate() {
        super.onCreate()
        ChromekitThemeState.get(this, allowDebug = BuildConfig.DEBUG || BuildConfig.TRUST_BOX_SIGNED_LAUNCHER)
        wallpaperOn = KeyboardPrefs.wallpaper(this)
        tickerOn = KeyboardPrefs.ticker(this)
        getSharedPreferences(KeyboardPrefs.FILE, MODE_PRIVATE).registerOnSharedPreferenceChangeListener(prefListener)
        // Restore before CREATED. The window exists after super.onCreate.
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        installViewTreeOwners()
        applyImeBars()
        watchBlur()
        clips = ClipPolicy.expire(clipStore.read(), System.currentTimeMillis())
        storeClips(clips)
        clipboard()?.addPrimaryClipChangedListener(clipChanged)
    }

    override fun onDestroy() {
        lookupJob?.cancel()
        getSharedPreferences(KeyboardPrefs.FILE, MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefListener)
        stopBlurWatch()
        clipboard()?.removePrimaryClipChangedListener(clipChanged)
        val state = lifecycleRegistry.currentState
        if (state == Lifecycle.State.RESUMED) lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        viewModelStore.clear()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        // Compose builds the window recomposer from the content child (the framework input root),
        // then walks up to the decor view. Owners on the ComposeView alone are below that walk.
        installViewTreeOwners()
        val compose = ComposeView(this).apply { installOwners() }
        compose.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        compose.setContent {
            val snapshot = model
            CybrChrome {
                KeyboardDeck(
                    rows = Layouts.rows(snapshot),
                    nav = nav,
                    clips = clips,
                    clipOpen = clipOpen,
                    emojiOpen = emojiOpen,
                    confirmClear = confirmClear,
                    recordingClips = !ClipPolicy.isPasswordField(inputType),
                    drafting = drafting,
                    wallpaper = wallpaperOn,
                    tickerRunning = deckShown && tickerOn,
                    language = language,
                    suggestions = suggestions,
                    onKey = ::handleKey,
                    onText = ::commit,
                    onSuggestion = ::applySuggestion,
                    onToggleLanguage = ::toggleSuggestLanguage,
                    onBackspace = ::handleBackspace,
                    onToggleClips = ::toggleClips,
                    onToggleEmoji = ::toggleEmoji,
                    onPaste = ::pasteClip,
                    onPin = ::pinClip,
                    onDelete = ::deleteClip,
                    onAskClear = { confirmClear = true },
                    onConfirmClear = ::clearClips,
                    onCancelClear = { confirmClear = false },
                )
            }
        }
        // ComposeView is final. A root with an exact height is what the IME window sizes to.
        return ImeRoot(this, onNav = { nav = it }).apply {
            inputRoot = this
            installOwners()
            addView(
                compose,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        reloadTheme()
        inputType = attribute?.inputType ?: 0
        setComposing(null)
        selfEdit = false
        language = SuggestLanguage.resolve(KeyboardPrefs.suggestLanguage(this), activeSubtype()?.languageTag)
        if (attribute == null) {
            refreshSuggestions()
            return
        }
        model = model.bindField(
            inputType = attribute.inputType,
            imeOptions = attribute.imeOptions,
            actionId = attribute.actionId,
            actionLabel = attribute.actionLabel?.toString(),
            restarting = restarting,
        )
        refreshSuggestions()
    }

    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        language = SuggestLanguage.resolve(KeyboardPrefs.suggestLanguage(this), newSubtype.languageTag)
        refreshSuggestions()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        deckShown = true
        installViewTreeOwners()
        applyImeBars()
        inputRoot?.let { ViewCompat.requestApplyInsets(it) }
        moveToResumed()
        reloadTheme()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        installViewTreeOwners()
        applyImeBars()
        inputRoot?.let { ViewCompat.requestApplyInsets(it) }
        window?.window?.decorView?.post { applyImeBars() }
        moveToResumed()
    }

    override fun onComputeInsets(outInsets: Insets) {
        val root = inputRoot
        if (root == null || root.width <= 0 || root.height <= 0) {
            super.onComputeInsets(outInsets)
            return
        }
        val loc = IntArray(2)
        root.getLocationInWindow(loc)
        val density = resources.displayMetrics.density
        val coveredTop = loc[1] + (Layouts.coveredTopDp() * density).toInt()
        val touchLeft = loc[0] + root.navLeftPx
        val touchRight = loc[0] + root.width - root.navRightPx
        val touchBottom = loc[1] + root.height - root.navBottomPx
        outInsets.contentTopInsets = coveredTop
        outInsets.visibleTopInsets = coveredTop
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        if (touchRight > touchLeft && touchBottom > coveredTop) {
            outInsets.touchableRegion.set(touchLeft, coveredTop, touchRight, touchBottom)
        } else {
            outInsets.touchableRegion.setEmpty()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        deckShown = false
        retractDeck()
        moveToStarted()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        deckShown = false
        retractDeck()
        super.onWindowHidden()
    }

    /** Panels close and the letter keys return. Clips, shift, caps and EN/FR stay. */
    private fun retractDeck() {
        model = model.retracted()
        applyPanels(Panels.closed())
    }

    /** Decor view first: that is the top of the walk Compose does from the content child. */
    private fun installViewTreeOwners() {
        window?.window?.decorView?.installOwners()
    }

    private fun View.installOwners() {
        setViewTreeLifecycleOwner(this@CybrInputMethodService)
        setViewTreeViewModelStoreOwner(this@CybrInputMethodService)
        setViewTreeSavedStateRegistryOwner(this@CybrInputMethodService)
    }

    private fun moveToResumed() {
        if (lifecycleRegistry.currentState == Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    private fun applyImeBars() {
        val frame = window?.window ?: return
        ImeWindowBars.apply(frame)
        val glass = ChromekitThemeState.get(this, allowDebug = BuildConfig.DEBUG || BuildConfig.TRUST_BOX_SIGNED_LAUNCHER).glass
        ImeWindowBlur.apply(frame, glass)
    }

    private fun watchBlur() {
        if (Build.VERSION.SDK_INT < 31 || blurListening) return
        val manager = getSystemService(WindowManager::class.java) ?: return
        manager.addCrossWindowBlurEnabledListener(blurListener)
        blurListening = true
    }

    private fun stopBlurWatch() {
        if (!blurListening || Build.VERSION.SDK_INT < 31) return
        getSystemService(WindowManager::class.java)?.removeCrossWindowBlurEnabledListener(blurListener)
        blurListening = false
    }

    private fun clipboard(): ClipboardManager? = getSystemService(ClipboardManager::class.java)

    private fun toggleClips() {
        val next = Panels.toggleClips(Panels.Open(clipOpen, emojiOpen))
        if (next.clips) captureClip()
        applyPanels(next)
    }

    private fun toggleEmoji() {
        applyPanels(Panels.toggleEmoji(Panels.Open(clipOpen, emojiOpen)))
    }

    private fun applyPanels(next: Panels.Open) {
        if (!next.clips) confirmClear = false
        clipOpen = next.clips
        emojiOpen = next.emoji
    }

    private fun captureClip() {
        val cm = clipboard() ?: return
        val description = cm.primaryClipDescription
        val sensitive = ClipPolicy.isSensitive(description?.extras)
        val text = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        val next = ClipPolicy.offer(
            entries = clips,
            raw = text,
            sensitive = sensitive,
            passwordField = ClipPolicy.isPasswordField(inputType),
            nowMs = System.currentTimeMillis(),
            newId = java.util.UUID.randomUUID().toString(),
        )
        if (next !== clips) {
            clips = next
            storeClips(next)
        }
    }

    private fun storeClips(entries: List<ClipEntry>) {
        val snapshot = entries.toList()
        suggestScope.launch(Dispatchers.IO) { clipStore.write(snapshot) }
    }

    private fun pasteClip(entry: ClipEntry) {
        val ic = currentInputConnection ?: return
        selfEdit = true
        ic.commitText(entry.text, 1)
        noteInsert(entry.text)
        model = model.afterCommit()
        clipOpen = false
        confirmClear = false
        refreshSuggestions()
    }

    private fun pinClip(entry: ClipEntry) {
        clips = ClipPolicy.pin(clips, entry.id, pinned = !entry.pinned)
        storeClips(clips)
    }

    private fun deleteClip(entry: ClipEntry) {
        clips = ClipPolicy.delete(clips, entry.id)
        storeClips(clips)
    }

    private fun clearClips() {
        clips = ClipPolicy.clear()
        storeClips(clips)
        confirmClear = false
    }

    private fun moveToStarted() {
        if (lifecycleRegistry.currentState == Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
    }

    /** The system extract view would show the field text in this window. Keep editing in the app. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    private fun reloadTheme() {
        val state = ChromekitThemeState.get(this, allowDebug = BuildConfig.DEBUG || BuildConfig.TRUST_BOX_SIGNED_LAUNCHER)
        val diskSettings = ThemeSettings(SharedPreferencesThemePrefs.of(this))
        val disk = StoredTheme(
            diskSettings.localThemeId,
            diskSettings.glass,
            diskSettings.shadow,
            diskSettings.followLauncher,
        )
        val memory = StoredTheme(state.localThemeId, state.localGlass, state.localShadow, state.followLauncher)
        val plan = planThemeReload(memory, disk)
        if (plan.follow != null) state.useLauncherTheme(plan.follow)
        if (plan.refreshLauncher) {
            state.refresh()
            return
        }
        if (plan.themeId != null) state.selectTheme(plan.themeId)
        if (plan.glass != null) state.useGlass(plan.glass)
        if (plan.shadow != null) state.useShadow(plan.shadow)
    }

    private fun handleKey(key: KeyDef) {
        RawField.dpad(inputType, key)?.let { code ->
            sendDownUpKeyEvents(code)
            return
        }
        when (key.role) {
            KeyRole.Character -> commit(key.output)
            KeyRole.Space -> commit(" ")
            KeyRole.Shift -> model = model.shift()
            KeyRole.Enter -> enter()
            KeyRole.LayerSymbols, KeyRole.LayerMore, KeyRole.LayerLetters -> model = model.layerKey(key.role)
            KeyRole.Backspace -> handleBackspace()
        }
    }

    private fun commit(text: String) {
        if (text.isEmpty()) return
        val ic = currentInputConnection ?: return
        selfEdit = true
        ic.commitText(text, 1)
        noteInsert(text)
        model = model.afterCommit()
        refreshSuggestions()
    }

    /** Replace the word before the cursor with [choice] and a trailing space. */
    private fun applySuggestion(choice: String) {
        val ic = currentInputConnection ?: return
        selfEdit = true
        val word = composing ?: if (Suggestions.allowed(inputType)) {
            Suggestions.currentWord(ic.getTextBeforeCursor(48, 0))
        } else {
            ""
        }
        if (word.isNotEmpty()) ic.deleteSurroundingText(word.length, 0)
        ic.commitText("$choice ", 1)
        setComposing("")
        model = model.afterCommit()
        refreshSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (selfEdit) {
            selfEdit = false
            return
        }
        setComposing(if (newSelStart != newSelEnd) "" else null)
        refreshSuggestions()
    }

    private fun setComposing(value: String?) {
        composing = value
        drafting = !value.isNullOrEmpty()
    }

    private fun noteInsert(text: String) {
        if (!Suggestions.allowed(inputType)) {
            setComposing("")
            return
        }
        val word = StringBuilder(composing ?: "")
        for (ch in text) {
            if (ch.isLetter()) word.append(ch) else word.setLength(0)
        }
        setComposing(word.toString())
    }

    private fun noteDelete(units: Int) {
        val word = composing ?: return
        setComposing(word.dropLast(units.coerceAtMost(word.length)))
    }

    private fun activeSubtype(): InputMethodSubtype? =
        getSystemService(InputMethodManager::class.java)?.currentInputMethodSubtype

    private fun toggleSuggestLanguage() {
        language = language.other()
        KeyboardPrefs.setSuggestLanguage(this, language)
        refreshSuggestions()
    }

    /**
     * Schedules a lookup. The word lists are not read here. The strip stays empty until a
     * background lookup finishes, and a newer keystroke drops the older result.
     */
    private fun refreshSuggestions() {
        val generation = ++lookupGen
        lookupJob?.cancel()
        if (!Suggestions.allowed(inputType)) {
            suggestions = emptyList()
            return
        }
        val known = composing
        val lang = language
        val pending = WordLists.request(this, lang)
        lookupJob = suggestScope.launch {
            delay(Suggestions.DEBOUNCE_MS)
            if (!isActive || generation != lookupGen) return@launch
            val word = known ?: Suggestions.currentWord(
                currentInputConnection?.getTextBeforeCursor(48, 0),
            )
            val next = pending.await().suggest(word)
            if (!isActive || generation != lookupGen) return@launch
            suggestMain.post {
                if (generation == lookupGen) suggestions = next
            }
        }
    }

    private fun enter() {
        when (val stroke = RawField.enter(inputType)) {
            is RawField.Stroke.Key -> {
                sendDownUpKeyEvents(stroke.keyCode)
                setComposing("")
                model = model.afterCommit()
                refreshSuggestions()
                return
            }
            else -> Unit
        }
        val ic = currentInputConnection ?: return
        selfEdit = true
        when (val key = model.enter) {
            EnterKey.Newline -> ic.commitText("\n", 1)
            is EnterKey.Action -> if (!ic.performEditorAction(key.actionId)) ic.commitText("\n", 1)
        }
        setComposing("")
        model = model.afterCommit()
        refreshSuggestions()
    }

    private fun handleBackspace() {
        when (val stroke = RawField.backspace(inputType, composing)) {
            is RawField.Stroke.Key -> {
                sendDownUpKeyEvents(stroke.keyCode)
                setComposing("")
                refreshSuggestions()
                return
            }
            is RawField.Stroke.SurroundingDelete -> {
                val ic = currentInputConnection ?: return
                selfEdit = true
                ic.deleteSurroundingText(stroke.units, 0)
                noteDelete(stroke.units)
                refreshSuggestions()
                return
            }
            RawField.Stroke.PlannedDelete -> {
                val ic = currentInputConnection ?: return
                val selected = ic.getSelectedText(0)
                val before = if (selected.isNullOrEmpty()) ic.getTextBeforeCursor(2, 0) else null
                selfEdit = true
                if (selected == null && before == null) {
                    sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
                    refreshSuggestions()
                    return
                }
                Backspace.apply(Backspace.plan(selected, before), ConnectionTarget(ic))
                refreshSuggestions()
            }
        }
    }

    private class ImeRoot(context: Context, private val onNav: (NavBarInsets) -> Unit) : FrameLayout(context) {
        var navLeftPx: Int = 0
            private set
        var navRightPx: Int = 0
            private set
        var navBottomPx: Int = 0
            private set

        init {
            ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                val bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
                val cut = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
                val next = NavBarInsets(
                    left = maxOf(bars.left, cut.left),
                    right = maxOf(bars.right, cut.right),
                    bottom = maxOf(bars.bottom, cut.bottom),
                )
                if (next.left != navLeftPx || next.right != navRightPx || next.bottom != navBottomPx) {
                    navLeftPx = next.left
                    navRightPx = next.right
                    navBottomPx = next.bottom
                    onNav(next)
                    requestLayout()
                }
                // The deck pads these itself. Children must not pad a second time.
                insets.inset(next.left, 0, next.right, next.bottom)
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            ViewCompat.requestApplyInsets(this)
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val height = Layouts.windowHeightPx(resources.displayMetrics.density, navBottomPx)
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
        }
    }

    private class ConnectionTarget(private val connection: InputConnection) : BackspaceTarget {
        override fun replaceSelection() {
            connection.commitText("", 1)
        }

        override fun deleteBefore(codeUnits: Int) {
            connection.deleteSurroundingText(codeUnits, 0)
        }
    }
}
