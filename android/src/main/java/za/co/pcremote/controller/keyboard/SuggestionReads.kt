package za.co.pcremote.controller.keyboard

/** Main-thread state for a single background editor read. Never retain editor text here. */
internal class SuggestionReads {
    enum class Result { DISPLAY, RETRY, IGNORE }
    private var busy = false
    private var pending = false
    private var stale = false

    fun invalidate() {
        stale = true
        pending = false
    }

    fun begin(): Boolean {
        if (busy) {
            pending = true
            return false
        }
        busy = true
        stale = false
        return true
    }

    fun finish(): Result {
        check(busy)
        busy = false
        val retry = pending
        pending = false
        return when {
            retry -> Result.RETRY
            stale -> Result.IGNORE
            else -> Result.DISPLAY
        }
    }
}
