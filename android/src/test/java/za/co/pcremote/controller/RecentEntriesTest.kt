package za.co.pcremote.controller

import org.junit.Assert.*
import org.junit.Test
import za.co.pcremote.controller.keyboard.RecentEntries
import za.co.pcremote.controller.keyboard.EditorWord

class RecentEntriesTest {
    @Test fun newestFirstWithoutCaseDuplicatesOrLostZeroes() {
        val recent = RecentEntries()
        recent.select("editor")
        listOf("one", "Seven", "0031", "two", "SEVEN").forEach(recent::remember)
        assertEquals(listOf("SEVEN","two","0031"), recent.matches(""))
        assertEquals(listOf("0031"), recent.matches("00"))
        assertTrue(recent.matches("0031").isEmpty())
        assertEquals(listOf("SEVEN"), recent.matches("SE"))
    }

    @Test fun changingAppClearsSessionAndRejectsMixedOrPastedValues() {
        val recent = RecentEntries()
        recent.select("editor")
        listOf("some text", "user@example.com", "abc123", "3".repeat(16), "ok").forEach(recent::remember)
        assertEquals(listOf("ok"), recent.matches(""))
        recent.select("editor")
        assertEquals(listOf("ok"), recent.matches(""))
        recent.select("other")
        assertTrue(recent.matches("").isEmpty())
        recent.remember("88")
        recent.clear()
        assertTrue(recent.matches("").isEmpty())
    }

    @Test fun numericCompletionReplacesOnlyTheCurrentNumber() {
        val token = EditorWord.from("Room 007 next", 7, 7)!!
        assertEquals("00", token.prefix)
        assertEquals("7", token.tail)
        assertEquals("", EditorWord.from("Room 007 ",9,9)!!.prefix)
    }
}
