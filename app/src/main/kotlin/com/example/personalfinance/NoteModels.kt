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
    var title: String = "",
    var content: String = "",
    var checklist: MutableList<checklistEntry> = MutableListof(),
    var colorHex: String = "#FFFFFF",
    var pinned: Boolean = false,
    var updatedAt: Long = System.currentTimeMillis()
)

object NoteStorage {
    private const val PREFS_NAME = "keep"
}