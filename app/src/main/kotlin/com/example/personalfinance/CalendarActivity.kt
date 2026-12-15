package com.example.personalfinance

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Calendar

class CalendarActivity : AppCompatActivity() {

    private var allEvents: MutableList<CalendarEventItem> = mutableListOf()
    private var selectedDayStartMillis: Long = CalendarStorage.dayStartMillis(System.currentTimeMillis())
    private lateinit var agendaContainer: LinearLayout
    private lateinit var selectedDateLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        allEvents = CalendarStorage.loadEvents(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F6F8"))
            setPadding(32, 32, 32, 32)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 16)
        }

        val backBtn = Button(this).apply {
            text = "← Back"
            setOnClickListener { finish() }
        }

        val titleView = TextView(this).apply {
            text = "Calendar & Alarms"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
            setPadding(20, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val addBtn = Button(this).apply {
            text = "+ Event"
            setOnClickListener { openCreateEventDialog() }
        }

        topBar.addView(backBtn)
        topBar.addView(titleView)
        topBar.addView(addBtn)
        root.addView(topBar)

        val dateBanner = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 16, 20, 16)
            background = roundedBg("#FFFFFF", "#DADCE0", 20f)
        }

        selectedDateLabel = TextView(this).apply {
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#1A73E8"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val pickDateBtn = Button(this).apply {
            text = "Pick Date"
            setOnClickListener { showDatePicker() }
        }

        dateBanner.addView(selectedDateLabel)
        dateBanner.addView(pickDateBtn)
        root.addView(dateBanner)

        val dayStripScroll = HorizontalScrollView(this).apply {
            setPadding(0, 16, 0, 16)
        }
        val dayStripRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val todayStart = CalendarStorage.dayStartMillis(System.currentTimeMillis())
        for (offset in 0 until 7) {
            val dayMillis = todayStart + (offset * 86_400_000L)
            val cal = Calendar.getInstance().apply { timeInMillis = dayMillis }
            val shortDay = when (offset) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
            }
            val dayBtn = Button(this).apply {
                text = shortDay
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    rightMargin = 12
                }
                setOnClickListener {
                    selectedDayStartMillis = dayMillis
                    refreshAgenda()
                }
            }
            dayStripRow.addView(dayBtn)
        }
        dayStripScroll.addView(dayStripRow)
        root.addView(dayStripScroll)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        agendaContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scrollView.addView(agendaContainer)
        root.addView(scrollView)

        setContentView(root)
        refreshAgenda()
    }

    private fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = selectedDayStartMillis }
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                val chosen = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                selectedDayStartMillis = CalendarStorage.dayStartMillis(chosen.timeInMillis)
                refreshAgenda()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun openCreateEventDialog() {
        val dialogLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 16)
        }

        val titleInput = EditText(this).apply {
            hint = "Event or reminder title (e.g., Rent Due)"
        }
        dialogLayout.addView(titleInput)

        val tagInput = EditText(this).apply {
            hint = "Tag (e.g., Bill, Savings, Note)"
            setText("Finance")
        }
        dialogLayout.addView(tagInput)

        val notesInput = EditText(this).apply {
            hint = "Details or note..."
            minLines = 2
        }
        dialogLayout.addView(notesInput)

        val defaultCal = Calendar.getInstance().apply {
            timeInMillis = selectedDayStartMillis
            val now = Calendar.getInstance()
            set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, now.get(Calendar.MINUTE))
            add(Calendar.MINUTE, 5)
        }
        var chosenMillis = defaultCal.timeInMillis

        val timeBtn = Button(this).apply {
            text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
            setOnClickListener {
                val c = Calendar.getInstance().apply { timeInMillis = chosenMillis }
                TimePickerDialog(
                    this@CalendarActivity,
                    { _, hourOfDay, minute ->
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = chosenMillis
                            set(Calendar.HOUR_OF_DAY, hourOfDay)
                            set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0)
                        }
                        chosenMillis = updated.timeInMillis
                        text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
                    },
                    c.get(Calendar.HOUR_OF_DAY),
                    c.get(Calendar.MINUTE),
                    false
                ).show()
            }
        }
        dialogLayout.addView(timeBtn)

        val alarmCheckBox = CheckBox(this).apply {
            text = "Trigger real Clock Alarm on Android"
            isChecked = true
        }
        dialogLayout.addView(alarmCheckBox)

        AlertDialog.Builder(this)
            .setTitle("New Calendar Event")
            .setView(dialogLayout)
            .setPositiveButton("Save") { _, _ ->
                val cleanTitle = titleInput.text.toString().trim()
                if (cleanTitle.isEmpty()) {
                    Toast.makeText(this, "Enter an event title", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val item = CalendarEventItem(
                    title = cleanTitle,
                    notes = notesInput.text.toString().trim(),
                    startAtMillis = chosenMillis,
                    alarmEnabled = alarmCheckBox.isChecked,
                    amountTag = tagInput.text.toString().trim()
                )
                allEvents.add(item)
                CalendarStorage.saveEvents(this, allEvents)
                CalendarAlarmScheduler.scheduleEventAlarm(this, item)
                selectedDayStartMillis = CalendarStorage.dayStartMillis(item.startAtMillis)
                refreshAgenda()
                Toast.makeText(this, "Event saved", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun refreshAgenda() {
        selectedDateLabel.text = CalendarStorage.formatDateLabel(selectedDayStartMillis)
        agendaContainer.removeAllViews()

        val dayEndMillis = selectedDayStartMillis + 86_400_000L
        val dayEvents = allEvents
            .filter { it.startAtMillis in selectedDayStartMillis until dayEndMillis }
            .sortedBy { it.startAtMillis }

        if (dayEvents.isEmpty()) {
            val emptyMsg = TextView(this).apply {
                text = "No events scheduled for this day. Tap '+ Event' to add one."
                textSize = 14f
                setTextColor(Color.parseColor("#5F6368"))
                gravity = Gravity.CENTER
                setPadding(0, 48, 0, 24)
            }
            agendaContainer.addView(emptyMsg)
            return
        }

        for (event in dayEvents) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 20, 24, 20)
                background = roundedBg("#FFFFFF", "#DADCE0", 20f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 16
                }
            }

            val headerLine = TextView(this).apply {
                val alarmBadge = if (event.alarmEnabled) "Alarm ON" else "No Alarm"
                val tagPart = if (event.amountTag.isNotBlank()) " • ${event.amountTag}" else ""
                text = "${CalendarStorage.formatTimeLabel(event.startAtMillis)}  $alarmBadge$tagPart"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1A73E8"))
            }
            card.addView(headerLine)

            val eventTitle = TextView(this).apply {
                text = event.title
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#202124"))
                setPadding(0, 6, 0, 4)
            }
            card.addView(eventTitle)

            if (event.notes.isNotBlank()) {
                val notesView = TextView(this).apply {
                    text = event.notes
                    textSize = 14f
                    setTextColor(Color.parseColor("#3C4043"))
                    setPadding(0, 0, 0, 10)
                }
                card.addView(notesView)
            }

            val actionRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }

            val toggleAlarmBtn = Button(this).apply {
                text = if (event.alarmEnabled) "Alarm Off" else "Alarm On"
                setOnClickListener {
                    event.alarmEnabled = !event.alarmEnabled
                    CalendarStorage.saveEvents(this@CalendarActivity, allEvents)
                    CalendarAlarmScheduler.scheduleEventAlarm(this@CalendarActivity, event)
                    refreshAgenda()
                }
            }

            val deleteBtn = Button(this).apply {
                text = "Delete"
                setOnClickListener {
                    CalendarAlarmScheduler.cancelEventAlarm(this@CalendarActivity, event.id)
                    allEvents.removeAll { it.id == event.id }
                    CalendarStorage.saveEvents(this@CalendarActivity, allEvents)
                    refreshAgenda()
                }
            }

            actionRow.addView(toggleAlarmBtn)
            actionRow.addView(deleteBtn)
            card.addView(actionRow)

            agendaContainer.addView(card)
        }
    }

    private fun roundedBg(fillHex: String, strokeHex: String, radiusPx: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(Color.parseColor(fillHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }
}