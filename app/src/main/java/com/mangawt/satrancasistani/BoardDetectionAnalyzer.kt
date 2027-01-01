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
import org.opencv.core.MatOfByte
import org.opencv.core.Point
import org.opencv.imgcodecs.Imgcodecs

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

            val detected = BoardCornerDetector.detect(gray)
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

    private companion object {
        const val RECTIFIED_FRAME_INTERVAL_MS = 400L
    }
}
