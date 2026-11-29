package com.example.myassistant

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.*
import android.webkit.WebView
import android.webkit.WebViewClient
import android.speech.tts.TextToSpeech
import android.app.usage.UsageStatsManager
import android.telephony.TelephonyManager
import android.os.BatteryManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import java.util.*

class FloatingIconService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: View
    private lateinit var webView: WebView
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var tts: TextToSpeech? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        showFloatingVideo()
        setupTts()
        startScreenTimeTracker()
        registerReceivers()
        startCalendarCheck()
    }

    private fun setupTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US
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

    private fun showFloatingVideo() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        webView = WebView(this).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            webViewClient = WebViewClient()
            
            // আপনার ভিডিওর এমবেড লিংক
            val videoUrl = "https://drive.google.com/file/d/1LxMia1xh6OjHDirB57DhLEAOiJ7XvIp8/preview"
            loadUrl(videoUrl)
        }

        val params = WindowManager.LayoutParams(
            400, 300,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 50; y = 300
        }

        webView.setOnTouchListener(object : View.OnTouchListener {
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

        floatingView = webView
        windowManager.addView(floatingView, params)
    }

    private fun startScreenTimeTracker() {
        scope.launch {
            while (isActive) {
                delay(60 * 60 * 1000L)
                val hours = getScreenTimeHours()
                if (hours > 0) {
                    val msg = when (hours) {
                        1 -> "your screen time hit 1 hour today 😃"
                        2 -> "your screen time hit 2 hours today 😀"
                        3 -> "your screen time hit 3 hours today 😇"
                        4 -> "your screen time hit 4 hours today 😊"
                        5 -> "your screen time hit 5 hours today 😝"
                        6 -> "your screen time hit 6 hours today 😜"
                        7 -> "your screen time hit 7 hours today, put the phone down now 😒"
                        8 -> "your screen time hit 8 hours today, are you serious 😤"
                        else -> "your screen time hit $hours hours today, please rest"
                    }
                    tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "st")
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
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis())
        var totalMs = 0L
        stats?.forEach { totalMs += it.totalTimeInForeground }
        return (totalMs / (1000 * 60 * 60)).toInt()
    }

    private fun registerReceivers() {
        val callReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val state = intent?.getStringExtra(TelephonyManager.EXTRA_STATE)
                if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                    val incomingNumber = intent?.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                    val name = incomingNumber ?: "Unknown"
                    tts?.speak("your $name called you", TextToSpeech.QUEUE_FLUSH, null, "call")
                }
            }
        }
        val callFilter = IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(callReceiver, callFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(callReceiver, callFilter)
        }

        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action
                if (action == Intent.ACTION_POWER_CONNECTED) {
                    val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
                    val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    tts?.speak("your battery is at $level percent", TextToSpeech.QUEUE_FLUSH, null, "battery")
                }
            }
        }
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_POWER_CONNECTED))
    }

    // --- ক্যালেন্ডার চেক শুরু করার ফাংশন ---
    private fun startCalendarCheck() {
        val calendarHelper = CalendarHelper(this) { eventName ->
            tts?.speak("Good morning! আজকের দিনটা তোমার জন্য স্পেশাল। তুমি এই দিনটা ক্যালেন্ডারে $eventName নামে সেভ করে রেখেছো। Have a good day!", TextToSpeech.QUEUE_FLUSH, null, "cal")
        }
        calendarHelper.startChecking()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    
    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        tts?.shutdown()
        if (::floatingView.isInitialized) windowManager.removeView(floatingView)
    }
}
