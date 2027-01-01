package com.mangawt.satrancasistani

import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/**
 * Warps a detected board quadrilateral into a square, top-down image.
 *
 * Corner order must be image-space TL, TR, BR, BL. This does not determine
 * chess orientation (which side is White); that is a separate recognition step.
 * The caller owns and must release the returned Mat.
 */
object BoardRectifier {
    const val DEFAULT_SIZE = 512

    fun rectify(
        source: Mat,
        corners: List<Point>,
        outputSize: Int = DEFAULT_SIZE
    ): Mat? {
        require(outputSize >= 128)
        if (source.empty() || corners.size != 4) return null

        val sourcePoints = MatOfPoint2f(*corners.toTypedArray())
        val destinationPoints = MatOfPoint2f(
            Point(0.0, 0.0),
            Point((outputSize - 1).toDouble(), 0.0),
            Point((outputSize - 1).toDouble(), (outputSize - 1).toDouble()),
            Point(0.0, (outputSize - 1).toDouble())
        )
        val transform = Imgproc.getPerspectiveTransform(sourcePoints, destinationPoints)
        val output = Mat(outputSize, outputSize, source.type())

        return try {
            Imgproc.warpPerspective(
                source,
                output,
                transform,
                Size(outputSize.toDouble(), outputSize.toDouble()),
                Imgproc.INTER_CUBIC,
                org.opencv.core.Core.BORDER_REPLICATE
            )
            output
        } catch (_: Exception) {
            output.release()
            null
        } finally {
            sourcePoints.release()
            destinationPoints.release()
            transform.release()
        }
    }
}
