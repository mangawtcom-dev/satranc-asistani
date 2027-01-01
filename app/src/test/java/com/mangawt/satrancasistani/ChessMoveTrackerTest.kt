package com.mangawt.satrancasistani

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessMoveTrackerTest {

    private val startFen =
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

    @Test
    fun acceptsOneLegalMoveAndUpdatesTurnAndHistory() {
        val tracker = ChessMoveTracker()
        assertTrue(tracker.start(startFen) is ChessMoveTracker.Result.Started)

        val result = tracker.observe(
            "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1"
        )

        assertTrue(result is ChessMoveTracker.Result.MoveAccepted)
        assertEquals(listOf("e2e4"), tracker.moveHistory)
        assertTrue(tracker.currentFen.orEmpty().contains(" b "))
    }

    @Test
    fun canFollowSeveralMovesWithoutLosingCastlingHistory() {
        val tracker = ChessMoveTracker()
        tracker.start(startFen)

        val afterE4 = tracker.observe(
            "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1"
        )
        val afterE5 = tracker.observe(
            "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2"
        )

        assertTrue(afterE4 is ChessMoveTracker.Result.MoveAccepted)
        assertTrue(afterE5 is ChessMoveTracker.Result.MoveAccepted)
        assertEquals(listOf("e2e4", "e7e5"), tracker.moveHistory)
    }

    @Test
    fun rejectsAnIllegalSnapshotWithoutChangingTheAcceptedPosition() {
        val tracker = ChessMoveTracker()
        tracker.start(startFen)
        val before = tracker.currentFen

        val result = tracker.observe(
            "rnbqkbnr/pppppppp/8/4P3/8/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1"
        )

        assertTrue(result is ChessMoveTracker.Result.Rejected)
        assertEquals(before, tracker.currentFen)
        assertTrue(tracker.moveHistory.isEmpty())
    }

    @Test
    fun unchangedSnapshotDoesNotCreateAMove() {
        val tracker = ChessMoveTracker()
        tracker.start(startFen)

        val result = tracker.observe(startFen)

        assertEquals(ChessMoveTracker.Result.NoChange, result)
        assertTrue(tracker.moveHistory.isEmpty())
    }

    @Test
    fun resetClearsTheTrackedGame() {
        val tracker = ChessMoveTracker()
        tracker.start(startFen)
        tracker.reset()

        assertFalse(tracker.isStarted)
        assertTrue(tracker.moveHistory.isEmpty())
        assertEquals(null, tracker.currentFen)
    }
}
