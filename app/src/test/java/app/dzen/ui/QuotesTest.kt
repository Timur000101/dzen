package app.dzen.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuotesTest {
    @Test
    fun `every word has its moment in the recording`() {
        Quotes.all.forEach { q ->
            assertEquals(q.text, q.words.size, q.starts.size)
            assertTrue(q.text, q.starts.toList().zipWithNext().all { (a, b) -> a < b })
        }
    }

    @Test
    fun `every quote has its own recording`() {
        assertEquals(Quotes.all.size, Quotes.all.map { it.voice }.toSet().size)
    }
}
