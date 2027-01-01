package com.mangawt.satrancasistani

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.move.Move

/**
 * Reconciles a recognized physical-board snapshot with the last accepted
 * position. A snapshot is accepted only when exactly one legal move produces
 * the observed piece placement.
 *
 * Game rights are preserved from the accepted move history. A photo of an
 * arbitrary mid-game position cannot prove that castling or en-passant rights
 * still exist, so those rights are disabled conservatively at initialization.
 */
class ChessMoveTracker {

    sealed interface Result {
        data class Started(val fen: String, val historyComplete: Boolean) : Result
        data object NoChange : Result
        data class MoveAccepted(val uci: String, val fen: String, val ply: Int) : Result
        data class Rejected(val reason: String) : Result
    }

    private var board: Board? = null
    private val acceptedMoves = mutableListOf<String>()
    private var completeHistory = false

    val isStarted: Boolean
        @Synchronized get() = board != null

    val historyComplete: Boolean
        @Synchronized get() = completeHistory

    val moveHistory: List<String>
        @Synchronized get() = acceptedMoves.toList()

    val currentFen: String?
        @Synchronized get() = board?.getFen()

    @Synchronized
    fun start(initialFen: String): Result {
        return try {
            val fields = initialFen.trim().split(Regex("\\s+"))
            val placement = fields.firstOrNull()
                ?: return Result.Rejected("Başlangıç konumu geçerli bir FEN değil.")
            if (placementOf(initialFen) == null) {
                return Result.Rejected("Başlangıç konumu geçerli bir FEN değil.")
            }

            val sideToMove = fields.getOrNull(1)?.takeIf { it == "w" || it == "b" } ?: "w"
            // A photo proves placement, not move history. Only an untouched
            // standard start position with White to move has known castling rights.
            completeHistory = placement == STARTING_PLACEMENT && sideToMove == "w"
            val safeFen = if (completeHistory) {
                "$placement w KQkq - 0 1"
            } else {
                "$placement $sideToMove - - 0 1"
            }

            val candidate = Board()
            candidate.loadFromFen(safeFen)
            val normalizedFen = candidate.getFen()
            board = candidate
            acceptedMoves.clear()
            Result.Started(normalizedFen, completeHistory)
        } catch (error: Exception) {
            Result.Rejected("Başlangıç konumu doğrulanamadı: ${error.message ?: "geçersiz FEN"}")
        }
    }

    /**
     * Accepts a snapshot when it is exactly one legal move after the last
     * accepted snapshot. No state is changed for unchanged, ambiguous or
     * illegal observations.
     */
    @Synchronized
    fun observe(observedFen: String): Result {
        val current = board
            ?: return Result.Rejected("Önce bir başlangıç konumu tanımlanmalı.")

        val observedPlacement = placementOf(observedFen)
            ?: return Result.Rejected("Yeni tahta görüntüsünden geçerli bir konum üretilemedi.")

        val currentPlacement = placementOf(current.getFen())
            ?: return Result.Rejected("Takip edilen konum okunamadı.")

        if (observedPlacement == currentPlacement) return Result.NoChange

        val matchingMoves = mutableListOf<Move>()
        for (move in current.legalMoves()) {
            val candidate = Board()
            candidate.loadFromFen(current.getFen())
            if (!candidate.doMove(move, true)) continue

            if (placementOf(candidate.getFen()) == observedPlacement) {
                matchingMoves += move
            }
        }

        return when (matchingMoves.size) {
            0 -> Result.Rejected(
                "Görüntülenen değişiklik tek bir yasal hamleyle açıklanamıyor. Konum değiştirilmedi."
            )
            1 -> {
                val move = matchingMoves.single()
                if (!current.doMove(move, true)) {
                    Result.Rejected("Hamle doğrulandı ancak oyun durumuna uygulanamadı.")
                } else {
                    val uci = move.toString()
                    acceptedMoves += uci
                    Result.MoveAccepted(uci, current.getFen(), acceptedMoves.size)
                }
            }
            else -> Result.Rejected(
                "Görüntü birden fazla yasal hamleyle eşleşiyor. Yanlış hamle kaydetmemek için bekletildi."
            )
        }
    }

    @Synchronized
    fun reset() {
        board = null
        acceptedMoves.clear()
        completeHistory = false
    }

    private fun placementOf(fen: String): String? {
        val placement = fen.trim().split(Regex("\\s+")).firstOrNull() ?: return null
        val ranks = placement.split("/")
        if (ranks.size != 8) return null
        return placement
    }

    private companion object {
        const val STARTING_PLACEMENT = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR"
    }
}
