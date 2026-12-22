package com.example.personalfinance

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

object VoiceControl {

    const val REQUEST_RECORD_AUDIO = 4001
    const val ACTION_ASSISTANT_COMMAND = "com.example.personalfinance.ACTION_ASSISTANT_COMMAND"
    const val EXTRA_ASSISTANT_COMMAND = "assistant_command"

    fun handleAssistantIntent(
        context: Context,
        intent: Intent?,
        onCommandExecuted: () -> Unit = {}
    ): Boolean {
        if (intent == null) return false
        val command = when {
            intent.action == ACTION_ASSISTANT_COMMAND ->
                intent.getStringExtra(EXTRA_ASSISTANT_COMMAND)
                    ?: intent.getStringExtra(Intent.EXTRA_TEXT)
            intent.action == Intent.ACTION_VIEW ->
                intent.data?.getQueryParameter("cmd") ?: intent.data?.lastPathSegment
            intent.hasExtra(EXTRA_ASSISTANT_COMMAND) ->
                intent.getStringExtra(EXTRA_ASSISTANT_COMMAND)
            else -> null
        }?.trim().orEmpty()

        if (command.isEmpty()) return false
        handleCommandText(context, command, onCommandExecuted)
        return true
    }

    fun buildBar(
        activity: Activity,
        palette: ThemePalette,
        onCommandExecuted: () -> Unit
    ): LinearLayout {
        val bar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(18, 12, 18, 12)
            background = ThemeTokens.surfaceDrawable(palette.surfaceElevated, palette.border, 14f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
        }

        val status = TextView(activity).apply {
            text = "Voice: tap to speak (Google / Bixby ready)"
            textSize = 12f
            setTextColor(palette.textSecondary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val micBtn = TextView(activity).apply {
            text = "Mic"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.accent)
            setPadding(16, 6, 4, 6)
            setOnClickListener {
                startListening(activity, status, onCommandExecuted)
            }
        }

        bar.addView(status)
        bar.addView(micBtn)
        return bar
    }

    fun startListening(
        activity: Activity,
        statusView: TextView? = null,
        onCommandExecuted: () -> Unit = {}
    ) {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_RECORD_AUDIO
            )
            showToast(activity, "Grant microphone permission and tap Mic again")
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(activity)) {
            showToast(activity, "Speech recognition unavailable on this device")
            return
        }

        val recognizer = SpeechRecognizer.createSpeechRecognizer(activity)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        statusView?.text = "Listening..."
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                statusView?.text = "Voice: tap to speak"
            }

            override fun onError(error: Int) {
                statusView?.text = "Voice: tap to speak"
                showToast(activity, "Voice error ($error)")
                recognizer.destroy()
            }

            override fun onResults(results: Bundle?) {
                statusView?.text = "Voice: tap to speak"
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    handleCommandText(activity, spoken, onCommandExecuted)
                }
                recognizer.destroy()
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
    }

    internal fun handleCommandText(
        context: Context,
        raw: String,
        onCommandExecuted: () -> Unit
    ) {
        val text = raw.trim()
        val lower = text.lowercase(Locale.getDefault())

        when {
            "stop alarm" in lower -> {
                AlarmReceiver.stopActiveAlarm(context)
                showToast(context, "Alarm stopped")
                onCommandExecuted()
            }
            "open finance" in lower -> {
                context.startActivity(
                    Intent(context, FinanceActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
            }
            "open notes" in lower -> {
                context.startActivity(
                    Intent(context, NotesActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
            }
            "open home" in lower || "dashboard" in lower -> {
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                )
            }
            lower.startsWith("new note ") || lower.startsWith("create note ") -> {
                val title = text.substringAfter("note ").trim()
                if (title.isNotEmpty()) {
                    val notes = NoteStorage.loadNotes(context)
                    val mode = NoteStorage.loadSortMode(context)
                    notes.add(NoteItem(title = title, customOrder = notes.size))
                    NoteStorage.saveNotes(context, notes, mode)
                    showToast(context, "Added note: $title")
                    onCommandExecuted()
                }
            }
            lower.startsWith("expense ") -> {
                val parts = text.removePrefix("expense ").trim().split(" ", limit = 2)
                val amount = parts.firstOrNull()?.toDoubleOrNull()
                if (amount != null && amount > 0.0) {
                    val title = parts.getOrElse(1) { "Voice Expense" }.ifBlank { "Voice Expense" }
                    val entries = FinanceStorage.loadEntries(context)
                    entries.add(0, FinanceEntry(title = title, amount = amount, isIncome = false, category = "Survival"))
                    FinanceStorage.saveEntries(context, entries)
                    showToast(context, "Logged expense ₹$amount")
                    onCommandExecuted()
                }
            }
            else -> {
                showToast(context, "Heard: \"$text\"")
            }
        }
    }

    private fun showToast(context: Context, message: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        } else {
            Handler(Looper.getMainLooper()).post {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}