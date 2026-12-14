package za.co.pcremote.controller.keyboard

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import za.co.pcremote.controller.keyboard.SuggestionDraft.Action

/** Covers the existing IME without opening another editor or resizing Remote Screen. */
internal class SuggestionPanel(
    context: Context, private val draft: SuggestionDraft, private val hasRecents: Boolean,
    private val finish: (Action) -> Unit
) : LinearLayout(context) {
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    init {
        orientation = VERTICAL
        isClickable = true
        setPadding(dp(5), dp(4), dp(5), dp(5))
        background = box(C.BG, 18)
        menu()
    }

    private fun box(tint: Int, radius: Int = 11) = GradientDrawable().apply {
        cornerRadius = dp(radius).toFloat()
        setColor(tint)
    }

    private fun row(weight: Float = 1f) = LinearLayout(context).also {
        it.gravity = Gravity.CENTER
        addView(it, LayoutParams(-1, 0, weight))
    }

    private fun LinearLayout.cell(caption: String, width: Float, size: Int) = TextView(context).also {
        it.text = caption
        it.gravity = Gravity.CENTER
        it.setTextColor(C.TEXT)
        it.maxLines = 2
        it.setAutoSizeTextTypeUniformWithConfiguration(11, size, 1, TypedValue.COMPLEX_UNIT_SP)
        addView(it, LayoutParams(0, -1, width).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) })
    }

    private fun LinearLayout.button(caption: String, width: Float = 1f, accent: Boolean = false,
                                    click: () -> Unit) = cell(caption, width, if (caption.length == 1) 21 else 16).apply {
        background = RippleDrawable(ColorStateList.valueOf(C.KEY_DOWN), box(if (accent) C.ACCENT else C.KEY), null)
        setTextColor(if (accent) C.ACCENT_TEXT else C.TEXT)
        setOnClickListener { click() }
    }

    private fun menu() {
        removeAllViews()
        row(.7f).cell(if (draft.numeric) "Number suggestion" else "Word suggestion", 1f, 15).setTextColor(C.TEXT_DIM)
        row(1.3f).cell(draft.original, 1f, 25)
        val actions = row()
        actions.button("Edit", accent = true) { editor() }
        actions.button("Delete") { confirm(Action.DELETE) }
        if (hasRecents) row().button("Clear recents") { confirm(Action.CLEAR_RECENTS) }
        row().button("Cancel") { finish(Action.CANCEL) }
    }

    private fun confirm(action: Action) {
        removeAllViews()
        val clear = action == Action.CLEAR_RECENTS
        row(1.4f).cell(if (clear) "Clear all recent words and numbers?" else "Delete this suggestion?", 1f, 20)
        row().cell(if (clear) "Learned words will stay in your dictionary." else draft.original, 1f, 18)
        val actions = row()
        actions.button("Back") { menu() }
        actions.button(if (clear) "Clear recents" else "Delete", accent = true) { finish(action) }
    }

    private fun editor() {
        removeAllViews()
        val header = row(1.25f)
        header.button("Cancel") { finish(Action.CANCEL) }
        val preview = header.cell("", 3.8f, 21).apply { background = box(C.SHEET) }
        val save = header.button("Save", accent = true) { if (draft.canSave) finish(Action.SAVE) }
        fun refresh() {
            preview.text = draft.text.substring(0, draft.cursor) + "│" + draft.text.substring(draft.cursor)
            preview.contentDescription = draft.text
            save.isEnabled = draft.canSave
            save.alpha = if (save.isEnabled) 1f else .45f
        }
        val letters = mutableListOf<Pair<Char, TextView>>()
        var upper = false
        fun changeCase() {
            upper = !upper
            for ((c, key) in letters) key.text = if (upper) c.uppercase() else c.toString()
        }
        val rows = if (draft.numeric) listOf("123", "456", "789") else listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        for (chars in rows) {
            val line = row()
            if (chars == "zxcvbnm") line.button("⇧", 1.5f) { changeCase() }.contentDescription = "Shift"
            for (c in chars) {
                val key = line.button(c.toString()) {
                    draft.insert(if (upper) c.uppercaseChar() else c)
                    if (upper) changeCase()
                    refresh()
                }
                letters.add(c to key)
            }
            if (chars == "zxcvbnm") line.button("⌫", 1.5f) { draft.backspace(); refresh() }.contentDescription = "Backspace"
        }
        val tools = row()
        tools.button("Clear", 1.4f) { draft.clear(); refresh() }
        tools.button("‹") { draft.move(-1); refresh() }.contentDescription = "Move left"
        if (draft.numeric) tools.button("0", 1.8f) { draft.insert('0'); refresh() }
        else tools.button("'") { draft.insert('\''); refresh() }
        tools.button("›") { draft.move(1); refresh() }.contentDescription = "Move right"
        if (draft.numeric) tools.button("⌫", 1.4f) { draft.backspace(); refresh() }.contentDescription = "Backspace"
        refresh()
    }
}
