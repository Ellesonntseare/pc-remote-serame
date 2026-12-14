package za.co.pcremote.controller

import org.junit.Assert.*
import org.junit.Test
import za.co.pcremote.controller.keyboard.RecentEntries
import za.co.pcremote.controller.keyboard.SuggestionDraft
import za.co.pcremote.controller.keyboard.SuggestionDraft.Action
import za.co.pcremote.controller.keyboard.WordSuggestions

class SuggestionDraftTest {
    private val words = WordSuggestions()
    private val recent = RecentEntries().apply { select("test") }

    @Test fun editsInTheMiddleAndMergesDuplicatesWithoutLosingZeroes() {
        listOf("0007", "hello", "007").forEach(recent::remember)
        val draft = SuggestionDraft("007")
        draft.move(-1)
        draft.insert('A')
        draft.insert('0')
        assertEquals("0007", draft.text)
        assertEquals(3, draft.cursor)
        assertTrue(draft.canSave)
        draft.finish(Action.SAVE, recent, words, true)
        assertEquals(listOf("0007", "hello"), recent.matches(""))
        assertEquals("", words.saved())
    }

    @Test fun cancelledOrInvalidEditsLeaveTheOriginalIntact() {
        recent.remember("Monday")
        words.learn("Monday")
        val saved = words.saved()
        val draft = SuggestionDraft("Monday")
        draft.move(-100)
        draft.backspace()
        assertFalse(draft.canSave)
        draft.clear()
        "T9'".forEach(draft::insert)
        assertEquals("T'", draft.text)
        assertFalse(draft.canSave)
        draft.finish(Action.SAVE, recent, words, true)
        draft.backspace()
        "uesday".forEach(draft::insert)
        assertTrue(draft.canSave)
        draft.finish(Action.CANCEL, recent, words, true)
        assertEquals(listOf("Monday"), recent.matches(""))
        assertEquals(saved, words.saved())
    }

    @Test fun deletingPersonalEntryRemovesBothSourcesIncludingAfterReload() {
        words.learn("Helo")
        recent.remember("Helo")
        recent.remember("093")
        SuggestionDraft("helo").finish(Action.DELETE, recent, words, true)
        assertEquals(listOf("093"), recent.matches(""))
        assertEquals("", words.saved())
        assertFalse(WordSuggestions(words.saved()).suggest("he").contains("helo"))
        SuggestionDraft("093").finish(Action.DELETE, recent, words, true)
        assertTrue(recent.matches("").isEmpty())
    }

    @Test fun deletingCommonEntrySuppressesFallbackUntilLearnedAgain() {
        words.learn("Hello")
        SuggestionDraft("HELLO").finish(Action.DELETE, recent, words, true)
        val restored = WordSuggestions(words.saved())
        assertFalse(restored.suggest("hell").contains("hello"))
        restored.learn("hello")
        assertTrue(restored.suggest("hell").contains("hello"))
    }

    @Test fun learnedCorrectionPreservesRankAndClearingRecentsKeepsDictionary() {
        repeat(4) { words.learn("Ellesn") }
        recent.remember("Ellesn")
        val draft = SuggestionDraft("Ellesn")
        draft.move(-1)
        draft.insert('o')
        draft.finish(Action.SAVE, recent, words, true)
        assertEquals(listOf("Elleson"), recent.matches(""))
        assertEquals("elleson\t4", words.saved())
        draft.finish(Action.CLEAR_RECENTS, recent, words, true)
        assertTrue(recent.matches("").isEmpty())
        assertEquals("elleson", WordSuggestions(words.saved()).suggest("el").first())
    }

    @Test fun temporaryWordsStayTemporaryAndLimitsApplyDuringEditing() {
        recent.remember("Mariz")
        val draft = SuggestionDraft("Mariz")
        draft.insert('a')
        draft.finish(Action.SAVE, recent, words, true)
        assertEquals(listOf("Mariza"), recent.matches(""))
        assertEquals("", words.saved())
        val number = SuggestionDraft("0".repeat(15))
        number.insert('1')
        assertFalse(number.canSave)
        val word = SuggestionDraft("t".repeat(40))
        word.insert('h')
        assertFalse(word.canSave)
    }
}
