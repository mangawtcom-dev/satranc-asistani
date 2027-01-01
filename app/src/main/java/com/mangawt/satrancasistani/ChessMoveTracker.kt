package com.mangawt.satrancasistani

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.move.Move

/**
 * Reconciles a newly recognized physical-board snapshot with the last accepted
 * position. A frame is accepted only when exactly one legal chess move produces
 * the observed piece placement.
 *
 * The tracker deliberately compares only the placement field from the observed
 * FEN. Castling rights, en-passant state and move counters are maintained by
 * Chesslib from the accepted move history, not guessed from a camera image.
 */
class ChessMoveTracker {

    sealed interface Result {
        data class Started(val fen: String) : Result
        data object NoChange : Result
        data class MoveAccepted(val uci: String, val fen: String, val ply: Int) : Result
        data class Rejected(val reason: String) : Result
    }

    private var board: Board? = null
    private val acceptedMoves = mutableListOf<String>()

    val isStarted: Boolean
        @Synchronized get() = board != null

    val moveHistory: List<String>
        @Synchronized get() = acceptedMoves.toList()

    val currentFen: String?
        @Synchronized get() = board?.getFen()

    @Synchronized
    fun start(initialFen: String): Result {
        return try {
            val candidate = Board()
            candidate.loadFromFen(initialFen.trim())
            val normalizedFen = candidate.getFen()
            val placement = placementOf(normalizedFen)
                ?: return Result.Rejected("Başlangıç konumu geçerli bir FEN değil.")

            if (placement.isBlank()) {
                return Result.Rejected("Başlangıç konumu okunamadı.")
            }

            board = candidate
            acceptedMoves.clear()
            Result.Started(normalizedFen)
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

            val candidatePlacement = placementOf(candidate.getFen())
            if (candidatePlacement == observedPlacement) {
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
    }

    private fun placementOf(fen: String): String? {
        val placement = fen.trim().split(Regex("\\s+")).firstOrNull() ?: return null
        val ranks = placement.split("/")
        if (ranks.size != 8) return null
        return placement
    }
}
