package com.example.myassistant

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.speech.tts.TextToSpeech
import java.util.Locale

class AlarmReceiver : BroadcastReceiver() {
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null

    override fun onReceive(context: Context, intent: Intent) {
        val taskName = intent.getStringExtra("ALARM_TASK") ?: "কাজ"
        val prefs = context.getSharedPreferences("MyAssistantPrefs", Context.MODE_PRIVATE)
        val userName = prefs.getString("userName", "বন্ধু") ?: "বন্ধু"

        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                val msg = "$userName, সময় হয়ে গেছে, তোমার $taskName করার কথা ছিল। উঠো। উঠে এই অ্যালার্ম বন্ধ করো। Hello Hello"
                tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "alarm")
            }
        }

        try {
            val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            mediaPlayer = MediaPlayer.create(context, ringtoneUri)
            mediaPlayer?.start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
