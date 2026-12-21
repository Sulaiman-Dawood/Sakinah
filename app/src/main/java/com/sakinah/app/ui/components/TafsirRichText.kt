package com.sakinah.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakinah.app.ui.theme.DimensionTokens

internal sealed class TafsirBlock {
    data class Heading(val text: String) : TafsirBlock()
    data class Paragraph(val text: String) : TafsirBlock()
}

/**
 * Formats raw Tafsir text (including legacy single-block cached entries) into clean paragraphs
 * with rich typographic styling and gentle semantic colors for effortless reading.
 */
internal object TafsirTextFormatter {

    // Calm, high-contrast reading palette on dark glass
    private val BodyColor = Color(0xFFE8EBF0)
    private val QuranQuoteColor = Color(0xFFE7C882)     // Warm Gold for quoted Quran verses
    private val HonorificColor = Color(0xFF8FD6B8)      // Soft Emerald for honorifics & blessings
    private val SpeechQuoteColor = Color(0xFFF0DEC0)    // Warm Cream for quoted speech / Hadith
    private val LeadInColor = Color(0xFF9AC8F5)         // Soft Sky for commentary lead-ins & headings

    private val quranQuoteRegex = Regex("""﴿[^﴾]+﴾|\{[^}]+\}|«[^»]+»""")
    private val speechQuoteRegex = Regex("""["“][^"”]{4,}["”]""")
    private val honorificRegex = Regex(
        """ﷺ|صلى الله عليه وسلم|عليه السلام|عليهم السلام|عليه الصلاة والسلام|رضي الله عنه|رضي الله عنها|رضي الله عنهم|رحمه الله|سبحانه وتعالى|عز وجل|جل جلاله|تبارك وتعالى|تعالى|(?i)\b(?:Subhanahu wa Ta'ala|peace be upon him|peace be upon them|may Allah be pleased with (?:him|her|them)|Exalted is He|Glorified and Exalted)\b"""
    )
    private val leadInRegex = Regex(
        """(?:^|(?<=\s))(?:أي\s*:|المعنى\s*:|والمعنى\s*:|التفسير\s*:|الفوائد\s*:|قال تعالى\s*:|قال الله تعالى\s*:|وقوله تعالى\s*:|قوله تعالى\s*:|وقوله\s*:|قوله\s*:|وفي الحديث\s*:|فائدة\s*:|تنبيه\s*:|(?i)(?:Meaning|Explanation|Commentary|Note|Summary|Allah says|The Prophet said|Ibn Abbas said|Ibn Kathir said)\s*:)"""
    )

    fun splitIntoParagraphs(raw: String, isArabic: Boolean): List<TafsirBlock> {
        val normalized = raw
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
        if (normalized.isEmpty()) return emptyList()

        val rawBlocks = normalized
            .split(Regex("\\n+"))
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.isNotEmpty() }

        val maxParagraphLen = if (isArabic) 220 else 260
        val result = mutableListOf<TafsirBlock>()

        for (block in rawBlocks) {
            if (isHeadingLine(block)) {
                result += TafsirBlock.Heading(block)
            } else if (block.length <= maxParagraphLen) {
                result += TafsirBlock.Paragraph(block)
            } else {
                val sentences = splitIntoSentences(block)
                val grouped = groupSentencesIntoParagraphs(sentences, maxParagraphLen)
                grouped.forEach { para ->
                    if (isHeadingLine(para)) {
                        result += TafsirBlock.Heading(para)
                    } else {
                        result += TafsirBlock.Paragraph(para)
                    }
                }
            }
        }
        return result
    }

    private fun isHeadingLine(text: String): Boolean {
        if (text.length > 72) return false
        if (text.endsWith(".") || text.endsWith("۔") || text.endsWith("؟") || text.endsWith("!")) return false
        return text.endsWith(":") ||
            text.startsWith("تفسير ") ||
            text.startsWith("فوائد ") ||
            text.startsWith("المعنى ") ||
            text.startsWith("The Meaning of", ignoreCase = true) ||
            text.startsWith("Explanation of", ignoreCase = true)
    }

    /**
     * Splits a long paragraph into sentences while respecting quotes, brackets, and Quran braces
     * so quoted verses or Hadith are never broken in the middle.
     */
    private fun splitIntoSentences(text: String): List<String> {
        val sentences = mutableListOf<String>()
        var start = 0
        var parenDepth = 0
        var braceDepth = 0
        var quranDepth = 0
        var guillemetDepth = 0
        var inDoubleQuote = false

        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when (ch) {
                '(' -> parenDepth++
                ')' -> if (parenDepth > 0) parenDepth--
                '{' -> braceDepth++
                '}' -> if (braceDepth > 0) braceDepth--
                '﴿' -> quranDepth++
                '﴾' -> if (quranDepth > 0) quranDepth--
                '«' -> guillemetDepth++
                '»' -> if (guillemetDepth > 0) guillemetDepth--
                '"' -> inDoubleQuote = !inDoubleQuote
            }

            val insideNested = parenDepth > 0 || braceDepth > 0 || quranDepth > 0 || guillemetDepth > 0 || inDoubleQuote
            val isTerminal = ch == '.' || ch == '۔' || ch == '؟' || ch == '!' || ch == '؛'
            val nextIsSpaceOrEnd = (i + 1 == text.length) || text[i + 1].isWhitespace()

            if (!insideNested && isTerminal && nextIsSpaceOrEnd) {
                val segment = text.substring(start, i + 1).trim()
                // Avoid splitting on tiny abbreviations like "v." or "p." or "1."
                if (segment.length >= 25 || i + 1 == text.length) {
                    if (segment.isNotEmpty()) sentences += segment
                    start = i + 1
                }
            }
            i++
        }

        if (start < text.length) {
            val tail = text.substring(start).trim()
            if (tail.isNotEmpty()) sentences += tail
        }

        return if (sentences.isEmpty()) listOf(text) else sentences
    }

    private fun groupSentencesIntoParagraphs(sentences: List<String>, targetMaxLen: Int): List<String> {
        val paragraphs = mutableListOf<String>()
        val current = StringBuilder()

        for (sentence in sentences) {
            if (current.isEmpty()) {
                current.append(sentence)
            } else if (current.length + 1 + sentence.length <= targetMaxLen) {
                current.append(' ').append(sentence)
            } else {
                paragraphs += current.toString().trim()
                current.clear()
                current.append(sentence)
            }
        }
        if (current.isNotEmpty()) {
            paragraphs += current.toString().trim()
        }
        return paragraphs
    }

    fun buildRichAnnotatedString(text: String): AnnotatedString = buildAnnotatedString {
        append(text)

        // 1. Soft sky lead-in labels (e.g., "أي:", "قال تعالى:", "Meaning:")
        leadInRegex.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = LeadInColor,
                    fontWeight = FontWeight.SemiBold
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }

        // 2. Soft emerald honorifics & blessings
        honorificRegex.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = HonorificColor,
                    fontWeight = FontWeight.Medium
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }

        // 3. Warm cream quoted speech / Hadith
        speechQuoteRegex.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = SpeechQuoteColor,
                    fontStyle = FontStyle.Italic
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }

        // 4. Warm gold Quranic verse quotes (applied last so nested verse quotes stay golden)
        quranQuoteRegex.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = QuranQuoteColor,
                    fontWeight = FontWeight.SemiBold,
                    fontStyle = FontStyle.Normal
                ),
                start = match.range.first,
                end = match.range.last + 1
            )
        }
    }

    val bodyTextColor: Color get() = BodyColor
    val headingTextColor: Color get() = LeadInColor
    val headingBarColor: Color get() = QuranQuoteColor
}

@Composable
internal fun TafsirRichText(
    text: String,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false
) {
    val blocks = remember(text, isArabic) {
        TafsirTextFormatter.splitIntoParagraphs(text, isArabic)
    }
    val isLong = remember(text, blocks) {
        collapsible && (blocks.size > 2 || text.length > 320)
    }
    var expanded by remember(text) { mutableStateOf(false) }
    val visibleBlocks = if (isLong && !expanded) blocks.take(2) else blocks

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier
                .fillMaxWidth()
                .animateContentSize()
        ) {
            visibleBlocks.forEachIndexed { index, block ->
                val isLastCollapsedBlock = isLong && !expanded && index == visibleBlocks.lastIndex
                when (block) {
                    is TafsirBlock.Heading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(TafsirTextFormatter.headingBarColor)
                            )
                            Text(
                                text = block.text,
                                color = TafsirTextFormatter.headingTextColor,
                                fontSize = if (isArabic) 16.sp else 15.sp,
                                lineHeight = if (isArabic) 26.sp else 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is TafsirBlock.Paragraph -> {
                        val styled = remember(block.text) {
                            TafsirTextFormatter.buildRichAnnotatedString(block.text)
                        }
                        Text(
                            text = styled,
                            color = TafsirTextFormatter.bodyTextColor,
                            fontSize = if (isArabic) 16.5.sp else 15.5.sp,
                            lineHeight = if (isArabic) 31.sp else 26.sp,
                            maxLines = if (isLastCollapsedBlock) 4 else Int.MAX_VALUE,
                            overflow = if (isLastCollapsedBlock) TextOverflow.Ellipsis else TextOverflow.Clip,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (isLong) {
                val pillShape = RoundedCornerShape(DimensionTokens.RadiusPill)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(pillShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.75.dp, DimensionTokens.HairlineBorder, pillShape)
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (expanded) {
                            if (isArabic) "عرض أقل" else "Show less"
                        } else {
                            if (isArabic) "عرض المزيد" else "Show more"
                        },
                        color = TafsirTextFormatter.headingTextColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        painter = painterResource(
                            id = if (expanded) SakinahIcons.CaretUp else SakinahIcons.CaretDown
                        ),
                        contentDescription = null,
                        tint = TafsirTextFormatter.headingTextColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
