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

    companion object {
        fun valid(value: String) =
            (value.length in 1..15 && value.all { it.isDigit() }) ||
            (value.length in 2..40 && value.first().isLetter() && value.last().isLetter() &&
                value.all { it.isLetter() || it == '\'' || it == '’' })
    }

    fun remove(value: String) = entries.removeAll { it.equals(value, ignoreCase = true) }

    fun remember(value: String) {
        if (scope.isEmpty() || !valid(value)) return
        remove(value)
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
