package com.mangawt.satrancasistani

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StockfishUciParserTest {

    @Test
    fun parsesBestMoveAndPonder() {
        val parsed = StockfishUciParser.parseBestMove("bestmove e2e4 ponder e7e5")
        assertEquals("e2e4", parsed.first)
        assertEquals("e7e5", parsed.second)
    }

    @Test
    fun parsesCentipawnMultiPvInfo() {
        val parsed = StockfishUciParser.parseInfo(
            "info depth 18 seldepth 24 multipv 2 score cp -34 nodes 1000 pv d2d4 d7d5"
        )!!

        assertEquals(2, parsed.multiPv)
        assertEquals(18, parsed.depth)
        assertEquals(-34, parsed.scoreCentipawns)
        assertNull(parsed.scoreMate)
        assertEquals(listOf("d2d4", "d7d5"), parsed.moves)
    }

    @Test
    fun parsesMateScore() {
        val parsed = StockfishUciParser.parseInfo(
            "info depth 20 multipv 1 score mate 3 nodes 100 pv f7f8q"
        )!!

        assertEquals(1, parsed.multiPv)
        assertEquals(3, parsed.scoreMate)
        assertTrue(parsed.moves.contains("f7f8q"))
    }

    @Test
    fun ignoresIncompleteInfoLine() {
        assertNull(StockfishUciParser.parseInfo("info depth 10 nodes 500"))
    }
}
