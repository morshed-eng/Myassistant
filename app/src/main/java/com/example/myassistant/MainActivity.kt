package com.example.myassistant

import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import android.graphics.Color
import java.util.Calendar

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 50, 50, 50)
            setBackgroundColor(Color.parseColor("#F0F0F0"))
        }

        val title = TextView(this).apply {
            text = "MyAssistant Dashboard"
            textSize = 24f
            setTextColor(Color.BLACK)
        }

        val btnPermission = Button(this).apply {
            text = "Permissions দিন"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "Overlay Permission দেওয়া আছে", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val switchVideo = Switch(this).apply {
            text = "ভিডিও ভাসান (On/Off)"
            isChecked = true
        }

        val switchVoice = Switch(this).apply {
            text = "ভয়েস (On/Off)"
            isChecked = true
        }

        // কাস্টম অ্যালার্ম বাটন
        val btnAlarm = Button(this).apply {
            text = "কাস্টম অ্যালার্ম সেট করুন"
            setOnClickListener {
                val calendar = Calendar.getInstance()
                val hour = calendar.get(Calendar.HOUR_OF_DAY)
                val minute = calendar.get(Calendar.MINUTE)
                
                val timePicker = TimePickerDialog(this@MainActivity, { _, h, m ->
                    setCustomAlarm(h, m)
                }, hour, minute, true)
                timePicker.show()
            }
        }

        val btnStart = Button(this).apply {
            text = "অ্যাপ চালু করুন"
            setOnClickListener {
                startService(Intent(this@MainActivity, FloatingIconService::class.java))
                finish()
            }
        }

        layout.addView(title)
        layout.addView(btnPermission)
        layout.addView(switchVideo)
        layout.addView(switchVoice)
        layout.addView(btnAlarm)
        layout.addView(btnStart)

        setContentView(layout)
    }

    private fun setCustomAlarm(hour: Int, minute: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java)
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
        Toast.makeText(this, "অ্যালার্ম সেট হয়েছে!", Toast.LENGTH_SHORT).show()
    }
}
