package com.mangawt.satrancasistani

import android.graphics.Bitmap
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Shared board-corner detection for live camera frames and high-resolution still photos.
 * This remains a classical-CV heuristic; a photo capture does not guarantee detection.
 */
object BoardCornerDetector {
    private const val MAX_PHOTO_DIMENSION = 1280

    fun detect(bitmap: Bitmap): List<Point>? {
        if (bitmap.isRecycled || !OpenCVLoader.initLocal()) return null

        val scale = minOf(
            1.0,
            MAX_PHOTO_DIMENSION.toDouble() / maxOf(bitmap.width, bitmap.height)
        )
        val inputBitmap = if (scale < 1.0) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap

        val rgba = Mat()
        val gray = Mat()
        return try {
            Utils.bitmapToMat(inputBitmap, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            val corners = detect(gray) ?: return null
            if (scale < 1.0) corners.map { Point(it.x / scale, it.y / scale) } else corners
        } catch (_: Exception) {
            null
        } finally {
            rgba.release()
            gray.release()
            if (inputBitmap !== bitmap && !inputBitmap.isRecycled) inputBitmap.recycle()
        }
    }

    fun detect(gray: Mat): List<Point>? {
        if (gray.empty()) return null

        val blurred = Mat()
        val edges = Mat()
        val adaptive = Mat()
        val hierarchy = Mat()
        val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(11.0, 11.0))

        try {
            Imgproc.GaussianBlur(gray, blurred, Size(5.0, 5.0), 0.0)
            Imgproc.Canny(blurred, edges, 35.0, 125.0)
            Imgproc.morphologyEx(edges, edges, Imgproc.MORPH_CLOSE, kernel)
            Imgproc.adaptiveThreshold(
                blurred, adaptive, 255.0,
                Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
                Imgproc.THRESH_BINARY, 31, 7.0
            )
            Imgproc.morphologyEx(adaptive, adaptive, Imgproc.MORPH_CLOSE, kernel)

            val frameArea = gray.rows().toDouble() * gray.cols().toDouble()
            var best: List<Point>? = null
            var bestScore = 0.0

            for (mask in listOf(edges, adaptive)) {
                val contours = ArrayList<MatOfPoint>()
                try {
                    Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
                    for (contour in contours) {
                        val area = abs(Imgproc.contourArea(contour))
                        if (area < frameArea * 0.035) continue

                        val curve = MatOfPoint2f(*contour.toArray())
                        val approx = MatOfPoint2f()
                        var polygon: MatOfPoint? = null
                        try {
                            val perimeter = Imgproc.arcLength(curve, true)
                            Imgproc.approxPolyDP(curve, approx, perimeter * 0.018, true)
                            val points = approx.toArray()
                            if (points.size == 4) {
                                polygon = MatOfPoint(*points)
                                if (Imgproc.isContourConvex(polygon)) {
                                    val rect = Imgproc.boundingRect(polygon)
                                    val ratio = rect.width.toDouble() / rect.height.coerceAtLeast(1)
                                    val polygonArea = abs(Imgproc.contourArea(polygon))
                                    val rectangularity = polygonArea /
                                        (rect.width.toDouble() * rect.height.coerceAtLeast(1))
                                    if (ratio in 0.30..3.3 && rectangularity > 0.30) {
                                        val score = area * (0.65 + rectangularity * 0.35)
                                        if (score > bestScore) {
                                            bestScore = score
                                            best = orderCorners(points.toList())
                                        }
                                    }
                                }
                            }
                        } finally {
                            polygon?.release()
                            curve.release()
                            approx.release()
                        }
                    }
                } finally {
                    contours.forEach { it.release() }
                }
            }
            return best
        } finally {
            blurred.release()
            edges.release()
            adaptive.release()
            hierarchy.release()
            kernel.release()
        }
    }

    /** Orders four image-space points clockwise, starting at the top-most/left-most corner. */
    fun orderCorners(points: List<Point>): List<Point>? {
        if (points.size != 4) return null
        val centerX = points.map { it.x }.average()
        val centerY = points.map { it.y }.average()
        val sorted = points.sortedBy { atan2(it.y - centerY, it.x - centerX) }
        val start = sorted.indices.minByOrNull { sorted[it].x + sorted[it].y } ?: return null
        val rotated = (0 until 4).map { sorted[(start + it) % 4] }
        return if (rotated[1].x >= rotated[3].x) rotated
        else listOf(rotated[0], rotated[3], rotated[2], rotated[1])
    }

    fun rectify(bitmap: Bitmap, corners: List<Point>): Bitmap? {
        if (bitmap.isRecycled || corners.size != 4 || !OpenCVLoader.initLocal()) return null

        val rgba = Mat()
        val gray = Mat()
        var warped: Mat? = null
        val outputRgba = Mat()
        return try {
            Utils.bitmapToMat(bitmap, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
            warped = BoardRectifier.rectify(gray, corners) ?: return null
            Imgproc.cvtColor(warped, outputRgba, Imgproc.COLOR_GRAY2RGBA)
            Bitmap.createBitmap(warped.cols(), warped.rows(), Bitmap.Config.ARGB_8888).also {
                Utils.matToBitmap(outputRgba, it)
            }
        } catch (_: Exception) {
            null
        } finally {
            rgba.release()
            gray.release()
            warped?.release()
            outputRgba.release()
        }
    }
}
