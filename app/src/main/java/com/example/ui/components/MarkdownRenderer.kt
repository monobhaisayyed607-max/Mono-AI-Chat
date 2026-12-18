package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Bullet(val text: String) : MarkdownBlock
    data class Numbered(val number: String, val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

private val NUMBERED_LIST_REGEX = Regex("^(\\d+)[.)]\\s+(.+)$")
private val HEADING_REGEX = Regex("^(#{1,6})\\s*(.+)$")

@Composable
fun LiquidGlassMarkdownText(
    markdown: String,
    baseTextColor: Color,
    isStreaming: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val headingBrush = remember(glass.orbPrimary, glass.orbSecondary, glass.orbTertiary) {
        Brush.linearGradient(
            colors = listOf(
                glass.orbPrimary,
                glass.orbSecondary,
                glass.orbTertiary,
            ),
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val cleanTitle = stripDanglingMarkdownTokens(block.text)
                    val inline = remember(cleanTitle, glass.isDark) {
                        buildInlineMarkdown(
                            raw = cleanTitle,
                            accentColor = glass.orbPrimary,
                            codeBg = if (glass.isDark) Color.White.copy(alpha = 0.14f) else glass.orbPrimary.copy(alpha = 0.10f),
                            isStreaming = isStreaming,
                        )
                    }
                    val fontSize = when (block.level) {
                        1 -> 19.sp
                        2 -> 17.5.sp
                        else -> 16.sp
                    }
                    Text(
                        text = inline,
                        style = TextStyle(
                            brush = headingBrush,
                            fontSize = fontSize,
                            lineHeight = (fontSize.value + 6).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }

                is MarkdownBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, end = 9.dp)
                                .size(6.5.dp)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                    ),
                                    shape = CircleShape,
                                ),
                        )
                        val inline = remember(block.text, glass.isDark, isStreaming) {
                            buildInlineMarkdown(
                                raw = block.text,
                                accentColor = glass.orbPrimary,
                                codeBg = if (glass.isDark) Color.White.copy(alpha = 0.14f) else glass.orbPrimary.copy(alpha = 0.10f),
                                isStreaming = isStreaming,
                            )
                        }
                        Text(
                            text = inline,
                            style = MaterialTheme.typography.bodyLarge,
                            color = baseTextColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Numbered -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp, end = 8.dp)
                                .background(
                                    color = glass.orbPrimary.copy(alpha = if (glass.isDark) 0.26f else 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = glass.orbPrimary.copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = block.number,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = glass.orbPrimary,
                            )
                        }
                        val inline = remember(block.text, glass.isDark, isStreaming) {
                            buildInlineMarkdown(
                                raw = block.text,
                                accentColor = glass.orbPrimary,
                                codeBg = if (glass.isDark) Color.White.copy(alpha = 0.14f) else glass.orbPrimary.copy(alpha = 0.10f),
                                isStreaming = isStreaming,
                            )
                        }
                        Text(
                            text = inline,
                            style = MaterialTheme.typography.bodyLarge,
                            color = baseTextColor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    MarkdownGlassCodeCard(
                        language = block.language,
                        code = block.code,
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    val inline = remember(block.text, glass.isDark, isStreaming) {
                        buildInlineMarkdown(
                            raw = block.text,
                            accentColor = glass.orbPrimary,
                            codeBg = if (glass.isDark) Color.White.copy(alpha = 0.14f) else glass.orbPrimary.copy(alpha = 0.10f),
                            isStreaming = isStreaming,
                        )
                    }
                    Text(
                        text = inline,
                        style = MaterialTheme.typography.bodyLarge,
                        color = baseTextColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownGlassCodeCard(
    language: String,
    code: String,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current
    val scope = rememberCoroutineScope()
    var copied by remember(code) { mutableStateOf(false) }

    val cardFill = if (glass.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xD9091224),
                Color(0xE6050B18),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xEB111C33),
                Color(0xF00B1326),
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardFill)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f),
                        glass.orbSecondary.copy(alpha = 0.25f),
                    ),
                ),
                shape = RoundedCornerShape(16.dp),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.06f))
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Code,
                contentDescription = null,
                tint = glass.orbSecondary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = language.ifBlank { "code" }.lowercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                ),
                color = Color(0xFFD5E9FF),
                modifier = Modifier.weight(1f),
            )
            if (copied) {
                Text(
                    text = "Copied",
                    style = MaterialTheme.typography.labelSmall,
                    color = glass.orbSecondary,
                    modifier = Modifier.padding(end = 2.dp),
                )
            }
            IconButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Code Snippet", code))
                    copied = true
                    scope.launch {
                        delay(1800)
                        copied = false
                    }
                },
            ) {
                Icon(
                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = "Copy code snippet",
                    tint = if (copied) glass.orbSecondary else Color(0xFFB7CDE8),
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = code.trimEnd(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 18.sp,
                ),
                color = Color(0xFFEAF4FF),
            )
        }
    }
}

private fun parseMarkdownBlocks(raw: String): List<MarkdownBlock> {
    if (raw.isBlank()) return emptyList()
    val lines = raw.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphBuffer = mutableListOf<String>()
    var inCodeBlock = false
    var codeLang = ""
    val codeBuffer = StringBuilder()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            val joined = paragraphBuffer.joinToString("\n").trim()
            if (joined.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(joined))
            }
            paragraphBuffer.clear()
        }
    }

    for (line in lines) {
        val trimmedStart = line.trimStart()
        if (trimmedStart.startsWith("```")) {
            if (!inCodeBlock) {
                flushParagraph()
                inCodeBlock = true
                codeLang = trimmedStart.removePrefix("```").trim()
                codeBuffer.clear()
            } else {
                blocks.add(MarkdownBlock.CodeBlock(codeLang, codeBuffer.toString()))
                inCodeBlock = false
                codeLang = ""
                codeBuffer.clear()
            }
            continue
        }

        if (inCodeBlock) {
            codeBuffer.appendLine(line)
            continue
        }

        if (trimmedStart.isBlank()) {
            flushParagraph()
            continue
        }

        val headingMatch = HEADING_REGEX.matchEntire(trimmedStart)
        if (headingMatch != null) {
            flushParagraph()
            val level = headingMatch.groupValues[1].length
            val headingText = headingMatch.groupValues[2].trim()
            if (headingText.isNotEmpty()) {
                blocks.add(MarkdownBlock.Heading(level = level, text = headingText))
            }
            continue
        }

        val isBullet = trimmedStart.startsWith("- ") ||
            trimmedStart.startsWith("* ") ||
            trimmedStart.startsWith("• ")
        if (isBullet) {
            flushParagraph()
            val bulletBody = trimmedStart.drop(2).trim()
            if (bulletBody.isNotEmpty()) {
                blocks.add(MarkdownBlock.Bullet(bulletBody))
            }
            continue
        }

        val numMatch = NUMBERED_LIST_REGEX.matchEntire(trimmedStart)
        if (numMatch != null) {
            flushParagraph()
            blocks.add(
                MarkdownBlock.Numbered(
                    number = numMatch.groupValues[1],
                    text = numMatch.groupValues[2].trim(),
                ),
            )
            continue
        }

        val normalizedLine = if (trimmedStart.startsWith("> ")) {
            trimmedStart.removePrefix("> ").trim()
        } else {
            line.trimEnd()
        }
        paragraphBuffer.add(normalizedLine)
    }

    if (inCodeBlock && codeBuffer.isNotEmpty()) {
        blocks.add(MarkdownBlock.CodeBlock(codeLang, codeBuffer.toString()))
    }
    flushParagraph()
    return blocks
}

private fun stripDanglingMarkdownTokens(text: String): String {
    return text
        .replace(Regex("^#{1,6}\\s*"), "")
        .replace("**", "")
        .trim()
}

private fun buildInlineMarkdown(
    raw: String,
    accentColor: Color,
    codeBg: Color,
    isStreaming: Boolean,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    val len = raw.length
    while (i < len) {
        // 1. Markdown Link: [label](url)
        if (raw[i] == '[') {
            val closeBracket = raw.indexOf(']', startIndex = i + 1)
            if (closeBracket > i + 1 && closeBracket + 1 < len && raw[closeBracket + 1] == '(') {
                val closeParen = raw.indexOf(')', startIndex = closeBracket + 2)
                if (closeParen > closeBracket + 2) {
                    val label = raw.substring(i + 1, closeBracket)
                    val url = raw.substring(closeBracket + 2, closeParen).trim()
                    val linkStart = length
                    append(label)
                    addLink(
                        url = LinkAnnotation.Url(
                            url = url,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline,
                                ),
                            ),
                        ),
                        start = linkStart,
                        end = length,
                    )
                    i = closeParen + 1
                    continue
                }
            }
        }

        // 2. Bold: **text** or __text__
        if (i + 1 < len && ((raw[i] == '*' && raw[i + 1] == '*') || (raw[i] == '_' && raw[i + 1] == '_'))) {
            val delimiter = raw.substring(i, i + 2)
            val close = raw.indexOf(delimiter, startIndex = i + 2)
            if (close > i + 2) {
                val inner = raw.substring(i + 2, close)
                val startIdx = length
                append(inner)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), startIdx, length)
                i = close + 2
                continue
            } else {
                // During live streaming or unclosed bold marker, avoid showing raw "**"
                if (isStreaming) {
                    val inner = raw.substring(i + 2)
                    val startIdx = length
                    append(inner)
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), startIdx, length)
                    break
                } else {
                    i += 2
                    continue
                }
            }
        }

        // 3. Inline code: `code`
        if (raw[i] == '`') {
            val close = raw.indexOf('`', startIndex = i + 1)
            if (close > i + 1) {
                val inner = raw.substring(i + 1, close)
                val startIdx = length
                append(" $inner ")
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        background = codeBg,
                    ),
                    startIdx,
                    length,
                )
                i = close + 1
                continue
            }
        }

        // 4. Italic: *text* (only when not whitespace right after opening *)
        if (raw[i] == '*' && i + 1 < len && !raw[i + 1].isWhitespace()) {
            val close = raw.indexOf('*', startIndex = i + 1)
            if (close > i + 1 && !raw[close - 1].isWhitespace()) {
                val inner = raw.substring(i + 1, close)
                val startIdx = length
                append(inner)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), startIdx, length)
                i = close + 1
                continue
            }
        }

        append(raw[i])
        i++
    }
}
