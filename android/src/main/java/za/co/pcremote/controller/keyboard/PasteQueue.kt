package za.co.pcremote.controller.keyboard

internal object PasteQueue {
    fun toggle(queue: List<String>, item: String): List<String> =
        if (item in queue) queue - item else queue + item

    fun advance(queue: List<String>, accepted: Boolean): List<String> =
        if (accepted) queue.drop(1) else queue
}
