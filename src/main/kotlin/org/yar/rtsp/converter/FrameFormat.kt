package org.yar.rtsp.converter

/**
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */

enum class FrameFormat(
    val formatExtension: String
) {
    JPG(".jpg"),
    WEBP(".webp")
    ;

    companion object {

        fun ofFormat(format: String?): FrameFormat {
            try {
                var format = FrameFormat.entries.find { it.formatExtension == format }
                if (format == null) {
                    format = WEBP
                }
                return format
            } catch (_: Exception) {
                return JPG
            }
        }
    }
}