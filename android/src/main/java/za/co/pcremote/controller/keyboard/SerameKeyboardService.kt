package za.co.pcremote.controller.keyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.StateListDrawable
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.common.InputImage
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File
import java.security.MessageDigest
import za.co.pcremote.controller.DeviceCompanion
import za.co.pcremote.controller.KeyboardNavigation
import android.Manifest
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.os.Bundle
import android.widget.HorizontalScrollView

private const val OFF = 0
private const val ONCE = 1
private const val CAPS = 2

private const val PAGE_LETTERS = 0
private const val PAGE_SYM1 = 1
private const val PAGE_SYM2 = 2
private const val PAGE_EMOJI = 3
private const val PAGE_CLIP = 4
private const val PAGE_NUMPAD = 5
private const val PAGE_SHORTCUTS = 6
private const val PAGE_OCR = 7

private const val MODE_TEXT = 0
private const val MODE_EMAIL = 1
private const val MODE_URL = 2
private const val MODE_NUMBER = 3
private const val MODE_PHONE = 4
private const val MODE_DATETIME = 5

private const val STYLE_NORMAL = 0
private const val STYLE_SPECIAL = 1
private const val STYLE_ACCENT = 2

private const val NUMBERS = "1234567890"

private val ALTS = mapOf(
    'a' to "àáâäæãåā", 'e' to "èéêëēėę", 'i' to "ìíîïī", 'o' to "òóôöœøō",
    'u' to "ùúûüū", 'c' to "çćč", 'n' to "ñń", 's' to "śšß", 'y' to "ÿý",
    'z' to "žźż", 'l' to "ł", 'd' to "đ"
)


private val EMOJI = listOf(
    "😀 😃 😄 😁 😆 😅 😂 🤣 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😝 😜 🤪 🤨 🧐 🤓 😎 🥳 😏 😒 😞 😔 😟 😕 🙁 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤬 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🤭 🤫 😶 😐 😑 😬 🙄 😯 😲 🥱 😴 🤤 😪 😵 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕",
    "👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 🤝 🙏 👏 🙌 👐 🤲 💪 ✍️ ❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 🔥 ✨ ⭐ 🌟 💯 ✅ ❌",
    "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🐛 🦋 🐌 🐞 🐢 🐍 🦎 🐙 🦑 🦀 🐠 🐟 🐬 🐳 🦈 🐊 🐘 🦒 🦓 🐪 🌸 🌹 🌻 🌲 🌴 🍀",
    "🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🥦 🥕 🌽 🥔 🍞 🧀 🥚 🍳 🥞 🥓 🍔 🍟 🍕 🌭 🥪 🌮 🌯 🍝 🍜 🍲 🍣 🍱 🍤 🍙 🍚 🍦 🍩 🍪 🎂 🍰 🍫 🍬 🍭 🍿 ☕ 🍵 🥤 🍺 🍷",
    "⚽ 🏀 🏈 ⚾ 🎾 🏐 🏉 🎱 🏓 🏸 🥊 🎯 🎮 🎲 🎵 🎶 🎤 🎧 🎸 🎹 🎬 📱 💻 📷 💡 🔑 🔒 💰 🎁 🎉 🎈 🚗 🚕 🚌 ✈️ 🚀 ⏰ 📚 ✏️ 📌 🏠 🌍 🌙 ☀️ ⚡ ❄️ 🌈"
)

class SerameKeyboardService : InputMethodService() {
    companion object { var instance:SerameKeyboardService?=null;private set }
    internal fun phoneInput(command:za.co.pcremote.controller.PhoneCommand):Boolean {
        val editor = currentInputEditorInfo ?: return false
        if(!isInputViewShown||editor.packageName==packageName||PasswordInput.isPassword(editor.inputType))return false
        val connection=currentInputConnection?:return false
        cancelSuggestions()
        if(command.action=="insert")return connection.commitText(command.text,1)
        if(command.key=="Enter"&&sendDefaultEditorAction(true))return true
        val context=za.co.pcremote.controller.PhoneKeys.context(command)
        if(context!=null)return connection.performContextMenuAction(context)
        val down=connection.sendKeyEvent(za.co.pcremote.controller.PhoneKeys.event(command,KeyEvent.ACTION_DOWN))
        val up=connection.sendKeyEvent(za.co.pcremote.controller.PhoneKeys.event(command,KeyEvent.ACTION_UP))
        return down&&up
    }

    private lateinit var prefs: Prefs
    private lateinit var clipboard: ClipboardManager
    private lateinit var audio: AudioManager
    private val idleControls=mutableListOf<View>()
    private var currentSheet=0
    private var scanName=""
    private var returnToImages=false
    private var toolsOpen = false
    private var shownShift = -1
    private var cursorStart = 0
    private var cursorEnd = 0
    private var clipFilter = 0
    private var selecting = false
    private var scanId = 0
    private var scanLines = emptyList<String>()
    private var scanMessage = ""
    private val queue get() = prefs.queue
    private val candidates = mutableListOf<TextView>()
    private var editorWord: EditorWord? = null
    private var candidatePrefix: String? = null
    private val suggestionWorker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val suggestionReads = SuggestionReads()
    private val capsReads = SuggestionReads()
    private val capsWorker = java.util.concurrent.Executors.newSingleThreadExecutor()
    // Touch callbacks are cleared on hide. Read completions must still release their slots.
    private val readResults = Handler(Looper.getMainLooper())
    private val refreshCandidates = Runnable { populateSuggestions() }
    private val activePress = mutableSetOf<Runnable>()
    private val thumbnails = android.util.LruCache<String,Bitmap>(8)
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var outer: FrameLayout
    private lateinit var root: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var suggestionBar: LinearLayout
    private var words=WordSuggestions()
    private var loadedDictionary = ""
    private data class LetterLayout(
        val field: Int, val action: Int, val password: Boolean, val numbers: Boolean,
        val height: Int, val light: Boolean, val borders: Boolean, val width: Int
    )
    private var letterLayout: LetterLayout? = null
    private data class ToolbarLayout(val light: Boolean, val password: Boolean,
        val suggestions: Boolean, val pasteNext: Boolean)
    private var toolbarLayout: ToolbarLayout? = null
    private var surfaceLight: Boolean? = null

    // Create only detached, editor-independent keys in small batches. All Android
    // views stay on the UI thread. First use cancels any remaining work.
    private val preparedLetters = mutableMapOf<Char, TextView>()
    private var preparedStyle: KeyStyle? = null
    private data class KeyStyle(val width: Int, val density: Int, val font: Float,
        val light: Boolean, val numbers: Boolean, val borders: Boolean, val height: Int)
    private fun keyStyle() = resources.configuration.let {
        KeyStyle(it.screenWidthDp, it.densityDpi, it.fontScale, prefs.light,
            prefs.showNumberRow, prefs.borders, prefs.keyHeight)
    }
    private val prepareLetters = object : Runnable {
        override fun run() {
            if (::outer.isInitialized || instance !== this@SerameKeyboardService) return
            val style = keyStyle()
            if (style != preparedStyle) {
                preparedLetters.clear()
                preparedStyle = style
                C.theme(style.light)
            }
            repeat(2) {
                if (preparedLetters.size == 26) return
                val c = 'a' + preparedLetters.size
                preparedLetters[c] = makeLetter(c)
            }
            if (preparedLetters.size < 26) handler.postDelayed(this, 24)
        }
    }

    private fun saveDictionary() {
        loadedDictionary = words.saved()
        prefs.learnedWords = loadedDictionary
    }
    private val recent = RecentEntries()
    private var suggestionPanel: SuggestionPanel? = null
    internal fun clearRecentEntries() {
        dismissSuggestionPanel()
        recent.clear()
        typedWord = ""
        if (toolbarLayout?.suggestions == true) displaySuggestions(null)
    }
    private fun allowRecents() = prefs.showRecent && prefs.learnWords && suggestionsAllowed()
    private var typedWord=""
    private lateinit var bubbleView: TextView

    private val letterKeys = mutableListOf<Pair<TextView, Char>>()
    private var shiftKey: TextView? = null

    private var shift = OFF
    private var lastShiftTap = 0L
    private var page = PAGE_LETTERS
    private var fieldMode = MODE_TEXT
    private var isPassword = false
    private lateinit var companionBar: LinearLayout
    private var companionObserver: (() -> Unit)? = null
    private var manualTools = false
    private var ctrl = false
    private var alt = false
    private var recognizer: SpeechRecognizer? = null
    private val clipWorker = java.util.concurrent.Executors.newSingleThreadExecutor()

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { onClipChanged() }

    private val actionSet = setOf(
        EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_SEARCH, EditorInfo.IME_ACTION_SEND,
        EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_DONE, EditorInfo.IME_ACTION_PREVIOUS
    )

    // ---------- Lifecycle ----------

    override fun onCreate() {
        super.onCreate()
        instance=this
        prefs = Prefs(this)
        clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        C.theme(prefs.light)
        clipboard.addPrimaryClipChangedListener(clipListener)
        DeviceCompanion.initialize(this)
        handler.postDelayed(prepareLetters, 100)
        companionObserver = DeviceCompanion.observe { if (::companionBar.isInitialized) { buildCompanionBar();updateSuggestions() } }
    }

    override fun onDestroy() {
        if(instance===this)instance=null
        clipboard.removePrimaryClipChangedListener(clipListener)
        companionObserver?.invoke(); companionObserver=null
        recognizer?.destroy();recognizer=null
        cancelSuggestions()
        capsReads.invalidate()
        capsWorker.shutdownNow()
        suggestionWorker.shutdownNow()
        clipWorker.shutdownNow()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        dismissSuggestionPanel()
        C.theme(prefs.light)
        handler.removeCallbacks(prepareLetters)
        toolbarLayout = null
        surfaceLight = prefs.light
        outer = FrameLayout(this)
        outer.background=roundBg(C.BG).apply {
            val radius=dp(24).toFloat()
            cornerRadii=floatArrayOf(radius,radius,radius,radius,0f,0f,0f,0f)
        }
        // The IME framework normally fits its own navigation region. Some
        // edge-to-edge/OEM windows leave an overlap, so reserve only that part.
        outer.viewTreeObserver.addOnGlobalLayoutListener { fitNavigationSpace() }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { view, insets ->
            view.post { fitNavigationSpace() }
            insets
        }

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(5), 0, dp(5), dp(7))

        topBar = LinearLayout(this)
        topBar.orientation = LinearLayout.HORIZONTAL
        topBar.gravity = Gravity.CENTER_VERTICAL
        topBar.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(53))

        body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )

        root.addView(topBar)
        companionBar=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
        root.addView(companionBar)
        suggestionBar=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL
            layoutParams=LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(38))
            setBackgroundColor(C.BAR)
        }
        // The suggestion strip lives inside the toolbar.
        root.addView(body)
        outer.addView(root)

        bubbleView = TextView(this)
        bubbleView.gravity = Gravity.CENTER
        bubbleView.setTextColor(C.TEXT)
        bubbleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
        bubbleView.background = roundBg(C.KEY_DOWN)
        bubbleView.elevation = dp(6).toFloat()
        bubbleView.visibility = View.INVISIBLE
        outer.addView(bubbleView, FrameLayout.LayoutParams(dp(48), dp(52)))

        // onStartInputView chooses the actual editor layout before the first draw.
        letterLayout = null
        outer.post { fitNavigationSpace() }
        return outer
    }

    override fun onWindowShown() {
        super.onWindowShown()
        if (::outer.isInitialized) outer.post { fitNavigationSpace() }
    }

    private fun showNavigationBar() {
        val imeWindow = window?.window ?: return
        WindowCompat.getInsetsController(imeWindow, imeWindow.decorView).apply {
            isAppearanceLightNavigationBars = prefs.light
            show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    private fun fitNavigationSpace() {
        if (!::outer.isInitialized || !outer.isAttachedToWindow) return
        val decor = window?.window?.decorView ?: return
        val insets = ViewCompat.getRootWindowInsets(decor) ?: return
        val bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars() or
            WindowInsetsCompat.Type.captionBar() or WindowInsetsCompat.Type.displayCutout())
        val position = IntArray(2)
        outer.getLocationInWindow(position)
        val padding = KeyboardNavigation.overlap(position[0], position[1], outer.width, outer.height,
            decor.width, decor.height, KeyboardNavigation.Space(bars.left, bars.right, bars.bottom))
        if (outer.paddingLeft != padding.left || outer.paddingRight != padding.right || outer.paddingBottom != padding.bottom)
            outer.setPadding(padding.left, 0, padding.right, padding.bottom)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        dismissSuggestionPanel()
        showNavigationBar()
        C.theme(prefs.light)
        if (::outer.isInitialized && surfaceLight != prefs.light) {
            surfaceLight = prefs.light
            bubbleView.setTextColor(C.TEXT)
            bubbleView.background = roundBg(C.KEY_DOWN)
            outer.background=roundBg(C.BG).apply {
                val radius=dp(24).toFloat()
                cornerRadii=floatArrayOf(radius,radius,radius,radius,0f,0f,0f,0f)
            }
        }
        cursorStart = info?.initialSelStart ?: -1
        cursorEnd = info?.initialSelEnd ?: -1
        toolsOpen = false
        selecting = false
        lastShiftTap = 0L
        val saved = prefs.learnedWords
        if (saved != loadedDictionary) {
            words = WordSuggestions(saved)
            loadedDictionary = saved
        }
        typedWord=""
        val t = info?.inputType ?: 0
        val cls = t and InputType.TYPE_MASK_CLASS
        val v = t and InputType.TYPE_MASK_VARIATION
        val isText = cls == InputType.TYPE_CLASS_TEXT

        isPassword = PasswordInput.isPassword(t)
        if(info?.packageName!=packageName){manualTools=false;DeviceCompanion.pcMode(false)}
        ctrl=false;alt=false

        fieldMode = when {
            cls == InputType.TYPE_CLASS_PHONE -> MODE_PHONE
            cls == InputType.TYPE_CLASS_NUMBER -> MODE_NUMBER
            cls == InputType.TYPE_CLASS_DATETIME -> MODE_DATETIME
            isText && (v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                v == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS) -> MODE_EMAIL
            isText && v == InputType.TYPE_TEXT_VARIATION_URI -> MODE_URL
            else -> MODE_TEXT
        }

        page = if (fieldMode == MODE_PHONE || fieldMode == MODE_NUMBER || fieldMode == MODE_DATETIME) PAGE_NUMPAD else PAGE_LETTERS
        if(!isPassword && page==PAGE_LETTERS) {
            if(returnToImages) { page=PAGE_CLIP; clipFilter=1; currentSheet=0; returnToImages=false }
            else if(info?.packageName==packageName) when(info.privateImeOptions) {
                "serame.clips" -> { page=PAGE_CLIP;clipFilter=0;currentSheet=0 }
                "serame.quick" -> page=PAGE_SHORTCUTS
            }
        }
        val app = info?.packageName.orEmpty()
        recent.select(if (app == packageName && DeviceCompanion.remoteContext) "remote:$app" else app)
        if (!prefs.learnWords || !prefs.showRecent || !prefs.suggestions) recent.clear()
        capsReads.invalidate()
        shift = if (prefs.autoCap && !isPassword && (info?.initialCapsMode ?: 0) != 0) ONCE else OFF
        if (::outer.isInitialized) render()
        autoCapitalize()
    }

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        super.onUpdateSelection(oldSelStart,oldSelEnd,newSelStart,newSelEnd,candidatesStart,candidatesEnd)
        cursorStart = newSelStart
        cursorEnd = newSelEnd
        updateSuggestions()
    }

    private fun suggestionsAllowed(): Boolean {
        val info=currentInputEditorInfo
        return prefs.suggestions&&!isPassword&&fieldMode==MODE_TEXT&&!DeviceCompanion.typingToPC&&
            ((info?.inputType?:0) and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS==0||info?.packageName==packageName)&&
            (info?.imeOptions?:0) and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING==0
    }

    private fun cancelSuggestions() {
        editorWord = null
        suggestionReads.invalidate()
        handler.removeCallbacks(refreshCandidates)
    }

    private fun needsWordContext(): Boolean =
        !isPassword && fieldMode == MODE_TEXT && !DeviceCompanion.typingToPC &&
            page == PAGE_LETTERS && !toolsOpen && suggestionPanel == null &&
            (suggestionsAllowed() || (typedWord.isNotEmpty() && prefs.shortcuts.isNotBlank()))

    private fun updateSuggestions() {
        cancelSuggestions()
        if (needsWordContext()) {
            handler.postDelayed(refreshCandidates, 35)
        }
    }

    private fun setupCandidates() {
        suggestionBar.removeAllViews()
        candidates.clear()
        candidatePrefix = null
        suggestionBar.setBackgroundColor(C.BG)
        suggestionBar.gravity=Gravity.CENTER_VERTICAL
        suggestionBar.visibility=View.GONE
        repeat(3) { i ->
            if(i>0)suggestionBar.addView(View(this).apply { setBackgroundColor(C.RULE) },LinearLayout.LayoutParams(dp(1),dp(19)))
            val option = TextView(this).apply {
                typeface=everydayFont
                gravity = Gravity.CENTER
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(if(i==1) C.ACCENT else C.TEXT)
                textSize = 16f
                setOnClickListener { if (suggestionPanel == null) insertSuggestion(text.toString()) }
                setOnLongClickListener { manageSuggestion(text.toString()); true }
            }
            candidates.add(option)
            suggestionBar.addView(option,LinearLayout.LayoutParams(0,dp(42),1f))
        }
    }

    private fun dismissSuggestionPanel() {
        val panel = suggestionPanel ?: return
        suggestionPanel = null
        outer.removeView(panel)
        root.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
    }

    private fun manageSuggestion(value: String) {
        if (suggestionPanel != null || !isInputViewShown || !suggestionsAllowed() ||
            candidatePrefix == null || value.isBlank()) return
        if (!prefs.learnWords || !RecentEntries.valid(value) || value == candidatePrefix) {
            toast("Hold a suggested word or recent number to edit it")
            return
        }
        val draft = SuggestionDraft(value)
        cancelPresses()
        cancelSuggestions()
        lateinit var panel: SuggestionPanel
        panel = SuggestionPanel(this, draft, allowRecents() && recent.matches("").isNotEmpty()) { action ->
            if (suggestionPanel === panel) {
                dismissSuggestionPanel()
                if (action != SuggestionDraft.Action.CANCEL && suggestionsAllowed() && prefs.learnWords) {
                    draft.finish(action, recent, words, allowRecents())
                    if (loadedDictionary != words.saved()) saveDictionary()
                    if (typedWord.equals(value, ignoreCase = true)) typedWord = ""
                }
                displaySuggestions(null)
                updateSuggestions()
            }
        }
        suggestionPanel = panel
        root.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        outer.addView(panel, FrameLayout.LayoutParams(-1, -1))
    }

    private fun populateSuggestions() {
        if (!isInputViewShown || !needsWordContext()) return
        val ic = currentInputConnection ?: return
        if (cursorStart != cursorEnd) {
            if (suggestionsAllowed()) displaySuggestions(null)
            return
        }
        // A slow editor can block an InputConnection read for seconds.
        // Keep one read in flight and coalesce intervening changes.
        if (!suggestionReads.begin()) return
        suggestionWorker.execute {
            // Never wait for an editor from a key or candidate click. A WebView
            // can share our main looper and need that very thread to reply.
            val snapshot = try {
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    ic.getSurroundingText(48, 48, 0)?.let {
                        EditorWord.from(it.text.toString(), it.selectionStart, it.selectionEnd)
                    }
                } else {
                    val before = ic.getTextBeforeCursor(48, 0)?.toString()
                    val after = ic.getTextAfterCursor(48, 0)?.toString()
                    if (before == null || after == null) null
                    else EditorWord.from(before + after, before.length, before.length)
                }
            } catch (_: RuntimeException) { null }
            readResults.post {
                when (suggestionReads.finish()) {
                    SuggestionReads.Result.RETRY -> populateSuggestions()
                    SuggestionReads.Result.IGNORE -> Unit
                    SuggestionReads.Result.DISPLAY -> if (ic === currentInputConnection &&
                        isInputViewShown && needsWordContext()) {
                        editorWord = snapshot
                        if (suggestionsAllowed()) displaySuggestions(snapshot?.let {
                            if (it.prefix.isEmpty() && (it.before.isNotEmpty() || it.tail.isNotEmpty())) null else it.prefix
                        })
                    }
                }
            }
        }
    }

    private fun displaySuggestions(prefix: String?) {
        if (prefix == candidatePrefix && !prefix.isNullOrEmpty()) return
        if (prefix == null && candidatePrefix == null) return
        candidatePrefix = prefix
        val history = if (prefix != null && allowRecents()) recent.matches(prefix) else emptyList()
        val options = if (prefix.isNullOrEmpty()) history else {
            val shortcut=prefs.shortcuts.lineSequence().firstOrNull {
                it.substringBefore('=').trim().equals(prefix,true)
            }?.substringAfter('=',"")?.trim()?.takeIf { it.isNotEmpty() }?.let {
                if(prefix.first().isUpperCase())it.replaceFirstChar(Char::uppercase) else it
            }
            (listOfNotNull(shortcut) + history + words.suggest(prefix, prefs.learnWords))
                .distinctBy { it.lowercase() }
        }
        suggestionBar.visibility=if(options.isEmpty())View.GONE else View.VISIBLE
        idleControls.forEach { it.visibility=if(options.isEmpty())View.VISIBLE else View.GONE }
        candidates.forEachIndexed { i,v ->
            val index = if (prefix == "") i else when(i) { 0 -> 1; 1 -> 0; else -> 2 }
            val label = options.getOrNull(index) ?: if(i==0 && options.isNotEmpty()) prefix.orEmpty() else ""
            if(v.text.toString()!=label) v.text = label
            v.isEnabled = label.isNotEmpty()
        }
    }

    private fun insertSuggestion(word:String) {
        val prefix = candidatePrefix ?: return
        val connection = currentInputConnection ?: return
        val snapshot = editorWord ?: return
        if (word.isBlank() || !suggestionsAllowed() || cursorStart != cursorEnd ||
            snapshot.prefix != prefix) return
        if (prefix.isEmpty()) {
            if (!allowRecents() || snapshot.before.isNotEmpty() || snapshot.tail.isNotEmpty() ||
                word !in recent.matches("")) return
            if (connection.commitText(word + " ", 1)) recent.remember(word)
            typedWord = ""
            autoCapitalize()
            updateSuggestions()
            return
        }
        val tail = snapshot.tail
        connection.beginBatchEdit()
        try {
            if (!connection.deleteSurroundingText(prefix.length, tail.length)) return
            connection.commitText(word+" ",1)
        } finally { connection.endBatchEdit() }
        if (allowRecents()) recent.remember(word)
        if (prefs.learnWords && word.any { it.isLetter() }) { words.learn(word); saveDictionary() }
        typedWord="";autoCapitalize();updateSuggestions()
    }

    private fun learnTypedWord(before: String?) {
        if(suggestionsAllowed()&&prefs.learnWords&&typedWord.isNotEmpty()) {
            // Only the keys actually tapped here may enter the recent list.
            // A delayed editor snapshot must not make fast typists lose recents.
            if (allowRecents() && (before == null || before == typedWord)) recent.remember(typedWord)
            val actual=WordSuggestions.prefix(before.orEmpty())
            if(actual==typedWord){words.learn(actual);saveDictionary()}
        }
        typedWord=""
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        dismissSuggestionPanel()
        super.onFinishInputView(finishingInput)
        if (toolbarLayout?.suggestions == true) displaySuggestions(null)
        typedWord = ""
        capsReads.invalidate()
        cancelSuggestions()
        scanId++
        scanLines = emptyList()
        cancelPresses()
        handler.removeCallbacksAndMessages(null)
        recognizer?.cancel()
        hideBubble()
    }

    // ---------- Small helpers ----------

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private fun roundBg(color: Int): GradientDrawable {
        val g = GradientDrawable()
        g.shape = GradientDrawable.RECTANGLE
        g.cornerRadius = dp(9).toFloat()
        g.setColor(color)
        return g
    }

    private fun rowLayout(): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER
        r.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        return r
    }

    private fun spacer(weight: Float): View {
        val v = View(this)
        v.layoutParams = LinearLayout.LayoutParams(0, dp(1), weight)
        return v
    }

    private fun bodyHeight() = (if(prefs.showNumberRow) dp(44) else 0) + 4 * (dp(prefs.keyHeight) + dp(6))

    private fun feedback(sound: Int) {
        if(prefs.vibration > 0) outer.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if(prefs.sound) audio.playSoundEffect(sound)
    }

    private fun cancelPresses() {
        for (task in activePress) handler.removeCallbacks(task)
        activePress.clear()
        hideBubble()
    }

    private fun keyFace(rest: Int, down: Int, pill: Boolean): StateListDrawable {
        fun face(color: Int) = InsetDrawable(roundBg(color).apply {
            cornerRadius = dp(if(pill) 24 else 10).toFloat()
        },(2.3f*resources.displayMetrics.density+0.5f).toInt(),dp(3),(2.3f*resources.displayMetrics.density+0.5f).toInt(),dp(3))
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed),face(down))
            addState(intArrayOf(),face(rest))
        }
    }

    // ---------- Key bubble ----------

    private fun showBubble(anchor: View, text: String) {
        if (!prefs.preview || isPassword || text.isBlank()) return
        val a = IntArray(2)
        val o = IntArray(2)
        anchor.getLocationInWindow(a)
        outer.getLocationInWindow(o)
        val w = maxOf(anchor.width, dp(46))
        bubbleView.text = text
        val lp = bubbleView.layoutParams as FrameLayout.LayoutParams
        if (lp.width != w) {
            lp.width = w
            bubbleView.layoutParams = lp
        }
        bubbleView.translationX = (a[0] - o[0] + (anchor.width - w) / 2).toFloat()
        bubbleView.translationY = maxOf(0, a[1] - o[1] - dp(46)).toFloat()
        bubbleView.visibility = View.VISIBLE
    }

    private fun hideBubble() {
        if (::bubbleView.isInitialized) bubbleView.visibility = View.INVISIBLE
    }

    // ---------- Building keys ----------

    private fun key(
        label: String,
        weight: Float,
        style: Int = STYLE_NORMAL,
        bubble: Boolean = false,
        alts: String = "",
        repeat: Boolean = false,
        sound: Int = AudioManager.FX_KEYPRESS_STANDARD,
        onTap: () -> Unit
    ): TextView {
        val numeric = label.length==1 && label[0].isDigit() && page!=PAGE_NUMPAD
        val unboxed = style==STYLE_SPECIAL && label in listOf(",",".","😊")
        val rest = when (style) {
            STYLE_ACCENT -> C.ACCENT
            STYLE_SPECIAL -> if(unboxed) 0 else C.SPECIAL
            else -> if(numeric) C.NUMBER else if(label!="space" && !prefs.borders) 0 else C.KEY
        }
        val down = if (style == STYLE_ACCENT) C.ACCENT_DOWN else C.KEY_DOWN

        val symbol=when(label) {
            "⌫" -> "delete"
            "⇧" -> "arrow-big-up"
            "😊" -> "smile"
            else -> if(style==STYLE_ACCENT && sound==AudioManager.FX_KEYPRESS_RETURN)"corner-down-left" else ""
        }
        val tv = Glyph(this,symbol,23)
        if(symbol.isEmpty())tv.text = if(label=="space") "Serame" else label
        tv.maxLines=1
        tv.contentDescription = when (label) {
            "⌫" -> "Delete"
            "⇧" -> "Shift"
            "⏎" -> "Enter"
            "😊" -> "Emoji"
            else -> label
        }
        tv.gravity = Gravity.CENTER
        tv.setTextColor(when {
            style==STYLE_ACCENT -> C.ACCENT_TEXT
            numeric -> C.TEXT_DIM
            style==STYLE_SPECIAL -> C.FUNCTION
            else -> C.TEXT
        })
        val size = when {
            label.length == 1 && label[0].isDigit() -> 18f
            unboxed -> 25f
            label.length == 1 -> (resources.configuration.screenWidthDp*0.056f).coerceIn(21f,24f)
            label=="?123" || label=="ABC" -> 15f
            label.length <= 4 -> 14f
            else -> 12f
        }
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        tv.background = keyFace(rest,down,style != STYLE_NORMAL || label=="space" && !prefs.borders)
        tv.layoutParams = LinearLayout.LayoutParams(0,if(numeric) dp(44) else dp(prefs.keyHeight+6),weight)
        tv.setPadding(0,0,0,0)
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0f
        var drift = 0
        var longFired = false
        var canceled = false
        val repeater = object : Runnable {
            override fun run() {
                onTap()
                handler.postDelayed(this, 45)
            }
        }
        val longPress = Runnable {
            if (repeat) {
                longFired = true
                repeater.run()
            } else if (alts.isNotEmpty()) {
                longFired = true
                hideBubble()
                showAlternates(alts)
            }
        }

        tv.setOnClickListener { onTap() }
        tv.isSoundEffectsEnabled = false
        fun release(v: View) {
            handler.removeCallbacks(longPress)
            handler.removeCallbacks(repeater)
            activePress.remove(longPress)
            activePress.remove(repeater)
            v.isPressed = false
            if (bubble) hideBubble()
        }
        tv.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    longFired = false
                    canceled = false
                    v.isPressed = true
                    startX = e.x
                    drift = 0
                    feedback(sound)
                    if (bubble && prefs.preview) showBubble(v, tv.text.toString())
                    if (repeat || alts.isNotEmpty()) {
                        activePress.add(longPress)
                        activePress.add(repeater)
                        handler.postDelayed(longPress, 380)
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    if(label=="space" && !canceled && !isPassword && !DeviceCompanion.typingToPC) {
                        val steps = ((e.x-startX)/dp(11)).toInt()
                        if(steps != drift) {
                            val code = if(steps<drift) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
                            kotlin.repeat(kotlin.math.abs(steps-drift).coerceAtMost(32)){sendDownUpKeyEvents(code)}
                            drift=steps
                            longFired=true
                            typedWord=""
                        }
                    } else if (!canceled && (e.x < -slop || e.x >= v.width+slop || e.y < -slop || e.y >= v.height+slop)) {
                        canceled = true
                        release(v)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    release(v)
                    if (e.actionMasked == MotionEvent.ACTION_UP && !longFired && !canceled) v.performClick()
                }
            }
            true
        }
        return tv
    }

    private fun barKey(label: String, onClick: () -> Unit): TextView {
        val tv = TextView(this)
        tv.text = label
        tv.contentDescription = when (label) {
            "😊" -> "Emoji"
            "📋" -> "Clipboard history"
            "↔" -> "One-handed mode"
            "⚙" -> "Settings"
            "✕" -> "Close"
            else -> label
        }
        tv.gravity = Gravity.CENTER
        tv.setTextColor(C.TEXT)
        tv.setSingleLine()
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, if(label.length>2) 13f else 19f)
        tv.background = roundBg(C.BG)
        val lp = LinearLayout.LayoutParams(0, dp(38), 1f)
        lp.setMargins(dp(3), dp(3), dp(3), dp(3))
        tv.layoutParams = lp
        tv.setOnClickListener {
            feedback(AudioManager.FX_KEYPRESS_STANDARD)
            onClick()
        }
        return tv
    }

    private fun deleteKey(weight: Float = 1.5f) =
        key("⌫", weight, STYLE_SPECIAL, repeat = true, sound = AudioManager.FX_KEYPRESS_DELETE) {
            deleteOne()
        }

    private fun enterKey(weight: Float): TextView {
        val label = when (enterAction()) {
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_SEARCH -> "Search"
            EditorInfo.IME_ACTION_SEND -> "Send"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_DONE -> "Done"
            EditorInfo.IME_ACTION_PREVIOUS -> "Prev"
            else -> "⏎"
        }
        return key(label, weight, STYLE_ACCENT, sound = AudioManager.FX_KEYPRESS_RETURN) { pressEnter() }
    }

    private fun makeLetter(c: Char): TextView {
        val k = key(c.toString(), 1f, STYLE_NORMAL, bubble = true, alts = ALTS[c] ?: "") { typeLetter(c) }
        if(!prefs.showNumberRow && c in "qwertyuiop") {
            (k as Glyph).hintDigit=NUMBERS["qwertyuiop".indexOf(c)].toString()
            k.setPadding(0,dp(5),0,0)
        }
        return k
    }

    private fun letterKey(c: Char): TextView {
        val k = preparedLetters.remove(c) ?: makeLetter(c)
        letterKeys.add(k to c)
        return k
    }

    private fun letterRow(chars: String, padded: Boolean): LinearLayout {
        val r = rowLayout()
        if (padded) r.addView(spacer(0.5f))
        for (c in chars) r.addView(letterKey(c))
        if (padded) r.addView(spacer(0.5f))
        return r
    }

    private fun charRow(chars: String): LinearLayout {
        val r = rowLayout()
        val pad = (10 - chars.length) / 2f
        if (pad > 0f) r.addView(spacer(pad))
        for (c in chars) {
            val s = c.toString()
            r.addView(key(s, 1f, STYLE_NORMAL, bubble = true) { typeChar(s) })
        }
        if (pad > 0f) r.addView(spacer(pad))
        return r
    }

    // ---------- Rendering pages ----------

    private fun render() {
        if (!::outer.isInitialized) return
        cancelPresses()
        applyOneHanded()
        buildTopBar()
        val nextLayout = if (page == PAGE_LETTERS && !toolsOpen)
            LetterLayout(fieldMode, enterAction(), isPassword, prefs.showNumberRow,
                prefs.keyHeight, prefs.light, prefs.borders, resources.displayMetrics.widthPixels)
        else null
        if (nextLayout != null && nextLayout == letterLayout && letterKeys.isNotEmpty()) {
            refreshLetters()
            updateSuggestions()
            return
        }
        letterLayout = nextLayout
        shownShift = -1
        body.removeAllViews()
        body.setPadding(0,0,0,0)
        letterKeys.clear()
        shiftKey = null
        when (page) {
            PAGE_LETTERS -> if(toolsOpen)renderTools() else renderLetters()
            PAGE_SYM1 -> renderSymbols(1)
            PAGE_SYM2 -> renderSymbols(2)
            PAGE_EMOJI -> renderEmoji()
            PAGE_CLIP -> renderClipboard()
            PAGE_SHORTCUTS -> renderShortcuts()
            PAGE_OCR -> renderScan()
            PAGE_NUMPAD -> renderNumpad()
        }
        refreshLetters()
        updateSuggestions()
    }

    private fun applyOneHanded() {
        val mode = prefs.oneHanded
        val w = if (mode == 0) ViewGroup.LayoutParams.MATCH_PARENT
        else (resources.displayMetrics.widthPixels * 0.82f).toInt()
        val g = if (mode == 2) Gravity.END else Gravity.START
        val old = root.layoutParams as? FrameLayout.LayoutParams
        if (old?.width != w || old.gravity != g)
            root.layoutParams = FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT, g)
    }

    private fun letters() {
        page = if(fieldMode in MODE_NUMBER..MODE_DATETIME) PAGE_NUMPAD else PAGE_LETTERS
        selecting = false
        toolsOpen = false
        scanLines = emptyList()
        render()
    }

    private fun icon(id:String, name:String, size:Int=21, tap:()->Unit) =
        Glyph(this,id,size).apply {
            contentDescription=name
            layoutParams=LinearLayout.LayoutParams(dp(44),dp(44))
            setOnClickListener { feedback(AudioManager.FX_KEYPRESS_STANDARD); tap() }
        }

    private fun label(value:String, size:Int=15, color:Int=C.TEXT)=TextView(this).apply {
        typeface=everydayFont
        text=value
        textSize=size.toFloat()
        gravity=Gravity.CENTER_VERTICAL
        setTextColor(color)
    }

    private fun rounded(color:Int,radius:Int)=roundBg(color).apply { cornerRadius=dp(radius).toFloat() }

    private fun buildTopBar() {
        val next = if (page == PAGE_LETTERS && !toolsOpen)
            ToolbarLayout(prefs.light, isPassword, suggestionsAllowed(),
                !isPassword && !DeviceCompanion.typingToPC && queue.isNotEmpty())
        else null
        if (next != null && toolbarLayout == next) {
            if (next.suggestions) displaySuggestions(null)
            buildCompanionBar()
            return
        }
        toolbarLayout = next
        topBar.removeAllViews()
        idleControls.clear()
        topBar.setPadding(dp(4),dp(2),dp(4),0)
        val title=when(page) {
            PAGE_CLIP -> "Clipboard"
            PAGE_SHORTCUTS -> "Text shortcuts"
            PAGE_OCR -> "Screenshot text"
            PAGE_EMOJI -> "Emoji"
            else -> if(toolsOpen)"Keyboard tools" else null
        }
        if(title!=null) {
            topBar.setPadding(0,0,dp(7),0)
            topBar.addView(icon("arrow-left","Back",20) {
                if(page==PAGE_OCR) { page=PAGE_CLIP;render() } else letters()
            })
            topBar.addView(label(title,17),LinearLayout.LayoutParams(0,-1,1f))
            when(page) {
                PAGE_CLIP -> {
                    val link=rowLayout().apply {
                        background=rounded(C.SPECIAL,24)
                        setPadding(dp(10),0,dp(10),0)
                        addView(Glyph(context,"monitor",16),dp(18),dp(24))
                        addView(label(if(DeviceCompanion.connected)" PC linked" else " Elleson Hub",13,C.FUNCTION))
                        setOnClickListener { openSettings("hub") }
                    }
                    topBar.addView(link,LinearLayout.LayoutParams(-2,dp(42)))
                }
                PAGE_OCR -> {
                    val photos=prefs.clips.filter(::isImageClip).map(::imageNameOf)
                    val i=photos.indexOf(scanName)
                    if(i>=0)topBar.addView(barKey("${i+1} / ${photos.size}  ›"){
                        scan(photos[(i+1)%photos.size])
                    }.apply { background=rounded(C.SHEET,22) },dp(74),dp(36))
                }
                PAGE_EMOJI -> topBar.addView(icon("delete","Delete"){deleteOne()})
                PAGE_SHORTCUTS -> topBar.addView(icon("settings","Edit shortcuts"){openSettings("edit")})
                else -> {
                    topBar.addView(icon("move-horizontal","One-handed mode"){
                        prefs.oneHanded=(prefs.oneHanded+1)%3;applyOneHanded()
                    })
                    if(!isPassword)topBar.addView(icon("monitor","PC controls"){
                        manualTools=!manualTools;buildCompanionBar()
                    })
                }
            }
        } else {
            fun idle(view:View) { idleControls.add(view);topBar.addView(view) }
            topBar.addView(icon("layout-grid","Keyboard tools",19) {
                toolsOpen=true;page=PAGE_LETTERS;render()
            }.apply {
                background=InsetDrawable(rounded(C.SPECIAL,22),dp(4))
            })
            idle(spacer(1f))
            if(!isPassword) {
                topBar.addView(icon("zap","Text shortcuts"){page=PAGE_SHORTCUTS;render()}.apply { setTextColor(C.ACCENT) })
                idle(spacer(1f))
            }
            topBar.addView(barKey("Tab") {
                learnTypedWord(wordContext())
                capsReads.invalidate()
                cancelSuggestions()
                if (DeviceCompanion.typingToPC) DeviceCompanion.key(9)
                else sendDownUpKeyEvents(KeyEvent.KEYCODE_TAB)
            }, LinearLayout.LayoutParams(dp(42), dp(44)))
            idle(spacer(1f))
            idle(icon("chevron-left","Move cursor left"){sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)})
            idle(spacer(1f))
            idle(icon("chevron-right","Move cursor right"){sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)})
            idle(spacer(1f))
            idle(icon("settings","Keyboard settings"){openSettings()})
            idle(spacer(1f))
            if(page==PAGE_LETTERS && suggestionsAllowed()) {
                setupCandidates()
                topBar.addView(suggestionBar,LinearLayout.LayoutParams(0,dp(44),1f))
            }
            if(!isPassword) {
                if(queue.isNotEmpty() && !DeviceCompanion.typingToPC)
                    topBar.addView(icon("clipboard-paste","Paste next queued clip"){pasteNext()}.apply {setTextColor(C.ACCENT)})
                topBar.addView(icon("clipboard","Clipboard"){showClips()})
            }
        }
        buildCompanionBar()
    }

    private fun showClips() {
        toolsOpen=false
        page=PAGE_CLIP
        clipFilter=0
        currentSheet=0
        selecting=false
        render()
    }

    private fun renderTools() {
        val tools=listOf("clipboard" to "Clipboard","zap" to "Shortcuts","smile" to "Emoji",
            "hash" to "Number row","sun-moon" to "Theme","sliders-horizontal" to "Preferences")
        for(group in tools.chunked(3)) {
            val row=rowLayout()
            for((id,title) in group) {
                val tile=LinearLayout(this).apply {
                    gravity=Gravity.CENTER
                    orientation=LinearLayout.VERTICAL
                    background=rounded(C.SHEET,16)
                    addView(Glyph(context,id,23).apply {setTextColor(C.ACCENT)},dp(32),dp(36))
                    addView(label(title,14))
                    isEnabled=!isPassword || (id!="clipboard" && id!="zap")
                    alpha=if(isEnabled)1f else 0.4f
                    setOnClickListener {
                        toolsOpen=false
                        when(id) {
                            "clipboard" -> showClips()
                            "zap" -> {page=PAGE_SHORTCUTS;render()}
                            "smile" -> {page=PAGE_EMOJI;render()}
                            "hash" -> {prefs.showNumberRow=!prefs.showNumberRow;letters()}
                            "sun-moon" -> {
                                prefs.light=!prefs.light
                                C.theme(prefs.light)
                                surfaceLight = prefs.light
                                bubbleView.setTextColor(C.TEXT)
                                bubbleView.background = roundBg(C.KEY_DOWN)
                                outer.background.setTint(C.BG)
                                showNavigationBar()
                                letters()
                            }
                            else -> openSettings()
                        }
                    }
                }
                row.addView(tile,LinearLayout.LayoutParams(0,bodyHeight()/2-dp(8),1f).apply {
                    setMargins(dp(4),dp(4),dp(4),dp(4))
                })
            }
            body.addView(row)
        }
    }

    private fun buildCompanionBar(){
        if(!::companionBar.isInitialized)return
        val visible = !isPassword && (DeviceCompanion.typingToPC || manualTools)
        if (!visible && companionBar.visibility == View.GONE && companionBar.childCount == 0) return
        companionBar.removeAllViews()
        companionBar.visibility = if (visible) View.VISIBLE else View.GONE
        if(companionBar.visibility!=View.VISIBLE)return
        val status=TextView(this).apply{text=DeviceCompanion.state;setTextColor(C.TEXT_DIM);setTextSize(TypedValue.COMPLEX_UNIT_SP,11f);setPadding(dp(8),dp(3),dp(8),dp(3));maxLines=1;ellipsize=TextUtils.TruncateAt.END}
        companionBar.addView(status)
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        fun action(label:String,selected:Boolean=false,run:()->Unit){
            row.addView(TextView(this).apply{text=label;gravity=Gravity.CENTER;setTextColor(if(selected)C.ACCENT_TEXT else C.TEXT);textSize=12f;background=roundBg(if(selected)C.ACCENT else C.SPECIAL);setPadding(dp(12),0,dp(12),0);layoutParams=LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,dp(36)).apply{setMargins(dp(2),dp(2),dp(2),dp(2))};setOnClickListener{run()}})
        }
        action(if(DeviceCompanion.typingToPC)"PC typing" else "Phone typing",DeviceCompanion.typingToPC){DeviceCompanion.pcMode(!DeviceCompanion.typingToPC)}
        action("Ctrl",ctrl){ctrl=!ctrl;buildCompanionBar()};action("Alt",alt){alt=!alt;buildCompanionBar()}
        action("Tab"){DeviceCompanion.key(9)};action("Esc"){DeviceCompanion.key(27)}
        action("Copy"){DeviceCompanion.shortcut(17,67)};action("Paste"){DeviceCompanion.shortcut(17,86)}
        action("Undo"){DeviceCompanion.shortcut(17,90)};action("Select all"){DeviceCompanion.shortcut(17,65)}
        action("Dictate"){dictate()}
        companionBar.addView(HorizontalScrollView(this).apply{isHorizontalScrollBarEnabled=false;addView(row)})
    }

    private fun dictate(){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            startActivity(Intent(this,KeyboardSettingsActivity::class.java).putExtra("microphone",true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return
        }
        if(!SpeechRecognizer.isRecognitionAvailable(this)){Toast.makeText(this,"Enable a speech recognition service in Android settings.",Toast.LENGTH_LONG).show();return}
        recognizer?.destroy()
        val pc=DeviceCompanion.typingToPC
        recognizer=SpeechRecognizer.createSpeechRecognizer(this).also{speech->speech.setRecognitionListener(object:RecognitionListener{
            override fun onReadyForSpeech(params:Bundle?){Toast.makeText(this@SerameKeyboardService,"Listening…",Toast.LENGTH_SHORT).show()}
            override fun onResults(results:Bundle?){val text=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty();if(text.isNotEmpty()&&pc==DeviceCompanion.typingToPC&&isInputViewShown)commit(text)}
            override fun onError(error:Int){Toast.makeText(this@SerameKeyboardService,"Dictation stopped. Tap Dictate to retry.",Toast.LENGTH_SHORT).show()}
            override fun onBeginningOfSpeech(){};override fun onRmsChanged(rmsdB:Float){};override fun onBufferReceived(buffer:ByteArray?){};override fun onEndOfSpeech(){};override fun onPartialResults(partialResults:Bundle?){};override fun onEvent(eventType:Int,params:Bundle?){}
        });speech.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false))}
    }

    private fun showAlternates(chars: String) {
        toolbarLayout = null
        cancelSuggestions()
        topBar.removeAllViews()
        for (ch in chars) {
            val s = if (shift != OFF) ch.uppercase() else ch.toString()
            topBar.addView(barKey(s) { pickAlt(s) })
        }
        topBar.addView(barKey("✕") { buildTopBar() })
    }

    private fun pickAlt(s: String) {
        commit(s)
        if (shift == ONCE) shift = OFF
        refreshLetters()
        buildTopBar()
    }

    private fun openSettings(screen:String="settings") {
        val i = Intent(this, KeyboardSettingsActivity::class.java)
        i.putExtra("screen",screen)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
        requestHideSelf(0)
    }

    private fun renderLetters() {
        if (preparedLetters.isNotEmpty() && preparedStyle != keyStyle()) preparedLetters.clear()
        if (prefs.showNumberRow) body.addView(charRow(NUMBERS))
        body.addView(letterRow("qwertyuiop", false))
        body.addView(letterRow("asdfghjkl", true))

        val r3 = rowLayout()
        val s = key("⇧", 1.48f, STYLE_SPECIAL) { onShiftTap() }
        shiftKey = s
        r3.addView(s)
        for (c in "zxcvbnm") r3.addView(letterKey(c))
        r3.addView(deleteKey(1.48f))
        body.addView(r3)

        body.addView(bottomRow())
    }

    private fun renderSymbols(n: Int) {
        val first=n==1
        if (prefs.showNumberRow) body.addView(charRow(NUMBERS))
        val symbols=if(first)"@#\$%&-+()/" else "[]{}<>^=|~"
        body.addView(charRow(if(prefs.showNumberRow) symbols else NUMBERS))
        body.addView(charRow(if(!prefs.showNumberRow)symbols else if(first)"*<>=€£¥_~•" else "©®™°∆√π÷×§"))
        val row=rowLayout()
        row.addView(key(if(first)"=/<" else "?123",1.48f,STYLE_SPECIAL){
            page=if(first)PAGE_SYM2 else PAGE_SYM1
            render()
        })
        for(c in (if(first)"*'\":;!?" else "_€£¥•?!")) {
            row.addView(key(c.toString(),1f,bubble=true){typeChar(c.toString())})
        }
        row.addView(deleteKey(1.48f))
        body.addView(row)
        body.addView(bottomRow())
    }

    private fun bottomRow(): LinearLayout {
        val r = rowLayout()
        val onLetters = page == PAGE_LETTERS
        r.addView(key(if (onLetters) "?123" else "ABC", 1.55f, STYLE_SPECIAL) {
            page = if (onLetters) PAGE_SYM1 else PAGE_LETTERS
            render()
        })

        r.addView(key(",", 0.95f, STYLE_SPECIAL, bubble = true, alts = ";:'\"") { typeChar(",") })
        when (fieldMode) {
            MODE_EMAIL -> r.addView(key("@", 1f, STYLE_SPECIAL, bubble = true) { commit("@") })
            MODE_URL -> r.addView(key("/", 1f, STYLE_SPECIAL, bubble = true) { commit("/") })
            else -> r.addView(key("😊", 1f, STYLE_SPECIAL) { page = PAGE_EMOJI; render() })
        }


        val web = fieldMode == MODE_EMAIL || fieldMode == MODE_URL
        val space = key("space", if (web) 2.45f else 3.95f, STYLE_NORMAL, sound = AudioManager.FX_KEYPRESS_SPACEBAR) {
            typeChar(" ")
        }
        space.setTextColor(C.TEXT_DIM)
        space.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        r.addView(space)

        r.addView(key(".", 0.95f, STYLE_SPECIAL, bubble = true, alts = "…?!:;-_") { typeChar(".") })
        if (web) r.addView(key(".com", 1.5f, STYLE_SPECIAL) { commit(".com") })
        r.addView(enterKey(1.6f))
        return r
    }

    private fun renderNumpad() {
        val phone = fieldMode == MODE_PHONE
        val rows = if (phone) {
            listOf(
                listOf("1", "2", "3", "DEL"), listOf("4", "5", "6", "*"),
                listOf("7", "8", "9", "#"), listOf("+", "0", "-", "ENTER")
            )
        } else if (fieldMode == MODE_DATETIME) {
            listOf(
                listOf("1", "2", "3", "DEL"), listOf("4", "5", "6", "/"),
                listOf("7", "8", "9", ":"), listOf("-", "0", ".", "ENTER")
            )
        } else {
            val flags = currentInputEditorInfo?.inputType ?: 0
            val signed = flags and InputType.TYPE_NUMBER_FLAG_SIGNED != 0
            val decimal = flags and InputType.TYPE_NUMBER_FLAG_DECIMAL != 0
            listOf(
                listOf("1", "2", "3", "DEL"), listOf("4", "5", "6", ""),
                listOf("7", "8", "9", ""),
                listOf(if (signed) "-" else "", "0", if (decimal) "." else "", "ENTER")
            )
        }
        for (row in rows) {
            val line = rowLayout()
            for (k in row) {
                val v = when (k) {
                    "" -> spacer(1f)
                    "DEL" -> deleteKey(1f)
                    "ENTER" -> enterKey(1f)
                    else -> key(
                        k, 1f,
                        if (k[0].isDigit()) STYLE_NORMAL else STYLE_SPECIAL,
                        bubble = true
                    ) { commit(k) }
                }
                line.addView(v)
            }
            body.addView(line)
        }
    }

    private fun renderEmoji() {
        val favorites="😀 😂 🥹 😊 😍 😎 🥳 🤣 😅 😇 🫶 🙏 😘 😭 👍 👏 💪 👀 🙌 👋 🥰 🔥 ❤️ 💚 ✨ ☀️ 🎉 ✅"
        val faces=(favorites.split(" ")+EMOJI.flatMap { it.split(" ") }).filter { it.isNotBlank() }.distinct()
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        for(chunk in faces.chunked(7)){
            val row=rowLayout()
            for(i in 0..6)row.addView(if(i<chunk.size)emojiCell(chunk[i]) else spacer(1f),
                LinearLayout.LayoutParams(0,bodyHeight()/4,1f))
            list.addView(row)
        }
        body.addView(ScrollView(this).apply { addView(list) },-1,bodyHeight())
    }

    private fun emojiCell(e: String): TextView {
        val tv = TextView(this)
        tv.text = e
        tv.gravity = Gravity.CENTER
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
        tv.layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
        tv.setOnClickListener {
            feedback(AudioManager.FX_KEYPRESS_STANDARD)
            commit(e)
        }
        return tv
    }

    private fun card(value:String)=label(value).apply {
        setPadding(dp(16),dp(12),dp(16),dp(12))
        background=rounded(C.SHEET,15)
    }

    private fun renderShortcuts() {
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        for(line in prefs.shortcuts.lineSequence()) {
            val tag=line.substringBefore('=').trim()
            val value=line.substringAfter('=',"").trim()
            if(tag.isEmpty() || value.isEmpty())continue
            val row=rowLayout().apply {
                setPadding(dp(16),0,dp(14),0)
                background=rounded(C.SHEET,16)
                addView(label(tag,13,C.TEXT_DIM).apply {maxLines=2},LinearLayout.LayoutParams(0,-1,1f))
                addView(label(value).apply {maxLines=3},LinearLayout.LayoutParams(0,-1,4f))
                setOnClickListener { commit(value); letters() }
            }
            list.addView(row,LinearLayout.LayoutParams(-1,(bodyHeight()/3-dp(6)).coerceAtLeast(dp(56))).apply {
                setMargins(dp(9),0,dp(9),dp(6))
            })
        }
        if(list.childCount==0)list.addView(card("Add text shortcuts").apply {setOnClickListener {openSettings("edit")}})
        body.addView(ScrollView(this).apply {addView(list)},-1,bodyHeight())
    }

    private fun toggleQueued(item: String) {
        val selected=queue
        if(selected.size>=50 && item !in selected) {
            toast("Queue holds 50 items")
            return
        }
        prefs.queue=PasteQueue.toggle(selected,item)
        render()
    }

    private fun pasteNext() {
        if(isPassword || DeviceCompanion.typingToPC) return
        val items=queue
        val item=items.firstOrNull() ?: return
        val pasted = if(isImageClip(item)) pasteImage(imageNameOf(item))
            else currentInputConnection?.commitText(item,1)==true
        if(pasted) {
            prefs.queue=PasteQueue.advance(items,true)
            typedWord=""
            if(page==PAGE_CLIP) letters() else { buildTopBar(); updateSuggestions() }
            autoCapitalize()
        } else toast("Paste unavailable · kept in queue")
    }

    private fun clipStamp(entry:String)=prefs.sp.getLong("source."+entry.hashCode(),0L)

    private fun renderClipboard() {
        val selected=queue
        val history=when(clipFilter) {
            1 -> prefs.clips.filter(::isImageClip)
            2 -> prefs.clips.filter { clipStamp(it)<0 }
            3 -> selected
            else -> prefs.clips
        }
        val pages=(history.size+3)/4
        if(currentSheet>=pages)currentSheet=0
        val filters=rowLayout()
        fun filter(name:String, index:Int) {
            val active=clipFilter==index
            val tab=label(name,12,if(active)C.ACCENT_TEXT else C.TEXT_DIM).apply {
                gravity=Gravity.CENTER
                if(active)background=rounded(C.ACCENT,18)
                setPadding(dp(8),0,dp(8),0)
                setOnClickListener { clipFilter=index;currentSheet=0;selecting=false;render() }
            }
            filters.addView(tab,-2,dp(34))
        }
        filter("All",0)
        filter("Screenshots",1)
        filter("PC",2)
        if(pages>1) {
            filters.addView(label("›  ${currentSheet+1}/$pages",13,C.TEXT_DIM).apply {
                gravity=Gravity.CENTER
                contentDescription="Next clipboard page"
                setOnClickListener { currentSheet=(currentSheet+1)%pages;render() }
            },dp(48),dp(40))
        }
        filters.addView(spacer(1f))
        filters.addView(icon("list-ordered","Paste queue",19){
            if(clipFilter==3 || selecting){clipFilter=0;selecting=false}
            else if(selected.isEmpty()){selecting=true;toast("Tap clips in the order you want to paste")}
            else clipFilter=3
            currentSheet=0;render()
        }.apply {
            if(clipFilter==3 || selecting)background=rounded(C.SPECIAL,18)
            setTextColor(C.ACCENT)
        },dp(36),dp(36))
        filters.addView(icon("image-plus","Add a screenshot from Photos"){
            returnToImages=true
            startActivity(Intent(this,ImportScreenshot::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.apply {setTextColor(C.ACCENT)},dp(40),dp(40))
        body.addView(filters,-1,dp(42))
        val actions=selecting || clipFilter==3
        val height=bodyHeight()-dp(42)-if(actions)dp(44) else 0
        if(history.isEmpty()) {
            val empty=card(when(clipFilter) {
                1 -> "Tap the photo button to add a screenshot."
                2 -> "Connect to Elleson Hub to see clips from your PC."
                3 -> "Long-press a clip to start a paste queue."
                else -> "Copy text or add a screenshot to see it here."
            })
            empty.gravity=Gravity.CENTER
            if(clipFilter==2)empty.setOnClickListener {openSettings("hub")}
            body.addView(empty,-1,height)
        }
        val grid=LinearLayout(this).apply {orientation=LinearLayout.VERTICAL}
        for(pair in history.drop(currentSheet*4).take(4).chunked(2)) {
            val row=rowLayout()
            for(item in pair) {
                val picture=isImageClip(item)
                val stamp=clipStamp(item)
                val number=selected.indexOf(item)+1
                val tile=LinearLayout(this).apply {
                    orientation=LinearLayout.VERTICAL
                    background=rounded(if(number>0)C.SPECIAL else C.PAPER,14)
                    clipToOutline=true
                    setOnClickListener {
                        when {
                            selecting || clipFilter==3 -> toggleQueued(item)
                            picture -> if(pasteImage(imageNameOf(item)))letters()
                            else -> {commit(item);letters()}
                        }
                    }
                    setOnLongClickListener {selecting=true;toggleQueued(item);true}
                }
                val preview=if(picture)imageClipView(imageNameOf(item)).apply {
                    scaleType=ImageView.ScaleType.CENTER_CROP
                } else label(item).apply {
                    maxLines=if(height>=dp(200))3 else 2
                    ellipsize=TextUtils.TruncateAt.END
                    setPadding(dp(12),dp(6),dp(12),0)
                }
                tile.addView(preview,LinearLayout.LayoutParams(-1,0,1f))
                val footer=rowLayout().apply {setPadding(dp(9),0,dp(8),0)}
                footer.addView(Glyph(this,if(stamp<0)"monitor" else "smartphone",13).apply {
                    setTextColor(C.TEXT_DIM)
                },dp(16),dp(24))
                footer.addView(label(if(stamp<0)" PC" else " Phone",12,C.TEXT_DIM))
                if(number>0)footer.addView(label("  #$number",12,C.ACCENT))
                footer.addView(spacer(1f))
                if(picture) {
                    val scanButton=rowLayout().apply {
                        addView(Glyph(context,"scan-text",16).apply {setTextColor(C.ACCENT)},dp(18),dp(24))
                        addView(label(" Scan",13,C.ACCENT))
                        setOnClickListener { scan(imageNameOf(item)) }
                    }
                    footer.addView(scanButton,-2,-1)
                } else if(stamp!=0L) {
                    val mins=(System.currentTimeMillis()-kotlin.math.abs(stamp))/60000
                    footer.addView(label(when {
                        mins<1 -> "Now"
                        mins<60 -> "${mins}m"
                        mins<1440 -> "${mins/60}h"
                        else -> "${mins/1440}d"
                    },12,C.TEXT_DIM))
                }
                tile.addView(footer,-1,dp(30))
                row.addView(tile,LinearLayout.LayoutParams(0,(height/2-dp(8)).coerceAtLeast(dp(76)),1f)
                    .apply {setMargins(dp(4),dp(4),dp(4),dp(4))})
            }
            if(pair.size==1)row.addView(spacer(1f))
            grid.addView(row)
        }
        if(history.isNotEmpty())body.addView(ScrollView(this).apply {addView(grid)},-1,height)
        if(actions) {
            val row=rowLayout()
            row.addView(barKey(if(selecting)"Done" else "Clear queue"){
                if(!selecting)prefs.queue=emptyList()
                selecting=false;clipFilter=0;render()
            }.apply {background=rounded(C.SPECIAL,22)})
            row.addView(barKey("Paste next · ${selected.size}"){
                if(selected.isEmpty())toast("Select a clip first") else pasteNext()
            }.apply {background=rounded(C.ACCENT,22);setTextColor(C.ACCENT_TEXT)})
            body.addView(row,-1,dp(44))
        }
    }

    private fun toast(message:String) = Toast.makeText(this,message,Toast.LENGTH_SHORT).show()

    private fun scan(name:String) {
        scanName=name
        val id=++scanId
        scanLines=emptyList()
        scanMessage="Reading screenshot on this phone…"
        page=PAGE_OCR
        render()
        clipWorker.execute {
            val file=File(filesDir,"clips/$name")
            val result=runCatching {
                val size=BitmapFactory.Options().apply { inJustDecodeBounds=true }
                BitmapFactory.decodeFile(file.path,size)
                require(size.outWidth>0 && size.outHeight>0)
                var scale=1
                while(maxOf(size.outWidth,size.outHeight)/scale>3200)scale*=2
                val bitmap=BitmapFactory.decodeFile(file.path,BitmapFactory.Options().apply { inSampleSize=scale })
                    ?: error("Image unavailable")
                val reader=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    val image=InputImage.fromBitmap(bitmap,0)
                    val recognized=com.google.android.gms.tasks.Tasks.await(reader.process(image))
                    recognized.textBlocks.flatMap { it.lines }.map { it.text.trim() }.filter { it.isNotEmpty() }.take(200)
                } finally { reader.close();bitmap.recycle() }
            }
            handler.post {
                if(instance!==this || page!=PAGE_OCR || scanId!=id || isPassword)return@post
                scanLines=result.getOrDefault(emptyList())
                scanMessage=if(result.isFailure)"Could not read this screenshot." else "No text found in the image."
                render()
            }
        }
    }

    private fun renderScan() {
        val room=(resources.configuration.screenHeightDp-162).coerceIn(198,472)
        val list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        body.setPadding(dp(13),0,dp(13),dp(8))
        val image=imageClipView(scanName)
        image.background=rounded(C.SHEET,16)
        list.addView(image,-1,dp(139))
        val selected=linkedSetOf<Int>()
        val marks=mutableListOf<Glyph>()
        val rows=mutableListOf<LinearLayout>()
        val all=label("Select all",14,C.ACCENT)
        fun update() {
            marks.forEachIndexed { i, mark ->
                val active=i in selected
                mark.setIcon(if(active)"circle-check" else "circle")
                rows[i].background=rounded(if(active)C.SPECIAL else C.SHEET,13)
                rows[i].isSelected=active
            }
            all.text=if(selected.isNotEmpty() && selected.size==marks.size)"Clear all" else "Select all"
        }
        val header=rowLayout()
        header.addView(label("Text found in screenshot",13,C.TEXT_DIM),LinearLayout.LayoutParams(0,-1,1f))
        all.setOnClickListener {
            if(selected.size==marks.size)selected.clear() else selected.addAll(marks.indices)
            update()
        }
        header.addView(all,-2,-1)
        if(scanLines.isEmpty())list.addView(card(scanMessage)) else {
            list.addView(header,-1,dp(50))
            selected.add(0)
        }
        val fields=scanLines.flatMap { line ->
            val code=Regex("""(?i)^(?:collection code\s*)?(\d{3})\s?(\d{3})$""").matchEntire(line)
            val location=Regex("""(?i)^(.+?)\s*[·•|]\s*locker\s+(\w+)$""").matchEntire(line)
            when {
                code!=null -> listOf("Code" to code.groupValues.drop(1).joinToString(""))
                location!=null -> listOf("Location" to location.groupValues[1],"Locker" to location.groupValues[2])
                line.startsWith("Collect by ",true) -> listOf("Deadline" to line.drop(11))
                else -> listOf("Text" to line)
            }
        }.sortedBy { if(it.first=="Code")0 else 1 }
        fields.forEachIndexed { i,(kind,value) ->
            val row=rowLayout().apply {
                setPadding(dp(13),dp(6),dp(10),dp(6))
                minimumHeight=dp(45)
                addView(label(kind,13,C.TEXT_DIM),dp(74),-2)
                addView(label(value),LinearLayout.LayoutParams(0,-2,1f))
                val mark=Glyph(context,"circle",18).apply {setTextColor(C.ACCENT)}
                addView(mark,dp(28),dp(24))
                marks.add(mark)
                setOnClickListener { if(!selected.add(i))selected.remove(i);update() }
            }
            rows.add(row)
            list.addView(row,LinearLayout.LayoutParams(-1,-2).apply {topMargin=dp(4)})
        }
        update()
        body.addView(ScrollView(this).apply {addView(list)},-1,dp(room-56))
        val actions=rowLayout()
        fun action(name:String,id:String,primary:Boolean,run:(String)->Unit) {
            val color=if(primary)C.ACCENT_TEXT else C.FUNCTION
            val button=rowLayout().apply {
                background=rounded(if(primary)C.ACCENT else C.SPECIAL,22)
                addView(Glyph(context,id,17).apply {setTextColor(color)},dp(23),dp(24))
                addView(label(" "+name,15,color))
                setOnClickListener {
                    val value=selected.sorted().joinToString("\n"){fields[it].second}
                    if(value.isEmpty())toast("Select a line first") else run(value)
                }
            }
            actions.addView(button,LinearLayout.LayoutParams(0,dp(44),1f).apply { setMargins(dp(3),dp(6),dp(3),dp(6)) })
        }
        action("Save to clips","clipboard-plus",false){addClip(it);showClips()}
        action("Paste","clipboard-paste",true){commit(it);letters()}
        body.addView(actions,-1,dp(56))
    }

    private fun commit(text: String) {
        if(DeviceCompanion.typingToPC){DeviceCompanion.type(text);return}
        currentInputConnection?.commitText(text, 1)
        autoCapitalize()
        typedWord=""
        updateSuggestions()
    }

    private fun typeLetter(c: Char) {
        capsReads.invalidate()
        val out = if (shift != OFF) c.uppercaseChar() else c
        if(ctrl||alt){val codes=mutableListOf<Int>();if(ctrl)codes.add(17);if(alt)codes.add(18);codes.add(c.uppercaseChar().code);DeviceCompanion.shortcut(*codes.toIntArray());ctrl=false;alt=false;buildCompanionBar()}
        else if(DeviceCompanion.typingToPC)DeviceCompanion.type(out.toString())else currentInputConnection?.commitText(out.toString(), 1)
        typedWord = if (!isPassword && fieldMode == MODE_TEXT && !DeviceCompanion.typingToPC)
            (typedWord + out).takeLast(40) else ""
        if (shift == ONCE) {
            shift = OFF
            refreshLetters()
        }
        lastShiftTap = 0L
        updateSuggestions()
    }

    private fun typeChar(s: String) {
        val separator = s.length == 1 && s[0] in " .,!?;:"
        val before = if (separator) wordContext() else null
        if (separator) learnTypedWord(before)
        if (before != null && expandShortcut(s, before)) {
            autoCapitalize()
            updateSuggestions()
            return
        }
        if (s.length == 1 && s[0].isDigit() && allowRecents()) {
            if (currentInputConnection?.commitText(s, 1) == true) {
                typedWord = (typedWord + s).take(41)
                autoCapitalize()
                updateSuggestions()
            }
            return
        }
        commit(s)
    }

    private fun deleteOne() {
        if(DeviceCompanion.typingToPC){DeviceCompanion.key(8);return}
        val ic = currentInputConnection ?: return
        // Android already reports selection changes. Never wait for the editor on each repeat.
        when {
            cursorStart < 0 || cursorEnd < 0 || cursorStart != cursorEnd ->
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            !ic.deleteSurroundingTextInCodePoints(1, 0) ->
                sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        autoCapitalize()
        typedWord=typedWord.dropLast(1)
        updateSuggestions()
    }

    private fun enterAction(): Int {
        val info = currentInputEditorInfo ?: return EditorInfo.IME_ACTION_NONE
        if (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return EditorInfo.IME_ACTION_NONE
        return info.imeOptions and EditorInfo.IME_MASK_ACTION
    }

    private fun pressEnter() {
        learnTypedWord(wordContext())
        cancelSuggestions()
        if(DeviceCompanion.typingToPC){DeviceCompanion.key(13);return}
        val action = enterAction()
        if (action in actionSet) {
            currentInputConnection?.performEditorAction(action)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
        autoCapitalize()
    }

    // ---------- Text shortcuts ----------

    private fun wordContext(): String? {
        if (isPassword || fieldMode != MODE_TEXT || DeviceCompanion.typingToPC ||
            cursorStart != cursorEnd) return null
        // An unconfirmed shortcut must never hold up a separator or delete unrelated text.
        return editorWord?.before
    }

    private fun expandShortcut(separator: String, before: String): Boolean {
        val ic = currentInputConnection ?: return false
        val word = before.takeLastWhile { it.isLetterOrDigit() || it == '\'' }
        if (word.isEmpty()) return false

        var expansion: String? = null
        for (line in prefs.shortcuts.lines()) {
            val i = line.indexOf('=')
            if (i > 0 && line.substring(0, i).trim().lowercase() == word.lowercase()) {
                val value = line.substring(i + 1).trim()
                if (value.isNotEmpty()) expansion = value
                break
            }
        }
        if (expansion == null) return false

        ic.beginBatchEdit()
        try {
            if (!ic.deleteSurroundingText(word.length, 0)) return false
            ic.commitText((if(word.first().isUpperCase()) expansion.replaceFirstChar(Char::uppercase) else expansion) + separator, 1)
        } finally { ic.endBatchEdit() }
        return true
    }

    // ---------- Shift, caps lock, auto-capitalize ----------

    private fun onShiftTap() {
        capsReads.invalidate()
        val now = SystemClock.uptimeMillis()
        shift = when {
            shift == CAPS -> OFF
            now - lastShiftTap < 400 -> CAPS
            shift == OFF -> ONCE
            else -> OFF
        }
        lastShiftTap = now
        refreshLetters()
    }

    private fun autoCapitalize() {
        capsReads.invalidate()
        requestCaps()
    }

    private fun requestCaps() {
        if (!prefs.autoCap || isPassword || shift == CAPS || DeviceCompanion.typingToPC) return
        val info = currentInputEditorInfo ?: return
        val flags = InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_CAP_WORDS or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        if (info.inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT ||
            info.inputType and flags == 0) return
        val ic = currentInputConnection ?: return
        if (!capsReads.begin()) return
        val inputType = info.inputType
        capsWorker.execute {
            val mode = try { ic.getCursorCapsMode(inputType) } catch (_: RuntimeException) { null }
            readResults.post {
                when (capsReads.finish()) {
                    SuggestionReads.Result.RETRY -> requestCaps()
                    SuggestionReads.Result.IGNORE -> Unit
                    SuggestionReads.Result.DISPLAY -> if (mode != null && ic === currentInputConnection &&
                        !isPassword && shift != CAPS && !DeviceCompanion.typingToPC) {
                        shift = if (mode != 0) ONCE else OFF
                        refreshLetters()
                    }
                }
            }
        }
    }

    private fun refreshLetters() {
        if(shownShift == shift) return
        val caseChanged = (shownShift > OFF) != (shift != OFF)
        shownShift=shift
        if (caseChanged) for ((tv, c) in letterKeys) {
            tv.text = if (shift != OFF) c.uppercaseChar().toString() else c.toString()
            tv.contentDescription = tv.text
        }
        shiftKey?.let {
            it.contentDescription = when (shift) {
                CAPS -> "Caps lock"
                ONCE -> "Shift on"
                else -> "Shift"
            }
            (it as Glyph).filled=shift!=OFF
            it.background = keyFace(if (shift == CAPS) C.ACCENT else C.SPECIAL,C.KEY_DOWN,true)
            it.setTextColor(if (shift == CAPS) C.ACCENT_TEXT else C.FUNCTION)
        }
    }

    // ---------- Clipboard history ----------

    private fun onClipChanged() {
        try {
            if(isPassword && isInputViewShown)return
            val clip = clipboard.primaryClip ?: return
            if (clip.itemCount == 0) return
            val desc = clip.description
            if (desc.extras?.getBoolean("android.content.extra.IS_SENSITIVE", false) == true) return

            val item = clip.getItemAt(0)
            var hasImage = false
            for (i in 0 until desc.mimeTypeCount) {
                if (desc.getMimeType(i).startsWith("image/")) hasImage = true
            }
            val uri = item.uri
            if (hasImage && uri != null) {
                saveImageClip(uri,desc.label?.toString()=="Elleson Hub picture")
                return
            }

            val t = item.text?.toString()?.trim() ?: return
            if(t.startsWith(IMG_PREFIX))return
            if (t.isEmpty() || t.length > 2000) return
            addClip(t,desc.label?.toString()=="Elleson Hub")
        } catch (e: Exception) {
        }
    }

    private fun addClip(entry: String, fromPc:Boolean=false) {
        if(entry.startsWith(IMG_PREFIX) && !isImageClip(entry))return
        val list = prefs.clips.toMutableList()
        list.remove(entry)
        list.add(0, entry)
        val kept = list.take(50)
        val metadata=prefs.sp.edit()
        list.drop(50).forEach {metadata.remove("source."+it.hashCode())}
        metadata.putLong("source."+entry.hashCode(),System.currentTimeMillis()*(if(fromPc)-1L else 1L)).apply()
        prefs.clips = kept
        // delete image files that fell off the list
        val keepNames = (kept + queue).filter { isImageClip(it) }.map { imageNameOf(it) }.toSet()
        if(list.size>50) list.drop(50).filter(::isImageClip).map(::imageNameOf).forEach { name ->
            if(name !in keepNames && !DeviceCompanion.ownsClipboardFile(name))File(filesDir,"clips/$name").delete()
        }
        if (page == PAGE_CLIP && isInputViewShown) render()
    }

    internal fun saveImageClip(uri: Uri,fromPc:Boolean=false) {
        if(uri.scheme!="content") return
        val existing=uri.lastPathSegment.orEmpty()
        if(uri.authority=="$packageName.clipfiles"&&existing.matches(Regex("[a-f0-9]{64}\\.png"))&&File(filesDir,"clips/$existing").isFile){addClip(IMG_PREFIX+existing,fromPc);return}
        clipWorker.execute{
        val bytes = runCatching {
            contentResolver.openInputStream(uri)?.use { input->val output=java.io.ByteArrayOutputStream();val buffer=ByteArray(16384);while(true){val count=input.read(buffer);if(count<0)break;if(output.size()+count>20*1024*1024)throw IllegalStateException();output.write(buffer,0,count)};output.toByteArray() }
        }.getOrNull()
        if (bytes == null || bytes.size < 12) return@execute

        val hash = MessageDigest.getInstance("MD5").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val ext = when {
            bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() -> "png"
            bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() -> "gif"
            bytes[0] == 'R'.code.toByte() && bytes[8] == 'W'.code.toByte() -> "webp"
            else -> "jpg"
        }
        val dir = File(filesDir, "clips")
        dir.mkdirs()
        val name = "$hash.$ext"
        val file = File(dir, name)
        if (!file.exists()) runCatching { file.writeBytes(bytes) }.getOrElse { return@execute }
        handler.post{addClip(IMG_PREFIX + name,fromPc)}
        }
    }

    private fun mimeFor(name: String) = when {
        name.endsWith(".png") -> "image/png"
        name.endsWith(".gif") -> "image/gif"
        name.endsWith(".webp") -> "image/webp"
        else -> "image/jpeg"
    }

    private fun decodeThumb(file: File): Bitmap? {
        val bounds = BitmapFactory.Options()
        bounds.inJustDecodeBounds = true
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth,bounds.outHeight) / sample > 620) {
            sample *= 2
        }
        val opts = BitmapFactory.Options()
        opts.inSampleSize = sample
        return BitmapFactory.decodeFile(file.path, opts)
    }

    private fun imageClipView(name: String): ImageView {
        val file = File(File(filesDir, "clips"), name)
        val iv = ImageView(this)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        iv.clipToOutline=true
        iv.background = roundBg(C.KEY)
        val bmp = thumbnails.get(name)
        if (bmp != null) iv.setImageBitmap(bmp) else clipWorker.execute {
            val thumb = runCatching { decodeThumb(file) }.getOrNull()
            if(thumb!=null) {
                thumbnails.put(name,thumb)
                handler.post { iv.setImageBitmap(thumb) }
            }
        }
        return iv
    }

    private fun pasteImage(name: String): Boolean {
        val file = File(File(filesDir, "clips"), name)
        if (!file.exists()) {
            Toast.makeText(this, "Image is no longer available", Toast.LENGTH_SHORT).show()
            return false
        }
        if(currentInputEditorInfo?.packageName==packageName &&
            currentInputEditorInfo?.privateImeOptions?.startsWith("serame.")==true &&
            KeyboardSettingsActivity.attachToTest(file))return true
        val uri = FileProvider.getUriForFile(this, "$packageName.clipfiles", file)
        val ic = currentInputConnection
        val info = currentInputEditorInfo

        var ok = false
        if (ic != null && info != null) {
            try {
                val content = InputContentInfoCompat(
                    uri, ClipDescription("image", arrayOf(mimeFor(name))), null
                )
                ok = InputConnectionCompat.commitContent(
                    ic, info, content,
                    InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null
                )
            } catch (e: Exception) {
                ok = false
            }
        }

        if (!ok) {
            // This app doesn't accept images from a keyboard: put it back on the
            // system clipboard so the person can long-press and tap Paste.
            try {
                clipboard.setPrimaryClip(ClipData.newUri(contentResolver, "image", uri))
                Toast.makeText(
                    this,
                    "This app can't take images from the keyboard. Image copied: long-press and tap Paste.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Couldn't paste image", Toast.LENGTH_SHORT).show()
            }
        }
        return ok
    }
}

