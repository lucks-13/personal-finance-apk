package com.example.personalfinance

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var dashboardContent: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if(::dashboardContent.isInitialized) {
            renderDashboardCards()
        }
    }

    private fun buildScreen() {
        val root = LinearLayout.VERTICAL
        setBackgroundColor(Color.parseColor("#F5F6F8"))
    }

    val scrollView = ScrollView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        )
        setPadding(28, 28, 28, 28)
    }

    dashboardContent = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    scrollView.addView(dashboardContent)
    root.addView(scrollView)

    val bottomBar = UiShell.buildBottomNavBar(
        activity = this,
        currentSection = AppSection.DASHBOARD,
        onQuickCreateNote = { isChecklist ->
            startActivity(Intent(this, NotesActivity::class.java).putExtra("OPEN_NEW_CHECKLIST", isChecklist))
        },
        onQuickCreateEvent = {
            startActivity(Intent(this, CalendarActivity::class.java).putExtra("OPEN_NEW_EVENT", true))
        }
    )
    root.addView(bottomBar)

    setContentView(root)
    renderDashboardCards()
    }

    private fun renderDashboardCards() {
        dashboardContent.removeAllViews()

        val title = TextView(this).apply {
            text = "Dashboard"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
    }
    dashboardContent.addView(title)

    val subtitle = TextView(this).apply {
        text = "Upcoming events, alarms & pinned notes"
        textSize = 13f
        setTextColor(Color.parseColor("#5F6368"))
        setPadding(0, 4, 0, 14)
    }
    dashboardContent.addView(subtitle)

    val alarmCard = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(22, 18, 22, 18)
        background = UiShell.cardDrawable("#FFFFFF", "#DADCE0", 20f)
    }
    val alarmHeader = TextView(this).apply {
        text = "Alarm Quick Controls"
        textSize = 15f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor("#202124"))
        setPadding(0, 0, 0, 10)
    }
    val btnRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val test30Btn = Button(this).apply {
        text = "30s Test Alarm"
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = 8
        }
        setOnClickListener { scheduleTestAlarm(delayMillis = 30_000L) }
    }
    val stopBtn = Button(this).apply {
        text = "Stop Alarm"
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            leftMargin = 8
        }
        setOnClickListener {
            AlarmReceiver.stopActiveAlarm(this@MainActivity)
            Toast.makeText(this@MainActivity, "Alarm stopped", Toast.LENGTH_SHORT).show()
        }
    }
    btnRow.addView(test30Btn)
    btnRow.addView(stopBtn)
    alarmCard.addView(alarmHeader)
    alarmCard.addView(btnRow)
    dashboardContent.addView(alarmCard)

    dashboardContent.addView(UiShell.sectionLabel(thi))

    private fun scheduleTestAlarm(delayMillis: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Enable Alarms & reminders permission", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
            return
        }

        val triggerAtMillis = System.currentTimeMillis() + delayMillis

        val receiverIntent = Intent(this, AlarmReceiver::class.java)
        val alarmPendingIntent = PendingIntent.getBroadcast(
            this,
            2001,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(this, MainActivity::class.java)
        val showPendingIntent = PendingIntent.getActivity(
            this,
            2002,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
        alarmManager.setAlarmClock(alarmClockInfo, alarmPendingIntent)

        Toast.makeText(this, "Alarm set for 30 seconds", Toast.LENGTH_SHORT).show()
    }
}