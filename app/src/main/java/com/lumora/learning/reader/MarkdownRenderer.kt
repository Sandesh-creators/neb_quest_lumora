package com.lumora.learning.reader

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.lumora.learning.R

/** Block model emitted by the lightweight Markdown parser. */
enum class MdBlockType { HEADING, PARAGRAPH, BULLETS, NUMBERED, QUOTE, CALLOUT, FORMULA, CODE, TABLE, RULE }

data class MdBlock(
    val type: MdBlockType,
    val text: String = "",
    val level: Int = 0,
    val items: List<String> = emptyList(),
    val header: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val calloutKind: String = "",
    val calloutTitle: String = ""
)

/** One rendered section (a block + its wrapper) used for TTS highlighting and plain-text read aloud. */
data class MdSection(
    val block: MdBlock,
    val wrapper: LinearLayout,
    val plainText: String
)

data class MarkdownStyle(
    val baseSizeSp: Float = 15f,
    val textColor: Int = Color.parseColor("#171923"),
    val headingColor: Int = textColor,
    val mutedColor: Int = Color.parseColor("#5A6070"),
    val accentColor: Int = Color.parseColor("#5B6AF0"),
    val accentContainer: Int = Color.parseColor("#EFEFFB"),
    val codeBg: Int = Color.parseColor("#EFEFE9"),
    val cardBg: Int = Color.parseColor("#FFFFFF"),
    val dividerColor: Int = Color.parseColor("#E4E4DC"),
    val lineSpacingMult: Float = 1.35f,
    val letterSpacing: Float = 0f,
    val fontFamily: String = "lexend",
    val maxWidthDp: Int = 640
)

/**
 * Native, dependency-free Markdown renderer supporting:
 * headings, paragraphs, bullet/numbered lists, quotes/callouts, formula blocks,
 * inline/fenced code, tables, horizontal rules, links, bold/italic/underline/strikethrough.
 */
object MarkdownRenderer {

    // ---------------- parser ----------------
    fun parse(markdown: String): List<MdBlock> {
        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n")
        val out = mutableListOf<MdBlock>()
        var i = 0
        while (i < lines.size) {
            val raw = lines[i]
            val line = raw.trim()
            if (line.isEmpty()) { i++; continue }

            // Fenced code block
            if (line.startsWith("```")) {
                val lang = line.removePrefix("```").trim().lowercase()
                val buf = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    buf.add(lines[i]); i++
                }
                if (i < lines.size) i++
                val body = buf.joinToString("\n").trim()
                if (lang.contains("math") || lang.contains("formula") || lang.contains("latex")) {
                    out.add(MdBlock(MdBlockType.FORMULA, text = body))
                } else {
                    out.add(MdBlock(MdBlockType.CODE, text = body))
                }
                continue
            }

            // $$ formula block (single-line or multi-line)
            if (line.startsWith("$$")) {
                val firstRest = line.removePrefix("$$").trim()
                if (firstRest.endsWith("$$") && firstRest.length >= 4) {
                    val inner = firstRest.substring(0, firstRest.length - 2).trim()
                    out.add(MdBlock(MdBlockType.FORMULA, text = inner))
                    i++
                } else {
                    val buf = mutableListOf<String>()
                    if (firstRest.isNotEmpty()) buf.add(firstRest)
                    i++
                    while (i < lines.size) {
                        val l = lines[i].trim()
                        if (l.endsWith("$$")) {
                            val before = l.removeSuffix("$$").trim()
                            if (before.isNotEmpty()) buf.add(before)
                            i++
                            break
                        }
                        buf.add(lines[i]); i++
                    }
                    out.add(MdBlock(MdBlockType.FORMULA, text = buf.joinToString("\n").trim()))
                }
                continue
            }

            // Heading
            if (line.startsWith("#")) {
                val m = Regex("^(#{1,6})\\s+(.*)$").find(line)
                if (m != null) {
                    val level = m.groupValues[1].length
                    out.add(MdBlock(MdBlockType.HEADING, text = m.groupValues[2].trim(), level = level))
                    i++; continue
                }
            }

            // Horizontal rule
            if (Regex("^(-{3,}|\\*{3,}|_{3,})$").matches(line.replace(" ", ""))) {
                out.add(MdBlock(MdBlockType.RULE)); i++; continue
            }

            // Blockquote / callout
            if (line.startsWith(">")) {
                val buf = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    buf.add(lines[i].trim().removePrefix(">").trim()); i++
                }
                var kind = ""
                var title = ""
                var startIdx = 0
                val first = buf.firstOrNull().orEmpty()
                val cm = Regex("^\\[!([A-Za-z]+)]\\s*(.*)$").find(first)
                if (cm != null) {
                    kind = cm.groupValues[1].uppercase()
                    title = cm.groupValues[2].trim()
                    startIdx = 1
                }
                val body = buf.drop(startIdx).joinToString("\n").trim()
                if (body.contains("\n") || kind.isNotBlank()) {
                    val defaultTitle = when (kind) {
                        "TIP", "HINT" -> "Tip"
                        "WARNING", "CAUTION" -> "Warning"
                        "IMPORTANT" -> "Important"
                        "NOTE" -> "Note"
                        else -> "Callout"
                    }
                    out.add(MdBlock(
                        if (kind.isNotBlank()) MdBlockType.CALLOUT else MdBlockType.QUOTE,
                        text = body,
                        calloutKind = kind,
                        calloutTitle = title.ifBlank { defaultTitle }
                    ))
                } else {
                    out.add(MdBlock(MdBlockType.QUOTE, text = body))
                }
                continue
            }

            // Table
            if (line.contains("|") && i + 1 < lines.size) {
                val sep = lines[i + 1].trim()
                if (sep.contains("-") && Regex("^\\|?[\\s:|-]+\\|?$").matches(sep)) {
                    val header = splitTableRow(line)
                    val rows = mutableListOf<List<String>>()
                    i += 2
                    while (i < lines.size) {
                        val r = lines[i].trim()
                        if (r.isEmpty() || !r.contains("|")) break
                        rows.add(splitTableRow(r)); i++
                    }
                    out.add(MdBlock(MdBlockType.TABLE, header = header, rows = rows))
                    continue
                }
            }

            // Bullet list
            if (Regex("^[-*+]\\s+.*").matches(line)) {
                val items = mutableListOf<String>()
                while (i < lines.size) {
                    val l = lines[i].trim()
                    if (Regex("^[-*+]\\s+.*").matches(l)) {
                        items.add(l.replaceFirst(Regex("^[-*+]\\s+"), "").trim()); i++
                    } else if (l.isNotEmpty() && lines[i].startsWith(" ") && items.isNotEmpty() && !l.startsWith(">")) {
                        items[items.size - 1] = items.last() + " " + l
                        i++
                    } else break
                }
                out.add(MdBlock(MdBlockType.BULLETS, items = items))
                continue
            }

            // Numbered list
            if (Regex("^\\d+[.)]\\s+.*").matches(line)) {
                val items = mutableListOf<String>()
                while (i < lines.size) {
                    val l = lines[i].trim()
                    if (Regex("^\\d+[.)]\\s+.*").matches(l)) {
                        items.add(l.replaceFirst(Regex("^\\d+[.)]\\s+"), "").trim()); i++
                    } else break
                }
                out.add(MdBlock(MdBlockType.NUMBERED, items = items))
                continue
            }

            // Paragraph
            val para = mutableListOf<String>()
            while (i < lines.size) {
                val l = lines[i]
                val t = l.trim()
                if (t.isEmpty()) break
                if (para.isNotEmpty() && isBlockStart(lines, i)) break
                para.add(t); i++
            }
            if (para.isNotEmpty()) out.add(MdBlock(MdBlockType.PARAGRAPH, text = para.joinToString(" ")))
            else i++
        }
        return out
    }

    private fun isBlockStart(lines: List<String>, idx: Int): Boolean {
        val t = lines[idx].trim()
        if (t.startsWith("#") && Regex("^#{1,6}\\s+").containsMatchIn(t)) return true
        if (t.startsWith("```") || t.startsWith("$$") || t.startsWith(">")) return true
        if (Regex("^[-*+]\\s+").containsMatchIn(t) || Regex("^\\d+[.)]\\s+").containsMatchIn(t)) return true
        if (Regex("^(-{3,}|\\*{3,}|_{3,})$").matches(t.replace(" ", ""))) return true
        if (t.contains("|") && idx + 1 < lines.size) {
            val sep = lines[idx + 1].trim()
            if (sep.contains("-") && Regex("^\\|?[\\s:|-]+\\|?$").matches(sep)) return true
        }
        return false
    }

    private fun splitTableRow(line: String): List<String> {
        var s = line.trim()
        if (s.startsWith("|")) s = s.substring(1)
        if (s.endsWith("|")) s = s.substring(0, s.length - 1)
        return s.split("|").map { it.trim() }
    }

    // ---------------- rendering ----------------
    fun render(ctx: Context, container: LinearLayout, markdown: String, style: MarkdownStyle): List<MdSection> {
        container.removeAllViews()
        val blocks = parse(markdown)
        val sections = mutableListOf<MdSection>()
        val density = ctx.resources.displayMetrics.density
        val dp: (Int) -> Int = { v -> (v * density).toInt() }

        blocks.forEach { block ->
            val wrapper = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(14) }
                setPadding(dp(4), dp(4), dp(4), dp(4))
            }
            val view: View = when (block.type) {
                MdBlockType.HEADING -> renderHeading(ctx, block, style, dp)
                MdBlockType.PARAGRAPH -> renderParagraph(ctx, block.text, style, dp)
                MdBlockType.BULLETS -> renderList(ctx, block.items, false, style, dp)
                MdBlockType.NUMBERED -> renderList(ctx, block.items, true, style, dp)
                MdBlockType.QUOTE -> renderCallout(ctx, block.text, "Quote", style, dp, accent = false)
                MdBlockType.CALLOUT -> renderCallout(ctx, block.text, block.calloutTitle, style, dp, accent = true)
                MdBlockType.FORMULA -> renderFormula(ctx, block.text, style, dp)
                MdBlockType.CODE -> renderCode(ctx, block.text, style, dp)
                MdBlockType.TABLE -> renderTable(ctx, block, style, dp)
                MdBlockType.RULE -> View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply {
                        topMargin = dp(6); bottomMargin = dp(6)
                    }
                    setBackgroundColor(style.dividerColor)
                }
            }
            wrapper.addView(view, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            container.addView(wrapper)
            sections.add(MdSection(block, wrapper, sectionPlainText(block)))
        }
        return sections
    }

    private fun baseTypeface(ctx: Context, bold: Boolean, italic: Boolean, family: String, mono: Boolean = false): Typeface {
        if (mono) return Typeface.MONOSPACE
        val res = if (family == "opendyslexic") {
            if (bold) R.font.opendyslexic_bold else R.font.opendyslexic_regular
        } else {
            if (bold) R.font.lexend_semibold else R.font.lexend_regular
        }
        val tf = try { ResourcesCompat.getFont(ctx, res) } catch (_: Exception) { null }
        val style = (if (bold) Typeface.BOLD else Typeface.NORMAL) or (if (italic) Typeface.ITALIC else 0)
        return if (tf != null) Typeface.create(tf, style) else Typeface.create(Typeface.DEFAULT, style)
    }

    private fun makeTextView(ctx: Context, style: MarkdownStyle): TextView {
        val tv = TextView(ctx)
        tv.setTextColor(style.textColor)
        tv.setLineSpacing(0f, style.lineSpacingMult)
        tv.letterSpacing = style.letterSpacing
        return tv
    }

    private fun renderHeading(ctx: Context, block: MdBlock, style: MarkdownStyle, dp: (Int) -> Int): View {
        val tv = makeTextView(ctx, style)
        val size = when (block.level) {
            1 -> style.baseSizeSp + 9f
            2 -> style.baseSizeSp + 5f
            3 -> style.baseSizeSp + 2f
            else -> style.baseSizeSp + 0.5f
        }
        tv.textSize = size
        tv.setTextColor(style.headingColor)
        tv.setTypeface(baseTypeface(ctx, true, false, style.fontFamily))
        tv.setLineSpacing(0f, 1.2f)
        tv.text = buildInline(block.text, style, baseBold = true)
        tv.setPadding(0, dp(4), 0, dp(2))
        return tv
    }

    private fun renderParagraph(ctx: Context, text: String, style: MarkdownStyle, dp: (Int) -> Int): View {
        val tv = makeTextView(ctx, style)
        tv.textSize = style.baseSizeSp
        tv.setTypeface(baseTypeface(ctx, false, false, style.fontFamily))
        tv.text = buildInline(text, style)
        tv.maxWidth = dp(style.maxWidthDp)
        return tv
    }

    private fun renderList(ctx: Context, items: List<String>, numbered: Boolean, style: MarkdownStyle, dp: (Int) -> Int): View {
        val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        items.forEachIndexed { index, item ->
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }
            val bullet = TextView(ctx).apply {
                text = if (numbered) "${index + 1}." else "•"
                textSize = style.baseSizeSp
                setTextColor(style.accentColor)
                setTypeface(baseTypeface(ctx, true, false, style.fontFamily))
                layoutParams = LinearLayout.LayoutParams(dp(28), LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            row.addView(bullet)
            val tv = makeTextView(ctx, style)
            tv.textSize = style.baseSizeSp
            tv.setTypeface(baseTypeface(ctx, false, false, style.fontFamily))
            tv.text = buildInline(item, style)
            tv.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            row.addView(tv)
            col.addView(row)
        }
        return col
    }

    private fun renderCallout(ctx: Context, bodyText: String, title: String, style: MarkdownStyle, dp: (Int) -> Int, accent: Boolean): View {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setColor(style.accentContainer)
            if (accent) setStroke(dp(1), blend(style.accentColor, style.cardBg, 0.35f))
        }
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val titleView = TextView(ctx).apply {
            textSize = style.baseSizeSp - 2f
            setTextColor(style.accentColor)
            setTypeface(baseTypeface(ctx, true, false, style.fontFamily))
            letterSpacing = 0.05f
            this.text = title.uppercase()
        }
        col.addView(titleView)
        val body = makeTextView(ctx, style)
        body.textSize = style.baseSizeSp
        body.setTypeface(baseTypeface(ctx, false, false, style.fontFamily))
        body.text = buildInline(bodyText, style)
        body.setPadding(0, dp(4), 0, 0)
        col.addView(body)
        return col
    }

    private fun renderFormula(ctx: Context, formula: String, style: MarkdownStyle, dp: (Int) -> Int): View {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setColor(if (isVeryDark(style.textColor)) style.accentContainer else style.codeBg)
            setStroke(dp(1), blend(style.accentColor, style.cardBg, 0.5f))
        }
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val tag = TextView(ctx).apply {
            text = "FORMULA"
            textSize = style.baseSizeSp - 3f
            setTextColor(style.accentColor)
            setTypeface(baseTypeface(ctx, true, false, style.fontFamily))
            letterSpacing = 0.08f
        }
        col.addView(tag)
        val tv = TextView(ctx).apply {
            text = formula
            textSize = style.baseSizeSp + 2f
            setTextColor(style.textColor)
            setTypeface(baseTypeface(ctx, true, false, style.fontFamily))
            setLineSpacing(0f, style.lineSpacingMult)
            setPadding(0, dp(6), 0, 0)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        col.addView(tv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        return col
    }

    private fun renderCode(ctx: Context, code: String, style: MarkdownStyle, dp: (Int) -> Int): View {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14).toFloat()
            setColor(style.codeBg)
        }
        val tv = TextView(ctx).apply {
            text = code
            textSize = style.baseSizeSp - 1f
            setTextColor(style.textColor)
            typeface = Typeface.MONOSPACE
            setLineSpacing(dp(2).toFloat(), 1.1f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = bg
            setTextIsSelectable(false)
        }
        return tv
    }

    private fun renderTable(ctx: Context, block: MdBlock, style: MarkdownStyle, dp: (Int) -> Int): View {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setColor(style.accentContainer)
            setStroke(dp(1), style.dividerColor)
        }
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = bg
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        val allRows = listOf(block.header) + block.rows
        val colCount = allRows.maxOfOrNull { it.size } ?: 1
        allRows.forEachIndexed { rIdx, row ->
            val rowView = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, dp(6))
            }
            for (c in 0 until colCount) {
                val cellText = row.getOrNull(c).orEmpty()
                val tv = TextView(ctx).apply {
                    text = buildInline(cellText, style, baseBold = rIdx == 0)
                    textSize = style.baseSizeSp - 2f
                    setTextColor(if (rIdx == 0) style.headingColor else style.textColor)
                    setTypeface(baseTypeface(ctx, rIdx == 0, false, style.fontFamily))
                    setLineSpacing(0f, 1.2f)
                    setPadding(dp(4), 0, dp(8), 0)
                }
                rowView.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
            col.addView(rowView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            if (rIdx < allRows.size - 1) {
                col.addView(View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
                    setBackgroundColor(style.dividerColor)
                })
            }
        }
        val scroller = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            addView(col, android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        return scroller
    }

    // ---------------- inline markdown ----------------
    fun buildInline(src: String, style: MarkdownStyle, baseBold: Boolean = false): CharSequence {
        val sb = SpannableStringBuilder()
        parseInline(sb, src, style, baseBold, false)
        return sb
    }

    private fun findClosingSeq(src: String, marker: String, from: Int): Int {
        var idx = src.indexOf(marker, from)
        while (idx > 0) {
            if (idx + marker.length <= src.length && (idx == 0 || src[idx - 1] != '\\')) return idx
            idx = src.indexOf(marker, idx + marker.length)
        }
        return -1
    }

    private fun findClosingChar(src: String, ch: Char, from: Int): Int {
        var idx = src.indexOf(ch, from)
        while (idx > 0) {
            if (src.getOrNull(idx - 1) != '\\') return idx
            idx = src.indexOf(ch, idx + 1)
        }
        return -1
    }

    private fun parseInline(sb: SpannableStringBuilder, src: String, style: MarkdownStyle, bold: Boolean, italic: Boolean) {
        var i = 0
        val buf = StringBuilder()
        fun flush() {
            if (buf.isEmpty()) return
            val start = sb.length
            sb.append(buf)
            val end = sb.length
            if (bold) sb.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (italic) sb.setSpan(StyleSpan(Typeface.ITALIC), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            buf.setLength(0)
        }
        while (i < src.length) {
            val ch = src[i]
            when {
                (src.startsWith("**", i) || src.startsWith("__", i)) -> {
                    val marker = src.substring(i, i + 2)
                    val close = findClosingSeq(src, marker, i + 2)
                    if (close > i + 2) {
                        flush()
                        parseInline(sb, src.substring(i + 2, close), style, true, italic)
                        i = close + 2
                    } else { buf.append(ch); i++ }
                }
                src.startsWith("<u>", i) -> {
                    val close = src.indexOf("</u>", i + 3)
                    if (close >= 0) {
                        flush()
                        val start = sb.length
                        parseInline(sb, src.substring(i + 3, close), style, bold, italic)
                        sb.setSpan(UnderlineSpan(), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        i = close + 4
                    } else { buf.append(ch); i++ }
                }
                ch == '*' || ch == '_' -> {
                    val prevWord = i > 0 && src[i - 1].isLetterOrDigit()
                    val nextWord = i + 1 < src.length && src[i + 1].isLetterOrDigit()
                    if (ch == '_' && prevWord && nextWord) { buf.append(ch); i++; }
                    else {
                        val close = findClosingChar(src, ch, i + 1)
                        if (close > i + 1) {
                            flush()
                            parseInline(sb, src.substring(i + 1, close), style, bold, true)
                            i = close + 1
                        } else { buf.append(ch); i++ }
                    }
                }
                ch == '`' -> {
                    val close = src.indexOf('`', i + 1)
                    if (close > i) {
                        flush()
                        val start = sb.length
                        sb.append(src.substring(i + 1, close))
                        val end = sb.length
                        sb.setSpan(BackgroundColorSpan(style.codeBg), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(ForegroundColorSpan(style.accentColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(TypefaceSpan("monospace"), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        i = close + 1
                    } else { buf.append(ch); i++ }
                }
                src.startsWith("~~", i) -> {
                    val close = src.indexOf("~~", i + 2)
                    if (close > i + 2) {
                        flush()
                        val start = sb.length
                        sb.append(stripInline(src.substring(i + 2, close)))
                        sb.setSpan(StrikethroughSpan(), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        i = close + 2
                    } else { buf.append(ch); i++ }
                }
                src.startsWith("![", i) -> {
                    val closeBracket = src.indexOf(']', i + 2)
                    if (closeBracket > i && closeBracket + 1 < src.length && src[closeBracket + 1] == '(') {
                        val closeParen = src.indexOf(')', closeBracket + 2)
                        if (closeParen > 0) {
                            flush()
                            val alt = src.substring(i + 2, closeBracket)
                            val start = sb.length
                            sb.append("[Image: ${alt.ifBlank { "illustration" }}]")
                            sb.setSpan(ForegroundColorSpan(style.accentColor), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            i = closeParen + 1
                        } else { buf.append(ch); i++ }
                    } else { buf.append(ch); i++ }
                }
                ch == '[' -> {
                    val closeBracket = src.indexOf(']', i + 1)
                    var handled = false
                    if (closeBracket > i && closeBracket + 1 < src.length && src[closeBracket + 1] == '(') {
                        val closeParen = src.indexOf(')', closeBracket + 2)
                        if (closeParen > 0) {
                            flush()
                            val start = sb.length
                            parseInline(sb, src.substring(i + 1, closeBracket), style, bold, italic)
                            sb.setSpan(UnderlineSpan(), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            sb.setSpan(ForegroundColorSpan(style.accentColor), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            i = closeParen + 1
                            handled = true
                        }
                    }
                    if (!handled) { buf.append(ch); i++ }
                }
                ch == '$' && i + 1 < src.length && !src[i + 1].isWhitespace() -> {
                    val close = src.indexOf('$', i + 1)
                    if (close > i + 1) {
                        flush()
                        val start = sb.length
                        sb.append(src.substring(i + 1, close))
                        val end = sb.length
                        sb.setSpan(ForegroundColorSpan(style.accentColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        sb.setSpan(StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        i = close + 1
                    } else { buf.append(ch); i++ }
                }
                ch == '\\' && i + 1 < src.length && src[i + 1] in "*_`#[]()>|~$" -> {
                    buf.append(src[i + 1]); i += 2
                }
                else -> { buf.append(ch); i++ }
            }
        }
        flush()
    }

    private fun stripInline(s: String): String = s
        .replace(Regex("!\\[([^]]*)]\\([^)]*\\)"), "$1")
        .replace(Regex("\\[([^]]*)]\\([^)]*\\)"), "$1")
        .replace("**", "").replace("__", "").replace("~~", "").replace("<u>", "").replace("</u>", "")
        .replace("`", "").replace("$", "")

    // ---------------- plain text / TTS ----------------
    private fun sectionPlainText(block: MdBlock): String = when (block.type) {
        MdBlockType.HEADING -> stripMarkdown(block.text)
        MdBlockType.PARAGRAPH, MdBlockType.QUOTE, MdBlockType.CALLOUT, MdBlockType.CODE, MdBlockType.FORMULA ->
            stripMarkdown(block.text)
        MdBlockType.BULLETS, MdBlockType.NUMBERED ->
            block.items.joinToString(". ") { stripMarkdown(it) }
        MdBlockType.TABLE ->
            (listOf(block.header) + block.rows).joinToString(". ") { row -> row.joinToString(", ") { stripMarkdown(it) } }
        MdBlockType.RULE -> ""
    }

    /** Strips Markdown syntax (#, *, _, backticks, table pipes, URLs) before TextToSpeech. */
    fun stripMarkdown(markdown: String): String {
        var s = markdown.replace("\r\n", "\n")
        s = Regex("```[a-zA-Z0-9_-]*\\n?").replace(s, " ")
        s = s.replace("```", " ")
        s = s.replace("$$", " ")
        s = Regex("!\\[([^]]*)]\\([^)]*\\)").replace(s) { it.groupValues[1] }
        s = Regex("\\[([^]]*)]\\([^)]*\\)").replace(s) { it.groupValues[1] }
        s = Regex("https?://\\S+").replace(s, " ")
        s = Regex("(?m)^\\s{0,3}#{1,6}\\s*").replace(s, "")
        s = Regex("(?m)^\\s*>\\s?").replace(s, "")
        s = Regex("(?m)^\\s*[-*+]\\s+").replace(s, "")
        s = Regex("(?m)^\\s*\\d+[.)]\\s+").replace(s, "")
        s = s.replace(Regex("(?m)^\\s*\\|?[\\s:|-]+\\|?\\s*$"), " ")
        s = s.replace("|", ", ")
        s = s.replace(Regex("(?m)^\\s*(-{3,}|\\*{3,}|_{3,})\\s*$"), " ")
        s = s.replace("<u>", "").replace("</u>", "")
        s = s.replace("**", "").replace("__", "").replace("~~", "")
        s = s.replace("*", "").replace("_", "").replace("`", "").replace("$", "")
        s = Regex("[ \\t]+").replace(s, " ")
        s = Regex("\\n{3,}").replace(s, "\n\n")
        return s.trim()
    }

    fun plainText(markdown: String): String = stripMarkdown(markdown)

    // ---------------- color helpers ----------------
    fun blend(c1: Int, c2: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val r = (Color.red(c1) * (1 - f) + Color.red(c2) * f).toInt()
        val g = (Color.green(c1) * (1 - f) + Color.green(c2) * f).toInt()
        val b = (Color.blue(c1) * (1 - f) + Color.blue(c2) * f).toInt()
        return Color.rgb(r, g, b)
    }

    fun lighten(c: Int, amount: Float): Int = blend(c, Color.WHITE, amount)
    fun darken(c: Int, amount: Float): Int = blend(c, Color.BLACK, amount)
    fun isVeryDark(c: Int): Boolean {
        val lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
        return lum < 0.35
    }
}
