package com.mangawt.satrancasistani

import android.content.Context
import android.graphics.Bitmap
import org.opencv.android.OpenCVLoader
import org.opencv.core.Point

data class PhysicalBoardRecognition(
    val fen: String,
    val squareLabels: Map<String, String>,
    val confidences: Map<String, Double>,
    val warnings: List<String>,
    val lowConfidenceSquares: List<Map<String, Any>>,
    val detectedPieceCount: Int,
    val detectorBoxCount: Int,
    val assignedSquareCount: Int,
    val classifiedSquareCount: Int,
    val mappingOutOfBoardCount: Int,
    val mappingCollisionCount: Int,
    val mappingCenterFallbackCount: Int,
    val geometrySource: String,
    val geometryInlierCount: Int
)

/** On-device physical chessboard detector and piece classifier. */
class PhysicalBoardRecognizer(context: Context) {
    private val runner = ModelRunner(context.applicationContext)
    private val openCvReady by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        OpenCVLoader.initLocal()
    }

    private fun requireOpenCv() {
        check(openCvReady) { "OpenCV yerel kütüphanesi başlatılamadı." }
    }

    fun detectPieces(bitmap: Bitmap): List<BoardMapper.Piece> {
        requireOpenCv()
        return runner.detectPiecesPhysical(bitmap)
    }

    fun inferStartingPositionBoard(
        bitmap: Bitmap,
        pieces: List<BoardMapper.Piece>
    ): StartingPositionGridEstimator.Estimate? {
        requireOpenCv()
        return StartingPositionGridEstimator.infer(pieces, bitmap.width, bitmap.height)
    }

    fun detectCorners(bitmap: Bitmap): List<Point>? {
        requireOpenCv()
        return try {
            runner.detectCornersPhysical(bitmap).corners?.map {
                Point(it[0], it[1])
            }
        } catch (_: Exception) {
            null
        }
    }

    fun recognize(
        bitmap: Bitmap,
        imageCorners: List<Point>,
        whiteAtBottom: Boolean,
        sideToMove: String = "w",
        initialDetections: List<BoardMapper.Piece>? = null,
        geometrySource: String = "corner-model",
        geometryInlierCount: Int = 0
    ): PhysicalBoardRecognition {
        requireOpenCv()
        require(imageCorners.size == 4) { "Dört tahta köşesi gerekli." }
        require(sideToMove == "w" || sideToMove == "b")

        val workingBitmap = runner.downscaleBitmapIfNeeded(bitmap, maxDim = 1100)
        try {
            val scaleX = workingBitmap.width.toDouble() / bitmap.width
            val scaleY = workingBitmap.height.toDouble() / bitmap.height
            val orderedCorners = CornerOrdering.orderCorners(
                imageCorners.map { point ->
                    CornerOrdering.Point(
                        (point.x * scaleX).toFloat(),
                        (point.y * scaleY).toFloat()
                    )
                }
            )
            val grid = runner.refineCorners(orderedCorners)
            val scaledDetections = initialDetections?.map { piece ->
                BoardMapper.Piece(
                    centerX = piece.centerX * scaleX,
                    centerY = piece.centerY * scaleY,
                    confidence = piece.confidence,
                    bbox = doubleArrayOf(
                        piece.bbox[0] * scaleX, piece.bbox[1] * scaleY,
                        piece.bbox[2] * scaleX, piece.bbox[3] * scaleY
                    )
                )
            }
            val raw = runner.classifyBoardPhysical(
                workingBitmap,
                grid,
                initialDetections = scaledDetections
            )

            val labels = if (whiteAtBottom) raw.squareLabels else raw.squareLabels.mapKeys {
                mirrorSquare(it.key)
            }
            val confidences = if (whiteAtBottom) raw.confidences else raw.confidences.mapKeys {
                mirrorSquare(it.key)
            }
            val lowConfidence = if (whiteAtBottom) raw.lowConfidenceSquares else {
                raw.lowConfidenceSquares.map { item ->
                    val square = item["square"]?.toString()
                    if (square == null) item else item + ("square" to mirrorSquare(square))
                }
            }

            val indexedLabels = labels.mapNotNull { (square, label) ->
                val index = squareToIndex(square) ?: return@mapNotNull null
                index to label
            }.toMap()
            val (fen, warnings) = ChessFen.labelsToFen(indexedLabels, sideToMove)

            return PhysicalBoardRecognition(
                fen = fen,
                squareLabels = labels,
                confidences = confidences,
                warnings = warnings,
                lowConfidenceSquares = lowConfidence,
                detectedPieceCount = labels.values.count { it != "Empty" },
                detectorBoxCount = raw.detectorBoxCount,
                assignedSquareCount = raw.assignedSquareCount,
                classifiedSquareCount = raw.classifiedSquareCount,
                mappingOutOfBoardCount = raw.mappingOutOfBoardCount,
                mappingCollisionCount = raw.mappingCollisionCount,
                mappingCenterFallbackCount = raw.mappingCenterFallbackCount,
                geometrySource = geometrySource,
                geometryInlierCount = geometryInlierCount
            )
        } finally {
            if (workingBitmap !== bitmap && !workingBitmap.isRecycled) workingBitmap.recycle()
        }
    }

    private fun squareToIndex(square: String): Int? {
        if (square.length != 2) return null
        val file = square[0] - 'a'
        val rank = square[1].digitToIntOrNull()?.minus(1) ?: return null
        if (file !in 0..7 || rank !in 0..7) return null
        return rank * 8 + file
    }

    private fun mirrorSquare(square: String): String {
        if (square.length != 2) return square
        val file = square[0] - 'a'
        val rank = square[1].digitToIntOrNull() ?: return square
        if (file !in 0..7 || rank !in 1..8) return square
        return String(charArrayOf(('a'.code + (7 - file)).toChar(), ('0'.code + (9 - rank)).toChar()))
    }
}
