package com.example.myassistant

import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.TextView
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
    private lateinit var iconView: TextView
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var tts: TextToSpeech? = null
    private var lastBatteryLevel = -1

    private val icons = listOf("🙂","😇","😊","😄","😃","😘","😌","😋","😛","🤗","😶","🙄","😶‍🌫","😗","😄","🙃","🤧","😷","🥸")

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        showFloatingIcon()
        setupTts()
        startScreenTimeTracker()
        registerReceivers()
        startCalendarCheck()
        startBatteryMonitor()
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

    private fun showFloatingIcon() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        iconView = TextView(this).apply {
            text = icons[0]
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 60f)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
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
                        7 -> "your screen time hit 7 hours today, put the phone down now! 😒"
                        8 -> "your screen time hit 8 hours today, are you serious? 😤"
                        9 -> "your screen time hit 9 hours today, enough now! 😑"
                        10 -> "your screen time hit 10 hours today, stop it right now! 😠"
                        11 -> "your screen time hit 11 hours today, i am really angry now! 😡"
                        12 -> "your screen time hit 12 hours today, put the phone down or else! 🤬"
                        13 -> "your screen time hit 13 hours today, have you lost your mind? 😵"
                        14 -> "your screen time hit 14 hours today, i said put it down! 🤯"
                        15 -> "your screen time hit 15 hours today, this is too much now! 😖"
                        16 -> "your screen time hit 16 hours today, stop staring at the phone! 😫"
                        17 -> "your screen time hit 17 hours today, i am done telling you! 💥"
                        18 -> "your screen time hit 18 hours today, put it down right now! 🔥"
                        19 -> "your screen time hit 19 hours today, do you even hear me? 😤"
                        20 -> "your screen time hit 20 hours today, this is not funny anymore! 😩"
                        21 -> "your screen time hit 21 hours today, enough is enough! 😑"
                        22 -> "your screen time hit 22 hours today, i will take the phone away! 🙄"
                        23 -> "your screen time hit 23 hours today, last warning! 💣"
                        24 -> "your screen time hit 24 hours today, full day on phone, seriously? 😵"
                        else -> "your screen time hit $hours hours today"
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

    // আপনি যে কোডটা চেয়েছিলেন, সেটা এখানে বসানো হলো
    private fun registerReceivers() {
        val prefs = getSharedPreferences("MyAssistantPrefs", Context.MODE_PRIVATE)
        val userName = prefs.getString("userName", "") ?: ""

        val callReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val state = intent?.getStringExtra(TelephonyManager.EXTRA_STATE)
                if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                    val incomingNumber = intent?.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                    val callerName = incomingNumber ?: "Unknown"
                    val msg = if (userName.isNotEmpty()) {
                        "$userName, your $callerName called you"
                    } else {
                        "your $callerName called you"
                    }
                    tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "call")
                }
            }
        }
        val callFilter = IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(callReceiver, callFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(callReceiver, callFilter)
        }
    }

    private fun startBatteryMonitor() {
        scope.launch {
            while (isActive) {
                val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
                val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                
                if (lastBatteryLevel == -1) {
                    lastBatteryLevel = level
                } else {
                    if (level >= lastBatteryLevel + 10) {
                        lastBatteryLevel = level
                        tts?.speak("your battery is at $level percent", TextToSpeech.QUEUE_FLUSH, null, "bat")
                    }
                    else if (level <= lastBatteryLevel - 10) {
                        lastBatteryLevel = level
                        tts?.speak("your battery is at $level percent", TextToSpeech.QUEUE_FLUSH, null, "bat")
                    }
                }
                delay(10_000L)
            }
        }
    }

    private fun startCalendarCheck() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            val calendarHelper = CalendarHelper(this) { eventName ->
                tts?.speak("Good morning! আজকের দিনটা তোমার জন্য স্পেশাল। তুমি এই দিনটা ক্যালেন্ডারে $eventName নামে সেভ করে রেখেছো. Have a good day!", TextToSpeech.QUEUE_FLUSH, null, "cal")
            }
            calendarHelper.startChecking()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        tts?.shutdown()
        if (::floatingView.isInitialized) windowManager.removeView(floatingView)
    }
}
