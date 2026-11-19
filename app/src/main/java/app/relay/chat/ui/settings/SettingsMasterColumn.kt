package app.relay.chat.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow

@Composable
fun ProfileQuotaCard(
    userName: String,
    userInitials: String,
    userSubtitle: String,
    requestsToday: Int,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    dailyFreeLimit: Int = 20,
    isKeyConfigured: Boolean = true,
    badgeText: String = if (isKeyConfigured) "PRO" else "FREE",
    onEditProfile: () -> Unit = {}
) {
    SettingsSurfaceCard(
        palette = palette,
        cornerRadius = 28.dp,
        elevation = 2.dp,
        contentPadding = 20.dp,
        verticalSpacing = 0.dp,
        modifier = modifier.clickable(onClick = onEditProfile)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.size(56.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .warmShadow(
                            elevation = 3.dp,
                            shape = CircleShape,
                            ambientColor = palette.primaryFill.copy(alpha = 0.16f),
                            spotColor = palette.primaryFill.copy(alpha = 0.24f)
                        )
                        .clip(CircleShape)
                        .background(palette.primaryFill),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userInitials,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = palette.onPrimaryFill
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isKeyConfigured) AmberAccent else palette.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isKeyConfigured) Icons.Rounded.Verified else Icons.Rounded.Bolt,
                        contentDescription = if (isKeyConfigured) "Verified direct account" else "Free tier",
                        tint = if (isKeyConfigured) Color.White else palette.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = userName,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit Profile",
                        tint = palette.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isKeyConfigured) palette.primaryFixed else palette.surfaceContainerHigh
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp,
                            color = if (isKeyConfigured) palette.onPrimaryFixed else palette.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = userSubtitle,
                    fontFamily = JetBrainsMono,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.surfaceContainerHigh.copy(alpha = 0.7f))
                )

                Spacer(modifier = Modifier.height(8.dp))

                val safeLimit = if (dailyFreeLimit > 0) dailyFreeLimit else 20
                val progressFraction = (requestsToday.toFloat() / safeLimit).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = palette.amberDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "$requestsToday requests today",
                                fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = palette.onSurface
                            )
                        }
                        Text(
                            text = "$requestsToday of $safeLimit daily free queries",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceContainer)
                    ) {
                        if (progressFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction.coerceAtLeast(0.04f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(palette.primaryFill, SecondaryCocoa, palette.amberDeep)
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = palette.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .warmShadow(
                elevation = 1.dp,
                shape = CircleShape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowSpot
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search preferences",
                tint = palette.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search preferences...",
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = palette.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = palette.onSurface
                    ),
                    cursorBrush = SolidColor(palette.primaryText),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryNavList(
    categories: List<SettingsCategory>,
    activeCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (categories.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No matching settings found.",
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        } else {
            categories.forEach { category ->
                val isSelected = category == activeCategory
                CategoryNavItem(
                    category = category,
                    isSelected = isSelected,
                    onClick = { onSelectCategory(category) },
                    palette = palette
                )
            }
        }
    }
}

@Composable
private fun CategoryNavItem(
    category: SettingsCategory,
    isSelected: Boolean,
    onClick: () -> Unit,
    palette: SettingsPalette
) {
    val shape = RoundedCornerShape(16.dp)
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) palette.surfaceContainerHighest else Color.Transparent,
        animationSpec = tween(180),
        label = "catContainer"
    )
    val iconContainerColor by animateColorAsState(
        targetValue = if (isSelected) PrimaryEspresso else palette.surfaceContainer,
        animationSpec = tween(180),
        label = "catIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) Color.White else palette.onSurfaceVariant,
        animationSpec = tween(180),
        label = "catIconTint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.warmShadow(
                        elevation = 1.dp,
                        shape = shape,
                        ambientColor = palette.shadowAmbient,
                        spotColor = palette.shadowSpot
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = category.title,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = category.subtitle,
                fontFamily = Inter,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = palette.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun ZeroIntermediaryBadgeCard(
    onOpenSpecs: () -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = palette.surfaceLow,
        modifier = modifier
            .fillMaxWidth()
            .warmShadow(
                elevation = 1.dp,
                shape = shape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowSpot
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = palette.amberDeep,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Zero-intermediary Relay",
                    fontFamily = Inter,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "Specs",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = palette.primaryText,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSpecs)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
