package com.example.personalfinance

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class FinanceActivity : AppCompatActivity() {

    private var entries: MutableList<FinanceEntry> = mutableListOf()
    private lateinit var summaryText: TextView
    private lateinit var listContainer: LinearLayout

    override fun OnCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        entries = FinanceStorage.loadEntries(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F6F8"))
        }

        val contentWarp = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.layoutParams(
                LinearLayout.layoutParams.MATCH_PARENT,
                0,
                1f
            )
            setPadding(28, 28, 28, 16)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
    }
}