package com.example.personalfinance

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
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

    fun buildBar(
        activity: Activity,
        palette: ThemePalette,
        onCommandExecuted: ()
    )
}