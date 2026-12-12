package za.co.pcremote.controller

import org.junit.Assert.assertEquals
import org.junit.Test
import za.co.pcremote.controller.keyboard.PasteQueue

class PasteQueueTest {
    @Test fun keepsSelectionOrderAcrossFields() {
        var q = emptyList<String>()
        for (value in listOf("second", "first", "third")) q = PasteQueue.toggle(q, value)
        assertEquals(listOf("second","first","third"),q)
        assertEquals(q,PasteQueue.advance(q,false))
        assertEquals(listOf("first","third"),PasteQueue.advance(q,true))
        assertEquals(listOf("second","third"),PasteQueue.toggle(q,"first"))
        assertEquals(emptyList<String>(),PasteQueue.advance(emptyList(),true))
    }
}
