package com.example.personalfinance

import android.Manifest
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.UnderlineSpan
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class NotesActivity : AppCompatActivity() {

    private var allNotes: MutableList<NoteItem> = mutableListOf()
    private var sortMode: NoteSortMode = NoteSortMode.CUSTOM
    private var searchQuery: String = ""
    private var selectedLabelFilter: String? = null
    private var showArchivedOnly: Boolean = false
    private lateinit var notesContainer: LinearLayout
    private lateinit var sortModeBtn: Button
    private lateinit var archiveToggleBtn: Button
    private lateinit var labelFilterRow: LinearLayout

    private var pendingImageCallback: ((String) -> Unit)? = null
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            pendingImageCallback?.invoke(uri.toString())
        }
        pendingImageCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sortMode = NoteStorage.loadSortMode(this)
        allNotes = NoteStorage.loadNotes(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F5F6F8"))
            setPadding(28, 28, 28, 16)
        }

        val contentWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 14)
        }

        val backBtn = Button(this).apply {
            text = "Back"
            setOnClickListener { finish() }
        }

        val headerTitle = TextView(this).apply {
            text = "Keep Notes"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
            setPadding(16, 0, 8, 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        sortModeBtn = Button(this).apply {
            text = "Sort: ${sortMode.label}"
            setOnClickListener { openSortChooser() }
        }

        archiveToggleBtn = Button(this).apply {
            text = if (showArchivedOnly) "Active" else "Archive"
            setOnClickListener {
                showArchivedOnly = !showArchivedOnly
                text = if (showArchivedOnly) "Active" else "Archive"
                renderNotes()
            }
        }

        headerRow.addView(backBtn)
        headerRow.addView(headerTitle)
        headerRow.addView(sortModeBtn)
        headerRow.addView(archiveToggleBtn)
        contentWrap.addView(headerRow)

        val searchInput = EditText(this).apply {
            hint = "Search notes, labels, checklists..."
            setSingleLine(true)
            setPadding(28, 20, 28, 20)
            background = roundedBg("#FFFFFF", "#DADCE0", 24f)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString()?.trim().orEmpty()
                    renderNotes()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }
        contentWrap.addView(searchInput)

        val labelScroll = HorizontalScrollView(this).apply {
            setPadding(0, 10, 0, 4)
        }
        labelFilterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        labelScroll.addView(labelFilterRow)
        contentWrap.addView(labelScroll)

        val quickBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(22, 14, 16, 14)
            background = roundedBg("#FFFFFF", "#DADCE0", 22f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 12
                bottomMargin = 14
            }
        }

        val takeNoteLabel = TextView(this).apply {
            text = "Take a note..."
            textSize = 15f
            setTextColor(Color.parseColor("#5F6368"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { openNoteEditor(null, startMode = "TEXT") }
        }

        val newListBtn = Button(this).apply {
            text = "List"
            setOnClickListener { openNoteEditor(null, startMode = "LIST") }
        }

        val newTypeBtn = Button(this).apply {
            text = "+ Type"
            setOnClickListener { openCreateTypeChooser() }
        }

        quickBar.addView(takeNoteLabel)
        quickBar.addView(newListBtn)
        quickBar.addView(newTypeBtn)
        contentWrap.addView(quickBar)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        notesContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scrollView.addView(notesContainer)
        contentWrap.addView(scrollView)
        root.addView(contentWrap)

        val bottomBar = UiShell.buildBottomNavBar(
            activity = this,
            currentSection = AppSection.NOTES,
            onQuickCreateNote = { isChecklist ->
                openNoteEditor(null, startMode = if (isChecklist) "LIST" else "TEXT")
            },
            onQuickCreateEvent = {
                startActivity(
                    Intent(this, CalendarActivity::class.java)
                        .putExtra("OPEN_NEW_EVENT", true)
                )
            },
            onQuickCreateFinance = {
                startActivity(
                    Intent(this, FinanceActivity::class.java)
                        .putExtra("OPEN_NEW_FINANCE", true)
                )
            }
        )
        root.addView(bottomBar)

        setContentView(root)
        refreshLabelChips()
        renderNotes()

        if (intent?.hasExtra("OPEN_NEW_CHECKLIST") == true) {
            val asList = intent.getBooleanExtra("OPEN_NEW_CHECKLIST", false)
            intent.removeExtra("OPEN_NEW_CHECKLIST")
            openNoteEditor(null, startMode = if (asList) "LIST" else "TEXT")
        }
    }

    private fun openCreateTypeChooser() {
        val types = arrayOf("Text", "List", "Image", "Drawing", "Audio")
        AlertDialog.Builder(this)
            .setTitle("Create Note Type")
            .setItems(types) { _, which ->
                when (which) {
                    0 -> openNoteEditor(null, startMode = "TEXT")
                    1 -> openNoteEditor(null, startMode = "LIST")
                    2 -> openNoteEditor(null, startMode = "IMAGE")
                    3 -> openNoteEditor(null, startMode = "DRAWING")
                    4 -> openNoteEditor(null, startMode = "AUDIO")
                }
            }
            .show()
    }

    private fun openSortChooser() {
        val labels = NoteSortMode.entries.map { it.label }.toTypedArray()
        val currentIdx = NoteSortMode.entries.indexOf(sortMode).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Sort by")
            .setSingleChoiceItems(labels, currentIdx) { dialog, which ->
                sortMode = NoteSortMode.entries[which]
                NoteStorage.saveSortMode(this, sortMode)
                sortModeBtn.text = "Sort: ${sortMode.label}"
                persistAndRefresh()
                dialog.dismiss()
            }
            .show()
    }

    private fun refreshLabelChips() {
        labelFilterRow.removeAllViews()
        val allLabels = allNotes
            .filter { !it.archived }
            .flatMap { it.labels }
            .distinct()
            .sorted()

        if (allLabels.isEmpty()) {
            selectedLabelFilter = null
            return
        }

        val allBtn = Button(this).apply {
            text = if (selectedLabelFilter == null) "[x] All" else "All"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 8 }
            setOnClickListener {
                selectedLabelFilter = null
                refreshLabelChips()
                renderNotes()
            }
        }
        labelFilterRow.addView(allBtn)

        for (lbl in allLabels) {
            val active = selectedLabelFilter == lbl
            val chip = Button(this).apply {
                text = if (active) "[x] #$lbl" else "#$lbl"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = 8 }
                setOnClickListener {
                    selectedLabelFilter = if (active) null else lbl
                    refreshLabelChips()
                    renderNotes()
                }
            }
            labelFilterRow.addView(chip)
        }
    }

    private fun renderNotes() {
        notesContainer.removeAllViews()

        val filtered = allNotes.filter { note ->
            val matchesArchive = note.archived == showArchivedOnly
            val matchesLabel = selectedLabelFilter == null || note.labels.contains(selectedLabelFilter)
            val matchesQuery = if (searchQuery.isEmpty()) true
            else {
                val q = searchQuery.lowercase()
                note.title.lowercase().contains(q) ||
                    note.content.lowercase().contains(q) ||
                    note.labels.any { it.lowercase().contains(q) } ||
                    note.collaborators.any { it.lowercase().contains(q) } ||
                    note.checklist.any { it.text.lowercase().contains(q) }
            }
            matchesArchive && matchesLabel && matchesQuery
        }

        if (filtered.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = when {
                    showArchivedOnly -> "No archived notes."
                    searchQuery.isNotEmpty() -> "No matching notes."
                    else -> "No notes yet. Tap 'Take a note...' above!"
                }
                textSize = 15f
                setTextColor(Color.parseColor("#5F6368"))
                gravity = Gravity.CENTER
                setPadding(0, 56, 0, 0)
            }
            notesContainer.addView(emptyView)
            return
        }

        val pinned = filtered.filter { it.pinned && !it.archived }
        val others = filtered.filter { !it.pinned || it.archived }

        if (pinned.isNotEmpty()) {
            notesContainer.addView(sectionHeader("Pinned"))
            notesContainer.addView(buildNoteList(pinned))
        }

        if (others.isNotEmpty()) {
            val label = if (showArchivedOnly) "Archived" else "Others"
            notesContainer.addView(sectionHeader(label))
            notesContainer.addView(buildNoteList(others))
        }
    }

    private fun sectionHeader(label: String): TextView {
        return TextView(this).apply {
            text = label
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#5F6368"))
            setPadding(6, 12, 0, 10)
        }
    }

    private fun buildNoteList(notes: List<NoteItem>): LinearLayout {
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        notes.forEachIndexed { idx, note ->
            list.addView(buildNoteCard(note, idx, notes.size))
        }
        return list
    }

    private fun buildNoteCard(note: NoteItem, indexInGroup: Int, groupSize: Int): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = roundedBg(note.colorHex, "#DADCE0", 20f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 14
            }
            setOnClickListener {
                openNoteEditor(note, startMode = if (note.checklist.isNotEmpty()) "LIST" else "TEXT")
            }
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val titleView = TextView(this).apply {
            text = note.title.ifBlank { "(Untitled)" }
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#202124"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val pinBtn = TextView(this).apply {
            text = if (note.pinned) "Pinned" else "Pin"
            textSize = 16f
            setPadding(12, 4, 4, 4)
            setOnClickListener {
                note.pinned = !note.pinned
                note.updatedAt = System.currentTimeMillis()
                persistAndRefresh()
            }
        }

        topRow.addView(titleView)
        topRow.addView(pinBtn)
        card.addView(topRow)

        if (note.content.isNotBlank()) {
            val bodyView = TextView(this).apply {
                text = formatNoteSpannable(note, note.content)
                textSize = noteBodySize(note.textStyle)
                setTypeface(null, currentTypeface(note.isBold, note.isItalic))
                setTextColor(Color.parseColor("#202124"))
                setPadding(0, 8, 0, 4)
                maxLines = 8
            }
            card.addView(bodyView)
        }

        if (note.checklist.isNotEmpty()) {
            val listContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 8, 0, 4)
            }
            for (entry in note.checklist) {
                val cb = CheckBox(this).apply {
                    text = entry.text
                    isChecked = entry.checked
                    textSize = 14f
                    setTextColor(if (entry.checked) Color.parseColor("#70757A") else Color.parseColor("#202124"))
                    paintFlags = if (entry.checked) {
                        paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                    } else {
                        paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                    }
                    setOnCheckedChangeListener { _, checked ->
                        entry.checked = checked
                        note.updatedAt = System.currentTimeMillis()
                        persistAndRefresh()
                    }
                }
                listContainer.addView(cb)
            }
            card.addView(listContainer)
        }

        val attachments = mutableListOf<String>()
        if (note.imageUri.isNotBlank()) attachments.add("Image attached")
        if (note.drawingSummary.isNotBlank()) attachments.add("Drawing: ${note.drawingSummary}")
        if (note.audioUri.isNotBlank()) attachments.add("Audio recorded")
        if (note.reminderAtMillis != null) {
            val remFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(note.reminderAtMillis!!))
            attachments.add("Reminder: $remFmt")
        }
        if (note.backgroundName != "None") attachments.add("BG: ${note.backgroundName}")
        if (note.labels.isNotEmpty()) attachments.add(note.labels.joinToString(" ") { "#$it" })
        if (note.collaborators.isNotEmpty()) attachments.add("With: ${note.collaborators.joinToString(", ")}")

        if (attachments.isNotEmpty()) {
            val metaView = TextView(this).apply {
                text = attachments.joinToString("  •  ")
                textSize = 12f
                setTextColor(Color.parseColor("#3C4043"))
                setPadding(0, 8, 0, 4)
            }
            card.addView(metaView)
        }

        if (sortMode == NoteSortMode.CUSTOM && groupSize > 1) {
            val orderRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }
            if (indexInGroup > 0) {
                val upBtn = Button(this).apply {
                    text = "Up"
                    setOnClickListener { swapOrderInGroup(note, -1) }
                }
                orderRow.addView(upBtn)
            }
            if (indexInGroup < groupSize - 1) {
                val downBtn = Button(this).apply {
                    text = "Down"
                    setOnClickListener { swapOrderInGroup(note, 1) }
                }
                orderRow.addView(downBtn)
            }
            card.addView(orderRow)
        }

        return card
    }

    private fun swapOrderInGroup(note: NoteItem, delta: Int) {
        val sorted = NoteStorage.sortNotes(allNotes, NoteSortMode.CUSTOM)
        val idx = sorted.indexOfFirst { it.id == note.id }
        val targetIdx = idx + delta
        if (idx < 0 || targetIdx !in sorted.indices) return
        val item = sorted.removeAt(idx)
        sorted.add(targetIdx, item)
        sorted.forEachIndexed { i, n -> n.customOrder = i }
        allNotes = sorted
        NoteStorage.saveNotes(this, allNotes, sortMode)
        renderNotes()
    }

    private fun openNoteEditor(existing: NoteItem?, startMode: String) {
        val isNew = existing == null
        val target = existing ?: NoteItem()
        var selectedColor = target.colorHex
        var selectedBg = target.backgroundName
        var isPinned = target.pinned
        var isArchived = target.archived
        var reminderMillis = target.reminderAtMillis
        var reminderRing = target.remainderRing
        var reminderRepeat = target.remainderRepeat
        val workingDays = target.remainderDays.toMutableList()
        var textStyle = target.textStyle
        var isBold = target.isBold
        var isItalic = target.isItalic
        var isUnderlined = target.isUnderlined
        var imageUriStr = target.imageUri
        var audioUriStr = target.audioUri
        var drawingText = target.drawingSummary
        val workingLabels = target.labels.toMutableList()
        val workingCollabs = target.collaborators.toMutableList()
        val workingChecklist = target.checklist.map { it.copy() }.toMutableList()

        if (startMode == "LIST" && workingChecklist.isEmpty()) {
            workingChecklist.add(ChecklistEntry(text = ""))
        }

        val dialogLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 16)
        }

        val topActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, 0, 0, 10)
        }

        val pinToggleBtn = Button(this).apply {
            text = if (isPinned) "Pinned" else "Pin"
            setOnClickListener {
                isPinned = !isPinned
                text = if (isPinned) "Pinned" else "Pin"
            }
        }

        val reminderBtn = Button(this).apply {
            text = if (reminderMillis != null) "Reminder Set" else "Reminder"
            setOnClickListener {
                openNoteReminderDialog(
                    currentMillis = reminderMillis,
                    currentRing = reminderRing,
                    currentRepeat = reminderRepeat,
                    currentDays = workingDays
                ) { millis, ring, repeat, days ->
                    reminderMillis = millis
                    reminderRing = ring
                    reminderRepeat = repeat
                    workingDays.clear()
                    workingDays.addAll(days)
                    text = if (reminderMillis != null) "Reminder Set" else "Reminder"
                    Toast.makeText(
                        this@NotesActivity,
                        if (millis != null) "Reminder saved" else "Reminder cleared",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        val archiveBtn = Button(this).apply {
            text = if (isArchived) "Unarchive" else "Archive"
            setOnClickListener {
                isArchived = !isArchived
                text = if (isArchived) "Unarchive" else "Archive"
            }
        }

        topActionRow.addView(pinToggleBtn)
        topActionRow.addView(reminderBtn)
        topActionRow.addView(archiveBtn)
        dialogLayout.addView(topActionRow)

        val titleInput = EditText(this).apply {
            hint = "Title"
            setText(target.title)
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
        }
        dialogLayout.addView(titleInput)

        val contentInput = EditText(this).apply {
            hint = "Note"
            setText(formatNoteSpannable(target, target.content))
            minLines = 3
            gravity = Gravity.TOP
            textSize = noteBodySize(textStyle)
            setTypeface(null, currentTypeface(isBold, isItalic))
        }
        dialogLayout.addView(contentInput)

        val checklistSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 8)
        }

        fun rebuildChecklistRows() {
            checklistSection.removeAllViews()
            workingChecklist.forEachIndexed { idx, item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val cb = CheckBox(this).apply {
                    isChecked = item.checked
                    setOnCheckedChangeListener { _, checked -> item.checked = checked }
                }
                val itemInput = EditText(this).apply {
                    setText(item.text)
                    hint = "Tick box item"
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            item.text = s?.toString().orEmpty()
                        }
                        override fun afterTextChanged(s: Editable?) {}
                    })
                }
                val removeBtn = Button(this).apply {
                    text = "Remove"
                    setOnClickListener {
                        workingChecklist.removeAt(idx)
                        rebuildChecklistRows()
                    }
                }
                row.addView(cb)
                row.addView(itemInput)
                row.addView(removeBtn)
                checklistSection.addView(row)
            }
        }

        rebuildChecklistRows()
        dialogLayout.addView(checklistSection)

        val mediaStatusView = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#202124"))
            setPadding(0, 6, 0, 6)
        }

        fun appendMarkdownToBody(snippet: String) {
            val current = contentInput.text.toString()
            val updated = if (current.isBlank()) snippet else "$current\n$snippet"
            contentInput.setText(updated)
        }

        fun refreshMediaStatus() {
            val parts = mutableListOf<String>()
            if (workingChecklist.isNotEmpty()) parts.add("List (${workingChecklist.size} items)")
            if (workingLabels.isNotEmpty()) parts.add("Labels: ${workingLabels.joinToString(", ")}")
            mediaStatusView.text = parts.joinToString("\n")
            mediaStatusView.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
        }
        refreshMediaStatus()
        dialogLayout.addView(mediaStatusView)

        val formatRowScroll = HorizontalScrollView(this).apply {
            setPadding(0, 8, 0, 8)
        }
        val formatRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        fun applyContentFormat() {
            val rawText = contentInput.text.toString()
            contentInput.textSize = noteBodySize(textStyle)
            contentInput.setTypeface(null, currentTypeface(isBold, isItalic))
            if (isUnderlined) {
                val sp = SpannableString(rawText)
                sp.setSpan(UnderlineSpan(), 0, sp.length, 0)
                contentInput.setText(sp)
            } else {
                contentInput.setText(rawText)
            }
        }

        for (styleOpt in TextStyleMode.entries) {
            val btn = Button(this).apply {
                text = styleOpt.label
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = 6 }
                setOnClickListener {
                    textStyle = styleOpt
                    applyContentFormat()
                }
            }
            formatRow.addView(btn)
        }

        val boldBtn = Button(this).apply {
            text = "B"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 6 }
            setOnClickListener {
                isBold = !isBold
                applyContentFormat()
            }
        }
        val italicBtn = Button(this).apply {
            text = "I"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 6 }
            setOnClickListener {
                isItalic = !isItalic
                applyContentFormat()
            }
        }
        val underlineBtn = Button(this).apply {
            text = "U"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 6 }
            setOnClickListener {
                isUnderlined = !isUnderlined
                applyContentFormat()
            }
        }
        val clearFmtBtn = Button(this).apply {
            text = "Clear"
            setOnClickListener {
                textStyle = TextStyleMode.BODY
                isBold = false
                isItalic = false
                isUnderlined = false
                applyContentFormat()
            }
        }

        formatRow.addView(boldBtn)
        formatRow.addView(italicBtn)
        formatRow.addView(underlineBtn)
        formatRow.addView(clearFmtBtn)
        formatRowScroll.addView(formatRow)
        dialogLayout.addView(formatRowScroll)

        val colorScroll = HorizontalScrollView(this).apply {
            setPadding(0, 8, 0, 6)
        }
        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        for ((hex, name) in NoteStorage.KEEP_COLORS) {
            val swatch = Button(this).apply {
                text = if (hex == selectedColor) "Selected" else ""
                contentDescription = name
                background = roundedBg(hex, "#5F6368", 36f)
                layoutParams = LinearLayout.LayoutParams(84, 84).apply {
                    rightMargin = 10
                }
                setOnClickListener {
                    selectedColor = hex
                    dialogLayout.setBackgroundColor(Color.parseColor(hex))
                }
            }
            colorRow.addView(swatch)
        }
        colorScroll.addView(colorRow)
        dialogLayout.addView(colorScroll)

        val bgScroll = HorizontalScrollView(this).apply {
            setPadding(0, 4, 0, 8)
        }
        val bgRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        for (bgName in NoteStorage.KEEP_BACKGROUNDS) {
            val bgBtn = Button(this).apply {
                text = if (bgName == selectedBg) "[x] BG: $bgName" else "BG: $bgName"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = 8 }
                setOnClickListener {
                    selectedBg = bgName
                    Toast.makeText(this@NotesActivity, "Background: $bgName", Toast.LENGTH_SHORT).show()
                }
            }
            bgRow.addView(bgBtn)
        }
        bgScroll.addView(bgRow)
        dialogLayout.addView(bgScroll)

        val insertScroll = HorizontalScrollView(this).apply {
            setPadding(0, 4, 0, 8)
        }
        val insertRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val addImageBtn = Button(this).apply {
            text = "+ Image"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 6 }
            setOnClickListener {
                pendingImageCallback = { uriStr ->
                    imageUriStr = uriStr
                    appendMarkdownToBody("![Image]($uriStr)")
                    refreshMediaStatus()
                }
                pickImageLauncher.launch(arrayOf("image/*"))
            }
        }
        val addDrawingBtn = Button(this).apply {
            text = "+ Drawing"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 6 }
            setOnClickListener {
                promptDrawingNote(drawingText) { desc ->
                    drawingText = desc
                    refreshMediaStatus()
                }
            }
        }
        val addAudioBtn = Button(this).apply {
            text = "+ Audio"
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 6 }
            setOnClickListener {
                recordAudioClip(target.id) { path ->
                    audioUriStr = path
                    appendMarkdownToBody("[Audio]($path)")
                    refreshMediaStatus()
                }
            }
        }
        val addTickBtn = Button(this).apply {
            text = "+ Tick box"
            setOnClickListener {
                workingChecklist.add(ChecklistEntry(text = ""))
                rebuildChecklistRows()
                refreshMediaStatus()
            }
        }

        insertRow.addView(addImageBtn)
        insertRow.addView(addDrawingBtn)
        insertRow.addView(addAudioBtn)
        insertRow.addView(addTickBtn)
        insertScroll.addView(insertRow)
        dialogLayout.addView(insertScroll)

        val moreMenuBtn = Button(this).apply {
            text = "More options (${NoteStorage.formatEditedLabel(target.updatedAt)})"
            setOnClickListener {
                val actions = arrayOf(
                    "Delete",
                    "Make a copy",
                    "Send",
                    "Collaborator",
                    "Labels"
                )
                AlertDialog.Builder(this@NotesActivity)
                    .setTitle(NoteStorage.formatEditedLabel(target.updatedAt))
                    .setItems(actions) { _, which ->
                        when (which) {
                            0 -> {
                                allNotes.removeAll { it.id == target.id }
                                persistAndRefresh()
                                Toast.makeText(this@NotesActivity, "Deleted", Toast.LENGTH_SHORT).show()
                            }
                            1 -> {
                                val copyItem = target.duplicate().apply {
                                    title = titleInput.text.toString().trim().let {
                                        if (it.isBlank()) "" else "$it (Copy)"
                                    }
                                    content = contentInput.text.toString().trim()
                                }
                                allNotes.add(copyItem)
                                persistAndRefresh()
                                Toast.makeText(this@NotesActivity, "Copied", Toast.LENGTH_SHORT).show()
                            }
                            2 -> {
                                val shareBody = buildString {
                                    val t = titleInput.text.toString().trim()
                                    val c = contentInput.text.toString().trim()
                                    if (t.isNotEmpty()) append(t).append("\n\n")
                                    if (c.isNotEmpty()) append(c).append("\n")
                                    for (chk in workingChecklist) {
                                        if (chk.text.isNotBlank()) {
                                            append(if (chk.checked) "[x] " else "[ ] ").append(chk.text.trim()).append("\n")
                                        }
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody.trim())
                                }
                                startActivity(Intent.createChooser(sendIntent, "Send note"))
                            }
                            3 -> {
                                promptCommaListDialog(
                                    title = "Collaborator",
                                    hint = "Names or emails (comma separated)",
                                    initial = workingCollabs.joinToString(", ")
                                ) { updated ->
                                    workingCollabs.clear()
                                    workingCollabs.addAll(updated)
                                    refreshMediaStatus()
                                }
                            }
                            4 -> {
                                promptCommaListDialog(
                                    title = "Labels",
                                    hint = "Labels (comma separated)",
                                    initial = workingLabels.joinToString(", ")
                                ) { updated ->
                                    workingLabels.clear()
                                    workingLabels.addAll(updated)
                                    refreshMediaStatus()
                                }
                            }
                        }
                    }
                    .show()
            }
        }
        dialogLayout.addView(moreMenuBtn)

        dialogLayout.setBackgroundColor(Color.parseColor(selectedColor))

        val scrollWrapper = ScrollView(this).apply {
            addView(dialogLayout)
        }

        AlertDialog.Builder(this)
            .setTitle(if (isNew) "New Note" else "Edit Note")
            .setView(scrollWrapper)
            .setPositiveButton("Save") { _, _ ->
                val cleanTitle = titleInput.text.toString().trim()
                val cleanContent = contentInput.text.toString().trim()
                val cleanChecklist = workingChecklist
                    .map { it.copy(text = it.text.trim()) }
                    .filter { it.text.isNotEmpty() }
                    .toMutableList()

                val hasAnything = cleanTitle.isNotEmpty() ||
                    cleanContent.isNotEmpty() ||
                    cleanChecklist.isNotEmpty() ||
                    imageUriStr.isNotBlank() ||
                    drawingText.isNotBlank() ||
                    audioUriStr.isNotBlank()

                if (!hasAnything) {
                    Toast.makeText(this, "Empty note discarded", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                target.title = cleanTitle
                target.content = cleanContent
                target.checklist.clear()
                target.checklist.addAll(cleanChecklist)
                target.colorHex = selectedColor
                target.backgroundName = selectedBg
                target.pinned = isPinned
                target.archived = isArchived
                target.reminderAtMillis = reminderMillis
                target.remainderRing = reminderRing
                target.remainderRepeat = reminderRepeat
                target.remainderDays.clear()
                target.remainderDays.addAll(workingDays)
                target.textStyle = textStyle
                target.isBold = isBold
                target.isItalic = isItalic
                target.isUnderlined = isUnderlined
                target.imageUri = imageUriStr
                target.audioUri = audioUriStr
                target.drawingSummary = drawingText
                target.labels.clear()
                target.labels.addAll(workingLabels)
                target.collaborators.clear()
                target.collaborators.addAll(workingCollabs)
                target.updatedAt = System.currentTimeMillis()

                if (isNew) {
                    target.createdAt = target.updatedAt
                    target.customOrder = allNotes.size
                    allNotes.add(target)
                }

                if (reminderMillis != null) {
                    val cal = Calendar.getInstance().apply { timeInMillis = reminderMillis!! }
                    CalendarAlarmScheduler.scheduleNoteReminder(
                        context = this,
                        noteId = target.id,
                        title = cleanTitle.ifBlank { "Note Reminder" },
                        body = cleanContent.ifBlank { "Keep note reminder" },
                        triggerAtMillis = reminderMillis!!,
                        ringEnabled = reminderRing,
                        repeatDays = if (reminderRepeat) workingDays else emptyList(),
                        hour = cal.get(Calendar.HOUR_OF_DAY),
                        minute = cal.get(Calendar.MINUTE)
                    )
                } else {
                    CalendarAlarmScheduler.cancelEventAlarm(this, target.id)
                }

                persistAndRefresh()
            }
            .setNegativeButton("Cancel", null)
            .show()

        if (startMode == "IMAGE" && imageUriStr.isBlank()) {
            pendingImageCallback = { uriStr ->
                imageUriStr = uriStr
                refreshMediaStatus()
            }
            pickImageLauncher.launch(arrayOf("image/*"))
        } else if (startMode == "DRAWING" && drawingText.isBlank()) {
            promptDrawingNote("") { desc ->
                drawingText = desc
                refreshMediaStatus()
            }
        } else if (startMode == "AUDIO" && audioUriStr.isBlank()) {
            recordAudioClip(target.id) { path ->
                audioUriStr = path
                refreshMediaStatus()
            }
        }
    }

    private fun pickReminderDateTime(currentMillis: Long?, onPicked: (Long?) -> Unit) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = currentMillis ?: (System.currentTimeMillis() + 3_600_000L)
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                TimePickerDialog(
                    this,
                    { _, hour, minute ->
                        val chosen = Calendar.getInstance().apply {
                            set(Calendar.YEAR, year)
                            set(Calendar.MONTH, month)
                            set(Calendar.DAY_OF_MONTH, day)
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, minute)
                            set(Calendar.SECOND, 0)
                        }
                        onPicked(chosen.timeInMillis)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).apply {
            setButton(AlertDialog.BUTTON_NEUTRAL, "Clear") { _, _ -> onPicked(null) }
        }.show()
    }

    private fun promptDrawingNote(initial: String, onSaved: (String) -> Unit) {
        val input = EditText(this).apply {
            hint = "Sketch / drawing description"
            setText(initial)
        }
        AlertDialog.Builder(this)
            .setTitle("Drawing")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                onSaved(input.text.toString().trim().ifEmpty { "Sketch note" })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun recordAudioClip(noteId: String, onSaved: (String) -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 2001)
            Toast.makeText(this, "Grant microphone permission and tap Audio again", Toast.LENGTH_SHORT).show()
            return
        }
        val outFile = File(filesDir, "note_audio_$noteId.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to start recording", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Recording Audio...")
            .setMessage("Tap Stop to save recording.")
            .setCancelable(false)
            .setPositiveButton("Stop") { _, _ ->
                try {
                    recorder.stop()
                } catch (_: RuntimeException) {
                } finally {
                    recorder.release()
                }
                onSaved(outFile.absolutePath)
            }
            .show()
    }

    private fun promptCommaListDialog(
        title: String,
        hint: String,
        initial: String,
        onSaved: (List<String>) -> Unit
    ) {
        val input = EditText(this).apply {
            this.hint = hint
            setText(initial)
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val list = input.text.toString()
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                onSaved(list)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun formatNoteSpannable(note: NoteItem, raw: String): CharSequence {
        if (!note.isUnderlined) return raw
        return SpannableString(raw).apply {
            setSpan(UnderlineSpan(), 0, length, 0)
        }
    }

    private fun noteBodySize(style: TextStyleMode): Float {
        return when (style) {
            TextStyleMode.H1 -> 22f
            TextStyleMode.H2 -> 18f
            TextStyleMode.BODY -> 14f
        }
    }

    private fun currentTypeface(bold: Boolean, italic: Boolean): Int {
        return when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
    }

    private fun persistAndRefresh() {
        allNotes = NoteStorage.sortNotes(allNotes, sortMode)
        NoteStorage.saveNotes(this, allNotes, sortMode)
        refreshLabelChips()
        renderNotes()
    }

    private fun roundedBg(fillHex: String, strokeHex: String, radiusPx: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(Color.parseColor(fillHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    private fun openNoteReminderDialog(
        currentMillis: Long?,
        currentRing: Boolean,
        currentRepeat: Boolean,
        currentDays: List<Int>,
        onResult: (Long?, Boolean, Boolean, List<Int>) -> Unit
    ) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = currentMillis ?: (System.currentTimeMillis() + 3_600_000L)
        }
        var chosenMillis = cal.timeInMillis
        var ringEnabled = currentRing
        var isRepeated = currentRepeat
        val selectedDays = currentDays.toMutableSet()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 12)
        }

        val modeCheck = CheckBox(this).apply {
            text = "Ring as Alarm (unchecked = Notification only)"
            isChecked = ringEnabled
            setOnCheckedChangeListener { _, checked -> ringEnabled = checked }
        }
        layout.addView(modeCheck)

        val repeatCheck = CheckBox(this).apply {
            text = "Repeat on multiple days"
            isChecked = isRepeated
        }
        layout.addView(repeatCheck)

        val dateBtn = Button(this).apply {
            text = "Date: ${CalendarStorage.formatDateLabel(chosenMillis)}"
            visibility = if (isRepeated) View.GONE else View.VISIBLE
            setOnClickListener {
                val c = Calendar.getInstance().apply { timeInMillis = chosenMillis }
                DatePickerDialog(
                    this@NotesActivity,
                    { _, y, m, d ->
                        c.set(Calendar.YEAR, y)
                        c.set(Calendar.MONTH, m)
                        c.set(Calendar.DAY_OF_MONTH, d)
                        chosenMillis = c.timeInMillis
                        text = "Date: ${CalendarStorage.formatDateLabel(chosenMillis)}"
                    },
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
        }
        layout.addView(dateBtn)

        val timeBtn = Button(this).apply {
            text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
            setOnClickListener {
                val c = Calendar.getInstance().apply { timeInMillis = chosenMillis }
                TimePickerDialog(
                    this@NotesActivity,
                    { _, h, min ->
                        c.set(Calendar.HOUR_OF_DAY, h)
                        c.set(Calendar.MINUTE, min)
                        c.set(Calendar.SECOND, 0)
                        chosenMillis = c.timeInMillis
                        text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
                    },
                    c.get(Calendar.HOUR_OF_DAY),
                    c.get(Calendar.MINUTE),
                    false
                ).show()
            }
        }
        layout.addView(timeBtn)

        val daysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (isRepeated) View.VISIBLE else View.GONE
        }
        val dayLabels = listOf(
            Calendar.MONDAY to "Monday",
            Calendar.TUESDAY to "Tuesday",
            Calendar.WEDNESDAY to "Wednesday",
            Calendar.THURSDAY to "Thursday",
            Calendar.FRIDAY to "Friday",
            Calendar.SATURDAY to "Saturday",
            Calendar.SUNDAY to "Sunday"
        )
        for ((dayConst, label) in dayLabels) {
            val cb = CheckBox(this).apply {
                text = label
                isChecked = dayConst in selectedDays
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedDays.add(dayConst) else selectedDays.remove(dayConst)
                }
            }
            daysContainer.addView(cb)
        }
        layout.addView(daysContainer)

        repeatCheck.setOnCheckedChangeListener { _, checked ->
            isRepeated = checked
            dateBtn.visibility = if (checked) View.GONE else View.VISIBLE
            daysContainer.visibility = if (checked) View.VISIBLE else View.GONE
        }

        val scroll = ScrollView(this).apply { addView(layout) }

        AlertDialog.Builder(this)
            .setTitle("Note Reminder")
            .setView(scroll)
            .setPositiveButton("Save") { _, _ ->
                if (isRepeated && selectedDays.isEmpty()) {
                    Toast.makeText(this, "Select at least one day to repeat", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                onResult(chosenMillis, ringEnabled, isRepeated, selectedDays.toList().sorted())
            }
            .setNeutralButton("Clear") { _, _ ->
                onResult(null, true, false, emptyList())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}