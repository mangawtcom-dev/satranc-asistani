package com.mangawt.satrancasistani

import org.opencv.calib3d.Calib3d
import org.opencv.core.Core
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Estimates the complete 8x8 board from the 4x8 occupied lattice in a standard
 * starting position. It uses piece-base points, not the board border detector.
 * This estimator must not be used on arbitrary mid-game positions.
 */
object StartingPositionGridEstimator {
    data class Estimate(
        val corners: List<CornerOrdering.Point>,
        val inlierCount: Int,
        val inputPieceCount: Int,
        val meanGridError: Double
    )

    private data class Cluster1D(
        val centers: List<Double>,
        val labels: IntArray
    )

    private data class Candidate(val estimate: Estimate, val score: Double)

    private val startingRanks = listOf(0.5, 1.5, 6.5, 7.5)

    fun infer(
        pieces: List<BoardMapper.Piece>,
        imageWidth: Int,
        imageHeight: Int
    ): Estimate? {
        if (pieces.size < 22 || imageWidth <= 0 || imageHeight <= 0) return null

        val points = pieces.map { BoardMapper.contactPoint(it) }
        val meanX = points.map { it.first }.average()
        val meanY = points.map { it.second }.average()
        var xx = 0.0
        var yy = 0.0
        var xy = 0.0
        points.forEach { (x, y) ->
            val dx = x - meanX
            val dy = y - meanY
            xx += dx * dx
            yy += dy * dy
            xy += dx * dy
        }
        if (xx + yy < 1.0) return null

        val angle = 0.5 * atan2(2.0 * xy, xx - yy)
        val axisA = Pair(cos(angle), sin(angle))
        val axisB = Pair(-sin(angle), cos(angle))
        val candidates = mutableListOf<Candidate>()

        // Try both possible assignments of principal axes to files and ranks.
        listOf(axisA to axisB, axisB to axisA).forEach { (fileAxis, rankAxis) ->
            val fileProjection = points.map { it.first * fileAxis.first + it.second * fileAxis.second }
            val rankProjection = points.map { it.first * rankAxis.first + it.second * rankAxis.second }
            val fileClusters = cluster1D(fileProjection, 8) ?: return@forEach
            val rankClusters = cluster1D(rankProjection, 4) ?: return@forEach

            val fileCounts = IntArray(8)
            val rankCounts = IntArray(4)
            fileClusters.labels.forEach { fileCounts[it]++ }
            rankClusters.labels.forEach { rankCounts[it]++ }
            if (fileCounts.any { it < 2 } || rankCounts.any { it < 4 }) return@forEach

            val rowGaps = rankClusters.centers.zipWithNext { a, b -> b - a }
            if (rowGaps.any { it <= 0.0 }) return@forEach
            val outerGapMean = (rowGaps[0] + rowGaps[2]) / 2.0
            if (outerGapMean <= 0.0) return@forEach
            val rankGapRatio = rowGaps[1] / outerGapMean
            // Starting rows have board-coordinate spacing 1, 5, 1.
            if (rankGapRatio !in 2.4..8.5) return@forEach

            val colGaps = fileClusters.centers.zipWithNext { a, b -> b - a }
            val meanColGap = colGaps.average()
            if (meanColGap <= 0.0) return@forEach
            val colCv = sqrt(colGaps.map { (it - meanColGap) * (it - meanColGap) }.average()) / meanColGap

            val srcPoints = ArrayList<Point>(points.size)
            val dstPoints = ArrayList<Point>(points.size)
            points.indices.forEach { i ->
                srcPoints += Point(points[i].first, points[i].second)
                dstPoints += Point(fileClusters.labels[i] + 0.5, startingRanks[rankClusters.labels[i]])
            }

            val src = MatOfPoint2f(*srcPoints.toTypedArray())
            val dst = MatOfPoint2f(*dstPoints.toTypedArray())
            var homography: org.opencv.core.Mat? = null
            var inverse: org.opencv.core.Mat? = null
            val boardCorners = MatOfPoint2f(
                Point(0.0, 0.0), Point(8.0, 0.0),
                Point(8.0, 8.0), Point(0.0, 8.0)
            )
            val imageCorners = MatOfPoint2f()
            try {
                homography = Calib3d.findHomography(src, dst, Calib3d.RANSAC, 0.42)
                if (homography.empty()) return@forEach

                val transformed = MatOfPoint2f()
                try {
                    Core.perspectiveTransform(src, transformed, homography)
                    val mapped = transformed.toArray()
                    val expected = dst.toArray()
                    val errors = mapped.indices.map { i ->
                        val dx = mapped[i].x - expected[i].x
                        val dy = mapped[i].y - expected[i].y
                        sqrt(dx * dx + dy * dy)
                    }
                    val inliers = errors.count { it <= 0.42 }
                    if (inliers < max(18, (points.size * 0.65).toInt())) return@forEach

                    val meanError = errors.filter { it <= 0.42 }.average()
                    inverse = homography.inv()
                    Core.perspectiveTransform(boardCorners, imageCorners, inverse)
                    val rawCorners = imageCorners.toArray()
                    if (rawCorners.size != 4) return@forEach

                    val ordered = CornerOrdering.orderCorners(rawCorners.map {
                        CornerOrdering.Point(it.x.toFloat(), it.y.toFloat())
                    })
                    val area = polygonArea(ordered)
                    val imageArea = imageWidth.toDouble() * imageHeight.toDouble()
                    if (area < imageArea * 0.08) return@forEach
                    if (ordered.any {
                        it.x < -imageWidth * 0.25 || it.x > imageWidth * 1.25 ||
                            it.y < -imageHeight * 0.25 || it.y > imageHeight * 1.25
                    }) return@forEach

                    val estimate = Estimate(
                        corners = ordered,
                        inlierCount = inliers,
                        inputPieceCount = points.size,
                        meanGridError = meanError
                    )
                    val score = meanError + colCv * 0.12 + abs(ln(rankGapRatio / 5.0)) * 0.08
                    candidates += Candidate(estimate, score)
                } finally {
                    transformed.release()
                }
            } catch (_: Exception) {
                // If this axis assignment is degenerate, try the other one.
            } finally {
                src.release()
                dst.release()
                homography?.release()
                inverse?.release()
                boardCorners.release()
                imageCorners.release()
            }
        }

        return candidates.minByOrNull { it.score }?.estimate
    }

    private fun cluster1D(values: List<Double>, k: Int): Cluster1D? {
        if (values.size < k * 2) return null
        val sorted = values.sorted()
        var centers = (0 until k).map { i ->
            sorted[(((i + 0.5) * sorted.size / k).toInt()).coerceIn(0, sorted.lastIndex)]
        }.toMutableList()
        var labels = IntArray(values.size)

        repeat(40) {
            values.forEachIndexed { index, value ->
                labels[index] = centers.indices.minByOrNull { abs(value - centers[it]) } ?: 0
            }
            val sums = DoubleArray(k)
            val counts = IntArray(k)
            values.indices.forEach { i ->
                sums[labels[i]] += values[i]
                counts[labels[i]]++
            }
            if (counts.any { it == 0 }) return null
            val updated = centers.indices.map { sums[it] / counts[it] }
            val movement = centers.indices.maxOf { abs(updated[it] - centers[it]) }
            centers = updated.toMutableList()
            if (movement < 1e-4) return@repeat
        }

        val order = centers.indices.sortedBy { centers[it] }
        val remap = IntArray(k)
        order.forEachIndexed { newIndex, oldIndex -> remap[oldIndex] = newIndex }
        labels = IntArray(labels.size) { remap[labels[it]] }
        centers = order.map { centers[it] }.toMutableList()
        return Cluster1D(centers, labels)
    }

    private fun polygonArea(corners: List<CornerOrdering.Point>): Double {
        var area = 0.0
        for (i in corners.indices) {
            val a = corners[i]
            val b = corners[(i + 1) % corners.size]
            area += a.x.toDouble() * b.y - b.x.toDouble() * a.y
        }
        return abs(area) / 2.0
    }
}
