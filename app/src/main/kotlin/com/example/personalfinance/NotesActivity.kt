package com.example.personalfinance

import android.Manifest
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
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
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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

    private var statusBarTopPx: Int = 0
    private var navBarBottomPx: Int = 0

    private lateinit var rootContainer: FrameLayout
    private lateinit var notesContainer: LinearLayout
    private lateinit var sortModeBtn: TextView
    private lateinit var archiveToggleBtn: TextView
    private lateinit var labelFilterRow: LinearLayout

    private val themeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == UiShell.ACTION_THEME_CHANGED) {
                buildScreen()
            }
        }
    }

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

        registerThemeReceiver()
        buildScreen()

        if (intent?.hasExtra("OPEN_NEW_CHECKLIST") == true) {
            val asList = intent.getBooleanExtra("OPEN_NEW_CHECKLIST", false)
            intent.removeExtra("OPEN_NEW_CHECKLIST")
            openNoteEditor(null, startMode = if (asList) "LIST" else "TEXT")
        }
    }

    override fun onResume() {
        super.onResume()
        allNotes = NoteStorage.loadNotes(this)
        if (::rootContainer.isInitialized) {
            buildScreen()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(themeReceiver) }
        super.onDestroy()
    }

    private fun registerThemeReceiver() {
        val filter = IntentFilter(UiShell.ACTION_THEME_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(themeReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(themeReceiver, filter)
        }
    }

    private fun buildScreen() {
        val p = ThemeTokens.palette(this)

        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(p.canvas)
        }
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            statusBarTopPx = sysBars.top
            navBarBottomPx = sysBars.bottom
            view.setPadding(0, statusBarTopPx, 0, navBarBottomPx)
            insets
        }
        rootContainer.setPadding(0, statusBarTopPx, 0, navBarBottomPx)
        ViewCompat.requestApplyInsets(rootContainer)

        val contentWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 12)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 14)
        }

        val headerTitle = TextView(this).apply {
            text = "Notes"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        sortModeBtn = TextView(this).apply {
            text = sortMode.label
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            ThemeTokens.stylePillChip(archiveToggleBtn, p, filled = showArchivedOnly)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 8 }
            setOnClickListener { openSortChooser() }
        }

        archiveToggleBtn = TextView(this).apply {
            text = if (showArchivedOnly) "Active" else "Archive"
            ThemeTokens.styleHeaderChip(this, p, primary = true)
            setOnClickListener {
                showArchivedOnly = !showArchivedOnly
                text = if (showArchivedOnly) "Active" else "Archive"
                renderNotes()
            }
        }

        headerRow.addView(headerTitle)
        headerRow.addView(sortModeBtn)
        headerRow.addView(archiveToggleBtn)
        contentWrap.addView(headerRow)

        val searchInput = EditText(this).apply {
            hint = "Search notes, labels, or checklists..."
            setHintTextColor(p.textMuted)
            setTextColor(p.textPrimary)
            setSingleLine(true)
            setPadding(22, 16, 22, 16)
            background = ThemeTokens.surfaceDrawable(p.surface, p.border, 16f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 10 }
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
            setPadding(0, 6, 0, 12)
        }
        labelFilterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        labelScroll.addView(labelFilterRow)
        contentWrap.addView(labelScroll)

        val scrollView = ScrollView(this).apply {
            clipToPadding = false
            setPadding(0, 0, 0, 220)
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
        rootContainer.addView(contentWrap)

        val bottomBar = UiShell.buildBottomNavBar(
            activity = this,
            currentSection = AppSection.NOTES,
            onQuickCreateNote = { isChecklist ->
                openNoteEditor(null, startMode = if (isChecklist) "LIST" else "TEXT")
            },
            onQuickCreateEvent = {
                startActivity(Intent(this, MainActivity::class.java))
            },
            onQuickCreateFinance = {
                startActivity(
                    Intent(this, FinanceActivity::class.java)
                        .putExtra("OPEN_NEW_FINANCE", true)
                )
            },
            onThemeChanged = {
                buildScreen()
            }
        ).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }
        rootContainer.addView(bottomBar)

        setContentView(rootContainer)
        refreshLabelChips()
        renderNotes()
    }

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(this, "Copied $label", Toast.LENGTH_SHORT).show()
    }

    private fun openSortChooser() {
        val labels = NoteSortMode.entries.map { it.label }.toTypedArray()
        val currentIdx = NoteSortMode.entries.indexOf(sortMode).coerceAtLeast(0)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Sort by")
            .setSingleChoiceItems(labels, currentIdx) { dlg, which ->
                sortMode = NoteSortMode.entries[which]
                NoteStorage.saveSortMode(this, sortMode)
                sortModeBtn.text = sortMode.label
                persistAndRefresh()
                dlg.dismiss()
            }
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }

    private fun refreshLabelChips() {
        val p = ThemeTokens.palette(this)
        labelFilterRow.removeAllViews()
        val allLabels = allNotes
            .filter { !it.archived }
            .flatMap { it.labels }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.getDefault()) }
            .sortedBy { it.lowercase(Locale.getDefault()) }

        if (allLabels.isEmpty()) {
            selectedLabelFilter = null
            return
        }

        if (selectedLabelFilter != null && allLabels.none { it.equals(selectedLabelFilter, ignoreCase = true) }) {
            selectedLabelFilter = null
        }

        val allChip = TextView(this).apply {
            val active = selectedLabelFilter == null
            text = "All"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (active) p.onAccent else p.textSecondary)
            background = ThemeTokens.surfaceDrawable(
                fillColor = if (active) p.accent else p.surface,
                strokeColor = p.border,
                radiusPx = 12f,
                strokeWidthPx = 1
            )
            setPadding(18, 10, 18, 10)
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
        labelFilterRow.addView(allChip)

        for (lbl in allLabels) {
            val active = selectedLabelFilter?.equals(lbl, ignoreCase = true) == true
            val chip = TextView(this).apply {
                text = "#$lbl"
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (active) p.onAccent else p.textSecondary)
                background = ThemeTokens.surfaceDrawable(
                    fillColor = if (active) p.accent else p.surface,
                    strokeColor = p.border,
                    radiusPx = 12f,
                    strokeWidthPx = 1
                )
                setPadding(18, 10, 18, 10)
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
        val p = ThemeTokens.palette(this)
        notesContainer.removeAllViews()

        val filtered = allNotes.filter { note ->
            val matchesArchive = note.archived == showArchivedOnly
            val matchesLabel = selectedLabelFilter == null ||
                note.labels.any { it.equals(selectedLabelFilter, ignoreCase = true) }
            val matchesQuery = if (searchQuery.isEmpty()) true
            else {
                val q = searchQuery.lowercase(Locale.getDefault())
                note.title.lowercase(Locale.getDefault()).contains(q) ||
                    note.content.lowercase(Locale.getDefault()).contains(q) ||
                    note.labels.any { it.lowercase(Locale.getDefault()).contains(q) } ||
                    note.checklist.any { it.text.lowercase(Locale.getDefault()).contains(q) }
            }
            matchesArchive && matchesLabel && matchesQuery
        }

        if (filtered.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = when {
                    showArchivedOnly -> "No archived notes."
                    searchQuery.isNotEmpty() -> "No matching notes."
                    else -> "Tap + below to create a note."
                }
                textSize = 14f
                setTextColor(p.textMuted)
                gravity = Gravity.CENTER
                setPadding(0, 56, 0, 0)
            }
            notesContainer.addView(emptyView)
            return
        }

        val pinned = filtered.filter { it.pinned && !it.archived }
        val others = filtered.filter { !it.pinned || it.archived }

        if (pinned.isNotEmpty()) {
            notesContainer.addView(ThemeTokens.sectionLabel(this, "Pinned"))
            notesContainer.addView(buildNoteList(pinned))
        }

        if (others.isNotEmpty()) {
            val label = if (showArchivedOnly) "Archived" else "Notes"
            notesContainer.addView(ThemeTokens.sectionLabel(this, label))
            notesContainer.addView(buildNoteList(others))
        }
    }

    private fun buildNoteList(notes: List<NoteItem>): LinearLayout {
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        notes.forEachIndexed { idx, note -> list.addView(buildNoteCard(note, idx, notes.size)) }
        return list
    }

    private fun buildNoteCard(note: NoteItem, indexInGroup: Int, groupSize: Int): View {
        val p = ThemeTokens.palette(this)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            background = ThemeTokens.surfaceDrawable(
                fillColor = ThemeTokens.noteSurfaceColor(this@NotesActivity, note.colorHex),
                strokeColor = if (note.pinned) p.borderStrong else p.border,
                radiusPx = 16f,
                strokeWidthPx = 1
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 26 }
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
            setTextColor(p.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val copyBtn = TextView(this).apply {
            text = "Copy"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textSecondary)
            setPadding(12, 2, 8, 2)
            setOnClickListener {
                val combined = buildString {
                    if (note.title.isNotBlank()) append(note.title.trim())
                    if (note.content.isNotBlank()) {
                        if (isNotEmpty()) append("\n\n")
                        append(note.content.trim())
                    }
                }
                copyToClipboard("note", combined)
            }
        }

        val pinBtn = TextView(this).apply {
            text = if (note.pinned) "Pinned" else "Pin"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (note.pinned) p.accent else p.textMuted)
            setPadding(10, 2, 2, 2)
            setOnClickListener {
                note.pinned = !note.pinned
                note.updatedAt = System.currentTimeMillis()
                persistAndRefresh()
            }
        }

        topRow.addView(titleView)
        topRow.addView(copyBtn)
        topRow.addView(pinBtn)
        card.addView(topRow)

        if (note.content.isNotBlank()) {
            val bodyBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 8, 0, 2)
            }
            MarkdownRenderer.renderInto(this, bodyBox, note.content, p, maxLinesForPreview = 5)
            card.addView(bodyBox)
        }

        if (note.checklist.isNotEmpty()) {
            val listContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 8, 0, 2)
            }
            for (entry in note.checklist) {
                val cb = CheckBox(this).apply {
                    text = entry.text
                    isChecked = entry.checked
                    textSize = 13f
                    setTextColor(if (entry.checked) p.textMuted else p.textPrimary)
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

        val metaParts = mutableListOf<String>()
        if (note.reminderAtMillis != null) {
            val modeLabel = if (note.remainderRing) "Alarm" else "Notify"
            val remFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(note.reminderAtMillis!!))
            metaParts.add("$modeLabel · $remFmt")
        }
        if (note.deleteAfterNotify || note.deleteAtMillis != null) metaParts.add("Auto-delete")
        if (note.labels.isNotEmpty()) metaParts.add(note.labels.joinToString(" ") { "#$it" })

        if (metaParts.isNotEmpty()) {
            card.addView(TextView(this).apply {
                text = metaParts.joinToString(" · ")
                textSize = 11f
                setTextColor(p.textMuted)
                setPadding(0, 8, 0, 0)
            })
        }

        if (sortMode == NoteSortMode.CUSTOM && groupSize > 1) {
            val orderRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                setPadding(0, 8, 0, 0)
            }
            if (indexInGroup > 0) {
                orderRow.addView(TextView(this).apply {
                    text = "Up"
                    textSize = 12f
                    setTextColor(p.textMuted)
                    setPadding(12, 2, 8, 2)
                    setOnClickListener { swapOrderInGroup(note, -1) }
                })
            }
            if (indexInGroup < groupSize - 1) {
                orderRow.addView(TextView(this).apply {
                    text = "Down"
                    textSize = 12f
                    setTextColor(p.textMuted)
                    setPadding(8, 2, 2, 2)
                    setOnClickListener { swapOrderInGroup(note, 1) }
                })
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
        val p = ThemeTokens.palette(this)
        val isNew = existing == null
        val target = existing ?: NoteItem()

        var selectedColor = target.colorHex
        var isPinned = target.pinned
        var isArchived = target.archived
        var reminderEnabled = target.reminderAtMillis != null || target.remainderRepeat
        var reminderMillis = target.reminderAtMillis
        var reminderRing = target.remainderRing
        var reminderRepeat = target.remainderRepeat
        var repeatMode = target.repeatMode
        var reminderEndMillis = target.reminderEndMillis
        var reminderIndefinite = target.reminderIndefinite
        val workingDays = target.remainderDays.toMutableList()
        val workingIrregular = target.irregularTimes.toMutableList()
        var deleteAfterNotify = target.deleteAfterNotify
        var deleteAtMillis = target.deleteAtMillis

        var textStyle = target.textStyle
        var isBold = target.isBold
        var isItalic = target.isItalic
        var isUnderlined = target.isUnderlined
        var imageUriStr = target.imageUri
        var audioUriStr = target.audioUri
        var drawingText = target.drawingSummary
        val workingLabels = target.labels.toMutableList()
        val workingChecklist = target.checklist.map { it.copy() }.toMutableList()

        if (startMode == "LIST" && workingChecklist.isEmpty()) {
            workingChecklist.add(ChecklistEntry(text = ""))
        }

        val dialogLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 16)
        }

        val topActionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, 0, 0, 14)
        }

        lateinit var pinToggleChip: TextView
        pinToggleChip = TextView(this).apply {
            text = if (isPinned) "Pinned" else "Pin"
            ThemeTokens.styleHeaderChip(this, p, primary = isPinned)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 8 }
            setOnClickListener {
                isPinned = !isPinned
                text = if (isPinned) "Pinned" else "Pin"
                ThemeTokens.styleHeaderChip(this, p, primary = isPinned)
            }
        }

        lateinit var reminderChip: TextView
        reminderChip = TextView(this).apply {
            text = if (reminderEnabled) "Reminder Set" else "Reminder"
            ThemeTokens.styleHeaderChip(this, p, primary = reminderEnabled)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 8 }
            setOnClickListener {
                openNoteReminderDialog(
                    reminderEnabled, reminderMillis, reminderRing, reminderRepeat, repeatMode,
                    reminderEndMillis, reminderIndefinite, workingDays, workingIrregular,
                    deleteAfterNotify, deleteAtMillis
                ) { enabled, millis, ring, repeat, mode, endMillis, indefinite, days, irregular, delAfter, delAt ->
                    reminderEnabled = enabled
                    reminderMillis = millis
                    reminderRing = ring
                    reminderRepeat = repeat
                    repeatMode = mode
                    reminderEndMillis = endMillis
                    reminderIndefinite = indefinite
                    workingDays.clear(); workingDays.addAll(days)
                    workingIrregular.clear(); workingIrregular.addAll(irregular)
                    deleteAfterNotify = delAfter
                    deleteAtMillis = delAt
                    text = if (reminderEnabled) "Reminder Set" else "Reminder"
                    ThemeTokens.styleHeaderChip(this, p, primary = reminderEnabled)
                }
            }
        }

        val archiveChip = TextView(this).apply {
            text = if (isArchived) "Unarchive" else "Archive"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            setOnClickListener {
                isArchived = !isArchived
                text = if (isArchived) "Unarchive" else "Archive"
            }
        }

        topActionRow.addView(pinToggleChip)
        topActionRow.addView(reminderChip)
        topActionRow.addView(archiveChip)
        dialogLayout.addView(topActionRow)

        val titleCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 10, 12, 10)
            background = ThemeTokens.surfaceDrawable(p.surfaceElevated, p.border, 14f, 1)
        }
        val titleInput = EditText(this).apply {
            hint = "Title"
            setText(target.title)
            setTextColor(p.textPrimary)
            setHintTextColor(p.textMuted)
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            background = null
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val copyTitleBtn = TextView(this).apply {
            text = "Copy"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            setOnClickListener { copyToClipboard("title", titleInput.text.toString()) }
        }
        titleCard.addView(titleInput)
        titleCard.addView(copyTitleBtn)
        dialogLayout.addView(titleCard)

        val bodyHeaderRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(2, 14, 0, 6)
        }
        bodyHeaderRow.addView(TextView(this).apply {
            text = "BODY"
            textSize = 11f
            letterSpacing = 0.12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(p.textMuted)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val copyBodyBtn = TextView(this).apply {
            text = "Copy"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            setOnClickListener { copyToClipboard("body", contentInputTextOrEmpty(target, null)) }
        }
        val contentInput = EditText(this).apply {
            hint = "Write a note..."
            setText(formatNoteSpannable(target, target.content))
            setTextColor(p.textPrimary)
            setHintTextColor(p.textMuted)
            minLines = 5
            gravity = Gravity.TOP
            textSize = noteBodySize(textStyle)
            setTypeface(null, currentTypeface(isBold, isItalic))
            setPadding(16, 14, 16, 14)
            background = ThemeTokens.surfaceDrawable(p.surfaceElevated, p.border, 14f, 1)
        }
        copyBodyBtn.setOnClickListener { copyToClipboard("body", contentInput.text.toString()) }
        bodyHeaderRow.addView(copyBodyBtn)
        dialogLayout.addView(bodyHeaderRow)
        dialogLayout.addView(contentInput)

        val checklistSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 10, 0, 6)
        }
        fun rebuildChecklistRows() {
            checklistSection.removeAllViews()
            workingChecklist.forEachIndexed { idx, item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 8 }
                }
                val cb = CheckBox(this).apply {
                    isChecked = item.checked
                    setOnCheckedChangeListener { _, checked -> item.checked = checked }
                }
                val itemInput = EditText(this).apply {
                    setText(item.text)
                    hint = "Tick box item"
                    setTextColor(p.textPrimary)
                    setHintTextColor(p.textMuted)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    addTextChangedListener(object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                            item.text = s?.toString().orEmpty()
                        }
                        override fun afterTextChanged(s: Editable?) {}
                    })
                }
                val removeBtn = TextView(this).apply {
                    text = "Remove"
                    ThemeTokens.styleHeaderChip(this, p, primary = false)
                    setTextColor(p.negative)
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
            setTextColor(p.textSecondary)
            setPadding(2, 6, 0, 6)
        }
        fun appendMarkdownToBody(snippet: String) {
            val current = contentInput.text.toString()
            contentInput.setText(if (current.isBlank()) snippet else "$current\n$snippet")
        }
        fun refreshMediaStatus() {
            val parts = mutableListOf<String>()
            if (workingChecklist.isNotEmpty()) parts.add("Checklist (${workingChecklist.size})")
            if (workingLabels.isNotEmpty()) parts.add("Labels: ${workingLabels.joinToString(", ") { "#$it" }}")
            mediaStatusView.text = parts.joinToString(" · ")
            mediaStatusView.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
        }
        refreshMediaStatus()
        dialogLayout.addView(mediaStatusView)

        val formatRowScroll = HorizontalScrollView(this).apply { setPadding(0, 10, 0, 6) }
        val formatRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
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
            formatRow.addView(TextView(this).apply {
                text = styleOpt.label
                ThemeTokens.styleHeaderChip(this, p, primary = textStyle == styleOpt)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = 8 }
                setOnClickListener {
                    textStyle = styleOpt
                    applyContentFormat()
                }
            })
        }
        for ((label, toggle) in listOf(
            "B" to { isBold = !isBold },
            "I" to { isItalic = !isItalic },
            "U" to { isUnderlined = !isUnderlined }
        )) {
            formatRow.addView(TextView(this).apply {
                text = label
                ThemeTokens.styleHeaderChip(this, p, primary = false)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = 8 }
                setOnClickListener {
                    toggle()
                    applyContentFormat()
                }
            })
        }
        formatRowScroll.addView(formatRow)
        dialogLayout.addView(formatRowScroll)

        val colorScroll = HorizontalScrollView(this).apply { setPadding(0, 10, 0, 8) }
        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val swatchViews = mutableListOf<Pair<String, View>>()
        fun refreshSwatches() {
            for ((hex, v) in swatchViews) {
                val active = hex == selectedColor
                v.background = ThemeTokens.surfaceDrawable(
                    fillColor = Color.parseColor(hex),
                    strokeColor = if (active) p.textPrimary else p.borderStrong,
                    radiusPx = 999f,
                    strokeWidthPx = if (active) 5 else 2
                )
            }
        }
        for ((hex, name) in NoteStorage.KEEP_COLORS) {
            val dot = View(this).apply {
                contentDescription = name
                layoutParams = LinearLayout.LayoutParams(54, 54).apply { rightMargin = 12 }
                setOnClickListener {
                    selectedColor = hex
                    dialogLayout.setBackgroundColor(ThemeTokens.noteSurfaceColor(this@NotesActivity, hex))
                    refreshSwatches()
                }
            }
            swatchViews.add(hex to dot)
            colorRow.addView(dot)
        }
        refreshSwatches()
        colorScroll.addView(colorRow)
        dialogLayout.addView(colorScroll)

        val insertScroll = HorizontalScrollView(this).apply { setPadding(0, 6, 0, 4) }
        val insertRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        insertRow.addView(TextView(this).apply {
            text = "+ Image"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 8 }
            setOnClickListener {
                pendingImageCallback = { uriStr ->
                    imageUriStr = uriStr
                    appendMarkdownToBody("![Image]($uriStr)")
                    refreshMediaStatus()
                }
                pickImageLauncher.launch(arrayOf("image/*"))
            }
        })
        insertRow.addView(TextView(this).apply {
            text = "+ Audio"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { rightMargin = 8 }
            setOnClickListener {
                recordAudioClip(target.id) { path ->
                    audioUriStr = path
                    appendMarkdownToBody("[Audio]($path)")
                    refreshMediaStatus()
                }
            }
        })
        insertRow.addView(TextView(this).apply {
            text = "+ Tick box"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            setOnClickListener {
                workingChecklist.add(ChecklistEntry(text = ""))
                rebuildChecklistRows()
                refreshMediaStatus()
            }
        })
        insertScroll.addView(insertRow)
        dialogLayout.addView(insertScroll)

        dialogLayout.setBackgroundColor(ThemeTokens.noteSurfaceColor(this, selectedColor))
        val scrollWrapper = ScrollView(this).apply { addView(dialogLayout) }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (isNew) "Create Note" else "Edit Note")
            .setView(scrollWrapper)
            .setPositiveButton("Save") { _, _ ->
                val cleanTitle = titleInput.text.toString().trim()
                val cleanContent = contentInput.text.toString().trim()
                val cleanChecklist = workingChecklist
                    .map { it.copy(text = it.text.trim()) }
                    .filter { it.text.isNotEmpty() }
                    .toMutableList()
                if (cleanTitle.isEmpty() && cleanContent.isEmpty() && cleanChecklist.isEmpty() && imageUriStr.isBlank() && audioUriStr.isBlank()) {
                    Toast.makeText(this, "Empty note discarded", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                target.title = cleanTitle
                target.content = cleanContent
                target.checklist.clear(); target.checklist.addAll(cleanChecklist)
                target.colorHex = selectedColor
                target.pinned = isPinned
                target.archived = isArchived
                target.reminderAtMillis = if (reminderEnabled) reminderMillis else null
                target.remainderRing = reminderRing
                target.remainderRepeat = reminderEnabled && reminderRepeat
                target.repeatMode = if (reminderEnabled) repeatMode else "ONCE"
                target.reminderEndMillis = if (reminderEnabled && !reminderIndefinite) reminderEndMillis else null
                target.reminderIndefinite = reminderIndefinite
                target.remainderDays.clear(); target.remainderDays.addAll(workingDays)
                target.irregularTimes.clear(); target.irregularTimes.addAll(workingIrregular)
                target.deleteAfterNotify = deleteAfterNotify
                target.deleteAtMillis = deleteAtMillis
                target.textStyle = textStyle; target.isBold = isBold; target.isItalic = isItalic; target.isUnderlined = isUnderlined
                target.imageUri = imageUriStr; target.audioUri = audioUriStr; target.drawingSummary = drawingText
                target.labels.clear(); target.labels.addAll(workingLabels)
                target.updatedAt = System.currentTimeMillis()
                if (isNew) { target.createdAt = target.updatedAt; target.customOrder = allNotes.size; allNotes.add(target) }
                if (reminderEnabled && reminderMillis != null) {
                    val c = Calendar.getInstance().apply { timeInMillis = reminderMillis!! }
                    CalendarAlarmScheduler.scheduleNoteReminder(
                        this, target.id, cleanTitle.ifBlank { "Note Reminder" },
                        cleanContent.ifBlank { "Note reminder" }, reminderMillis!!, reminderRing,
                        if (reminderRepeat && repeatMode == "REGULAR") workingDays else emptyList(),
                        c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)
                    )
                } else {
                    CalendarAlarmScheduler.cancelEventAlarm(this, target.id)
                }
                persistAndRefresh()
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }

    private fun contentInputTextOrEmpty(target: NoteItem, fallback: EditText?): String =
        fallback?.text?.toString() ?: target.content

    private fun openNoteReminderDialog(
        enabled: Boolean, currentMillis: Long?, currentRing: Boolean, currentRepeat: Boolean,
        currentRepeatMode: String, currentEndMillis: Long?, currentIndefinite: Boolean,
        currentDays: List<Int>, currentIrregular: List<Long>, currentDeleteAfterNotify: Boolean,
        currentDeleteAtMillis: Long?,
        onResult: (Boolean, Long?, Boolean, Boolean, String, Long?, Boolean, List<Int>, List<Long>, Boolean, Long?) -> Unit
    ) {
        val p = ThemeTokens.palette(this)
        val cal = Calendar.getInstance().apply { timeInMillis = currentMillis ?: (System.currentTimeMillis() + 3_600_000L) }
        var chosenMillis = cal.timeInMillis
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 12)
        }
        val enableCheck = CheckBox(this).apply {
            text = "Enable reminder"
            isChecked = enabled
            setTextColor(p.textPrimary)
        }
        val timeBtn = TextView(this).apply {
            text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
            ThemeTokens.styleHeaderChip(this, p, primary = false)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 12 }
            setOnClickListener {
                val c = Calendar.getInstance().apply { timeInMillis = chosenMillis }
                TimePickerDialog(this@NotesActivity, { _, h, m ->
                    val upd = Calendar.getInstance().apply {
                        timeInMillis = chosenMillis
                        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0)
                    }
                    chosenMillis = upd.timeInMillis
                    text = "Time: ${CalendarStorage.formatTimeLabel(chosenMillis)}"
                }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
            }
        }
        layout.addView(enableCheck)
        layout.addView(timeBtn)
        val dialog = AlertDialog.Builder(this)
            .setTitle("Note Reminder")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                onResult(
                    enableCheck.isChecked,
                    if (enableCheck.isChecked) chosenMillis else null,
                    currentRing, currentRepeat, currentRepeatMode, currentEndMillis,
                    currentIndefinite, currentDays, currentIrregular,
                    currentDeleteAfterNotify, currentDeleteAtMillis
                )
            }
            .setNegativeButton("Cancel", null)
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }

    private fun recordAudioClip(noteId: String, onSaved: (String) -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 2001)
            Toast.makeText(this, "Grant microphone permission and tap Audio again", Toast.LENGTH_SHORT).show()
            return
        }
        val outFile = File(filesDir, "note_audio_$noteId.m4a")
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else @Suppress("DEPRECATION") MediaRecorder()
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare(); recorder.start()
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to start recording", Toast.LENGTH_SHORT).show()
            return
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle("Recording Audio...")
            .setMessage("Tap Stop to save recording.")
            .setCancelable(false)
            .setPositiveButton("Stop") { _, _ ->
                try { recorder.stop() } catch (_: RuntimeException) {} finally { recorder.release() }
                onSaved(outFile.absolutePath)
            }
            .create()
        dialog.show()
        UiShell.styleDialog(dialog, this)
    }

    private fun formatNoteSpannable(note: NoteItem, raw: String): CharSequence =
        if (!note.isUnderlined) raw else SpannableString(raw).apply { setSpan(UnderlineSpan(), 0, length, 0) }

    private fun noteBodySize(style: TextStyleMode): Float = when (style) {
        TextStyleMode.H1 -> 22f
        TextStyleMode.H2 -> 18f
        TextStyleMode.BODY -> 14f
    }

    private fun currentTypeface(bold: Boolean, italic: Boolean): Int = when {
        bold && italic -> Typeface.BOLD_ITALIC
        bold -> Typeface.BOLD
        italic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }

    private fun persistAndRefresh() {
        allNotes = NoteStorage.sortNotes(allNotes, sortMode)
        NoteStorage.saveNotes(this, allNotes, sortMode)
        refreshLabelChips()
        renderNotes()
    }
}