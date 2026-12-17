package com.usbvideobridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.BufferedOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

class CaptureService : Service() {
    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val VIDEO_PORT = 27183
        private const val GAME_AUDIO_PORT = 27184
        private const val MIC_PORT = 27185
        private const val CHANNEL = "usb_bridge_capture"
        private const val SAMPLE_RATE = 48000
    }

    private val running = AtomicBoolean(false)
    private var projection: MediaProjection? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var display: VirtualDisplay? = null
    private var encoder: MediaCodec? = null
    private var videoServer: ServerSocket? = null
    private val audioServers = mutableListOf<ServerSocket>()
    private val audioRecords = mutableListOf<AudioRecord>()
    private val workers = mutableListOf<Thread>()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notification = Notification.Builder(this, CHANNEL)
            .setContentTitle("USB Video Bridge")
            .setContentText("Screen and audio capture service is running")
            .setSmallIcon(android.R.drawable.presence_video_online).build()
        if (Build.VERSION.SDK_INT >= 30) startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else if (Build.VERSION.SDK_INT >= 29) startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(1, notification)

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java) else intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        if (data == null || resultCode == 0) { stopSelf(); return START_NOT_STICKY }

        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            projectionCallback = object : MediaProjection.Callback() { override fun onStop() { stopSelf() } }
            projection!!.registerCallback(projectionCallback!!, android.os.Handler(mainLooper))
            startEncoder()
            startAudioCapture()
        } catch (e: Exception) {
            android.util.Log.e("USBVideoBridge", "Capture startup failed", e)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startEncoder() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val width = (metrics.widthPixels / 2).coerceAtLeast(640).let { if (it % 2 == 0) it else it - 1 }
        val height = (metrics.heightPixels * width / metrics.widthPixels).let { if (it % 2 == 0) it else it - 1 }
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 30)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }
        encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply { configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE) }
        val surface = encoder!!.createInputSurface()
        encoder!!.start()
        display = projection!!.createVirtualDisplay("USBVideoBridge", width, height, metrics.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, surface, null, null)
        running.set(true)
        workers.add(Thread { acceptVideo() }.apply { name = "USBBridge-Video"; start() })
    }

    private fun acceptVideo() {
        try {
            videoServer = ServerSocket(VIDEO_PORT)
            while (running.get()) streamVideo(videoServer!!.accept())
        } catch (e: Exception) { if (running.get()) android.util.Log.e("USBVideoBridge", "Video socket stopped", e) }
    }

    private fun streamVideo(socket: Socket) {
        socket.use { client ->
            client.tcpNoDelay = true
            val output = BufferedOutputStream(client.getOutputStream(), 256 * 1024)
            val info = MediaCodec.BufferInfo()
            while (running.get() && !client.isClosed) {
                val index = encoder?.dequeueOutputBuffer(info, 10_000) ?: break
                if (index >= 0) {
                    val buffer: ByteBuffer? = encoder!!.getOutputBuffer(index)
                    if (buffer != null && info.size > 0) {
                        buffer.position(info.offset); buffer.limit(info.offset + info.size)
                        val bytes = ByteArray(info.size); buffer.get(bytes)
                        val n = bytes.size
                        output.write(byteArrayOf((n ushr 24).toByte(), (n ushr 16).toByte(), (n ushr 8).toByte(), n.toByte()))
                        output.write(bytes); output.flush()
                    }
                    encoder!!.releaseOutputBuffer(index, false)
                }
            }
        }
    }

    private fun startAudioCapture() {
        if (Build.VERSION.SDK_INT < 29) return
        // Playback capture is best-effort: apps/games can opt out under Android policy.
        try {
            val playbackConfig = AudioPlaybackCaptureConfiguration.Builder(projection!!)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .build()
            val playbackFormat = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build()
            val min = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            val playback = AudioRecord.Builder().setAudioFormat(playbackFormat)
                .setBufferSizeInBytes((min * 2).coerceAtLeast(8192))
                .setAudioPlaybackCaptureConfig(playbackConfig).build()
            if (playback.state == AudioRecord.STATE_INITIALIZED) {
                playback.startRecording(); audioRecords.add(playback)
                startPcmServer(playback, GAME_AUDIO_PORT, "USBBridge-GameAudio")
            } else playback.release()
        } catch (e: Exception) {
            android.util.Log.w("USBVideoBridge", "Game playback audio unavailable; video will continue", e)
        }

        try {
            val micFormat = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()
            val min = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val mic = AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(micFormat).setBufferSizeInBytes((min * 2).coerceAtLeast(4096)).build()
            if (mic.state == AudioRecord.STATE_INITIALIZED) {
                mic.startRecording(); audioRecords.add(mic)
                startPcmServer(mic, MIC_PORT, "USBBridge-Microphone")
            } else mic.release()
        } catch (e: Exception) {
            android.util.Log.w("USBVideoBridge", "Microphone capture unavailable; video will continue", e)
        }
    }

    private fun startPcmServer(record: AudioRecord, port: Int, threadName: String) {
        workers.add(Thread({
            var server: ServerSocket? = null
            try {
                server = ServerSocket(port)
                synchronized(audioServers) { audioServers.add(server) }
                while (running.get()) {
                    server.accept().use { client ->
                        client.tcpNoDelay = true
                        val out = BufferedOutputStream(client.getOutputStream(), 32768)
                        val pcm = ByteArray(8192)
                        while (running.get() && !client.isClosed) {
                            val count = record.read(pcm, 0, pcm.size)
                            if (count > 0) { out.write(pcm, 0, count); out.flush() }
                            else if (count < 0) break
                        }
                    }
                }
            } catch (e: Exception) { if (running.get()) android.util.Log.w("USBVideoBridge", "$threadName ended", e) }
            finally { try { server?.close() } catch (_: Exception) {} }
        }, threadName).apply { start() })
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "Capture", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onDestroy() {
        running.set(false)
        try { videoServer?.close() } catch (_: Exception) {}
        synchronized(audioServers) { audioServers.forEach { try { it.close() } catch (_: Exception) {} }; audioServers.clear() }
        audioRecords.forEach { try { it.stop() } catch (_: Exception) {}; try { it.release() } catch (_: Exception) {} }
        try { display?.release() } catch (_: Exception) {}
        try { projectionCallback?.let { projection?.unregisterCallback(it) }; projection?.stop() } catch (_: Exception) {}
        try { encoder?.stop(); encoder?.release() } catch (_: Exception) {}
        workers.forEach { it.interrupt() }
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
