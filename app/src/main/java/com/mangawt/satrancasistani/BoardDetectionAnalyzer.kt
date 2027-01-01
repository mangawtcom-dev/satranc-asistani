package com.mangawt.satrancasistani

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import org.opencv.android.OpenCVLoader
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.MatOfByte
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Experimental live board-boundary detector.
 *
 * In addition to the preview-space boundary, this analyzer periodically emits
 * a perspective-corrected 512x512 PNG for a future on-device piece recognizer.
 * It deliberately does not invent piece positions while no trained model is loaded.
 */
class BoardDetectionAnalyzer(
    private val previewView: PreviewView,
    private val onBoardDetected: (List<Float>?) -> Unit,
    private val onRectifiedFrame: (ByteArray) -> Unit = {}
) : ImageAnalysis.Analyzer {
    private val openCvReady = OpenCVLoader.initLocal()
    private val transformFactory = ImageProxyTransformFactory().apply {
        isUsingCropRect = true
        isUsingRotationDegrees = true
    }
    private var frameNumber = 0
    private var missedFrames = 0
    private var smoothedCorners: List<Point>? = null
    private var lastRectifiedFrameAtMs = 0L

    override fun analyze(image: ImageProxy) {
        var gray: Mat? = null
        try {
            if (!openCvReady) {
                onBoardDetected(null)
                return
            }

            frameNumber++
            if (frameNumber % 2 != 0) return

            val plane = image.planes[0]
            val width = image.width
            val height = image.height
            val buffer = plane.buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)

            val lastRequiredIndex = (height - 1).toLong() * plane.rowStride +
                (width - 1).toLong() * plane.pixelStride
            if (lastRequiredIndex >= bytes.size.toLong()) return

            val packed = ByteArray(width * height)
            for (row in 0 until height) {
                val sourceStart = row * plane.rowStride
                for (col in 0 until width) {
                    packed[row * width + col] = bytes[sourceStart + col * plane.pixelStride]
                }
            }

            gray = Mat(height, width, CvType.CV_8UC1)
            gray.put(0, 0, packed)

            val detected = findBoardCorners(gray)
            if (detected == null) {
                missedFrames++
                if (missedFrames > 8) {
                    smoothedCorners = null
                    onBoardDetected(null)
                }
                return
            }
            missedFrames = 0

            val stable = smooth(detected)
            val target = previewView.outputTransform ?: run {
                onBoardDetected(null)
                return
            }
            val source = transformFactory.getOutputTransform(image)
            val mapped = FloatArray(8)
            for (i in 0 until 4) {
                mapped[i * 2] = stable[i].x.toFloat()
                mapped[i * 2 + 1] = stable[i].y.toFloat()
            }
            CoordinateTransform(source, target).mapPoints(mapped)
            onBoardDetected(mapped.toList())

            // Keep image processing bounded: rectification is emitted at most 2.5 times/sec.
            val now = SystemClock.elapsedRealtime()
            if (now - lastRectifiedFrameAtMs >= RECTIFIED_FRAME_INTERVAL_MS) {
                val rectifiedPng = encodeRectifiedBoard(gray, stable)
                if (rectifiedPng != null) {
                    lastRectifiedFrameAtMs = now
                    onRectifiedFrame(rectifiedPng)
                }
            }
        } catch (_: Exception) {
            onBoardDetected(null)
        } finally {
            gray?.release()
            image.close()
        }
    }

    private fun encodeRectifiedBoard(source: Mat, corners: List<Point>): ByteArray? {
        val rectified = BoardRectifier.rectify(source, corners) ?: return null
        val encoded = MatOfByte()
        return try {
            if (Imgcodecs.imencode(".png", rectified, encoded)) encoded.toArray() else null
        } catch (_: Exception) {
            null
        } finally {
            encoded.release()
            rectified.release()
        }
    }

    private fun smooth(current: List<Point>): List<Point> {
        val previous = smoothedCorners
        val result = if (previous == null || previous.size != 4) current
        else current.indices.map { i ->
            Point(
                previous[i].x * 0.58 + current[i].x * 0.42,
                previous[i].y * 0.58 + current[i].y * 0.42
            )
        }
        smoothedCorners = result
        return result
    }

    private fun findBoardCorners(gray: Mat): List<Point>? {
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
                        if (area < frameArea * 0.075) continue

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
                                    if (ratio in 0.38..2.65 && rectangularity > 0.42) {
                                        val score = area * (0.65 + rectangularity * 0.35)
                                        if (score > bestScore) {
                                            bestScore = score
                                            best = orderCorners(points)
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

    private fun orderCorners(points: Array<Point>): List<Point> {
        val centerX = points.map { it.x }.average()
        val centerY = points.map { it.y }.average()
        val sorted = points.sortedBy { atan2(it.y - centerY, it.x - centerX) }
        val start = sorted.indices.minByOrNull { sorted[it].x + sorted[it].y } ?: 0
        val rotated = (0 until 4).map { sorted[(start + it) % 4] }
        return if (rotated[1].x >= rotated[3].x) rotated
        else listOf(rotated[0], rotated[3], rotated[2], rotated[1])
    }

    private companion object {
        const val RECTIFIED_FRAME_INTERVAL_MS = 400L
    }
}
