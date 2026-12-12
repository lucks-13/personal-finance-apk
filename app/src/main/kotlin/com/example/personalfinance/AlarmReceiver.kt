package com.example.personalfinance

import android.content.BroardcastReceiver
import android.content.Content
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager

class AlarmReceiver : BroardcastReceiver() {
    override fun onReceive(context: Context, intent:Intent) {
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        
        val ringtone = RingtoneManager.getRingtone(context, alarmUri)
        ringtone?.AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        ringtone?.play() 
    }
}