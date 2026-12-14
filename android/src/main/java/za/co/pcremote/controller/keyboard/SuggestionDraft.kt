package za.co.pcremote.controller.keyboard

/** A private edit buffer. No InputConnection, clipboard or PC input events. */
internal class SuggestionDraft(val original: String) {
    enum class Action { SAVE, DELETE, CLEAR_RECENTS, CANCEL }
    val numeric = original.all { it.isDigit() }
    var text = original
        private set
    var cursor = text.length
        private set
    val canSave get() = text != original && RecentEntries.valid(text)

    fun move(delta: Int) { cursor = (cursor + delta).coerceIn(0, text.length) }
    fun clear() { text = ""; cursor = 0 }
    fun backspace() {
        if (cursor == 0) return
        text = text.removeRange(cursor - 1, cursor)
        cursor--
    }
    fun insert(c: Char) {
        if (numeric) {
            if (!c.isDigit() || text.length >= 15) return
        } else if ((!c.isLetter() && c != '\'' && c != '’') || text.length >= 40) return
        text = text.substring(0, cursor) + c + text.substring(cursor)
        cursor++
    }

    fun finish(action: Action, recent: RecentEntries, words: WordSuggestions, showRecent: Boolean) {
        when (action) {
            Action.CANCEL -> return
            Action.CLEAR_RECENTS -> recent.clear()
            Action.DELETE -> {
                recent.remove(original)
                if (!numeric) words.forget(original)
            }
            Action.SAVE -> {
                if (!canSave) return
                val fromRecents = recent.remove(original)
                if (showRecent) recent.remember(text)
                if (!numeric) words.replace(original, text, fromRecents)
            }
        }
    }
}
