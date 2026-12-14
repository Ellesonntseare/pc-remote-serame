package za.co.pcremote.controller.keyboard

/** Ephemeral, per-editor-app history. Never saved to preferences, clipboard or backups. */
internal class RecentEntries {
    private var scope = ""
    private val entries = mutableListOf<String>()

    fun select(app: String) {
        if (scope != app) {
            entries.clear()
            scope = app
        }
    }

    fun clear() = entries.clear()

    fun remember(value: String) {
        if (scope.isEmpty()) return
        val number = value.length in 1..15 && value.all { it.isDigit() }
        val word = value.length in 2..40 && value.first().isLetter() && value.last().isLetter() &&
            value.all { it.isLetter() || it.code == 39 || it == '’' }
        if (!number && !word) return
        entries.removeAll { it.equals(value, ignoreCase = true) }
        entries.add(0, value)
        if (entries.size > 16) entries.removeAt(entries.lastIndex)
    }

    fun matches(prefix: String): List<String> =
        entries.filter { it.startsWith(prefix, ignoreCase = true) && !it.equals(prefix, ignoreCase = true) }
            .take(3).map { value ->
                when {
                    prefix.isEmpty() -> value
                    prefix.length > 1 && prefix.all { it.isUpperCase() } -> value.uppercase()
                    prefix.first().isUpperCase() -> value.replaceFirstChar { it.uppercase() }
                    else -> value.replaceFirstChar { it.lowercase() }
                }
            }
}
