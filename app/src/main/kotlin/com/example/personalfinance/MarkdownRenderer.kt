package com.example.personalfinance

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.media.MediaPlayer
import android.net.Uri
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

object MarkdownRenderer {

    private var activePlayer: MediaPlayer? = null

    fun renderInto(
        context: Context,
        container: LinearLayout,
        markdown: String,
        palette: ThemePalette,
        maxLinesForPreview: Int? = null
    ) {
        container.removeAllViews()
        val lines = markdown.lines()
        val textBuffer = SpannableStringBuilder()
        var lineCount = 0

        fun flushText() {
            if (textBuffer.isEmpty()) return
            if (maxLinesForPreview != null && lineCount >= maxLinesForPreview) {
                textBuffer.clear()
                return
            }
            val tv = TextView(context).apply {
                text = SpannableStringBuilder(textBuffer)
                textSize = 14f
                setLineSpacing(6f, 1.15f)
                setTextColor(palette.textSecondary)
                if (maxLinesForPreview != null) {
                    maxLines = (maxLinesForPreview - lineCount).coerceAtLeast(1)
                }
            }
            container.addView(tv)
            textBuffer.clear()
        }

        val imageRegex = Regex("""^!\[(.*?)\]\((.+)\)$""")
        val audioRegex = Regex("""^\[Audio\]\((.+)\)$""")

        for (rawLine in lines) {
            val line = rawLine.trimEnd()
            if (maxLinesForPreview != null && lineCount >= maxLinesForPreview) break

            val imgMatch = imageRegex.matchEntire(line)
            if (imgMatch != null) {
                flushText()
                val uriStr = imgMatch.groupValues[2].trim()
                container.addView(buildImageView(context, uriStr, palette))
                lineCount++
                continue
            }

            val audioMatch = audioRegex.matchEntire(line)
            if (audioMatch != null) {
                flushText()
                val path = audioMatch.groupValues[1].trim()
                container.addView(buildAudioRow(context, path, palette))
                lineCount++
                continue
            }

            if (textBuffer.isNotEmpty()) textBuffer.append('\n')
            when {
                line.startsWith("## ") -> {
                    val start = textBuffer.length
                    textBuffer.append(line.removePrefix("## "))
                    textBuffer.setSpan(StyleSpan(Typeface.BOLD), start, textBuffer.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                line.startsWith("# ") -> {
                    val start = textBuffer.length
                    textBuffer.append(line.removePrefix("# "))
                    textBuffer.setSpan(StyleSpan(Typeface.BOLD), start, textBuffer.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    textBuffer.append("• ").append(inlineFormat(line.drop(2)))
                }
                else -> {
                    textBuffer.append(inlineFormat(line))
                }
            }
            lineCount++
        }

        flushText()
    }

    private fun inlineFormat(text: String): SpannableStringBuilder {
        val sb = SpannableStringBuilder(text)
        val boldRegex = Regex("""\*\*(.+?)\*\*""")
        for (match in boldRegex.findAll(text)) {
            val start = match.range.first
            val end = match.range.last + 1
            sb.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sb
    }

    private fun buildImageView(context: Context, uriStr: String, palette: ThemePalette): View {
        val iv = ImageView(context).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                340
            ).apply {
                topMargin = 8
                bottomMargin = 8
            }
            background = ThemeTokens.surfaceDrawable(palette.surfaceElevated, palette.border, 12f, 1)
        }
        val loaded = runCatching {
            val uri = Uri.parse(uriStr)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()

        if (loaded != null) {
            iv.setImageBitmap(loaded)
            return iv
        }

        return TextView(context).apply {
            text = "Attachment: image"
            textSize = 12f
            setTextColor(palette.textMuted)
            setPadding(0, 6, 0, 6)
        }
    }

    private fun buildAudioRow(context: Context, path: String, palette: ThemePalette): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 12, 16, 12)
            background = ThemeTokens.surfaceDrawable(palette.surfaceElevated, palette.border, 12f, 1)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 8
                bottomMargin = 8
            }
        }
        val label = TextView(context).apply {
            text = "Voice memo"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val action = TextView(context).apply {
            text = "Play"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.accent)
            setOnClickListener {
                togglePlayback(context, path, this)
            }
        }
        row.addView(label)
        row.addView(action)
        return row
    }

    private fun togglePlayback(context: Context, path: String, labelView: TextView) {
        if (activePlayer?.isPlaying == true) {
            activePlayer?.stop()
            activePlayer?.release()
            activePlayer = null
            labelView.text = "Play"
            return
        }
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                start()
                setOnCompletionListener {
                    labelView.text = "Play"
                    release()
                    activePlayer = null
                }
            }
            activePlayer = player
            labelView.text = "Stop"
        }.onFailure {
            Toast.makeText(context, "Unable to play audio", Toast.LENGTH_SHORT).show()
        }
    }
}