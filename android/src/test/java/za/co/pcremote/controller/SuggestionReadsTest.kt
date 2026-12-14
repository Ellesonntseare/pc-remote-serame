package za.co.pcremote.controller

import org.junit.Assert.*
import org.junit.Test
import za.co.pcremote.controller.keyboard.SuggestionReads
import za.co.pcremote.controller.keyboard.SuggestionReads.Result

class SuggestionReadsTest {
    @Test fun rapidTypingCoalescesIntoOneFreshRead() {
        val reads = SuggestionReads()
        assertTrue(reads.begin())
        repeat(100) {
            reads.invalidate()
            assertFalse(reads.begin())
        }
        assertEquals(Result.RETRY, reads.finish())
        assertTrue(reads.begin())
        assertEquals(Result.DISPLAY, reads.finish())
    }

    @Test fun leavingEditorCancelsPendingWorkAndDiscardsOldText() {
        val reads = SuggestionReads()
        assertTrue(reads.begin())
        assertFalse(reads.begin())
        reads.invalidate()
        assertEquals(Result.IGNORE, reads.finish())
        assertTrue(reads.begin())
        assertEquals(Result.DISPLAY, reads.finish())
    }

    @Test fun editingBeforeDebounceExpiresDiscardsStaleResult() {
        val reads = SuggestionReads()
        assertTrue(reads.begin())
        reads.invalidate()
        assertEquals(Result.IGNORE, reads.finish())
    }
}
