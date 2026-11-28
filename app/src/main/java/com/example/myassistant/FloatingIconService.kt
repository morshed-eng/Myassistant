package com.example.myassistant

import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.TextView
import android.speech.tts.TextToSpeech
import android.app.usage.UsageStatsManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import java.util.*

class FloatingIconService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var iconView: TextView
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var tts: TextToSpeech? = null

    private val icons = listOf("😺","😸","😻","😼","😽","😿","😾")

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        showFloatingIcon()
        setupTts()
        startScreenTimeTracker()
    }

    private fun setupTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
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

    private fun showFloatingIcon() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        iconView = TextView(this).apply {
            text = "😺"
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 40f)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50; y = 300
        }

        iconView.setOnTouchListener(object : View.OnTouchListener {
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

        floatingView = iconView
        windowManager.addView(floatingView, params)

        scope.launch {
            var i = 0
            while (isActive) {
                iconView.text = icons[i % icons.size]
                i++
                delay(120_000L)
            }
        }
    }

    private fun startScreenTimeTracker() {
        scope.launch {
            while (isActive) {
                delay(60 * 60 * 1000L) // 1 hour delay
                val hours = getScreenTimeHours()
                if (hours > 0) {
                    speakScreenTime(hours)
                }
            }
        }
    }

    private fun getScreenTimeHours(): Int {
        val usm = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
        var totalMs = 0L
        stats?.forEach { totalMs += it.totalTimeInForeground }
        return (totalMs / (1000 * 60 * 60)).toInt()
    }

    private fun speakScreenTime(hours: Int) {
        val msg = when (hours) {
            1 -> "your screen time hit 1 hour today 😃"
            2 -> "your screen time hit 2 hours today 😀"
            3 -> "your screen time hit 3 hours today 😇"
            4 -> "your screen time hit 4 hours today 😊"
            5 -> "your screen time hit 5 hours today 😝"
            6 -> "your screen time hit 6 hours today 😜"
            7 -> "your screen time hit 7 hours today, put the phone down now 😒"
            else -> "your screen time hit $hours hours today, please rest"
        }
        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "st")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        tts?.shutdown()
        if (::floatingView.isInitialized) windowManager.removeView(floatingView)
    }
}
