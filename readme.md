### RTSP frame to format converter

Tiny lib over openCV to grab RTSP frames and convert into browser readable formats

#### Example usage:

Below example with Kotlin + Micronaut engine, possible to do the same with any other frameworks.
Open camera_stream.html to test broadcasting with your server

* Streaming manager:

```kotlin
@Singleton
class StreamingManager(
    private val cameraRepository: CameraRepository
) {

    private val lock = Any()

    private val log: Logger = LoggerFactory.getLogger(StreamingManager::class.java)

    private val streamSessions = ConcurrentHashMap<Int, MutableSet<WebSocketSession>>()
    private val streamingJobs = ConcurrentHashMap<Int, Job>()
    private val cameraGrabbers = ConcurrentHashMap<Int, FrameGrabber>()
    private val streamingScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @PreDestroy
    fun destroy() {
        log.info("stopping broadcast")
        streamingJobs.forEach { stopBroadcast(it.key) }
    }


    @Synchronized
    fun subscribe(
        cameraId: Int,
        session: WebSocketSession
    ) {
        try {
            log.info("subscribe ${session.id} on camera: $cameraId")
            if (streamSessions.get(cameraId) != null) {
                streamSessions[cameraId]!!.add(session)
            } else {
                streamSessions.put(cameraId, mutableSetOf(session))

                if (!streamingJobs.containsKey(cameraId)) {
                    beginBroadcast(cameraId)
                }
            }
        } catch (e: Exception) {
            log.error("camera streaming subscribe error", e)
            throw e
        }
    }

    @Synchronized
    fun unsubscribe(
        cameraId: Int,
        session: WebSocketSession
    ) {
        try {
            log.warn("unsubscribe ${session.id} from camera: $cameraId")
            val sessions = streamSessions[cameraId]

            if (sessions != null) {
                sessions.remove(session)
                if (sessions.isEmpty()) {
                    log.info("sessions for $cameraId are empty, removing, stopping coroutine job")
                    streamSessions.remove(cameraId)
                    stopBroadcast(cameraId)
                }
            }

        } catch (e: Exception) {
            log.error("camera streaming unsubscribe error", e)
            throw e
        }
    }

    private fun beginBroadcast(cameraId: Int) {
        if (streamingJobs[cameraId] == null) {
            val camera = cameraRepository.findById(cameraId).orElseThrow {
                RuntimeException("camera not found! $cameraId")
            }

            if (camera == null) {
                log.error("camera not found! $cameraId")
            }

            log.info("creating new streaming coroutine job")
            val grabber = RTSPFrameGrabber.preTunedGrabber(camera.toConfig())

            val job = streamingScope.launch {
                try {
                    while (isActive && streamSessions.containsKey(cameraId)) {
                        val grabStart = System.currentTimeMillis()
                        try {
                            val grab = System.currentTimeMillis()

                            val frameBuffer = grabber.grab()

                            log.debug("grab total delay: ${System.currentTimeMillis() - grab}")

                            if (frameBuffer.isNotEmpty()) {

                                log.debug("frame read: ${frameBuffer.size} from $cameraId")

                                val sessions = streamSessions[cameraId]!!

                                sessions.forEach {
                                    if (it.isOpen) {
                                        it.sendAsync(frameBuffer)
                                    } else {
                                        log.warn("session is closed, removing")
                                        sessions.remove(it)
                                    }
                                }
                            }
                        } catch (e: Throwable) {
                            log.error("frame error of camera: $cameraId", e)
                        } finally {
                            log.debug("full frame push to socket delay: ${System.currentTimeMillis() - grabStart}")
                        }
                    }
                } catch (e: Exception) {
                    log.error("error caught in coroutine job ", e)
                    stopBroadcast(cameraId)
                }
            }

            job.start()

            streamingJobs[cameraId] = job
            cameraGrabbers.put(cameraId, grabber)
        }
    }

    private fun stopBroadcast(cameraId: Int) {

        synchronized(lock) {
            log.info("stopping broadcast for camera $cameraId")

            streamingJobs[cameraId]?.let { job ->
                streamingScope.launch {
                    job.cancelAndJoin()
                }
            }

            if (streamSessions[cameraId] != null) {
                streamSessions[cameraId]?.forEach { it.close() }
            }

            log.info("clean grabber $cameraId")
            cameraGrabbers[cameraId]?.destroy()

            log.info("remove grabber $cameraId")
            cameraGrabbers.remove(cameraId)

            log.info("remove streaming job")
            streamingJobs.remove(cameraId)
        }
    }
}

```

* Micronaut web socket

```kotlin
@Singleton
@ServerWebSocket("/cameras/{cameraId}/ws")
class VideoStreamingSocket(
    private val streamingManager: StreamingManager
) {

    private val log: Logger = LoggerFactory.getLogger(VideoStreamingSocket::class.java)

    @OnMessage
    fun onMessage(message: String, session: WebSocketSession) {
        log.info("ws message $message in ${session.id}")
    }

    @OnError
    fun onError(session: WebSocketSession?, throwable: Throwable) {
        log.error("error in session ${session?.id}", throwable)
    }

    @OnOpen
    fun subscribe(session: WebSocketSession, @PathVariable cameraId: Int) {
        log.info("WebSocket opened for camera $cameraId, session: ${session.id}")
        streamingManager.subscribe(cameraId, session)
    }

    @OnClose
    fun unsubscribe(session: WebSocketSession, @PathVariable cameraId: Int) {
        log.info("WebSocket closed for camera $cameraId, session: ${session.id}")
        streamingManager.unsubscribe(cameraId, session)
    }

}
```

