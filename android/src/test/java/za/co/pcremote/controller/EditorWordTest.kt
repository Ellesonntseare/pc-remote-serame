package za.co.pcremote.controller

import org.junit.Assert.*
import org.junit.Test
import za.co.pcremote.controller.keyboard.EditorWord

class EditorWordTest {
    @Test fun editorQueriesStayOffTheKeyboardThread() {
        val service = java.io.File("src/main/java/za/co/pcremote/controller/keyboard/SerameKeyboardService.kt")
        val source = service.readText()
        val withoutWorkers = source.replace(
            Regex("""(?:suggestionWorker|capsWorker)\.execute\s*\{[\s\S]*?readResults\.post\s*\{"""), ""
        )
        val reads = Regex("""\.(getTextBeforeCursor|getTextAfterCursor|getSurroundingText|getCursorCapsMode|getSelectedText|getExtractedText)\s*\(""")
        assertTrue(reads.containsMatchIn(source))
        assertFalse("Editor queries can block key presses for seconds", reads.containsMatchIn(withoutWorkers))
    }

    @Test fun onlyTheCurrentWordCanBeReplaced() {
        val word = EditorWord.from("say hello there", 7, 7)!!
        assertEquals("hel", word.prefix)
        assertEquals("lo", word.tail)
        assertEquals("omw", EditorWord.from("now omw", 7, 7)!!.before)
    }

    @Test fun invalidOrSelectedContextNeverAuthorizesDeletion() {
        assertNull(EditorWord.from("hello", 1, 3))
        assertNull(EditorWord.from("hello", -1, -1))
        assertNull(EditorWord.from("hello", 8, 8))
        assertNull(EditorWord.from("x".repeat(48), 48, 48))
        assertEquals("", EditorWord.from("hello ", 6, 6)!!.before)
    }
}
