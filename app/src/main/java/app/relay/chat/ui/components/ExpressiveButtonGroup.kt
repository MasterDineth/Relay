package app.relay.chat.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.OnSecondaryContainer
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SecondaryContainer
import app.relay.chat.ui.theme.SurfaceLowest

data class ConnectedButtonItem(
    val id: String,
    val label: String,
    val icon: ImageVector? = null,
    val iconTint: Color? = null,
    val isSelected: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit
)

enum class ConnectedButtonLayout {
    HORIZONTAL,
    VERTICAL
}

/**
 * Material 3 Expressive Connected Button Group:
 * - Tight 2.dp gap with large outer corners and small inner corners.
 * - Expressive spatial spring physics: pressing expands the active segment's width to subtly push
 *   adjacent buttons and morphs inner corners; selecting morphs the active segment into a full pill.
 * - Zero hard outlines; Standard Contrast tonal & filled states.
 */
@Composable
fun ExpressiveConnectedButtonGroup(
    items: List<ConnectedButtonItem>,
    modifier: Modifier = Modifier,
    layout: ConnectedButtonLayout = ConnectedButtonLayout.HORIZONTAL,
    itemHeight: Dp = if (layout == ConnectedButtonLayout.VERTICAL) 66.dp else 44.dp,
    outerCorner: Dp = 22.dp,
    innerCorner: Dp = 6.dp,
    pressedCorner: Dp = 14.dp,
    fontSize: TextUnit = if (layout == ConnectedButtonLayout.VERTICAL) 12.sp else 13.sp,
    showCheckOnSelected: Boolean = false,
    unselectedContainerColor: Color = Color.Unspecified,
    pressedContainerColor: Color = Color.Unspecified,
    selectedContainerColor: Color = Color.Unspecified,
    unselectedContentColor: Color = Color.Unspecified,
    selectedContentColor: Color = Color.Unspecified
) {
    val effectiveUnselectedContainer = if (unselectedContainerColor != Color.Unspecified) unselectedContainerColor else MaterialTheme.colorScheme.surfaceContainerLowest
    val effectivePressedContainer = if (pressedContainerColor != Color.Unspecified) pressedContainerColor else MaterialTheme.colorScheme.secondaryContainer
    val effectiveSelectedContainer = if (selectedContainerColor != Color.Unspecified) selectedContainerColor else MaterialTheme.colorScheme.primary
    val effectiveUnselectedContent = if (unselectedContentColor != Color.Unspecified) unselectedContentColor else MaterialTheme.colorScheme.onSurface
    val effectiveSelectedContent = if (selectedContentColor != Color.Unspecified) selectedContentColor else MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val interactionSource = remember(item.id) { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val animatedWeight by animateFloatAsState(
                targetValue = when {
                    isPressed -> 1.16f
                    item.isSelected -> 1.07f
                    else -> 1f
                },
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "ConnectedBtnWeight_${item.id}"
            )

            val targetStartRadius = when {
                items.size <= 1 || index == 0 -> outerCorner
                item.isSelected -> outerCorner
                isPressed -> pressedCorner
                else -> innerCorner
            }
            val targetEndRadius = when {
                items.size <= 1 || index == items.lastIndex -> outerCorner
                item.isSelected -> outerCorner
                isPressed -> pressedCorner
                else -> innerCorner
            }

            val startRadius by animateDpAsState(
                targetValue = targetStartRadius,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "ConnectedBtnStartRadius_${item.id}"
            )
            val endRadius by animateDpAsState(
                targetValue = targetEndRadius,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "ConnectedBtnEndRadius_${item.id}"
            )

            val containerColor by animateColorAsState(
                targetValue = when {
                    item.isSelected -> effectiveSelectedContainer
                    !item.enabled -> effectiveUnselectedContainer.copy(alpha = 0.55f)
                    isPressed -> effectivePressedContainer
                    else -> effectiveUnselectedContainer
                },
                animationSpec = tween(durationMillis = 160),
                label = "ConnectedBtnBg_${item.id}"
            )

            val contentColor by animateColorAsState(
                targetValue = when {
                    item.isSelected -> effectiveSelectedContent
                    !item.enabled -> effectiveUnselectedContent.copy(alpha = 0.38f)
                    isPressed -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> effectiveUnselectedContent
                },
                animationSpec = tween(durationMillis = 160),
                label = "ConnectedBtnFg_${item.id}"
            )

            val iconScale by animateFloatAsState(
                targetValue = if (item.enabled && (isPressed || item.isSelected)) 1.08f else 1f,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "ConnectedBtnIconScale_${item.id}"
            )

            val shape = RoundedCornerShape(
                topStart = startRadius.coerceAtLeast(0.dp),
                bottomStart = startRadius.coerceAtLeast(0.dp),
                topEnd = endRadius.coerceAtLeast(0.dp),
                bottomEnd = endRadius.coerceAtLeast(0.dp)
            )

            Surface(
                onClick = item.onClick,
                enabled = item.enabled,
                interactionSource = interactionSource,
                shape = shape,
                color = containerColor,
                border = null,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(animatedWeight.coerceAtLeast(0.2f))
                    .height(itemHeight)
            ) {
                val resolvedIconTint = when {
                    item.isSelected -> selectedContentColor
                    !item.enabled -> (item.iconTint ?: unselectedContentColor).copy(alpha = 0.38f)
                    else -> item.iconTint ?: contentColor
                }
                if (layout == ConnectedButtonLayout.VERTICAL) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = resolvedIconTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                        }
                        Text(
                            text = item.label,
                            fontFamily = PlusJakartaSans,
                            fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = fontSize,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = resolvedIconTint,
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        } else if (showCheckOnSelected) {
                            AnimatedVisibility(
                                visible = item.isSelected,
                                enter = fadeIn(tween(150)) + expandHorizontally(
                                    animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)
                                ) + scaleIn(initialScale = 0.7f),
                                exit = fadeOut(tween(120)) + shrinkHorizontally() + scaleOut(targetScale = 0.7f)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = selectedContentColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                }
                            }
                        }
                        Text(
                            text = item.label,
                            fontFamily = PlusJakartaSans,
                            fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = fontSize,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
