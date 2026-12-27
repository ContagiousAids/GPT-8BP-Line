package com.gpt8bp.line

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.view.WindowManager
import org.opencv.android.OpenCVLoader
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var overlay: AimOverlayView? = null
    private var worker: HandlerThread? = null
    private val busy = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        createNotification()
        val code = intent.getIntExtra("resultCode", Activity.RESULT_CANCELED)
        val data: Intent? = getProjectionIntent(intent)
        if (data == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(code, data)
        startCapture()
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun getProjectionIntent(source: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= 33) source.getParcelableExtra("projectionData", Intent::class.java)
        else source.getParcelableExtra("projectionData")

    private fun createNotification() {
        val channelId = "gpt8bp_capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Pool screen reader", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
                .setContentTitle("GPT-8BP-Line active")
                .setContentText("Reading the visible pool table")
                .setSmallIcon(android.R.drawable.ic_menu_view).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this).setContentTitle("GPT-8BP-Line active")
                .setSmallIcon(android.R.drawable.ic_menu_view).build()
        }
        startForeground(8, notification)
    }

    private fun startCapture() {
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi
        worker = HandlerThread("PoolVision").also { it.start() }
        val handler = Handler(worker!!.looper)
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        overlay = AimOverlayView(this)
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val params = WindowManager.LayoutParams(
            width, height, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(overlay, params)
        val openCvReady = OpenCVLoader.initDebug()
        if (!openCvReady) overlay?.setStatus("OpenCV failed to load")
        reader?.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                if (openCvReady && busy.compareAndSet(false, true)) {
                    try {
                        val bitmap = imageToBitmap(image)
                        val result = GuidelineDetector.detect(bitmap)
                        overlay?.post { overlay?.update(result) }
                        bitmap.recycle()
                    } catch (_: Exception) {
                        overlay?.post { overlay?.setStatus("Vision processing error") }
                    } finally {
                        busy.set(false)
                    }
                }
            } finally {
                image.close()
            }
        }, handler)
        display = projection?.createVirtualDisplay(
            "GPT8BP", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, handler
        )
    }

    private fun imageToBitmap(image: Image): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val paddedWidth = image.width + (rowStride - pixelStride * image.width) / pixelStride
        val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        padded.copyPixelsFromBuffer(buffer)
        val cropped = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
        padded.recycle()
        return cropped
    }

    override fun onDestroy() {
        display?.release()
        reader?.close()
        projection?.stop()
        worker?.quitSafely()
        overlay?.let {
            try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } catch (_: Exception) {}
        }
        super.onDestroy()
    }
}
