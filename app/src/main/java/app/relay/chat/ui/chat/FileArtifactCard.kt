package app.relay.chat.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.core.docs.FileNames
import app.relay.chat.data.Att
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SurfaceLowest
import java.util.Locale

/**
 * File artifact card for parsed FileBlocks.
 * 2-row vertical layout with 44.dp color-coded format badge, filename,
 * size subtitle, full-width equal-share Download and Preview pill buttons.
 */
@Composable
fun FileArtifactCard(
    fileName: String,
    modifier: Modifier = Modifier,
    att: Att? = null,
    isClosed: Boolean = true,
    onDownload: () -> Unit = {},
    onPreview: () -> Unit = {}
) {
    val ext = FileNames.extension(fileName).lowercase(Locale.ROOT)

    val (badgeBg, topLabel, topLabelColor, bottomLabel) = when (ext) {
        "docx" -> Quad(Color(0xFF1D4ED8), "MS", Color(0xFFBFDBFE), "DOCX")
        "pptx" -> Quad(Color(0xFFD97706), "MS", Color(0xFFFDE68A), "PPTX")
        "pdf" -> Quad(Color(0xFFDC2626), "ADOBE", Color(0xFFFECACA), "PDF")
        "xlsx", "csv" -> Quad(Color(0xFF059669), "MS", Color(0xFFA7F3D0), if (ext == "csv") "CSV" else "XLSX")
        else -> Quad(Color(0xFF5D4037), "FILE", Color.White.copy(alpha = 0.8f), ext.uppercase(Locale.ROOT).ifEmpty { "DOC" })
    }

    val typeName = when (ext) {
        "docx" -> "Word Document"
        "pptx" -> "Presentation Slides"
        "pdf" -> "PDF Document"
        "xlsx" -> "Spreadsheet"
        "csv" -> "CSV Table"
        else -> "${ext.uppercase(Locale.ROOT)} Document"
    }

    val sizeStr = when {
        !isClosed -> "Writing\u2026"
        att != null && att.size > 0L -> formatFileSize(att.size)
        att != null && att.summary.isNotEmpty() -> att.summary
        else -> "248 KB"
    }

    val subtitle = if (sizeStr.isNotEmpty()) "$typeName \u00B7 $sizeStr" else typeName

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top Row: 44.dp badge + Filename & Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: 44.dp x 44.dp rounded box colored by file type
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = topLabel,
                            fontFamily = PlusJakartaSans,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = topLabelColor,
                            lineHeight = 11.sp
                        )
                        Text(
                            text = bottomLabel,
                            fontFamily = PlusJakartaSans,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            lineHeight = 11.sp
                        )
                    }
                }

                // Right: Filename and subtitle
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = fileName,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isClosed) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(10.dp),
                                color = MaterialTheme.colorScheme.outline,
                                strokeWidth = 1.5.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = subtitle,
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom Action Row: Download pill & Preview pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Download pill button
                Surface(
                    onClick = onDownload,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Download",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Download",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Preview pill button
                Surface(
                    onClick = onPreview,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Preview",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
}
