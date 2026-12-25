package com.anamar.core.service

import android.app.Activity
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.anamar.core.AnamarApp
import com.anamar.core.R
import com.anamar.core.data.PrefsRepository
import java.io.File

class ScreenRecorderService : Service() {

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var recorder: MediaRecorder? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopRecording()
            stopSelf()
            return START_NOT_STICKY
        }

        val stopPending = PendingIntent.getService(
            this, 2, Intent(this, ScreenRecorderService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, AnamarApp.CHANNEL_RECORDER)
            .setContentTitle("Anamar Core Recorder")
            .setContentText("Recording gameplay... Tap Stop to save.")
            .setSmallIcon(R.drawable.ic_anamar_icon)
            .addAction(0, "Stop Recording", stopPending)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(102, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(102, notification)
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data: Intent? = intent?.getParcelableExtra(EXTRA_DATA)

        if (resultCode == Activity.RESULT_OK && data != null) {
            startRecording(resultCode, data)
        } else {
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun startRecording(resultCode: Int, data: Intent) {
        try {
            val dm = resources.displayMetrics
            val st = PrefsRepository(this).getTweaksState()
            val (rawW, rawH) = when (st.screenRecorderResolution) {
                "720p" -> {
                    val ratio = dm.heightPixels.toFloat() / dm.widthPixels.toFloat().coerceAtLeast(1f)
                    if (dm.widthPixels < dm.heightPixels) 720 to (720 * ratio).toInt() else (720 / ratio).toInt() to 720
                }
                "1080p" -> {
                    val ratio = dm.heightPixels.toFloat() / dm.widthPixels.toFloat().coerceAtLeast(1f)
                    if (dm.widthPixels < dm.heightPixels) 1080 to (1080 * ratio).toInt() else (1080 / ratio).toInt() to 1080
                }
                else -> dm.widthPixels to dm.heightPixels
            }
            val width = (rawW / 2) * 2
            val height = (rawH / 2) * 2
            val bitrateMbps = st.screenRecorderBitrateMbps

            @Suppress("DEPRECATION")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                MediaRecorder()
            }

            mr.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            mr.setVideoEncodingBitRate(bitrateMbps * 1_000_000)
            mr.setVideoFrameRate(60)
            mr.setVideoSize(width, height)

            val fileName = "AnamarCore_${System.currentTimeMillis()}.mp4"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AnamarCore")
                }
                val uri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                val pfd = uri?.let { contentResolver.openFileDescriptor(it, "w") }
                if (pfd != null) {
                    mr.setOutputFile(pfd.fileDescriptor)
                }
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "AnamarCore")
                dir.mkdirs()
                mr.setOutputFile(File(dir, fileName).absolutePath)
            }

            mr.prepare()
            val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val mp = mpm.getMediaProjection(resultCode, data)
            mp.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopRecording()
                    stopSelf()
                }
            }, android.os.Handler(android.os.Looper.getMainLooper()))
            val vd = mp.createVirtualDisplay(
                "AnamarCoreRecorder",
                width, height, dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mr.surface, null, null
            )

            mr.start()
            recorder = mr
            projection = mp
            virtualDisplay = vd
            isRecording = true
            Toast.makeText(this, "Recording started ($bitrateMbps Mbps)", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Recorder error: ${e.message}", Toast.LENGTH_SHORT).show()
            stopRecording()
            stopSelf()
        }
    }

    private fun stopRecording() {
        isRecording = false
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        try { virtualDisplay?.release() } catch (_: Exception) {}
        try { projection?.stop() } catch (_: Exception) {}
        recorder = null
        virtualDisplay = null
        projection = null
        Toast.makeText(this, "Recording saved to Movies/AnamarCore", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        stopRecording()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.anamar.core.STOP_RECORDING"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "data"
        @Volatile
        var isRecording = false
    }
}
