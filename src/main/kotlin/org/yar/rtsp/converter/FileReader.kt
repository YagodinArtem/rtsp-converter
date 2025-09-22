package org.yar.rtsp.converter

import java.io.File

/**
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */
class FileReader {

    fun readFileToString(pathToFile: String): String {
        try {
            return File(pathToFile).readText(Charsets.UTF_8)
        } catch (e: Exception) {
            throw e
        }
    }
}