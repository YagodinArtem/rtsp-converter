package org.yar.rtsp.converter

import org.bytedeco.javacpp.BytePointer
import org.bytedeco.javacpp.IntPointer
import org.bytedeco.opencv.global.opencv_imgcodecs
import org.bytedeco.opencv.opencv_core.Mat
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */

@Suppress("unused")
class MatConverter {

    private val log : Logger = LoggerFactory.getLogger(this::class.java)

    @Suppress("unused")
    private val webPLowQualityParams = IntPointer(
        opencv_imgcodecs.IMWRITE_WEBP_QUALITY, 30,
        opencv_imgcodecs.IMWRITE_TIFF_COMPRESSION_WEBP, 0
    )

    @Suppress("unused")
    private val webPJpegQualityParams = IntPointer(
        opencv_imgcodecs.IMWRITE_JPEG_QUALITY, 40,
        opencv_imgcodecs.IMWRITE_JPEG_OPTIMIZE, 1,
        opencv_imgcodecs.IMWRITE_JPEG_PROGRESSIVE, 0,
        opencv_imgcodecs.IMWRITE_JPEG_RST_INTERVAL, 0
    )

    private val jpegBuffer = ThreadLocal.withInitial { BytePointer() }
    private val webpBuffer = ThreadLocal.withInitial { BytePointer() }

    private val constBuffer = ByteArray(32768)

    fun matToJpegConverter(mat: Mat?): ByteArray = matToFormatConverter(mat, FrameFormat.JPG, webPJpegQualityParams)

    fun matToWebPConverter(mat: Mat?): ByteArray = matToFormatConverter(mat, FrameFormat.WEBP, webPLowQualityParams)

    fun matToFormatConverter(
        mat: Mat?,
        frameFormat: FrameFormat,
        params: IntPointer?
    ): ByteArray {

        val start = System.currentTimeMillis()

        if (mat == null || mat.rows() <= 0 || mat.cols() <= 0 || mat.data() == null) {
            return ByteArray(0)
        }

        val buf = getThreadLocalBuffer(frameFormat)

        try {
            val startEncoding = System.currentTimeMillis()
            val success =
                if (params != null) {
                    opencv_imgcodecs.imencode(frameFormat.formatExtension, mat, buf, params)
                } else {
                    opencv_imgcodecs.imencode(frameFormat.formatExtension, mat, buf)
                }

            if (!success) {
                throw RuntimeException("$frameFormat encoding failed.")
            }

            log.debug("encoding delay: ${System.currentTimeMillis() - startEncoding}")

            val frameSize = buf.limit().toInt()

            val bytes = ByteArray(frameSize)

            buf.get(bytes)

            return bytes.copyOfRange(0, frameSize)
        } finally {
            buf.limit(0)
            log.debug("mat to {} delay: {}", frameFormat, System.currentTimeMillis() - start)
        }
    }

    fun getThreadLocalBuffer(frameFormat: FrameFormat): BytePointer = when (frameFormat) {
        FrameFormat.WEBP -> webpBuffer.get()
        FrameFormat.JPG -> jpegBuffer.get()
    }


    fun toByteArray(mat: Mat?): ByteArray {

        if (mat == null || mat.rows() <= 0 || mat.cols() <= 0 || mat.data() == null) {
            return ByteArray(0)
        }

        try {
            val byteBuffer = ByteArray(mat.channels() * mat.cols() * mat.rows())

            mat.data()?.get(byteBuffer)
            return byteBuffer
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }

    fun clean() {
        FrameFormat.entries.forEach {
            getThreadLocalBuffer(it).deallocate(true)
        }
    }

}
