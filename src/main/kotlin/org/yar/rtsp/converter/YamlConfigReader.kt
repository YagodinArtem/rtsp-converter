package org.yar.rtsp.converter

import org.yaml.snakeyaml.Yaml

/**
 * @author Artem Yagodin, email: vagabond.java.developer@gmail.com
 */
class YamlConfigReader {

    fun readConfig(yaml: String): CameraConfig = Yaml().loadAs(yaml, CameraConfig::class.java)

}