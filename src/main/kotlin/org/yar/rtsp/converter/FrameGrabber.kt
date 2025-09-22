package org.yar.rtsp.converter

/**
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */
interface FrameGrabber {

    fun init(cameraConfig: CameraConfig, options: Map<String, String>?): RTSPFrameGrabber

    fun grab(): ByteArray

    fun grabFrameToJpg(): ByteArray

    fun grabFrameToWebP(): ByteArray

    fun destroy()
}