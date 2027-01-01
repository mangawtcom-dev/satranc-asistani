package com.mangawt.satrancasistani

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChessPositionTest {
    @Test
    fun mapsWhiteBottomViewToStandardSquares() {
        val observations = listOf(
            PieceObservation(0.01f, 0.01f, PieceColor.WHITE, PieceType.KING, 0.99f),
            PieceObservation(0.99f, 0.99f, PieceColor.BLACK, PieceType.KING, 0.99f)
        )

        val position = ChessPosition.fromObservations(observations, whiteAtBottom = true)

        assertEquals(ChessPiece(PieceColor.WHITE, PieceType.KING), position.pieceAt(BoardSquare(0, 8)))
        assertEquals(ChessPiece(PieceColor.BLACK, PieceType.KING), position.pieceAt(BoardSquare(7, 1)))
    }

    @Test
    fun rotatesBothAxesForBlackBottomView() {
        val observations = listOf(
            PieceObservation(0.01f, 0.01f, PieceColor.BLACK, PieceType.KING, 0.99f),
            PieceObservation(0.99f, 0.99f, PieceColor.WHITE, PieceType.KING, 0.99f)
        )

        val position = ChessPosition.fromObservations(observations, whiteAtBottom = false)

        assertEquals(ChessPiece(PieceColor.BLACK, PieceType.KING), position.pieceAt(BoardSquare(7, 1)))
        assertEquals(ChessPiece(PieceColor.WHITE, PieceType.KING), position.pieceAt(BoardSquare(0, 8)))
    }

    @Test
    fun producesCorrectInitialPositionFenPrefix() {
        val pieces = LinkedHashMap<BoardSquare, ChessPiece>()
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (file in 0..7) {
            pieces[BoardSquare(file, 1)] = ChessPiece(PieceColor.WHITE, backRank[file])
            pieces[BoardSquare(file, 2)] = ChessPiece(PieceColor.WHITE, PieceType.PAWN)
            pieces[BoardSquare(file, 7)] = ChessPiece(PieceColor.BLACK, PieceType.PAWN)
            pieces[BoardSquare(file, 8)] = ChessPiece(PieceColor.BLACK, backRank[file])
        }

        val position = ChessPosition(pieces)

        assertEquals(
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w",
            position.toFenPrefix()
        )
    }

    @Test
    fun emptySquareReturnsNull() {
        val position = ChessPosition(emptyMap())
        assertNull(position.pieceAt(BoardSquare(4, 4)))
    }
}
