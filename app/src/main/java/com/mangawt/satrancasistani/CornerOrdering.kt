package com.mangawt.satrancasistani
/**
 * Port of order_corners() from backend/detection/classical_cv.py.
 *
 * The rest of classical_cv.py (_contour_detect, _pattern_detect,
 * _colorfulness_detect, detect_digital_board_border and friends) is the
 * coarse "find the board region in a raw screenshot" logic used only by
 * the digital pipeline's automatic first-pass detection. That's ported as
 * part of chessboard_grid_segmentation.py next (find_board_grid_robust
 * calls into these). This file only carries the one small piece
 * (order_corners) that's a shared dependency used everywhere corners get
 * normalized -- refine_corners endpoint, corner detector output, etc.
 */
object CornerOrdering {

    data class Point(val x: Float, val y: Float)

    /**
     * Direct port of order_corners(corners): sorts 4 arbitrary corner
     * points into [top-left, top-right, bottom-right, bottom-left] order.
     */
    fun orderCorners(corners: List<Point>): List<Point> {
        require(corners.size == 4) { "order_corners expects exactly 4 points" }

        val centerX = corners.map { it.x }.average()
        val centerY = corners.map { it.y }.average()
        val sorted = corners.sortedBy { kotlin.math.atan2((it.y - centerY).toDouble(), (it.x - centerX).toDouble()) }
        val start = sorted.indices.minByOrNull { sorted[it].x + sorted[it].y } ?: 0
        val rotated = (0 until 4).map { sorted[(start + it) % 4] }
        return if (rotated[1].x >= rotated[3].x) rotated
        else listOf(rotated[0], rotated[3], rotated[2], rotated[1])
    }
}
