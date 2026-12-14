package za.co.pcremote.controller.keyboard

/** Bounded word context, valid only until the next edit, selection or editor change. */
internal class EditorWord private constructor(val before: String, val tail: String) {
    val prefix = WordSuggestions.prefix(before)

    companion object {
        fun from(text: String, start: Int, end: Int): EditorWord? {
            if (start != end || start !in 0..text.length) return null
            val before = text.substring(0, start).takeLastWhile {
                it.isLetterOrDigit() || it.code == 39 || it == '’'
            }
            val tail = text.substring(start).takeWhile { it.isLetter() || it.code == 39 || it == '’' }
            if (before.length > 40 || tail.length > 40) return null
            return EditorWord(before, tail)
        }
    }
}
