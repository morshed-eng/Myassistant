package com.example.myassistant

import android.content.Context
import android.provider.CalendarContract
import kotlinx.coroutines.*
import java.util.Calendar

class CalendarHelper(private val context: Context, private val onEventFound: (String) -> Unit) {
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    fun startChecking() {
        scope.launch {
            while (isActive) {
                checkTodayEvents()
                delay(60 * 60 * 1000L) // প্রতি ১ ঘণ্টায় চেক করবে
            }
        }
    }

    private fun checkTodayEvents() {
        val startMillis = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val endMillis = startMillis + 24 * 60 * 60 * 1000

        val projection = arrayOf(CalendarContract.Events.TITLE)
        val selection = "(${CalendarContract.Events.DTSTART} >= ?) AND (${CalendarContract.Events.DTSTART} <= ?)"
        val selectionArgs = arrayOf(startMillis.toString(), endMillis.toString())

        val cursor = context.contentResolver.query(CalendarContract.Events.CONTENT_URI, projection, selection, selectionArgs, null)
        cursor?.use {
            while (it.moveToNext()) {
                val title = it.getString(0)
                if (title != null) {
                    onEventFound(title)
                }
            }
        }
    }
}
