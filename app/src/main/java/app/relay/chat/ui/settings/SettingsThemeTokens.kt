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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import app.relay.chat.ui.theme.DarkBorder
import app.relay.chat.ui.theme.DarkCanvas
import app.relay.chat.ui.theme.DarkOnSurface
import app.relay.chat.ui.theme.DarkOnSurfaceVariant
import app.relay.chat.ui.theme.DarkPrimary
import app.relay.chat.ui.theme.DarkSurfaceLow
import app.relay.chat.ui.theme.DarkSurfaceLowest
import app.relay.chat.ui.theme.DarkTonal
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso300
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso600
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.OnDarkPrimary
import app.relay.chat.ui.theme.OnSecondaryContainer
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SecondaryContainer
import app.relay.chat.ui.theme.StatusOnline
import app.relay.chat.ui.theme.StatusStreaming
import app.relay.chat.ui.theme.SurfaceLow
import app.relay.chat.ui.theme.SurfaceLowest
import app.relay.chat.ui.theme.warmShadow

val PrimaryEspresso = Espresso900
val SecondaryCocoa = Espresso600
val Terracotta = Color(0xFF8C3A27)
val PrimaryFixed = SecondaryContainer
val AmberAccent = StatusStreaming
val AmberDeep = StatusStreaming
val ErrorRed = Color(0xFFBA1A1A)
val ErrorContainer = Color(0xFFFFDAD6)
val OnErrorContainer = Color(0xFF93000A)
val EmeraldActive = StatusOnline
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
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val dynamicPrimary = colorScheme.primary
    val dynamicOnPrimary = colorScheme.onPrimary
    return remember(isDark, dynamicPrimary) {
        if (isDark) {
            SettingsPalette(
                isDark = true,
                canvasTop = DarkCanvas,
                canvasMid = DarkCanvas,
                canvasBottom = DarkSurfaceLow,
                headerBg = DarkCanvas,
                surfaceLowest = DarkSurfaceLowest,
                surfaceLow = DarkSurfaceLow,
                surfaceContainer = DarkTonal,
                surfaceContainerHigh = DarkBorder,
                surfaceContainerHighest = Espresso800,
                onSurface = DarkOnSurface,
                onSurfaceVariant = DarkOnSurfaceVariant,
                outline = DarkBorder,
                primaryFill = dynamicPrimary,
                onPrimaryFill = dynamicOnPrimary,
                primaryText = dynamicPrimary,
                primaryFixed = DarkTonal,
                onPrimaryFixed = DarkOnSurfaceVariant,
                amberAccent = StatusStreaming,
                amberDeep = StatusStreaming,
                error = Color(0xFFFFB4AB),
                errorContainer = Color(0xFF690005),
                onErrorContainer = Color(0xFFFFDAD6),
                inverseSurface = DarkOnSurface,
                inverseOnSurface = OnDarkPrimary,
                shadowAmbient = Color.Black.copy(alpha = 0.20f),
                shadowSpot = Color.Black.copy(alpha = 0.28f)
            )
        } else {
            SettingsPalette(
                isDark = false,
                canvasTop = Espresso50,
                canvasMid = Espresso50,
                canvasBottom = Espresso50,
                headerBg = Espresso50,
                surfaceLowest = SurfaceLowest,
                surfaceLow = SurfaceLow,
                surfaceContainer = Espresso100,
                surfaceContainerHigh = Espresso200,
                surfaceContainerHighest = Espresso300,
                onSurface = Espresso950,
                onSurfaceVariant = Espresso700,
                outline = Espresso400,
                primaryFill = dynamicPrimary,
                onPrimaryFill = dynamicOnPrimary,
                primaryText = dynamicPrimary,
                primaryFixed = SecondaryContainer,
                onPrimaryFixed = OnSecondaryContainer,
                amberAccent = StatusStreaming,
                amberDeep = StatusStreaming,
                error = ErrorRed,
                errorContainer = ErrorContainer,
                onErrorContainer = OnErrorContainer,
                inverseSurface = Espresso950,
                inverseOnSurface = Espresso50,
                shadowAmbient = dynamicPrimary.copy(alpha = 0.05f),
                shadowSpot = dynamicPrimary.copy(alpha = 0.08f)
            )
        }
    }
}

@Composable
fun SettingsSurfaceCard(
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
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
            .background(palette.surfaceContainerHigh.copy(alpha = 0.7f))
    )
}

@Composable
fun ExpressiveM3Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                    tint = palette.primaryFill
                )
            }
        } else null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.surfaceLowest,
            checkedTrackColor = palette.primaryFill,
            uncheckedThumbColor = palette.surfaceLowest,
            uncheckedTrackColor = palette.surfaceContainerHighest,
            uncheckedBorderColor = Color.Transparent
        ),
        modifier = modifier
    )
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
            .clickable(
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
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
