package app.aural.music

import app.aural.music.lyrics.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parsesSyncedMultiTimestampLrc() {
        val raw = """
            [ar:Test Artist]
            [ti:Neon Echo]
            [00:12.50]First line
            [00:25.00][01:02.30]Chorus line
            [00:40.100]Bridge line
        """.trimIndent()

        assertTrue(LrcParser.isSyncedLrc(raw))
        val lines = LrcParser.parseSynced(raw)
        assertEquals(4, lines.size)
        assertEquals(12_500L, lines[0].timeMs)
        assertEquals("First line", lines[0].text)
        assertEquals(25_000L, lines[1].timeMs)
        assertEquals("Chorus line", lines[1].text)
        assertEquals(40_100L, lines[2].timeMs)
        assertEquals(62_300L, lines[3].timeMs)
        assertEquals("Chorus line", lines[3].text)
    }

    @Test
    fun findsActiveLineWithBinarySearch() {
        val lines = LrcParser.parseSynced(
            """
            [00:05.00]One
            [00:10.00]Two
            [00:20.00]Three
            """.trimIndent()
        )
        assertEquals(-1, LrcParser.findActiveLineIndex(lines, 3_000L))
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 5_000L))
        assertEquals(1, LrcParser.findActiveLineIndex(lines, 19_999L))
        assertEquals(2, LrcParser.findActiveLineIndex(lines, 45_000L))
    }

    @Test
    fun parsesPlainLyricsAndFormatsTimestamp() {
        val plain = "Verse line one\nVerse line two"
        assertFalse(LrcParser.isSyncedLrc(plain))
        val lines = LrcParser.parsePlain(plain)
        assertEquals(2, lines.size)
        assertEquals("[01:05.42]", LrcParser.formatTimestamp(65_420L))
    }
}
