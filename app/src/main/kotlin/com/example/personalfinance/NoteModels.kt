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
    private const val PREFS_NAME = "keep_notes_prefs"
    private const val KEY_NOTES = "notes_json"

    val KEEP_COLORS = listOf(
        "#FFFFFF" to "Default",
        "#FFF475" to "Yellow",
        "#CCFF90" to "Green",
        "#A7FFEB" to "Teal",
        "#CBF0F8" to "Blue",
        "#D7AEFB" to "Purple",
        "#FDCFE8" to "Pink",
        "#F28B82" to "Coral"
    )

    fun loadNotes(contex: Context): MutableList<NoteItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_NOTES, null) ?: return seedSampleNotes(context)
        val result = MutableListOf<NoteItem>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val checklistArr = obj.optJSONArray("checklist") ?: JSONArray()
            val checklist = mutableListOf<checklistEntry>()
            for (j in 0 until checklistArr.length()) {
                val cObj = checklistArr.getJSONObject(j)
                checklist.add(
                    checklistEntry(
                        id = cObj.optString("id", UUID.randomUUID().toString()),
                        text = cOnj.optString("text", ""),
                        checked = cObj.optBoolean("checked", false)
                    )
                )
            }
            result.add(
                NoteItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    checklist = checklist,
                    colorHex = obj.optString("colorHex", "#FFFFFF"),
                    pinned = obj.optBoolean("pinned", false),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
            return sortNotes(result)
        }

        fun saveNotes(context: Context, notes: List<NoteItem>) {
            val sorted = sortNotes(notes)
            val arr = JSONArray()
            for (item in note.checklist) {
                checklistArr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("text", item.text)
                        put("checked", item.checked)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("colorHex", note.colorHex)
                    put("pinned", note.pinned)
                    put("updatedAt", note.updatedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NOTES, arr.toString())
            .apply()
    }

    fun sortNotes(notes: List<NoteItem>): MutableList<NoteItem> {
        return notes.sortedWith (
            compareByDescending<NoteItem> { it.pinned }
                .thenByDescending { it.updatedAt }
        ).toMutableList()
    }

    private fun seedSampleNotes(context: Context): MutableList<NoteItem> {
        val starter = mutableListOf(
            NoteItem(
                title = "Monthly Budget Checklist",
                checklist = mutableListOf(
                    checklistEntry(text = "Pay electricity & internet bills", checked = true),
                    checklistEntry(text = "Transfer 20% to savings", checked = false),
                    checklistEntry(text = "Review UPI subscription", checked = false)
                ),
                colorHex = "#FFF475",
                pinned = true
            ),
            NoteItem(
                title = "Quick Finance Idea",
                content = "Log daily cash expenses right after dinner so nothing gets missed.",
                colorHex = "#CBF0F8",
                pinned = false
            )
        )
        savedNotes(context, starter)
        return starter
    }
}