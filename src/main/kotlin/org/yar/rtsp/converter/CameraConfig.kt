package org.yar.rtsp.converter

/**
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */
data class CameraConfig(
    val id: Int,
    val name: String?,
    val rtspUrl: String,
    val relatedZoneId: Int?,
    val enabled: Boolean?,
    val rtspTransport: String?,
    val frameFormat: FrameFormat?,
    val description: String? = null
)

