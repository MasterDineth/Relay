package app.relay.chat.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.theme.CardShape
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso600
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.StatusStreaming
import app.relay.chat.ui.theme.SurfaceLowest

/**
 * Collapsible thought process card.
 * 16.dp rounded card with animated horizontal shimmer and amber border while reasoning is active,
 * settling to SurfaceLowest with 1.dp Espresso200 border when complete.
 */
@Composable
fun ThoughtProcessCard(
    reasoning: String,
    isActive: Boolean = false,
    tokenCount: Int = 0,
    durationMs: Long = 0L,
    tokensPerSec: Double = 0.0,
    modifier: Modifier = Modifier,
    initialExpanded: Boolean = true
) {
    var isExpanded by remember { mutableStateOf(initialExpanded) }

    // Shimmer transition for active reasoning
    val infiniteTransition = rememberInfiniteTransition(label = "ThoughtShimmer")
    val shimmerTranslate by infiniteTransition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerTranslate"
    )

    val beadPingScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BeadPing"
    )

    val beadPingAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BeadPingAlpha"
    )

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isActive) {
        if (isDark) Color(0xFF78350F).copy(alpha = 0.25f) else Color(0xFFFEF3C7).copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
            ) {
                // Shimmer wash when active
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFEF3C7).copy(alpha = 0.2f),
                                        Color(0xFFFDE68A).copy(alpha = 0.5f),
                                        Color(0xFFFEF3C7).copy(alpha = 0.2f)
                                    ),
                                    start = Offset(shimmerTranslate, 0f),
                                    end = Offset(shimmerTranslate + 300f, 0f)
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = if (isActive) StatusStreaming else Color(0xFFD97706),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isActive) "Active Thought Process" else "Thought process",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (isActive) (if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F)) else MaterialTheme.colorScheme.onSurface
                        )

                        // Token count badge
                        if (tokenCount > 0 || isActive) {
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) (if (isDark) Color(0xFF78350F).copy(alpha = 0.5f) else Color(0xFFFEF3C7)) else MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier.size(6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .graphicsLayer {
                                                        scaleX = beadPingScale
                                                        scaleY = beadPingScale
                                                        alpha = beadPingAlpha
                                                    }
                                                    .background(StatusStreaming, CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(StatusStreaming, CircleShape)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (tokenCount > 0) "$tokenCount tokens" else "Reasoning",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isActive) (if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F)) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (tokensPerSec > 0.0) {
                            Text(
                                text = "${tokensPerSec.toInt()} t/s",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                                color = if (isActive) (if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)) else MaterialTheme.colorScheme.outline
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse thought" else "Expand thought",
                            tint = if (isActive) (if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)) else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Body
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isActive) {
                                if (isDark) Color(0xFF451A03).copy(alpha = 0.5f) else Color(0xFFFFFBEB).copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = reasoning,
                            fontFamily = JetBrainsMono,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val durationSeconds = if (durationMs > 0L) {
                            String.format(java.util.Locale.US, "%.1f", durationMs / 1000.0)
                        } else null

                        if (durationSeconds != null || tokensPerSec > 0.0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (durationSeconds != null) {
                                    Text(
                                        text = "Duration: ${durationSeconds}s",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                if (durationSeconds != null && tokensPerSec > 0.0) {
                                    Text(
                                        text = "•",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                if (tokensPerSec > 0.0) {
                                    Text(
                                        text = "Speed: ${tokensPerSec.toInt()} t/s",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
