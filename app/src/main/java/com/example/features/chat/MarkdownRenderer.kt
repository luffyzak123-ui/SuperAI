package com.example.features.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CodeBlockBackground
import com.example.ui.theme.CodeBlockHeader
import com.example.ui.theme.CodeBlockMuted
import com.example.util.ChatExportFormatter
import com.example.ui.theme.CodeBlockText
import com.example.ui.theme.JetBrainsMonoFontFamily

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class BulletItem(val text: String) : MdBlock
    data class NumberedItem(val number: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data object Divider : MdBlock
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    SelectionContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MdBlock.Heading -> {
                        val style = when (block.level) {
                            1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                            else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = style,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    is MdBlock.Paragraph -> {
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    is MdBlock.BulletItem -> {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 4.dp, end = 8.dp)
                            )
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.NumberedItem -> {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "${block.number}.",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 2.dp, end = 6.dp)
                            )
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.Quote -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(vertical = 8.dp, horizontal = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(22.dp)
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = parseInlineMarkdown(block.text),
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    is MdBlock.Divider -> {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    is MdBlock.CodeBlock -> CodeBlockCard(block.language, block.code)
                    is MdBlock.Table -> MarkdownTableView(block.headers, block.rows)
                }
            }
        }
    }
}

@Composable
private fun CodeBlockCard(language: String, code: String) {
    val context = LocalContext.current
    var copied by remember(code) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CodeBlockBackground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CodeBlockHeader)
                    .padding(start = 14.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "code" },
                    style = MaterialTheme.typography.labelMedium,
                    color = CodeBlockMuted
                )
                IconButton(
                    onClick = {
                        ChatExportFormatter.copyToClipboard(context, code, label = "Code")
                        copied = true
                    }
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy code",
                        tint = if (copied) MaterialTheme.colorScheme.secondary else CodeBlockMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                Text(
                    text = code,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = CodeBlockText
                )
            }
        }
    }
}

@Composable
private fun MarkdownTableView(headers: List<String>, rows: List<List<String>>) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
                        .padding(vertical = 6.dp)
                ) {
                    headers.forEach { header ->
                        Text(
                            text = parseInlineMarkdown(header),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .width(128.dp)
                                .padding(horizontal = 8.dp)
                        )
                    }
                }
                rows.forEach { row ->
                    Row(modifier = Modifier.padding(vertical = 6.dp)) {
                        headers.indices.forEach { idx ->
                            val cell = row.getOrNull(idx).orEmpty()
                            Text(
                                text = parseInlineMarkdown(cell),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .width(128.dp)
                                    .padding(horizontal = 8.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    val result = mutableListOf<MdBlock>()
    val lines = raw.replace("\r\n", "\n").split("\n")
    var i = 0
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            result.add(MdBlock.Paragraph(paragraphBuffer.joinToString("\n")))
            paragraphBuffer.clear()
        }
    }

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // Fenced code block (gracefully handles unclosed fence while streaming!)
        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            result.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        // Table detection
        if (trimmed.contains("|") && i + 1 < lines.size && isTableSeparator(lines[i + 1])) {
            flushParagraph()
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains("|")) {
                rows.add(splitTableRow(lines[i]))
                i++
            }
            result.add(MdBlock.Table(headers, rows))
            continue
        }

        // Horizontal rule
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            result.add(MdBlock.Divider)
            i++
            continue
        }

        // Headings
        val headingMatch = Regex("^(#{1,4})\\s+(.*)").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            result.add(MdBlock.Heading(headingMatch.groupValues[1].length, headingMatch.groupValues[2]))
            i++
            continue
        }

        // Blockquote
        if (trimmed.startsWith("> ")) {
            flushParagraph()
            result.add(MdBlock.Quote(trimmed.removePrefix("> ")))
            i++
            continue
        }

        // Bullet list
        val bulletMatch = Regex("^[-*+]\\s+(.*)").find(trimmed)
        if (bulletMatch != null) {
            flushParagraph()
            result.add(MdBlock.BulletItem(bulletMatch.groupValues[1]))
            i++
            continue
        }

        // Numbered list
        val numMatch = Regex("^(\\d+)[.)]\\s+(.*)").find(trimmed)
        if (numMatch != null) {
            flushParagraph()
            result.add(MdBlock.NumberedItem(numMatch.groupValues[1], numMatch.groupValues[2]))
            i++
            continue
        }

        paragraphBuffer.add(line)
        i++
    }
    flushParagraph()
    return result
}

private fun isTableSeparator(line: String): Boolean {
    val cleaned = line.trim().removePrefix("|").removeSuffix("|")
    if (!cleaned.contains("-")) return false
    return cleaned.split("|").all { cell ->
        cell.trim().matches(Regex("^:?-{2,}:?$"))
    }
}

private fun splitTableRow(line: String): List<String> =
    line.trim().removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

@Composable
private fun parseInlineMarkdown(text: String): AnnotatedString {
    val inlineCodeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    return remember(text, inlineCodeBg) {
        buildAnnotatedString {
            var idx = 0
            while (idx < text.length) {
                when {
                    // Bold **text**
                    text.startsWith("**", idx) -> {
                        val end = text.indexOf("**", idx + 2)
                        if (end > idx) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                append(text.substring(idx + 2, end))
                            }
                            idx = end + 2
                        } else {
                            append("**")
                            idx += 2
                        }
                    }
                    // Strikethrough ~~text~~
                    text.startsWith("~~", idx) -> {
                        val end = text.indexOf("~~", idx + 2)
                        if (end > idx) {
                            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                                append(text.substring(idx + 2, end))
                            }
                            idx = end + 2
                        } else {
                            append("~~")
                            idx += 2
                        }
                    }
                    // Inline code `code`
                    text[idx] == '`' -> {
                        val end = text.indexOf('`', idx + 1)
                        if (end > idx) {
                            withStyle(
                                SpanStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.5.sp,
                                    background = inlineCodeBg
                                )
                            ) {
                                append(" ${text.substring(idx + 1, end)} ")
                            }
                            idx = end + 1
                        } else {
                            append('`')
                            idx++
                        }
                    }
                    // Italic *text*
                    text[idx] == '*' && idx + 1 < text.length && text[idx + 1] != ' ' -> {
                        val end = text.indexOf('*', idx + 1)
                        if (end > idx) {
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                                append(text.substring(idx + 1, end))
                            }
                            idx = end + 1
                        } else {
                            append('*')
                            idx++
                        }
                    }
                    else -> {
                        append(text[idx])
                        idx++
                    }
                }
            }
        }
    }
}
