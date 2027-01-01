package com.mangawt.satrancasistani

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.PreviewView
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import org.opencv.android.OpenCVLoader
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * Finds the largest plausible four-sided board boundary in camera frames.
 * Coordinates are transformed into PreviewView pixels before being published.
 */
class BoardDetectionAnalyzer(
    private val previewView: PreviewView,
    private val onBoardDetected: (List<Float>?) -> Unit
) : ImageAnalysis.Analyzer {
    private val openCvReady = AtomicBoolean(OpenCVLoader.initLocal())
    private val transformFactory = ImageProxyTransformFactory().apply {
        isUsingCropRect = true
        isUsingRotationDegrees = true
    }
    private var frameNumber = 0

    override fun analyze(image: ImageProxy) {
        try {
            if (!openCvReady.get()) {
                onBoardDetected(null)
                return
            }
            // Analyse every second frame to leave time for preview rendering.
            frameNumber++
            if (frameNumber % 2 != 0) return

            val plane = image.planes[0]
            val width = image.width
            val height = image.height
            val buffer = plane.buffer
            val bytes = ByteArray(buffer.remaining())
            buffer.get(bytes)
            val packed = ByteArray(width * height)
            for (row in 0 until height) {
                val sourceStart = row * plane.rowStride
                val targetStart = row * width
                for (col in 0 until width) {
                    packed[targetStart + col] = bytes[sourceStart + col * plane.pixelStride]
                }
            }

            val gray = Mat(height, width, CvType.CV_8UC1)
            gray.put(0, 0, packed)
            val rotated = Mat()
            when (image.imageInfo.rotationDegrees) {
                90 -> Core.rotate(gray, rotated, Core.ROTATE_90_CLOCKWISE)
                180 -> Core.rotate(gray, rotated, Core.ROTATE_180)
                270 -> Core.rotate(gray, rotated, Core.ROTATE_90_COUNTERCLOCKWISE)
                else -> gray.copyTo(rotated)
            }
            gray.release()

            val corners = findBoardCorners(rotated)
            rotated.release()
            if (corners == null) {
                onBoardDetected(null)
                return
            }

            val target = previewView.outputTransform
            if (target == null) {
                onBoardDetected(null)
                return
            }
            val source = transformFactory.getOutputTransform(image)
            val mapped = FloatArray(8)
            for (i in 0 until 4) {
                mapped[i * 2] = corners[i].x.toFloat()
                mapped[i * 2 + 1] = corners[i].y.toFloat()
            }
            CoordinateTransform(source, target).mapPoints(mapped)
            onBoardDetected(mapped.toList())
        } catch (_: Exception) {
            onBoardDetected(null)
        } finally {
            image.close()
        }
    }

    private fun findBoardCorners(gray: Mat): List<Point>? {
        val blurred = Mat()
        val edges = Mat()
        Imgproc.GaussianBlur(gray, blurred, Size(5.0, 5.0), 0.0)
        Imgproc.Canny(blurred, edges, 55.0, 160.0)
        val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))
        Imgproc.morphologyEx(edges, edges, Imgproc.MORPH_CLOSE, kernel)
        val contours = ArrayList<MatOfPoint>()
        Imgproc.findContours(edges, contours, Mat(), Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)

        val frameArea = gray.rows().toDouble() * gray.cols().toDouble()
        var best: List<Point>? = null
        var bestScore = 0.0
        for (contour in contours) {
            val area = abs(Imgproc.contourArea(contour))
            if (area < frameArea * 0.10) continue
            val curve = MatOfPoint2f(*contour.toArray())
            val perimeter = Imgproc.arcLength(curve, true)
            val approx = MatOfPoint2f()
            Imgproc.approxPolyDP(curve, approx, perimeter * 0.025, true)
            val points = approx.toArray()
            if (points.size == 4) {
                val polygon = MatOfPoint(*points)
                if (Imgproc.isContourConvex(polygon)) {
                    val rect = Imgproc.boundingRect(polygon)
                    val ratio = rect.width.toDouble() / rect.height.coerceAtLeast(1)
                    if (ratio in 0.48..2.08) {
                        val score = area * (1.0 - abs(1.0 - ratio) * 0.08)
                        if (score > bestScore) {
                            bestScore = score
                            best = orderCorners(points)
                        }
                    }
                }
                polygon.release()
            }
            curve.release()
            approx.release()
        }

        contours.forEach { it.release() }
        blurred.release()
        edges.release()
        kernel.release()
        return best
    }

    private fun orderCorners(points: Array<Point>): List<Point> {
        val centerX = points.map { it.x }.average()
        val centerY = points.map { it.y }.average()
        val sorted = points.sortedBy { Math.atan2(it.y - centerY, it.x - centerX) }
        // Rotate list so the top-left-ish corner is first.
        val start = sorted.indices.minByOrNull { sorted[it].x + sorted[it].y } ?: 0
        val rotated = (0 until 4).map { sorted[(start + it) % 4] }
        return if (rotated[1].x >= rotated[3].x) rotated else listOf(rotated[0], rotated[3], rotated[2], rotated[1])
    }
}
