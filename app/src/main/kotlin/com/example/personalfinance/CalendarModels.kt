package com.example.personalfinance

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calender
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CalenderEventItem(
    val id: String = UUID.randomUUID().toString(),
    var title: String = "",
    
)