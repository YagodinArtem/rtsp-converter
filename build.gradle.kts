plugins {
    kotlin("jvm") version "2.1.21"
    id("com.google.devtools.ksp") version "2.1.21-2.0.1"
}

group = "org.yar.rtsp-converter"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // video module deps
    implementation("org.bytedeco:javacv:1.5.12")
    implementation("org.bytedeco:opencv-platform:4.11.0-1.5.12")
    implementation("org.bytedeco:openblas-platform:0.3.30-1.5.12")
    implementation("org.bytedeco:ffmpeg-platform:7.1.1-1.5.12")
    implementation("org.yaml:snakeyaml:2.5")

    implementation("org.slf4j:slf4j-api:2.0.16")
    implementation("org.slf4j:slf4j-simple:2.0.16")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(21)
}