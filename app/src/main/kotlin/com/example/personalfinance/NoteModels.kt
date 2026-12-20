package com.example.personalfinance

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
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
    var colorHex: String = "#FFFFFF",
    var pinned: Boolean = false,
    var archived: Boolean = false,
    var reminderAtMillis: Long? = null,
    var remainderRing: Boolean = true,
    var remainderRepeat: Boolean = false,
    var repeatMode: String = "ONCE",
    var reminderEndMillis: Long? = null,
    var reminderIndefinite: Boolean = true,
    val remainderDays: MutableList<Int> = mutableListOf(),
    val irregularTimes: MutableList<Long> = mutableListOf(),
    var deleteAfterNotify: Boolean = false,
    var deleteAtMillis: Long? = null,
    val labels: MutableList<String> = mutableListOf(),
    var textStyle: TextStyleMode = TextStyleMode.BODY,
    var isBold: Boolean = false,
    var isItalic: Boolean = false,
    var isUnderlined: Boolean = false,
    var imageUri: String = "",
    var audioUri: String = "",
    var drawingSummary: String = "",
    var customOrder: Int = 0,
    var createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis()
) {
    fun duplicate(): NoteItem {
        val now = System.currentTimeMillis()
        return NoteItem(
            id = UUID.randomUUID().toString(),
            title = if (title.isBlank()) "" else "$title (Copy)",
            content = content,
            checklist = checklist.map { it.copy(id = UUID.randomUUID().toString()) }.toMutableList(),
            colorHex = colorHex,
            pinned = false,
            archived = false,
            reminderAtMillis = null,
            remainderRing = true,
            remainderRepeat = false,
            repeatMode = "ONCE",
            reminderEndMillis = null,
            reminderIndefinite = true,
            remainderDays = mutableListOf(),
            irregularTimes = mutableListOf(),
            deleteAfterNotify = false,
            deleteAtMillis = null,
            labels = labels.toMutableList(),
            textStyle = textStyle,
            isBold = isBold,
            isItalic = isItalic,
            isUnderlined = isUnderlined,
            imageUri = imageUri,
            audioUri = audioUri,
            drawingSummary = drawingSummary,
            customOrder = customOrder + 1,
            createdAt = now,
            updatedAt = now
        )
    }
}

object NoteStorage {
    private const val PREFS_NAME = "keep_notes_prefs"
    private const val KEY_NOTES = "notes_json"
    private const val KEY_SORT_MODE = "sort_mode"

    val KEEP_COLORS = listOf(
        "#FFFFFF" to "Default",
        "#7C2D36" to "Berry",
        "#6E3524" to "Terracotta",
        "#7A5214" to "Amber",
        "#29543B" to "Sage",
        "#1E524E" to "Teal",
        "#244866" to "Cerulean",
        "#483366" to "Dusk",
        "#632E52" to "Blossom",
        "#FFF475" to "Yellow",
        "#CBF0F8" to "Sky"
    )

    val KEEP_BACKGROUNDS = listOf(
        "None",
        "Groceries",
        "Finance",
        "Travel",
        "Work"
    )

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
            val irrTimes = mutableListOf<Long>()
            val irrArr = obj.optJSONArray("irregularTimes") ?: JSONArray()
            for (j in 0 until irrArr.length()) {
                irrTimes.add(irrArr.optLong(j))
            }
            result.add(
                NoteItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    checklist = checklist,
                    colorHex = obj.optString("colorHex", "#FFFFFF"),
                    pinned = obj.optBoolean("pinned", false),
                    archived = obj.optBoolean("archived", false),
                    reminderAtMillis = rem,
                    remainderRing = obj.optBoolean("remainderRing", true),
                    remainderRepeat = obj.optBoolean("remainderRepeat", false),
                    repeatMode = obj.optString("repeatMode", "ONCE"),
                    reminderEndMillis = if (obj.has("reminderEndMillis") && !obj.isNull("reminderEndMillis")) obj.optLong("reminderEndMillis") else null,
                    reminderIndefinite = obj.optBoolean("reminderIndefinite", true),
                    remainderDays = remDays,
                    irregularTimes = irrTimes,
                    deleteAfterNotify = obj.optBoolean("deleteAfterNotify", false),
                    deleteAtMillis = if (obj.has("deleteAtMillis") && !obj.isNull("deleteAtMillis")) obj.optLong("deleteAtMillis") else null,
                    labels = labels,
                    textStyle = style,
                    isBold = obj.optBoolean("isBold", false),
                    isItalic = obj.optBoolean("isItalic", false),
                    isUnderlined = obj.optBoolean("isUnderlined", false),
                    imageUri = obj.optString("imageUri", ""),
                    audioUri = obj.optString("audioUri", ""),
                    drawingSummary = obj.optString("drawingSummary", ""),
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
                    val irrArr = JSONArray()
                    for (t in note.irregularTimes) irrArr.put(t)
                    if (note.reminderAtMillis != null) put("reminderAtMillis", note.reminderAtMillis)
                    else put("reminderAtMillis", JSONObject.NULL)
                    put("reminderRing", note.remainderRing)
                    put("reminderRepeat", note.remainderRepeat)
                    put("repeatMode", note.repeatMode)
                    if (note.reminderEndMillis != null) put("reminderEndMillis", note.reminderEndMillis)
                    else put("reminderEndMillis", JSONObject.NULL)
                    put("reminderIndefinite", note.reminderIndefinite)
                    put("reminderDays", remDaysArr)
                    put("irregularTimes", irrArr)
                    put("deleteAfterNotify", note.deleteAfterNotify)
                    if (note.deleteAtMillis != null) put("deleteAtMillis", note.deleteAtMillis)
                    else put("deleteAtMillis", JSONObject.NULL)
                    put("labels", labelsArr)
                    put("textStyle", note.textStyle.name)
                    put("isBold", note.isBold)
                    put("isItalic", note.isItalic)
                    put("isUnderlined", note.isUnderlined)
                    put("imageUri", note.imageUri)
                    put("audioUri", note.audioUri)
                    put("drawingSummary", note.drawingSummary)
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

    fun formatEditedLabel(updatedAt: Long): String {
        val diff = (System.currentTimeMillis() - updatedAt).coerceAtLeast(0L)
        if (diff < 60_000L) return "Edited just now"
        val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return "Edited ${fmt.format(Date(updatedAt))}"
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
                colorHex = "#FFF475",
                backgroundName = "Finance",
                pinned = true,
                labels = mutableListOf("Budget"),
                customOrder = 0,
                createdAt = now,
                updatedAt = now
            ),
            NoteItem(
                title = "Quick Finance Idea",
                content = "Log daily cash expenses right after dinner so nothing gets missed.",
                colorHex = "#CBF0F8",
                backgroundName = "None",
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