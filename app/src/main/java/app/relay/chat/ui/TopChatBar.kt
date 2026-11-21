package app.relay.chat.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SoftGlassTint
import app.relay.chat.ui.theme.softGlass
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun TopChatBar(
    modelTitle: String = "Auto · Balanced",
    isStreaming: Boolean = false,
    onMenuClick: () -> Unit,
    onModelSelectorClick: () -> Unit,
    onNewChatClick: () -> Unit,
    modifier: Modifier = Modifier,
    isModelSheetOpen: Boolean = false,
    hazeState: HazeState? = null
) {
    val menuInteraction = remember { MutableInteractionSource() }
    val modelInteraction = remember { MutableInteractionSource() }
    val newChatInteraction = remember { MutableInteractionSource() }

    val menuPressed by menuInteraction.collectIsPressedAsState()
    val modelPressed by modelInteraction.collectIsPressedAsState()
    val newChatPressed by newChatInteraction.collectIsPressedAsState()

    val menuScale by animateFloatAsState(
        targetValue = if (menuPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "MenuGlassScale"
    )
    val modelScale by animateFloatAsState(
        targetValue = if (modelPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "ModelGlassScale"
    )
    val newChatScale by animateFloatAsState(
        targetValue = if (newChatPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "NewChatGlassScale"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isModelSheetOpen) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "ModelChevronRotation"
    )

    val isDark = (0.299f * MaterialTheme.colorScheme.background.red + 0.587f * MaterialTheme.colorScheme.background.green + 0.114f * MaterialTheme.colorScheme.background.blue) < 0.5f
    val glassTint = if (isDark) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.82f) else SoftGlassTint.copy(alpha = 0.74f)
    val glassFallback = if (isDark) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f) else SoftGlassTint.copy(alpha = 0.94f)
    val statusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().coerceAtLeast(0.dp)
    // Lower edge of the 44.dp header buttons (statusBarsTop + 8.dp top padding + 44.dp button height + 2.dp)
    val gradualBlurHeight = statusBarsTop + 54.dp

    Box(modifier = modifier.fillMaxWidth()) {
        // Gentle progressive status-bar blur: starts at 0% right at the lower edge of the header buttons
        // and gradually strengthens linearly up to a soft blur across the status bar.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gradualBlurHeight)
                .align(Alignment.TopCenter)
                .then(
                    if (hazeState != null) {
                        Modifier.hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = MaterialTheme.colorScheme.background,
                                tint = HazeTint(MaterialTheme.colorScheme.background.copy(alpha = 0.34f)),
                                blurRadius = 18.dp,
                                noiseFactor = 0.02f,
                                fallbackTint = HazeTint(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
                            )
                        ) {
                            progressive = HazeProgressive.verticalGradient(
                                startIntensity = 1f,
                                endIntensity = 0f,
                                easing = LinearEasing
                            )
                        }
                    } else {
                        Modifier.background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: soft-glass circular menu button
            Surface(
                onClick = onMenuClick,
                interactionSource = menuInteraction,
                shape = CircleShape,
                color = Color.Transparent,
                border = null,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = menuScale
                        scaleY = menuScale
                    }
                    .softGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        tint = glassTint,
                        fallbackColor = glassFallback,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        blurRadius = 26.dp
                    )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open navigation menu",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Center: soft-glass model selector pill with animated chevron
            Surface(
                onClick = onModelSelectorClick,
                interactionSource = modelInteraction,
                shape = CircleShape,
                color = Color.Transparent,
                border = null,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 12.dp)
                    .widthIn(max = 228.dp)
                    .graphicsLayer {
                        scaleX = modelScale
                        scaleY = modelScale
                    }
                    .softGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        tint = glassTint,
                        fallbackColor = glassFallback,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        blurRadius = 26.dp
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = modelTitle,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Select model",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }

            // Right: soft-glass circular new-chat button
            Surface(
                onClick = onNewChatClick,
                interactionSource = newChatInteraction,
                shape = CircleShape,
                color = Color.Transparent,
                border = null,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = newChatScale
                        scaleY = newChatScale
                    }
                    .softGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        tint = glassTint,
                        fallbackColor = glassFallback,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        blurRadius = 26.dp
                    )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Create new chat",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
