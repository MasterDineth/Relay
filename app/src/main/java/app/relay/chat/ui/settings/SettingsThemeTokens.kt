package app.relay.chat.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow

val PrimaryEspresso = Color(0xFF3E2723)
val SecondaryCocoa = Color(0xFF5D4037)
val Terracotta = Color(0xFF8C3A27)
val PrimaryFixed = Color(0xFFF5E6DC)
val AmberAccent = Color(0xFFD97706)
val AmberDeep = Color(0xFFB45309)
val ErrorRed = Color(0xFFBA1A1A)
val ErrorContainer = Color(0xFFFFDAD6)
val OnErrorContainer = Color(0xFF93000A)
val EmeraldActive = Color(0xFF059669)
val EmeraldPing = Color(0xFF34D399)

@Immutable
data class SettingsPalette(
    val isDark: Boolean,
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val headerBg: Color,
    val surfaceLowest: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val primaryFill: Color,
    val onPrimaryFill: Color,
    val primaryText: Color,
    val primaryFixed: Color,
    val onPrimaryFixed: Color,
    val amberAccent: Color,
    val amberDeep: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val shadowAmbient: Color,
    val shadowSpot: Color
)

@Composable
fun rememberSettingsPalette(): SettingsPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            SettingsPalette(
                isDark = true,
                canvasTop = Color(0xFF16100E),
                canvasMid = Color(0xFF191210),
                canvasBottom = Color(0xFF1C1411),
                headerBg = Color(0xFF16100E).copy(alpha = 0.92f),
                surfaceLowest = Color(0xFF221815),
                surfaceLow = Color(0xFF1C1411),
                surfaceContainer = Color(0xFF2C201C),
                surfaceContainerHigh = Color(0xFF352722),
                surfaceContainerHighest = Color(0xFF3F2E28),
                onSurface = Color(0xFFF5EFE8),
                onSurfaceVariant = Color(0xFFDBC0AD),
                outline = Color(0xFF8C776C),
                primaryFill = Color(0xFF5D4037),
                onPrimaryFill = Color(0xFFFFFFFF),
                primaryText = Color(0xFFEBD9CE),
                primaryFixed = Color(0xFF3D231C),
                onPrimaryFixed = Color(0xFFF5C9B8),
                amberAccent = Color(0xFFF59E0B),
                amberDeep = Color(0xFFD97706),
                error = Color(0xFFFFB4AB),
                errorContainer = Color(0xFF690005),
                onErrorContainer = Color(0xFFFFDAD6),
                inverseSurface = Color(0xFFF5EFE8),
                inverseOnSurface = Color(0xFF231512),
                shadowAmbient = Color(0xFF000000).copy(alpha = 0.20f),
                shadowSpot = Color(0xFF000000).copy(alpha = 0.28f)
            )
        } else {
            SettingsPalette(
                isDark = false,
                canvasTop = Color(0xFFFDFBF7),
                canvasMid = Color(0xFFFAF5F0),
                canvasBottom = Color(0xFFF5EFEB),
                headerBg = Color(0xFFFDFBF9).copy(alpha = 0.90f),
                surfaceLowest = Color(0xFFFFFFFF),
                surfaceLow = Color(0xFFF8F3EE),
                surfaceContainer = Color(0xFFF2ECE6),
                surfaceContainerHigh = Color(0xFFECE5DE),
                surfaceContainerHighest = Color(0xFFE6DED6),
                onSurface = Color(0xFF1F1A18),
                onSurfaceVariant = Color(0xFF53433E),
                outline = Color(0xFF9E8E87),
                primaryFill = PrimaryEspresso,
                onPrimaryFill = Color(0xFFFFFFFF),
                primaryText = PrimaryEspresso,
                primaryFixed = PrimaryFixed,
                onPrimaryFixed = Terracotta,
                amberAccent = AmberAccent,
                amberDeep = AmberDeep,
                error = ErrorRed,
                errorContainer = ErrorContainer,
                onErrorContainer = OnErrorContainer,
                inverseSurface = Color(0xFF2A1810),
                inverseOnSurface = Color(0xFFF8F3EE),
                shadowAmbient = PrimaryEspresso.copy(alpha = 0.06f),
                shadowSpot = PrimaryEspresso.copy(alpha = 0.08f)
            )
        }
    }
}

@Composable
fun SettingsSurfaceCard(
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 2.dp,
    containerColor: Color = palette.surfaceLowest,
    contentPadding: Dp = 20.dp,
    verticalSpacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        shape = shape,
        color = containerColor,
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .warmShadow(
                elevation = elevation,
                shape = shape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowSpot
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content
        )
    }
}

@Composable
fun SettingsSectionHeader(
    title: String,
    subtitle: String,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            color = palette.onSurface
        )
        Text(
            text = subtitle,
            fontFamily = Inter,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = palette.onSurfaceVariant
        )
    }
}

@Composable
fun SettingsDivider(
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.surfaceContainerHigh)
    )
}

@Composable
fun ExpressiveM3Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) palette.primaryFill else palette.surfaceContainerHighest,
        animationSpec = tween(200),
        label = "switchTrack"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else palette.outline,
        animationSpec = tween(200),
        label = "switchThumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "switchOffset"
    )

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(thumbColor),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = palette.primaryFill,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = palette.onSurface
            )
            Text(
                text = subtitle,
                fontFamily = Inter,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = palette.onSurfaceVariant
            )
        }
        ExpressiveM3Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            palette = palette
        )
    }
}

@Composable
fun <T> SegmentedPillSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(palette.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) palette.primaryFill else Color.Transparent,
                animationSpec = tween(180),
                label = "pillBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (isSelected) palette.onPrimaryFill else palette.onSurfaceVariant,
                animationSpec = tween(180),
                label = "pillText"
            )
            Box(
                modifier = Modifier
                    .then(if (compact) Modifier else Modifier.weight(1f))
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable { onSelect(value) }
                    .padding(
                        horizontal = if (compact) 12.dp else 8.dp,
                        vertical = if (compact) 6.dp else 9.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = Inter,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = if (compact) 12.sp else 13.sp,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PulsingDot(
    color: Color,
    pingColor: Color = color,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "pulsingDot")
    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(pulseScale)
                .alpha(pulseAlpha)
                .clip(CircleShape)
                .background(pingColor)
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun SettingsToastPill(
    message: String?,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = palette.inverseSurface,
            modifier = Modifier.warmShadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = PrimaryEspresso.copy(alpha = 0.14f),
                spotColor = PrimaryEspresso.copy(alpha = 0.20f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFFFCD34D),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = palette.inverseOnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
