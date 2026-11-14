package app.relay.chat.ui.chat

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import app.relay.chat.ui.theme.BadgeDocx
import app.relay.chat.ui.theme.BadgePdf
import app.relay.chat.ui.theme.BadgePptx
import app.relay.chat.ui.theme.BadgeShape
import app.relay.chat.ui.theme.BadgeXlsx
import app.relay.chat.ui.theme.CardShape
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso600
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SurfaceLowest
import java.util.Locale

/**
 * File artifact card for parsed FileBlocks.
 * 16.dp bordered card with 48.dp color-coded format badge (DOCX, PPTX, PDF, XLSX),
 * filename, size, tonal Download pill, and Espresso900 Preview pill.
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

    val (badgeColor, subLabel, formatLabel) = when (ext) {
        "docx" -> Triple(BadgeDocx, "MS", "DOCX")
        "pptx" -> Triple(BadgePptx, "SLIDES", "PPTX")
        "pdf" -> Triple(BadgePdf, "ADOBE", "PDF")
        "xlsx", "csv" -> Triple(BadgeXlsx, "SHEETS", "XLSX")
        else -> Triple(Espresso600, "FILE", ext.uppercase(Locale.ROOT).ifEmpty { "DOC" })
    }

    val subtitle = when {
        !isClosed -> "Writing\u2026"
        att != null && att.summary.isNotEmpty() -> att.summary
        att != null && att.size > 0L -> formatFileSize(att.size)
        else -> "Ready"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = SurfaceLowest,
        border = BorderStroke(1.dp, Espresso200),
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 48.dp color-coded format badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(BadgeShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = subLabel,
                        fontFamily = PlusJakartaSans,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.75f),
                        letterSpacing = 0.08.sp
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = formatLabel,
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Filename and details
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = fileName,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = Espresso950,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isClosed) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(10.dp),
                            color = Espresso500,
                            strokeWidth = 1.5.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = subtitle,
                        fontFamily = Inter,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = Espresso500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action Pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tonal Download Pill
                Surface(
                    onClick = onDownload,
                    shape = CircleShape,
                    color = Espresso100,
                    border = BorderStroke(1.dp, Espresso200)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Download file",
                            tint = Espresso900,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Download",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = Espresso900
                        )
                    }
                }

                // Espresso900 Preview Pill
                Surface(
                    onClick = onPreview,
                    shape = CircleShape,
                    color = Espresso900,
                    shadowElevation = 0.5.dp
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Preview",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
    }
}
