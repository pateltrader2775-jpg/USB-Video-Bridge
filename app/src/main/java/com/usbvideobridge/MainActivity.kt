package com.usbvideobridge

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val captureRequest = 1001
    private val audioPermissionRequest = 1002
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 48, 32, 32) }
        status = TextView(this).apply {
            text = "USB Video Bridge 0.2.0\n\nConnect USB to Windows, enable USB debugging, and approve this PC. Audio capture is best-effort: Android games can block playback capture."
            textSize = 16f
        }
        val start = Button(this).apply {
            text = "Start screen + audio capture"
            setOnClickListener { requestAudioThenCapture() }
        }
        val stop = Button(this).apply {
            text = "Stop capture"
            setOnClickListener { stopService(Intent(this@MainActivity, CaptureService::class.java)); status.text = "Capture stopped." }
        }
        layout.addView(status); layout.addView(start); layout.addView(stop); setContentView(layout)
    }

    private fun requestAudioThenCapture() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), audioPermissionRequest)
        } else requestScreenPermission()
    }

    private fun requestScreenPermission() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), captureRequest)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == audioPermissionRequest) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) requestScreenPermission()
            else status.text = "Microphone permission denied. Screen video can still be captured only after granting audio permission in Android settings."
        }
    }

    @Deprecated("Uses the platform MediaProjection consent result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, CaptureService::class.java).apply {
                putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(CaptureService.EXTRA_RESULT_DATA, data)
            }
            startForegroundService(service)
            status.text = "Capture starting. Windows must forward TCP 27183 (video), 27184 (game audio), and 27185 (microphone)."
        } else if (requestCode == captureRequest) status.text = "Screen capture permission was not granted."
    }
}
