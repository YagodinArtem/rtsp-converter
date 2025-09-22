package org.yar.rtsp.converter


import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.OpenCVFrameConverter
import org.bytedeco.opencv.global.opencv_imgproc.*
import org.bytedeco.opencv.opencv_core.Mat


/**
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */
@Suppress("unused")
class RTSPFrameGrabber() : FrameGrabber {

    private lateinit var frameFormat: FrameFormat
    private lateinit var cameraConfig: CameraConfig
    private lateinit var grabber: FFmpegFrameGrabber
    private lateinit var matConverter: MatConverter
    private var toMatConverter: OpenCVFrameConverter.ToMat = OpenCVFrameConverter.ToMat()

    private val log : Logger = LoggerFactory.getLogger(this::class.java)

    private constructor(cameraConfig: CameraConfig) : this()

    companion object {

        fun fromYaml(pathToYaml: String): RTSPFrameGrabber {

            val yamlValue = FileReader().readFileToString(pathToYaml)
            return fromYamlValue(yamlValue)
        }

        fun fromYamlValue(yaml: String): RTSPFrameGrabber {
            val config = YamlConfigReader().readConfig(yaml)
            return fromConfig(config)
        }

        fun fromConfig(cameraConfig: CameraConfig): RTSPFrameGrabber {
            val worker = RTSPFrameGrabber(cameraConfig)
            return worker.init(cameraConfig, null)
        }

        fun fromConfig(cameraConfig: CameraConfig, options: Map<String, String>): RTSPFrameGrabber {
            val worker = RTSPFrameGrabber(cameraConfig)
            return worker.init(cameraConfig, options)
        }

        fun preTunedGrabber(cameraConfig: CameraConfig): RTSPFrameGrabber {
            val worker = RTSPFrameGrabber(cameraConfig)
            return worker.init(
                cameraConfig, mapOf(
                    "fflags" to "nobuffer",
                    "flags" to "low_delay",
                    "framedrop" to "1",
                    "max_delay" to "5000",
                    "reorder_queue_size" to "0",
                    "avioflags" to "direct",
                )
            )
        }
    }

    override fun init(
        cameraConfig: CameraConfig,
        options: Map<String, String>?
    ): RTSPFrameGrabber {
        this.cameraConfig = cameraConfig
        this.matConverter = MatConverter()
        grabber = FFmpegFrameGrabber(this.cameraConfig.rtspUrl)
        grabber.setOption(RTSP_TRANSPORT_KEY, this.cameraConfig.rtspTransport ?: RTSP_TRANSPORT_DEFAULT)

        options?.forEach { grabber.setOption(it.key, it.value) }
        frameFormat = cameraConfig.frameFormat ?: throw RuntimeException("frame format could not be null")

        grabber.start()
        return this
    }

    override fun grab(): ByteArray =
        when (frameFormat) {
            FrameFormat.JPG -> grabFrameToJpg()
            FrameFormat.WEBP -> grabFrameToWebP()
        }

    override fun grabFrameToJpg(): ByteArray = matConverter.matToJpegConverter(grabToMat())

    override fun grabFrameToWebP(): ByteArray = matConverter.matToWebPConverter(grabToMat())

    override fun destroy() {
        try {
            val grabberInfo = grabber.toString()
            grabber.stop()
            log.info("grabber stopped $grabberInfo")
            log.info("clean converter")
            matConverter.clean()
            log.info("converter cleaned")
        } catch (e: Exception) {
            log.error(e.message)
        }
    }

    private fun grabToMat(): Mat {
        try {
            val startGrab = System.currentTimeMillis()
            val frame = grabber.grabFrame(false, true, true, false)
            log.debug("grab delay ${System.currentTimeMillis() - startGrab}")

            if (frame == null || frame.image == null) {
                return Mat()
            }

            val startConvertFrameToMat = System.currentTimeMillis()
            val mat = toMatConverter.convert(frame)

            log.debug("frame to mat delay: ${System.currentTimeMillis() - startConvertFrameToMat} ")

            return when (mat.channels()) {
                3 -> mat
                1 -> {
                    val bgrMat = Mat()
                    cvtColor(mat, bgrMat, COLOR_GRAY2BGR)
                    bgrMat
                }

                4 -> {
                    val bgrMat = Mat()
                    cvtColor(mat, bgrMat, COLOR_BGRA2BGR)
                    bgrMat
                }

                else -> mat
            }
        } catch (e: Exception) {
            throw e
        }
    }

}