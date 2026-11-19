package app.relay.chat.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PsychologyAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.data.Prefs
import app.relay.chat.ui.components.ConnectedButtonItem
import app.relay.chat.ui.components.ConnectedButtonLayout
import app.relay.chat.ui.components.ExpressiveConnectedButtonGroup
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow

// ----------------------------------------------------------------------
// Section 3: Routing & Models
// ----------------------------------------------------------------------

@Composable
fun RoutingModelsSection(
    bias: RoutePrefs.Bias,
    stepUpWhenNeeded: Boolean,
    allowPaidModels: Boolean,
    catalogUpdatedText: String,
    isRefreshingModels: Boolean,
    hiddenModelCount: Int,
    onSelectBias: (RoutePrefs.Bias) -> Unit,
    onToggleStepUp: (Boolean) -> Unit,
    onToggleAllowPaid: (Boolean) -> Unit,
    onRefreshModels: () -> Unit,
    onUnhideAllModels: () -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    val showBias = searchQuery.isEmpty() || SettingControlCard.ROUTING_BIAS.matches(searchQuery)
    val showStepUp = searchQuery.isEmpty() || SettingControlCard.ROUTING_STEP_UP.matches(searchQuery)
    val showAllowPaid = searchQuery.isEmpty() || SettingControlCard.ROUTING_ALLOW_PAID.matches(searchQuery)
    val showCatalog = searchQuery.isEmpty() || SettingControlCard.ROUTING_CATALOG.matches(searchQuery)
    val forceAll = !showBias && !showStepUp && !showAllowPaid && !showCatalog

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Routing & Models",
            subtitle = "Tune automatic engine allocation and fallback behaviors.",
            palette = palette
        )

        // Prefer Optimization Card
        if (showBias || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 14.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Prefer Optimization",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.onSurface
                    )
                    Text(
                        text = "How Auto trades speed against analytical quality",
                        fontFamily = Inter,
                        fontSize = 13.sp,
                        color = palette.onSurfaceVariant
                    )
                }

                ExpressiveConnectedButtonGroup(
                    items = listOf(
                        ConnectedButtonItem(
                            id = RoutePrefs.Bias.SPEED.name,
                            label = "Speed",
                            isSelected = bias == RoutePrefs.Bias.SPEED,
                            onClick = { onSelectBias(RoutePrefs.Bias.SPEED) }
                        ),
                        ConnectedButtonItem(
                            id = RoutePrefs.Bias.BALANCED.name,
                            label = "Balanced",
                            isSelected = bias == RoutePrefs.Bias.BALANCED,
                            onClick = { onSelectBias(RoutePrefs.Bias.BALANCED) }
                        ),
                        ConnectedButtonItem(
                            id = RoutePrefs.Bias.QUALITY.name,
                            label = "Quality",
                            isSelected = bias == RoutePrefs.Bias.QUALITY,
                            onClick = { onSelectBias(RoutePrefs.Bias.QUALITY) }
                        )
                    ),
                    showCheckOnSelected = true,
                    itemHeight = 44.dp,
                    outerCorner = 22.dp,
                    innerCorner = 6.dp,
                    pressedCorner = 14.dp,
                    unselectedContainerColor = palette.surfaceContainer,
                    selectedContainerColor = palette.primaryFill,
                    unselectedContentColor = palette.onSurfaceVariant,
                    selectedContentColor = palette.onPrimaryFill,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Toggles Card
        if (showStepUp || showAllowPaid || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 16.dp
            ) {
                if (showStepUp || forceAll) {
                    SettingsSwitchRow(
                        title = "Step up when needed",
                        subtitle = "A small model can hand a hard question to a stronger one",
                        checked = stepUpWhenNeeded,
                        onCheckedChange = onToggleStepUp,
                        palette = palette
                    )
                }
                if ((showStepUp || forceAll) && (showAllowPaid || forceAll)) {
                    SettingsDivider(palette = palette)
                }
                if (showAllowPaid || forceAll) {
                    SettingsSwitchRow(
                        title = "Allow paid models",
                        subtitle = "Off keeps Auto on free models only. Paid ones show their price",
                        checked = allowPaidModels,
                        onCheckedChange = onToggleAllowPaid,
                        palette = palette
                    )
                }
            }
        }

        // 2-column action cards (16.dp radius)
        if (showCatalog || forceAll) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 380.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CatalogActionCard(
                            title = "Model Catalog",
                            subtitle = catalogUpdatedText,
                            buttonLabel = if (isRefreshingModels) "Refreshing..." else "Refresh list",
                            isBusy = isRefreshingModels,
                            icon = Icons.Rounded.Sync,
                            onClick = onRefreshModels,
                            emphasizeButton = true,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        CatalogActionCard(
                            title = "Hidden Models",
                            subtitle = "$hiddenModelCount hidden. Long-press a model to hide it",
                            buttonLabel = "Unhide all models",
                            isBusy = false,
                            icon = Icons.Rounded.Visibility,
                            onClick = onUnhideAllModels,
                            emphasizeButton = false,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CatalogActionCard(
                            title = "Model Catalog",
                            subtitle = catalogUpdatedText,
                            buttonLabel = if (isRefreshingModels) "Refreshing..." else "Refresh list",
                            isBusy = isRefreshingModels,
                            icon = Icons.Rounded.Sync,
                            onClick = onRefreshModels,
                            emphasizeButton = true,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CatalogActionCard(
                            title = "Hidden Models",
                            subtitle = "$hiddenModelCount hidden. Long-press a model to hide it",
                            buttonLabel = "Unhide all models",
                            isBusy = false,
                            icon = Icons.Rounded.Visibility,
                            onClick = onUnhideAllModels,
                            emphasizeButton = false,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogActionCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    isBusy: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    emphasizeButton: Boolean,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    val rotation by if (isBusy) {
        val infiniteTransition = rememberInfiniteTransition(label = "spinTransition")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spinAngle"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    SettingsSurfaceCard(
        palette = palette,
        cornerRadius = 16.dp,
        elevation = 1.dp,
        containerColor = palette.surfaceLow,
        contentPadding = 16.dp,
        verticalSpacing = 12.dp,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = palette.onSurface
            )
            Text(
                text = subtitle,
                fontFamily = Inter,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = palette.onSurfaceVariant
            )
        }

        Surface(
            onClick = { if (!isBusy) onClick() },
            shape = CircleShape,
            color = palette.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (emphasizeButton) palette.primaryText else palette.onSurfaceVariant,
                    modifier = Modifier
                        .size(17.dp)
                        .rotate(rotation)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = buttonLabel,
                    fontFamily = PlusJakartaSans,
                    fontWeight = if (emphasizeButton) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 13.sp,
                    color = if (emphasizeButton) palette.primaryText else palette.onSurfaceVariant
                )
            }
        }
    }
}

// ----------------------------------------------------------------------
// Section 4: Chat & Reasoning
// ----------------------------------------------------------------------

@Composable
fun ChatReasoningSection(
    customInstructions: String,
    showReasoning: Boolean,
    detectFileRequests: Boolean,
    onSaveCustomInstructions: (String) -> Unit,
    onToggleShowReasoning: (Boolean) -> Unit,
    onToggleDetectFileRequests: (Boolean) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    var isEditingInstructions by remember { mutableStateOf(false) }
    var draftInstructions by remember(customInstructions) { mutableStateOf(customInstructions) }

    val showInstructions = searchQuery.isEmpty() || SettingControlCard.CHAT_INSTRUCTIONS.matches(searchQuery)
    val showReasoningTrace = searchQuery.isEmpty() || SettingControlCard.CHAT_REASONING_TRACE.matches(searchQuery)
    val showFileRequests = searchQuery.isEmpty() || SettingControlCard.CHAT_FILE_REQUESTS.matches(searchQuery)
    val forceAll = !showInstructions && !showReasoningTrace && !showFileRequests

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Chat & Reasoning",
            subtitle = "Customize conversational behavior, thought traces, and file understanding.",
            palette = palette
        )

        // Custom Instructions Card
        if (showInstructions || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Custom instructions",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.onSurface
                    )

                    Surface(
                        onClick = {
                            if (isEditingInstructions) {
                                onSaveCustomInstructions(draftInstructions)
                                isEditingInstructions = false
                            } else {
                                draftInstructions = customInstructions
                                isEditingInstructions = true
                            }
                        },
                        shape = CircleShape,
                        color = palette.primaryFill
                    ) {
                        Text(
                            text = if (isEditingInstructions) "Save" else "Configure",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.onPrimaryFill,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                Text(
                    text = "Provide persistent instructions the model should remember across every thread.",
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = palette.onSurfaceVariant
                )

                AnimatedContent(
                    targetState = isEditingInstructions,
                    label = "instructionsEditor"
                ) { editing ->
                    if (editing) {
                        OutlinedTextField(
                            value = draftInstructions,
                            onValueChange = { draftInstructions = it },
                            placeholder = {
                                Text(
                                    text = "e.g., Answer concisely, favor runnable code, and summarize tradeoffs.",
                                    fontFamily = Inter,
                                    fontSize = 13.sp,
                                    color = palette.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(16.dp),
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMono,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = palette.onSurface
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = palette.surfaceContainer,
                                unfocusedContainerColor = palette.surfaceLow,
                                focusedBorderColor = palette.primaryFill,
                                unfocusedBorderColor = palette.surfaceContainerHighest,
                                cursorColor = palette.primaryText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        val accentBarColor = PrimaryEspresso
                        val previewText = if (customInstructions.isBlank()) {
                            "Status: Default persona. Concise, insightful, empathetic and technical responses."
                        } else {
                            "Status: $customInstructions"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceLow)
                                .drawBehind {
                                    drawRoundRect(
                                        color = accentBarColor,
                                        topLeft = Offset.Zero,
                                        size = Size(width = 4.dp.toPx(), height = size.height),
                                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    )
                                }
                                .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp)
                        ) {
                            Text(
                                text = previewText,
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                lineHeight = 19.sp,
                                color = palette.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Toggles Card
        if (showReasoningTrace || showFileRequests || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 16.dp
            ) {
                if (showReasoningTrace || forceAll) {
                    SettingsSwitchRow(
                        title = "Show reasoning",
                        subtitle = "Display a model's thinking when it shares it",
                        checked = showReasoning,
                        onCheckedChange = onToggleShowReasoning,
                        palette = palette
                    )
                }
                if ((showReasoningTrace || forceAll) && (showFileRequests || forceAll)) {
                    SettingsDivider(palette = palette)
                }
                if (showFileRequests || forceAll) {
                    SettingsSwitchRow(
                        title = "Detect file requests",
                        subtitle = "Adds Word, Slides, PDF and Sheets know-how when you ask for a file",
                        checked = detectFileRequests,
                        onCheckedChange = onToggleDetectFileRequests,
                        palette = palette
                    )
                }
            }
        }

        // Thought Expander Preview Card
        if (showReasoningTrace || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 16.dp,
                elevation = 1.dp,
                containerColor = palette.surfaceLow,
                contentPadding = 16.dp,
                verticalSpacing = 8.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PsychologyAlt,
                        contentDescription = null,
                        tint = palette.amberDeep,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "THOUGHT EXPANDER PREVIEW",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = palette.amberDeep
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceContainer)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "> Parsing prompt intent: User asked for warm cream and deep espresso palette alignment.\n> Synchronizing surface tone hierarchy with direct OpenRouter routing. Complete.",
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = palette.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Section 5: Appearance & Theme
// ----------------------------------------------------------------------

@Composable
fun AppearanceThemeSection(
    themeMode: String,
    accentOption: AccentOption,
    onSelectThemeMode: (String) -> Unit,
    onSelectAccent: (AccentOption) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    val showThemeMode = searchQuery.isEmpty() || SettingControlCard.THEME_MODE.matches(searchQuery)
    val showAccent = searchQuery.isEmpty() || SettingControlCard.THEME_ACCENT.matches(searchQuery)
    val forceAll = !showThemeMode && !showAccent

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Appearance & Theme",
            subtitle = "Personalize color accents and daylight adaptation.",
            palette = palette
        )

        // Theme Mode Card
        if (showThemeMode || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 14.dp
            ) {
                Text(
                    text = "Theme Mode",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = palette.onSurface
                )

                ExpressiveConnectedButtonGroup(
                    items = listOf(
                        ConnectedButtonItem(
                            id = Prefs.THEME_SYSTEM,
                            label = "System",
                            icon = Icons.Rounded.Devices,
                            isSelected = themeMode == Prefs.THEME_SYSTEM,
                            onClick = { onSelectThemeMode(Prefs.THEME_SYSTEM) }
                        ),
                        ConnectedButtonItem(
                            id = Prefs.THEME_LIGHT,
                            label = "Light",
                            icon = Icons.Rounded.LightMode,
                            isSelected = themeMode == Prefs.THEME_LIGHT,
                            onClick = { onSelectThemeMode(Prefs.THEME_LIGHT) }
                        ),
                        ConnectedButtonItem(
                            id = Prefs.THEME_DARK,
                            label = "Dark",
                            icon = Icons.Rounded.DarkMode,
                            isSelected = themeMode == Prefs.THEME_DARK,
                            onClick = { onSelectThemeMode(Prefs.THEME_DARK) }
                        )
                    ),
                    layout = ConnectedButtonLayout.VERTICAL,
                    itemHeight = 68.dp,
                    outerCorner = 20.dp,
                    innerCorner = 6.dp,
                    pressedCorner = 14.dp,
                    fontSize = 13.sp,
                    unselectedContainerColor = palette.surfaceContainer,
                    selectedContainerColor = palette.primaryFill,
                    unselectedContentColor = palette.onSurfaceVariant,
                    selectedContentColor = palette.onPrimaryFill,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Accent Color Card
        if (showAccent || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 14.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Accent Color",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.onSurface
                    )
                    Text(
                        text = "Warm organic accents tuned for deep espresso contrast",
                        fontFamily = Inter,
                        fontSize = 13.sp,
                        color = palette.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AccentOption.entries.forEach { option ->
                        AccentColorSwatch(
                            option = option,
                            selected = option == accentOption,
                            onClick = { onSelectAccent(option) },
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentColorSwatch(
    option: AccentOption,
    selected: Boolean,
    onClick: () -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = 0.7f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swatchScale"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .scale(scale)
                .then(
                    if (selected) {
                        Modifier.border(
                            width = 2.dp,
                            color = if (palette.isDark) palette.onPrimaryFixed else palette.primaryFill,
                            shape = CircleShape
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .then(
                        if (selected) {
                            Modifier.warmShadow(
                                elevation = 3.dp,
                                shape = CircleShape,
                                ambientColor = option.color.copy(alpha = 0.25f),
                                spotColor = option.color.copy(alpha = 0.35f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(CircleShape)
                    .background(option.color)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "${option.label} selected",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Text(
            text = option.label,
            fontFamily = Inter,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 11.sp,
            color = if (selected) palette.onSurface else palette.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
