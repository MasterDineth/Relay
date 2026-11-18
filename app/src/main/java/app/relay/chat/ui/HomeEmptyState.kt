package app.relay.chat.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.IntegrationInstructions
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.theme.BadgeShape
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso300
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso600
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.OnSecondaryContainer
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SecondaryContainer
import app.relay.chat.ui.theme.StarterCardShape
import app.relay.chat.ui.theme.SurfaceLowest
import app.relay.chat.ui.theme.warmShadow
import java.util.Calendar

/**
 * Starter prompt item for empty state exploration cards.
 */
data class StarterCardItem(
    val title: String,
    val description: String,
    val prompt: String,
    val icon: ImageVector,
    val iconBackground: Color = SecondaryContainer,
    val iconTint: Color = OnSecondaryContainer
)

/**
 * Quick-action skill chip item.
 */
data class SkillChipItem(
    val label: String,
    val prompt: String,
    val icon: ImageVector,
    val iconTint: Color = Espresso700
)

val defaultStarterCards = listOf(
    StarterCardItem(
        title = "Explain how HTTPS works",
        description = "TLS 1.3 protocol handshakes, certificates & ciphers",
        prompt = "Explain how HTTPS and TLS 1.3 cryptographic handshakes work in simple, visual terms",
        icon = Icons.Rounded.Security,
        iconBackground = SecondaryContainer,
        iconTint = OnSecondaryContainer
    ),
    StarterCardItem(
        title = "Make a 6-slide deck",
        description = "Renewable energy economics, ROI & ESG targets",
        prompt = "Draft an outline and slide-by-slide copy for a 6-slide presentation deck on enterprise renewable energy adoption",
        icon = Icons.Rounded.Slideshow,
        iconBackground = Espresso100,
        iconTint = Espresso900
    ),
    StarterCardItem(
        title = "Merge two sorted lists in Python",
        description = "O(n) runtime complexity with doctests",
        prompt = "Write a production-grade Python function that merges two sorted lists in O(n) time with comprehensive doctests and edge case handling",
        icon = Icons.Rounded.Terminal,
        iconBackground = Espresso100,
        iconTint = Espresso700
    ),
    StarterCardItem(
        title = "AI system architecture & spec",
        description = "Distributed multi-tenant shard topology",
        prompt = "Draft a comprehensive AI system architecture specification document for high-throughput WebSocket message relays",
        icon = Icons.Rounded.AccountTree,
        iconBackground = SecondaryContainer,
        iconTint = OnSecondaryContainer
    )
)

val defaultSkillChips = listOf(
    SkillChipItem(
        label = "Analyze token metrics",
        prompt = "Analyze Q3 token usage, compute efficiency and model spend trends",
        icon = Icons.Rounded.QueryStats,
        iconTint = Espresso600
    ),
    SkillChipItem(
        label = "Optimize code",
        prompt = "Analyze and optimize this code for performance, readability, and modern idioms",
        icon = Icons.Rounded.IntegrationInstructions,
        iconTint = Espresso700
    ),
    SkillChipItem(
        label = "Create Word Doc",
        prompt = "Create a formal, well-structured Word document (.docx) outlining our project architecture and technical specifications",
        icon = Icons.Rounded.Description,
        iconTint = Espresso500
    )
)

/**
 * Custom animated RelayOrb: warm gradient halo, living pulse, geometric insignia core, and status bead.
 */
@Composable
fun RelayOrb(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "RelayOrbAnimation")

    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HaloScale"
    )

    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "HaloAlpha"
    )

    val coreRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CoreRotation"
    )

    val beadPulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BeadPulseScale"
    )

    val beadPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "BeadPulseAlpha"
    )

    Box(
        modifier = modifier.size(92.dp),
        contentAlignment = Alignment.Center
    ) {
        // Living Pulse Halo
        Box(
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer {
                    scaleX = haloScale
                    scaleY = haloScale
                    alpha = haloAlpha
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SecondaryContainer.copy(alpha = 0.8f),
                            Espresso300.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Tactile Gradient Core Ring
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Espresso600,
                            Espresso500,
                            SecondaryContainer
                        ),
                        start = Offset.Zero,
                        end = Offset(200f, 200f)
                    )
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            // Inner Core
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(SurfaceLowest),
                contentAlignment = Alignment.Center
            ) {
                // Subtle inner ambient wash
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Espresso100.copy(alpha = 0.6f),
                                    SurfaceLowest
                                )
                            )
                        )
                )

                // Geometric Concentric Rings and Crosshair Lines
                Canvas(
                    modifier = Modifier
                        .size(46.dp)
                        .graphicsLayer {
                            rotationZ = coreRotation
                        }
                ) {
                    val strokeWidth = 1.8.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension / 2f

                    // Faint outer circle
                    drawCircle(
                        color = Espresso600.copy(alpha = 0.12f),
                        radius = maxRadius * 0.92f,
                        center = center
                    )
                    // Mid circle
                    drawCircle(
                        color = Espresso600.copy(alpha = 0.22f),
                        radius = maxRadius * 0.58f,
                        center = center
                    )
                    // Center bead
                    drawCircle(
                        color = Espresso900,
                        radius = maxRadius * 0.24f,
                        center = center
                    )

                    // 4 Crosshair Tick Marks
                    val tickLength = maxRadius * 0.18f

                    // Top
                    drawLine(
                        color = Espresso600.copy(alpha = 0.7f),
                        start = Offset(center.x, center.y - maxRadius * 0.92f),
                        end = Offset(center.x, center.y - maxRadius * 0.92f + tickLength),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                    // Bottom
                    drawLine(
                        color = Espresso600.copy(alpha = 0.7f),
                        start = Offset(center.x, center.y + maxRadius * 0.92f - tickLength),
                        end = Offset(center.x, center.y + maxRadius * 0.92f),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                    // Left
                    drawLine(
                        color = Espresso600.copy(alpha = 0.7f),
                        start = Offset(center.x - maxRadius * 0.92f, center.y),
                        end = Offset(center.x - maxRadius * 0.92f + tickLength, center.y),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                    // Right
                    drawLine(
                        color = Espresso600.copy(alpha = 0.7f),
                        start = Offset(center.x + maxRadius * 0.92f - tickLength, center.y),
                        end = Offset(center.x + maxRadius * 0.92f, center.y),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Subtle Dynamic Status Bead at Bottom-Right
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 4.dp)
                .size(16.dp),
            contentAlignment = Alignment.Center
        ) {
            // Pulse ping wave
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = beadPulseScale
                        scaleY = beadPulseScale
                        alpha = beadPulseAlpha
                    }
                    .background(SecondaryContainer, shape = CircleShape)
            )

            // Solid core bead
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(Espresso900)
                    .border(BorderStroke(1.5.dp, SurfaceLowest), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = SecondaryContainer,
                    modifier = Modifier.size(7.dp)
                )
            }
        }
    }
}

/**
 * Greeting header dynamically branded for Relay based on time of day.
 */
@Composable
fun GreetingHeader(
    modifier: Modifier = Modifier
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = greeting,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.02).em,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "What would you like to craft today? Relay adapts its reasoning depth seamlessly across all models.",
            fontFamily = Inter,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = Espresso700,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 500.dp)
        )
    }
}

/**
 * Individual starter prompt card with 36.dp tonal icon badge and 24.dp rounded corners.
 */
@Composable
fun StarterCard(
    item: StarterCardItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = StarterCardShape,
        color = SurfaceLowest,
        border = null,
        shadowElevation = 0.dp,
        modifier = modifier.warmShadow(elevation = 1.5.dp, shape = StarterCardShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 36.dp tonal icon badge with RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(BadgeShape)
                    .background(item.iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
            ) {
                Text(
                    text = item.title,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = Espresso950,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.description,
                    fontFamily = Inter,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = Espresso700,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Rounded.NorthEast,
                contentDescription = null,
                tint = Espresso400,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Responsive 2-column grid of starter cards adapting cleanly to compact and medium screen widths.
 */
@Composable
fun StarterCardsGrid(
    cards: List<StarterCardItem>,
    onPromptSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isTwoColumns = maxWidth >= 480.dp

        if (isTwoColumns) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val rows = cards.chunked(2)
                for (rowCards in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (card in rowCards) {
                            StarterCard(
                                item = card,
                                onClick = { onPromptSelected(card.prompt) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowCards.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (card in cards) {
                    StarterCard(
                        item = card,
                        onClick = { onPromptSelected(card.prompt) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Individual quick-action skill chip.
 */
@Composable
fun SkillChip(
    chip: SkillChipItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Espresso100,
        border = null,
        shadowElevation = 0.dp,
        modifier = modifier.warmShadow(elevation = 1.5.dp, shape = CircleShape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = chip.icon,
                contentDescription = null,
                tint = chip.iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = chip.label,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = Espresso900
            )
        }
    }
}

/**
 * Horizontal flow row of quick-action skill chips.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkillChipsRow(
    skillChips: List<SkillChipItem>,
    onPromptSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (chip in skillChips) {
            SkillChip(
                chip = chip,
                onClick = { onPromptSelected(chip.prompt) }
            )
        }
    }
}

/**
 * Complete Home Empty State Composable:
 * - Animated RelayOrb
 * - Dynamic Greeting Header
 * - Responsive 2-column Starter Cards Grid
 * - Horizontal Flow Row of Quick-Action Skill Chips
 */
@Composable
fun HomeEmptyState(
    onPromptSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    cards: List<StarterCardItem> = defaultStarterCards,
    skillChips: List<SkillChipItem> = defaultSkillChips
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Custom animated RelayOrb
            RelayOrb()

            Spacer(modifier = Modifier.height(20.dp))

            // Greeting header branded for Relay
            GreetingHeader()

            Spacer(modifier = Modifier.height(28.dp))

            // Section label: Suggested Exploration
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SUGGESTED EXPLORATION",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.06.em,
                    color = Espresso700
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SubdirectoryArrowRight,
                        contentDescription = null,
                        tint = Espresso400,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Tap to compose",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = Espresso400
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Responsive 2-column grid of 4 starter cards
            StarterCardsGrid(
                cards = cards,
                onPromptSelected = onPromptSelected
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Horizontal flow row of 3 quick-action skill chips
            SkillChipsRow(
                skillChips = skillChips,
                onPromptSelected = onPromptSelected
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
