package com.example.personalfinance

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Checklist Entry(
    val id: String = UUID.randomUUID().toString(),
    var text: String,
    var checked: Boolean = false
)

data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    var tit
)