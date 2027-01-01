package com.mangawt.satrancasistani

/**
 * Internal chess position model. The UI does not need to render this board.
 * Coordinates use file 0..7 (a..h) and rank 1..8.
 */
enum class PieceColor { WHITE, BLACK }
enum class PieceType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }

data class ChessPiece(val color: PieceColor, val type: PieceType)

data class BoardSquare(val file: Int, val rank: Int) {
    init {
        require(file in 0..7 && rank in 1..8)
    }

    fun algebraic(): String = "${('a'.code + file).toChar()}$rank"
}

data class PieceObservation(
    val centerX: Float,
    val centerY: Float,
    val color: PieceColor,
    val type: PieceType,
    val confidence: Float
) {
    init {
        require(centerX in 0f..1f && centerY in 0f..1f)
        require(confidence in 0f..1f)
    }
}

data class ChessPosition(
    private val pieces: Map<BoardSquare, ChessPiece>,
    val sideToMove: PieceColor = PieceColor.WHITE
) {
    fun pieceAt(square: BoardSquare): ChessPiece? = pieces[square]
    fun allPieces(): Map<BoardSquare, ChessPiece> = pieces.toMap()

    /** FEN placement + active color. Other FEN fields need move-history information. */
    fun toFenPrefix(): String {
        val rows = (8 downTo 1).map { rank ->
            val cells = (0..7).map { file -> pieces[BoardSquare(file, rank)] }
            val result = StringBuilder()
            var empty = 0
            for (piece in cells) {
                if (piece == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        result.append(empty)
                        empty = 0
                    }
                    val symbol = when (piece.type) {
                        PieceType.KING -> 'k'
                        PieceType.QUEEN -> 'q'
                        PieceType.ROOK -> 'r'
                        PieceType.BISHOP -> 'b'
                        PieceType.KNIGHT -> 'n'
                        PieceType.PAWN -> 'p'
                    }
                    result.append(if (piece.color == PieceColor.WHITE) symbol.uppercaseChar() else symbol)
                }
            }
            if (empty > 0) result.append(empty)
            result.toString()
        }
        return rows.joinToString("/") + if (sideToMove == PieceColor.WHITE) " w" else " b"
    }

    companion object {
        fun fromObservations(observations: List<PieceObservation>, whiteAtBottom: Boolean): ChessPosition {
            val mapped = LinkedHashMap<BoardSquare, ChessPiece>()
            for (observation in observations) {
                // Observation coordinates are normalized in the rectified board image.
                val columnFromLeft = (observation.centerX * 8f).toInt().coerceIn(0, 7)
                val rowFromTop = (observation.centerY * 8f).toInt().coerceIn(0, 7)
                // A black-bottom view is rotated 180 degrees: both axes must be reversed.
                val file = if (whiteAtBottom) columnFromLeft else 7 - columnFromLeft
                val rank = if (whiteAtBottom) 8 - rowFromTop else rowFromTop + 1
                mapped[BoardSquare(file, rank)] = ChessPiece(observation.color, observation.type)
            }
            return ChessPosition(mapped)
        }
    }
}

/**
 * Model adapter contract. A trained chess-piece detector will implement this interface.
 * Returning null means the frame is too unclear to trust; callers must not guess.
 */
fun interface ChessPieceRecognizer {
    fun recognize(rectifiedBoardImage: ByteArray): List<PieceObservation>?
}
