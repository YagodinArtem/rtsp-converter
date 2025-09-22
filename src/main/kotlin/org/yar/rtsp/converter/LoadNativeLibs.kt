package org.yar.rtsp.converter

import org.bytedeco.ffmpeg.global.avcodec
import org.bytedeco.ffmpeg.global.avformat
import org.bytedeco.ffmpeg.global.avutil
import org.bytedeco.javacpp.Loader
import org.bytedeco.openblas.global.openblas_nolapack

/**
 * Use this with graalVM native builds at very start off application
 *
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */
class LoadNativeLibs {

    init {
        loadNativeLibraries()
    }

    private fun loadNativeLibraries() {
        try {

            Loader.load(avutil::class.java)
            println("avutil libraries loaded successfully")

            Loader.load(avcodec::class.java)
            println("avcodec libraries loaded successfully")

            Loader.load(avformat::class.java)
            println("avformat libraries loaded successfully")

            Loader.load(openblas_nolapack::class.java)
            println("openblas_nolapack libraries loaded successfully")

        } catch (e: Exception) {
            println("Failed to load native libraries: ${e.message}")
            throw e
        }
    }
}