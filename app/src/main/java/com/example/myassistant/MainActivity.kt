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
    private val selectedDays = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("MyAssistantPrefs", Context.MODE_PRIVATE)
        
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
            setBackgroundColor(Color.parseColor("#121212"))
        }

        val title = TextView(this).apply {
            text = "MyAssistant Dashboard"
            textSize = 26f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 30)
        }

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
                prefs.edit().putString("userName", nameInput.text.toString()).apply()
                Toast.makeText(this@MainActivity, "নাম সেভ হয়েছে", Toast.LENGTH_SHORT).show()
            }
        }

        val timeText = TextView(this).apply {
            text = "06:00 AM"
            textSize = 40f
            setTextColor(Color.parseColor("#64B5F6"))
            gravity = Gravity.CENTER
            setPadding(0, 40, 0, 40)
            setOnClickListener {
                val timePicker = TimePickerDialog(this@MainActivity, { _, h, m ->
                    selectedHour = h
                    selectedMinute = m
                    val isAm = h < 12
                    val hour12 = if (h == 0) 12 else if (h > 12) h - 12 else h
                    text = String.format("%02d:%02d %s", hour12, m, if (isAm) "AM" else "PM")
                }, selectedHour, selectedMinute, false)
                timePicker.show()
            }
        }

        val daysLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 30)
        }
        val daysOfWeek = listOf("S", "M", "T", "W", "T", "F", "S")
        for ((index, day) in daysOfWeek.withIndex()) {
            val btn = Button(this).apply {
                text = day
                setBackgroundColor(Color.parseColor("#333333"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    val dayName = when(index) {
                        0 -> "Sunday"
                        1 -> "Monday"
                        2 -> "Tuesday"
                        3 -> "Wednesday"
                        4 -> "Thursday"
                        5 -> "Friday"
                        else -> "Saturday"
                    }
                    if (selectedDays.contains(dayName)) {
                        selectedDays.remove(dayName)
                        setBackgroundColor(Color.parseColor("#333333"))
                    } else {
                        selectedDays.add(dayName)
                        setBackgroundColor(Color.parseColor("#64B5F6"))
                    }
                }
            }
            daysLayout.addView(btn)
        }

        val alarmTaskInput = EditText(this).apply {
            hint = "অ্যালার্মের কাজ (যেমন: পড়া)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setPadding(0, 20, 0, 10)
        }

        val btnAlarm = Button(this).apply {
            text = "Save Alarm"
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setOnClickListener {
                val taskName = alarmTaskInput.text.toString().ifEmpty { "কাজ" }
                if (selectedDays.isEmpty()) {
                    Toast.makeText(this@MainActivity, "অন্তত একটি দিন সিলেক্ট করুন!", Toast.LENGTH_SHORT).show()
                } else {
                    setAlarm(selectedHour, selectedMinute, taskName)
                }
            }
        }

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
                if (isChecked) startService(Intent(this@MainActivity, FloatingIconService::class.java))
                else stopService(Intent(this@MainActivity, FloatingIconService::class.java))
            }
        }

        val btnStart = Button(this).apply {
            text = "অ্যাপ চালু করুন"
            setBackgroundColor(Color.parseColor("#FF9800"))
            setOnClickListener {
                startService(Intent(this@MainActivity, FloatingIconService::class.java))
                finish()
            }
        }

        layout.addView(title)
        layout.addView(nameInput)
        layout.addView(btnSaveName)
        layout.addView(timeText)
        layout.addView(daysLayout)
        layout.addView(alarmTaskInput)
        layout.addView(btnAlarm)
        layout.addView(btnPermission)
        layout.addView(btnCalendar)
        layout.addView(switchEmoji)
        layout.addView(btnStart)

        setContentView(ScrollView(this).apply { addView(layout) })
    }

    private fun setAlarm(hour: Int, minute: Int, taskName: String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java)
        intent.putExtra("ALARM_TASK", taskName)
        
        val pendingIntent = PendingIntent.getBroadcast(
            this, 0, intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        }
        Toast.makeText(this, "অ্যালার্ম সেট হয়েছে: $taskName", Toast.LENGTH_SHORT).show()
    }
}
