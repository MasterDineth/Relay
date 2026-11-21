package app.relay.chat.ui.chat

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.core.md.Md
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso300
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans

/**
 * Renders parsed Markdown blocks from Md.java AST with rich typography, bullet lists,
 * inline code, and optional trailing streaming caret.
 */
@Composable
fun MarkdownContent(
    blocks: List<Md.Block>,
    modifier: Modifier = Modifier,
    isStreaming: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            val isLastBlock = index == blocks.size - 1
            when (block) {
                is Md.Heading -> {
                    HeadingBlock(heading = block, showCaret = isStreaming && isLastBlock)
                }
                is Md.Para -> {
                    ParagraphBlock(para = block, showCaret = isStreaming && isLastBlock)
                }
                is Md.Code -> {
                    CodeBlockCard(
                        code = block.text,
                        language = block.lang,
                        isClosed = !isStreaming || !isLastBlock
                    )
                }
                is Md.ListBlock -> {
                    ListBlockView(list = block, showCaret = isStreaming && isLastBlock)
                }
                is Md.Quote -> {
                    QuoteBlockView(quote = block, isStreaming = isStreaming && isLastBlock)
                }
                is Md.Rule -> {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                else -> {
                    // Fallback for any other block types
                }
            }
        }

        // If there were no blocks or the text is being streamed but has no trailing paragraph
        if (blocks.isEmpty() && isStreaming) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StreamingCaret(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun HeadingBlock(
    heading: Md.Heading,
    showCaret: Boolean
) {
    val (fontSize, fontWeight) = when (heading.level) {
        1 -> Pair(20.sp, FontWeight.Bold)
        2 -> Pair(18.sp, FontWeight.Bold)
        3 -> Pair(16.sp, FontWeight.SemiBold)
        else -> Pair(15.sp, FontWeight.SemiBold)
    }

    val onSurface = MaterialTheme.colorScheme.onSurface
    val codeBg = MaterialTheme.colorScheme.surfaceContainer
    val annotated = remember(heading.runs, onSurface, codeBg) {
        buildRunAnnotatedString(
            runs = heading.runs,
            baseColor = onSurface,
            codeBackground = codeBg,
            codeColor = onSurface
        )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = annotated,
            fontFamily = PlusJakartaSans,
            fontSize = fontSize,
            lineHeight = (fontSize.value + 6).sp,
            fontWeight = fontWeight,
            color = onSurface
        )
        if (showCaret) {
            StreamingCaret(modifier = Modifier.height(fontSize.value.dp))
        }
    }
}

@Composable
private fun ParagraphBlock(
    para: Md.Para,
    showCaret: Boolean
) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val codeBg = MaterialTheme.colorScheme.surfaceContainer
    val annotated = remember(para.runs, onSurface, codeBg) {
        buildRunAnnotatedString(
            runs = para.runs,
            baseColor = onSurface,
            codeBackground = codeBg,
            codeColor = onSurface
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = annotated,
            fontFamily = Inter,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            color = onSurface,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (showCaret) {
            StreamingCaret(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ListBlockView(
    list: Md.ListBlock,
    showCaret: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        list.items.forEachIndexed { itemIndex, item ->
            val isLastItem = itemIndex == list.items.size - 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                if (list.ordered) {
                    Text(
                        text = "${list.start + itemIndex}.",
                        fontFamily = JetBrainsMono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .width(24.dp)
                            .padding(top = 2.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .padding(top = 9.dp, end = 10.dp, start = 4.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item.blocks.forEachIndexed { bIdx, b ->
                        val isLastBlock = isLastItem && bIdx == item.blocks.size - 1
                        when (b) {
                            is Md.Para -> ParagraphBlock(para = b, showCaret = showCaret && isLastBlock)
                            is Md.Heading -> HeadingBlock(heading = b, showCaret = showCaret && isLastBlock)
                            is Md.Code -> CodeBlockCard(code = b.text, language = b.lang)
                            else -> {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteBlockView(
    quote: Md.Quote,
    isStreaming: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            quote.blocks.forEachIndexed { idx, b ->
                val isLast = idx == quote.blocks.size - 1
                when (b) {
                    is Md.Para -> ParagraphBlock(para = b, showCaret = isStreaming && isLast)
                    is Md.Heading -> HeadingBlock(heading = b, showCaret = isStreaming && isLast)
                    is Md.Code -> CodeBlockCard(code = b.text, language = b.lang)
                    else -> {}
                }
            }
        }
    }
}

/**
 * Builds an AnnotatedString from a list of Md.Run tokens.
 */
fun buildRunAnnotatedString(
    runs: List<Md.Run>,
    baseColor: Color = Color.Unspecified,
    codeBackground: Color = Color.Unspecified,
    codeColor: Color = Color.Unspecified
): AnnotatedString {
    return buildAnnotatedString {
        for (run in runs) {
            if (run.isBreak) {
                append("\n")
                continue
            }
            val start = length
            append(run.text)
            val end = length

            val styles = mutableListOf<SpanStyle>()
            if (baseColor != Color.Unspecified) styles.add(SpanStyle(color = baseColor))
            if (run.bold) styles.add(SpanStyle(fontWeight = FontWeight.Bold))
            if (run.italic) styles.add(SpanStyle(fontStyle = FontStyle.Italic))
            if (run.strike) styles.add(SpanStyle(textDecoration = TextDecoration.LineThrough))
            if (run.code) {
                styles.add(
                    SpanStyle(
                        fontFamily = JetBrainsMono,
                        fontSize = 13.sp,
                        background = if (codeBackground != Color.Unspecified) codeBackground else Color(0x1F888888),
                        color = if (codeColor != Color.Unspecified) codeColor else Color.Unspecified
                    )
                )
            }
            if (run.link != null) {
                styles.add(
                    SpanStyle(
                        color = Color(0xFF1D4ED8),
                        textDecoration = TextDecoration.Underline
                    )
                )
            }
            for (s in styles) {
                addStyle(s, start, end)
            }
        }
    }
}
