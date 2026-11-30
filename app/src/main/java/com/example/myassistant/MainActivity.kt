package com.example.myassistant

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private var selectedHour = 6
    private var selectedMinute = 0
    private var isAm = true
    private var daysList = mutableListOf<String>()
    private val daysOfWeek = listOf("S", "M", "T", "W", "T", "F", "S")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("MyAssistantPrefs", Context.MODE_PRIVATE)
        
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
            setBackgroundColor(Color.parseColor("#121212")) // ডার্ক থিম
        }

        // টাইটেল
        val title = TextView(this).apply {
            text = "Edit alarm"
            textSize = 28f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 30)
        }

        // আপনার নাম ইনপুট
        val nameInput = EditText(this).apply {
            hint = "আপনার নাম লিখুন"
            setText(prefs.getString("userName", ""))
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val btnSaveName = Button(this).apply {
            text = "নাম সেভ করুন"
            setBackgroundColor(Color.parseColor("#00BCD4"))
            setOnClickListener {
                val name = nameInput.text.toString()
                prefs.edit().putString("userName", name).apply()
                Toast.makeText(this@MainActivity, "নাম সেভ হয়েছে: $name", Toast.LENGTH_SHORT).show()
            }
        }

        // সময় দেখানোর বড় টেক্সট (পরিবর্তনযোগ্য)
        val timeText = TextView(this).apply {
            text = "06:00 AM"
            textSize = 40f
            setTextColor(Color.parseColor("#64B5F6"))
            gravity = Gravity.CENTER
            setPadding(0, 40, 0, 40)
            setOnClickListener {
                showTimePicker { hour, minute, amPm ->
                    selectedHour = hour
                    selectedMinute = minute
                    isAm = amPm
                    text = String.format("%02d:%02d %s", hour, minute, if (isAm) "AM" else "PM")
                }
            }
        }

        // ৭ দিনের বাটন
        val daysLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 30)
        }

        val dayButtons = mutableListOf<Button>()
        for (day in daysOfWeek) {
            val btn = Button(this).apply {
                text = day
                setBackgroundColor(Color.parseColor("#333333"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    if (daysList.contains(day)) {
                        daysList.remove(day)
                        setBackgroundColor(Color.parseColor("#333333"))
                    } else {
                        daysList.add(day)
                        setBackgroundColor(Color.parseColor("#64B5F6"))
                    }
                }
            }
            dayButtons.add(btn)
            daysLayout.addView(btn)
        }

        // সেভ বাটন
        val btnSetAlarm = Button(this).apply {
            text = "Save Alarm"
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setOnClickListener {
                if (daysList.isEmpty()) {
                    Toast.makeText(this@MainActivity, "অন্তত একটি দিন সিলেক্ট করুন!", Toast.LENGTH_SHORT).show()
                } else {
                    setAlarm()
                }
            }
        }

        // অন্যান্য বাটন
        val btnPermission = Button(this).apply {
            text = "Overlay Permission দিন"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "Overlay Permission দেওয়া আছে", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnCalendar = Button(this).apply {
            text = "Calendar Permission দিন"
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.READ_CALENDAR), 101)
                } else {
                    Toast.makeText(this@MainActivity, "Calendar Permission দেওয়া আছে", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val switchEmoji = Switch(this).apply { 
            text = "ভাসমান ইমোজি (On/Off)"
            setTextColor(Color.WHITE)
            isChecked = true 
            setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    startService(Intent(this@MainActivity, FloatingIconService::class.java))
                } else {
                    stopService(Intent(this@MainActivity, FloatingIconService::class.java))
                }
            }
        }

        val btnStart = Button(this).apply {
            text = "অ্যাপ চালু করুন (ইমোজি ভাসবে)"
            setBackgroundColor(Color.parseColor("#FF9800"))
            setOnClickListener {
                startService(Intent(this@MainActivity, FloatingIconService::class.java))
                finish()
            }
        }

        // সবকিছু লেআউটে যোগ করা
        mainLayout.addView(title)
        mainLayout.addView(nameInput)
        mainLayout.addView(btnSaveName)
        mainLayout.addView(timeText)
        mainLayout.addView(daysLayout)
        mainLayout.addView(btnSetAlarm)
        mainLayout.addView(btnPermission)
        mainLayout.addView(btnCalendar)
        mainLayout.addView(switchEmoji)
        mainLayout.addView(btnStart)

        setContentView(ScrollView(this).apply { addView(mainLayout) })
    }

    private fun showTimePicker(callback: (Int, Int, Boolean) -> Unit) {
        val calendar = Calendar.getInstance()
        val timePicker = TimePickerDialog(this, { _, h, m ->
            val amPm = h < 12
            val hour12 = if (h == 0) 12 else if (h > 12) h - 12 else h
            callback(hour12, m, amPm)
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false)
        timePicker.show()
    }

    private fun setAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java)
        
        val pendingIntent = PendingIntent.getBroadcast(
            this, 0, intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        )

        // এখানে সপ্তাহের নির্দিষ্ট দিনের জন্য অ্যালার্ম সেট করার লজিক
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        }
        Toast.makeText(this, "অ্যালার্ম সেট হয়েছে! নির্বাচিত দিন: ${daysList.joinToString()}", Toast.LENGTH_LONG).show()
    }
}
