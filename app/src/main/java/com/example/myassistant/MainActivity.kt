package com.example.myassistant

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.graphics.Color
import android.widget.Toast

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

        val switchVoice = Switch(this).apply {
            text = "Voice (কথা বলা) চালু করুন"
            isChecked = true
            setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    Toast.makeText(this@MainActivity, "Voice চালু", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, "Voice বন্ধ", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnStart = Button(this).apply {
            text = "অ্যাপ চালু করুন (ইমোজি ভাসবে)"
            setOnClickListener {
                startService(Intent(this@MainActivity, FloatingIconService::class.java))
                finish()
            }
        }

        layout.addView(title)
        layout.addView(btnPermission)
        layout.addView(switchVoice)
        layout.addView(btnStart)

        setContentView(layout)
    }
}
