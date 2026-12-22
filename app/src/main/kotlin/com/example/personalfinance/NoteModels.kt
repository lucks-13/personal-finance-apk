package com.example.personalfinance

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class NoteSortMode(val label: String) {
    CUSTOM("Custom"),
    DATE_CREATED("Date created"),
    DATE_MODIFIED("Date modified")
}

enum class TextStyleMode(val label: String) {
    H1("H1"),
    H2("H2"),
    BODY("Aa")
}

data class ChecklistEntry(
    val id: String = UUID.randomUUID().toString(),
    var text: String,
    var checked: Boolean = false
)

data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    var title: String = "",
    var content: String = "",
    val checklist: MutableList<ChecklistEntry> = mutableListOf(),
    var colorHex: String = "SLOT_0",
    var pinned: Boolean = false,
    var archived: Boolean = false,
    var reminderAtMillis: Long? = null,
    var remainderRing: Boolean = true,
    val remainderDays: MutableList<Int> = mutableListOf(),
    val labels: MutableList<String> = mutableListOf(),
    var textStyle: TextStyleMode = TextStyleMode.BODY,
    var isBold: Boolean = false,
    var isItalic: Boolean = false,
    var isUnderlined: Boolean = false,
    var imageUri: String = "",
    var audioUri: String = "",
    var customOrder: Int = 0,
    var createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis()
)

object NoteStorage {
    private const val PREFS_NAME = "keep_notes_prefs"
    private const val KEY_NOTES = "notes_json"
    private const val KEY_SORT_MODE = "sort_mode"

    val NOTE_COLOR_SLOTS = listOf(
        "SLOT_0" to "Default",
        "SLOT_1" to "Sage",
        "SLOT_2" to "Sand",
        "SLOT_3" to "Amber",
        "SLOT_4" to "Clay",
        "SLOT_5" to "Slate"
    )

    fun normalizeColorSlot(raw: String?): String {
        val value = raw?.trim()?.uppercase(Locale.ROOT).orEmpty()
        if (NOTE_COLOR_SLOTS.any { it.first == value }) return value
        return when (value) {
            "", "#FFFFFF" -> "SLOT_0"
            "#29543B", "#1E524E", "#B8CCA0", "#B6C9BE", "#D2DFC2", "#CCE0D8" -> "SLOT_1"
            "#CBF0F8", "#E6E2D3", "#FFE4D1" -> "SLOT_2"
            "#FFF475", "#7A5214", "#E3CFA1", "#F7D49E" -> "SLOT_3"
            "#7C2D36", "#6E3524", "#632E52", "#FFC9A8", "#DFC1A6" -> "SLOT_4"
            "#244866", "#483366", "#BAC8CE", "#D4DFEA" -> "SLOT_5"
            else -> "SLOT_0"
        }
    }

    fun loadSortMode(context: Context): NoteSortMode {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SORT_MODE, NoteSortMode.CUSTOM.name)
        return NoteSortMode.entries.firstOrNull { it.name == raw } ?: NoteSortMode.CUSTOM
    }

    fun saveSortMode(context: Context, mode: NoteSortMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SORT_MODE, mode.name)
            .apply()
    }

    fun loadNotes(context: Context): MutableList<NoteItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_NOTES, null) ?: return seedSampleNotes(context)
        val result = mutableListOf<NoteItem>()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val checklistArr = obj.optJSONArray("checklist") ?: JSONArray()
            val checklist = mutableListOf<ChecklistEntry>()
            for (j in 0 until checklistArr.length()) {
                val cObj = checklistArr.getJSONObject(j)
                checklist.add(
                    ChecklistEntry(
                        id = cObj.optString("id", UUID.randomUUID().toString()),
                        text = cObj.optString("text", ""),
                        checked = cObj.optBoolean("checked", false)
                    )
                )
            }
            val labels = mutableListOf<String>()
            val labelsArr = obj.optJSONArray("labels") ?: JSONArray()
            for (j in 0 until labelsArr.length()) {
                val l = labelsArr.optString(j, "").trim()
                if (l.isNotEmpty()) labels.add(l)
            }
            val styleName = obj.optString("textStyle", TextStyleMode.BODY.name)
            val style = TextStyleMode.entries.firstOrNull { it.name == styleName } ?: TextStyleMode.BODY
            val rem = if (obj.has("reminderAtMillis") && !obj.isNull("reminderAtMillis")) {
                obj.optLong("reminderAtMillis")
            } else {
                null
            }
            val remDays = mutableListOf<Int>()
            val remDaysArr = obj.optJSONArray("remainderDays") ?: JSONArray()
            for (j in 0 until remDaysArr.length()) {
                remDays.add(remDaysArr.optInt(j))
            }
            result.add(
                NoteItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    checklist = checklist,
                    colorHex = normalizeColorSlot(obj.optString("colorHex", "SLOT_0")),
                    pinned = obj.optBoolean("pinned", false),
                    archived = obj.optBoolean("archived", false),
                    reminderAtMillis = rem,
                    remainderRing = obj.optBoolean("remainderRing", true),
                    remainderDays = remDays,
                    labels = labels,
                    textStyle = style,
                    isBold = obj.optBoolean("isBold", false),
                    isItalic = obj.optBoolean("isItalic", false),
                    isUnderlined = obj.optBoolean("isUnderlined", false),
                    imageUri = obj.optString("imageUri", ""),
                    audioUri = obj.optString("audioUri", ""),
                    customOrder = obj.optInt("customOrder", i),
                    createdAt = obj.optLong("createdAt", obj.optLong("updatedAt", System.currentTimeMillis())),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }
        return sortNotes(result, loadSortMode(context))
    }

    fun saveNotes(context: Context, notes: List<NoteItem>, mode: NoteSortMode = NoteSortMode.CUSTOM) {
        val sorted = sortNotes(notes, mode)
        val arr = JSONArray()
        sorted.forEachIndexed { index, note ->
            note.customOrder = index
            note.colorHex = normalizeColorSlot(note.colorHex)
            val checklistArr = JSONArray()
            for (item in note.checklist) {
                checklistArr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("text", item.text)
                        put("checked", item.checked)
                    }
                )
            }
            val labelsArr = JSONArray()
            for (label in note.labels) labelsArr.put(label)

            arr.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("checklist", checklistArr)
                    put("colorHex", note.colorHex)
                    put("pinned", note.pinned)
                    put("archived", note.archived)
                    val remDaysArr = JSONArray()
                    for (d in note.remainderDays) remDaysArr.put(d)
                    if (note.reminderAtMillis != null) put("reminderAtMillis", note.reminderAtMillis)
                    else put("reminderAtMillis", JSONObject.NULL)
                    put("reminderRing", note.remainderRing)
                    put("reminderDays", remDaysArr)
                    put("labels", labelsArr)
                    put("textStyle", note.textStyle.name)
                    put("isBold", note.isBold)
                    put("isItalic", note.isItalic)
                    put("isUnderlined", note.isUnderlined)
                    put("imageUri", note.imageUri)
                    put("audioUri", note.audioUri)
                    put("customOrder", note.customOrder)
                    put("createdAt", note.createdAt)
                    put("updatedAt", note.updatedAt)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NOTES, arr.toString())
            .apply()
    }

    fun sortNotes(notes: List<NoteItem>, mode: NoteSortMode = NoteSortMode.CUSTOM): MutableList<NoteItem> {
        return when (mode) {
            NoteSortMode.CUSTOM -> notes.sortedWith(
                compareByDescending<NoteItem> { it.pinned }
                    .thenBy { it.customOrder }
                    .thenByDescending { it.updatedAt }
            )
            NoteSortMode.DATE_CREATED -> notes.sortedWith(
                compareByDescending<NoteItem> { it.pinned }
                    .thenByDescending { it.createdAt }
            )
            NoteSortMode.DATE_MODIFIED -> notes.sortedWith(
                compareByDescending<NoteItem> { it.pinned }
                    .thenByDescending { it.updatedAt }
            )
        }.toMutableList()
    }

    private fun seedSampleNotes(context: Context): MutableList<NoteItem> {
        val now = System.currentTimeMillis()
        val starter = mutableListOf(
            NoteItem(
                title = "Monthly Budget Checklist",
                checklist = mutableListOf(
                    ChecklistEntry(text = "Pay electricity & internet bills", checked = true),
                    ChecklistEntry(text = "Transfer 20% to savings", checked = false),
                    ChecklistEntry(text = "Review UPI subscriptions", checked = false)
                ),
                colorHex = "SLOT_3",
                pinned = true,
                labels = mutableListOf("Budget"),
                customOrder = 0,
                createdAt = now,
                updatedAt = now
            ),
            NoteItem(
                title = "Quick Finance Idea",
                content = "Log daily cash expenses right after dinner so nothing gets missed.",
                colorHex = "SLOT_2",
                pinned = false,
                customOrder = 1,
                createdAt = now,
                updatedAt = now
            )
        )
        saveNotes(context, starter, NoteSortMode.CUSTOM)
        return starter
    }
}