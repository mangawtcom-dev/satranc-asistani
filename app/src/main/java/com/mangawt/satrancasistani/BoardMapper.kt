package com.mangawt.satrancasistani
import org.opencv.calib3d.Calib3d
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import kotlin.math.max

/**
 * Direct Kotlin port of backend/detection/board_mapper.py.
 *
 * Board coordinate convention (matches python-chess, kept identical here):
 *  - Row 0 = rank 8 (top of board as seen from white's side)
 *  - Col 0 = file a (left side)
 *  - square index = rank * 8 + file  (0=a1 ... 63=h8), matching ChessFen.kt
 *
 * Orientation note: the homography assumes 4 corners ordered
 * [TL, TR, BR, BL] as returned by the corner detector -- "TL" means
 * top-left in the IMAGE, which may not be a8 depending on board
 * orientation. Orientation correction is a frontend "Flip board" concern,
 * not handled here, matching the Python module.
 */
object BoardMapper {

    data class Piece(
        val centerX: Double,
        val centerY: Double,
        val confidence: Double,
        val bbox: DoubleArray, // [xmin, ymin, xmax, ymax]
        val extra: Map<String, Any> = emptyMap() // passthrough fields, e.g. classifier label
    )

    data class SquareAssignment(
        val piece: Piece,
        val boardX: Double,
        val boardY: Double,
        val squareIndex: Int,
        val squareName: String
    )

    /**
     * Direct port of compute_homography(corners_np).
     * corners: [TL, TR, BR, BL] in raw image coordinates.
     * Returns the 3x3 homography Mat (raw image -> 8x8 board space),
     * or null if OpenCV couldn't solve it (mirrors cv2.findHomography
     * returning None for degenerate input).
     */
    fun computeHomography(corners: List<CornerOrdering.Point>): Mat? {
        require(corners.size == 4) { "computeHomography expects exactly 4 corners [TL,TR,BR,BL]" }

        val src = MatOfPoint2f(
            Point(corners[0].x.toDouble(), corners[0].y.toDouble()),
            Point(corners[1].x.toDouble(), corners[1].y.toDouble()),
            Point(corners[2].x.toDouble(), corners[2].y.toDouble()),
            Point(corners[3].x.toDouble(), corners[3].y.toDouble())
        )
        // Destination corners in 8x8 board space -- Option B: map directly
        // to 8x8 space so floor(x)/floor(y) give file/rank with no extra
        // division step (same reasoning as the Python docstring).
        val dst = MatOfPoint2f(
            Point(0.0, 0.0), // TL
            Point(8.0, 0.0), // TR
            Point(8.0, 8.0), // BR
            Point(0.0, 8.0)  // BL
        )

        return try {
            Calib3d.findHomography(src, dst)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Direct port of transform_point(H, px, py).
     */
    fun transformPoint(homography: Mat, px: Double, py: Double): Pair<Double, Double> {
        val src = MatOfPoint2f(Point(px, py))
        val dst = MatOfPoint2f()
        org.opencv.core.Core.perspectiveTransform(src, dst, homography)
        val p = dst.toArray()[0]
        return Pair(p.x, p.y)
    }

    /**
     * Direct port of center_to_square(bx, by).
     * Clamps to [0,7] for floating point edge cases exactly on the boundary.
     */
    fun centerToSquare(bx: Double, by: Double): Triple<Int, Int, Int> {
        val col = bx.toInt().coerceIn(0, 7) // file a-h = col 0-7
        val row = by.toInt().coerceIn(0, 7) // rank 8-1 = row 0-7

        val rank = 7 - row // row 0 = rank 8 -> rank_idx 7
        val squareIdx = rank * 8 + col // matches ChessFen's 0=a1..63=h8 convention
        return Triple(squareIdx, row, col)
    }

    private fun squareName(squareIdx: Int): String {
        val file = squareIdx % 8
        val rank = squareIdx / 8
        val fileChar = ('a' + file)
        return "$fileChar${rank + 1}"
    }

    data class AssignmentResult(
        val assignments: Map<Int, SquareAssignment>,
        val outOfBoardCount: Int,
        val collisionCount: Int,
        val centerFallbackCount: Int
    )

    /**
     * A chess piece belongs to the square under its base, not the visual
     * center of its full body. Tall pieces have bounding boxes whose center
     * can sit one or more squares away from the square they physically stand on.
     * Use a point just above the bottom edge to avoid shadow pixels.
     */
    fun contactPoint(piece: Piece): Pair<Double, Double> {
        val boxHeight = (piece.bbox[3] - piece.bbox[1]).coerceAtLeast(1.0)
        val inset = max(1.0, boxHeight * 0.04)
        return Pair(piece.centerX, piece.bbox[3] - inset)
    }

    private fun isInsideBoard(point: Pair<Double, Double>): Boolean =
        point.first >= 0.0 && point.first < 8.0 &&
            point.second >= 0.0 && point.second < 8.0

    /**
     * Maps the base/contact point of each detected piece into the board.
     * If the base point is just outside the detected quadrilateral (e.g. a
     * detector box includes a few shadow pixels), the box center is tried as
     * a fallback. Collisions and out-of-board detections are reported instead
     * of being silently discarded.
     */
    fun assignPiecesToSquaresDetailed(
        pieces: List<Piece>,
        corners: List<CornerOrdering.Point>?
    ): AssignmentResult {
        if (pieces.isEmpty() || corners == null) {
            return AssignmentResult(emptyMap(), outOfBoardCount = pieces.size, collisionCount = 0, centerFallbackCount = 0)
        }

        val homography = computeHomography(corners)
            ?: return AssignmentResult(emptyMap(), outOfBoardCount = pieces.size, collisionCount = 0, centerFallbackCount = 0)

        val candidates = mutableListOf<Pair<Int, SquareAssignment>>()
        var outOfBoardCount = 0
        var centerFallbackCount = 0

        try {
            for (piece in pieces) {
                val contact = contactPoint(piece)
                var mapped = transformPoint(homography, contact.first, contact.second)

                if (!isInsideBoard(mapped)) {
                    val center = transformPoint(homography, piece.centerX, piece.centerY)
                    if (isInsideBoard(center)) {
                        mapped = center
                        centerFallbackCount++
                    } else {
                        outOfBoardCount++
                        continue
                    }
                }

                val (sqIdx, _, _) = centerToSquare(mapped.first, mapped.second)
                candidates.add(
                    sqIdx to SquareAssignment(
                        piece = piece,
                        boardX = mapped.first,
                        boardY = mapped.second,
                        squareIndex = sqIdx,
                        squareName = squareName(sqIdx)
                    )
                )
            }
        } finally {
            homography.release()
        }

        // If multiple boxes map to one square, retain the strongest detection
        // and expose the number of collisions in the UI for diagnosis.
        val squareAssignments = mutableMapOf<Int, SquareAssignment>()
        for ((sqIdx, assignment) in candidates) {
            val existing = squareAssignments[sqIdx]
            if (existing == null || assignment.piece.confidence > existing.piece.confidence) {
                squareAssignments[sqIdx] = assignment
            }
        }

        val collisions = (candidates.size - squareAssignments.size).coerceAtLeast(0)
        return AssignmentResult(
            assignments = squareAssignments,
            outOfBoardCount = outOfBoardCount,
            collisionCount = collisions,
            centerFallbackCount = centerFallbackCount
        )
    }

    /** Backward-compatible convenience API. */
    fun assignPiecesToSquares(
        pieces: List<Piece>,
        corners: List<CornerOrdering.Point>?
    ): Map<Int, SquareAssignment> = assignPiecesToSquaresDetailed(pieces, corners).assignments

}
