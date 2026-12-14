package za.co.pcremote.controller.keyboard

/** Bounded word context, valid only until the next edit, selection or editor change. */
internal class EditorWord private constructor(val before: String, val tail: String) {
    val prefix = if (before.all { it.isDigit() }) before else WordSuggestions.prefix(before)

    companion object {
        fun from(text: String, start: Int, end: Int): EditorWord? {
            if (start != end || start !in 0..text.length) return null
            val before = text.substring(0, start).takeLastWhile {
                it.isLetterOrDigit() || it.code == 39 || it == '’'
            }
            val numeric = before.isNotEmpty() && before.all { it.isDigit() }
            val tail = text.substring(start).takeWhile {
                if (numeric) it.isDigit() else it.isLetter() || it.code == 39 || it == '’'
            }
            if (before.length > 40 || tail.length > 40) return null
            return EditorWord(before, tail)
        }
    }
}
