package com.example.myassistant

import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.VideoView
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

class FloatingIconService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var videoView: VideoView
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        showFloatingVideo()
    }

    private fun startAsForeground() {
        val channelId = "assistant_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Assistant", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notif = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Assistant Running")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .build()
        startForeground(1, notif)
    }

    private fun showFloatingVideo() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        videoView = VideoView(this).apply {
            // এখানে ইন্টারনেট থেকে একটি ডেমো ভিডিও লিংক দেওয়া হলো
            setVideoURI(Uri.parse("https://www.w3schools.com/html/mov_bbb.mp4"))
            setOnPreparedListener { mp ->
                mp.isLooping = true // ভিডিও লুপ হবে
                mp.setVolume(0f, 0f) // ভিডিওর সাউন্ড বন্ধ থাকবে
                start()
            }
        }

        val params = WindowManager.LayoutParams(
            400, // ভিডিওর প্রস্থ (Width)
            300, // ভিডিওর উচ্চতা (Height)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50; y = 300
        }

        videoView.setOnTouchListener(object : View.OnTouchListener {
            var initX = 0; var initY = 0
            var touchX = 0f; var touchY = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initX = params.x; initY = params.y
                        touchX = e.rawX; touchY = e.rawY
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initX + (e.rawX - touchX).toInt()
                        params.y = initY + (e.rawY - touchY).toInt()
                        windowManager.updateViewLayout(floatingView, params)
                    }
                }
                return true
            }
        })

        floatingView = videoView
        windowManager.addView(floatingView, params)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        if (::floatingView.isInitialized) windowManager.removeView(floatingView)
    }
}
