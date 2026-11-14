package app.relay.chat.ui.model

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.relay.chat.core.model.ModelInfo
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.ui.ChatViewModel
import app.relay.chat.ui.ModelFilter
import app.relay.chat.ui.ModelSheetTab
import app.relay.chat.ui.ModelSheetUiState
import app.relay.chat.ui.theme.CardShape
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso300
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.StatusOnline
import app.relay.chat.ui.theme.SurfaceLow
import app.relay.chat.ui.theme.SurfaceLowest

/**
 * Model Selection Sheet:
 * 1. Material 3 ModalBottomSheet with Model header, circular close button,
 *    and Espresso100 pill segmented control switching between Auto and Manual.
 * 2. Auto Tab: Routing description, 3-column Prefer selector pills (Speed, Balanced, Quality)
 *    with 2.dp Espresso900 selected border, two Material 3 switches (Step up when needed and Allow paid models),
 *    and full-width Espresso900 Apply Auto Routing button.
 * 3. Manual Tab: Rounded search bar, horizontal filter chips (All, Vision, Reasoning, Starred),
 *    and LazyColumn rendering live ModelInfo cards with capability status dot, model name,
 *    tier/capability badges, description, and interactive star toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectionSheet(
    state: ModelSheetUiState,
    onDismissRequest: () -> Unit,
    onSelectTab: (ModelSheetTab) -> Unit,
    onSelectBias: (RoutePrefs.Bias) -> Unit,
    onToggleStepUp: (Boolean) -> Unit,
    onToggleAllowPaid: (Boolean) -> Unit,
    onApplyAutoRouting: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (ModelFilter) -> Unit,
    onSelectManualModel: (String) -> Unit,
    onToggleStarModel: (String) -> Unit,
    onRefreshCatalog: () -> Unit = {},
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SurfaceLow,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(vertical = 10.dp),
                color = Espresso200,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(width = 38.dp, height = 4.dp))
            }
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            // Header Row: Model title, Refresh button, Circular close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Model",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Espresso950
                    )
                    IconButton(
                        onClick = onRefreshCatalog,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh models",
                            tint = Espresso500,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // 36.dp Circular Close Button
                Surface(
                    onClick = onDismissRequest,
                    shape = CircleShape,
                    color = Espresso100,
                    border = BorderStroke(1.dp, Espresso200),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Espresso900,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Segmented Control: Auto vs Manual
            ModelTabSegmentedControl(
                selectedTab = state.selectedTab,
                onSelectTab = onSelectTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            // Content Panel
            when (state.selectedTab) {
                ModelSheetTab.AUTO -> {
                    AutoRoutingPanel(
                        bias = state.bias,
                        stepUpWhenNeeded = state.stepUpWhenNeeded,
                        allowPaidModels = state.allowPaidModels,
                        onSelectBias = onSelectBias,
                        onToggleStepUp = onToggleStepUp,
                        onToggleAllowPaid = onToggleAllowPaid,
                        onApplyAutoRouting = {
                            onApplyAutoRouting()
                            onDismissRequest()
                        }
                    )
                }
                ModelSheetTab.MANUAL -> {
                    ManualModelsPanel(
                        models = state.filteredModels,
                        selectedManualModelId = state.selectedManualModelId,
                        searchQuery = state.searchQuery,
                        activeFilter = state.filter,
                        starredModelIds = state.starredModelIds,
                        allowPaid = state.allowPaidModels,
                        catalogStatus = state.catalogStatus,
                        onSearchQueryChange = onSearchQueryChange,
                        onSelectFilter = onSelectFilter,
                        onSelectManualModel = { modelId ->
                            onSelectManualModel(modelId)
                            onDismissRequest()
                        },
                        onToggleStarModel = onToggleStarModel
                    )
                }
            }
        }
    }
}

/**
 * Segmented control switching between Auto and Manual.
 */
@Composable
private fun ModelTabSegmentedControl(
    selectedTab: ModelSheetTab,
    onSelectTab: (ModelSheetTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Espresso100,
        border = BorderStroke(1.dp, Espresso200),
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Auto Tab
            val isAuto = selectedTab == ModelSheetTab.AUTO
            Surface(
                onClick = { onSelectTab(ModelSheetTab.AUTO) },
                shape = CircleShape,
                color = if (isAuto) Espresso900 else Color.Transparent,
                shadowElevation = if (isAuto) 1.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Auto",
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isAuto) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.sp,
                        color = if (isAuto) Color.White else Espresso700
                    )
                }
            }

            // Manual Tab
            val isManual = selectedTab == ModelSheetTab.MANUAL
            Surface(
                onClick = { onSelectTab(ModelSheetTab.MANUAL) },
                shape = CircleShape,
                color = if (isManual) Espresso900 else Color.Transparent,
                shadowElevation = if (isManual) 1.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Manual",
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isManual) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.sp,
                        color = if (isManual) Color.White else Espresso700
                    )
                }
            }
        }
    }
}

/**
 * Auto tab panel with routing description, 3-column Prefer selector pills,
 * Material 3 switches, and Apply Auto Routing button.
 */
@Composable
private fun AutoRoutingPanel(
    bias: RoutePrefs.Bias,
    stepUpWhenNeeded: Boolean,
    allowPaidModels: Boolean,
    onSelectBias: (RoutePrefs.Bias) -> Unit,
    onToggleStepUp: (Boolean) -> Unit,
    onToggleAllowPaid: (Boolean) -> Unit,
    onApplyAutoRouting: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Description
        Text(
            text = "Relay reads each message, picks the best free model for it, retries on a backup if one is busy, and steps up to a stronger model when a question needs more thinking.",
            fontFamily = Inter,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            color = Espresso700
        )

        // Prefer Section Header
        Text(
            text = "PREFER",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.08.em,
            color = Espresso400,
            modifier = Modifier.padding(top = 4.dp)
        )

        // 3-Column Prefer Selector Pills: Speed, Balanced, Quality
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PreferPill(
                title = "Speed",
                subtitle = "Fastest",
                isSelected = bias == RoutePrefs.Bias.SPEED,
                onClick = { onSelectBias(RoutePrefs.Bias.SPEED) },
                modifier = Modifier.weight(1f)
            )

            PreferPill(
                title = "Balanced",
                subtitle = "Standard",
                isSelected = bias == RoutePrefs.Bias.BALANCED,
                onClick = { onSelectBias(RoutePrefs.Bias.BALANCED) },
                modifier = Modifier.weight(1f)
            )

            PreferPill(
                title = "Quality",
                subtitle = "Deeper",
                isSelected = bias == RoutePrefs.Bias.QUALITY,
                onClick = { onSelectBias(RoutePrefs.Bias.QUALITY) },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = Espresso100, thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

        // Switch 1: Step up when needed
        SettingSwitchRow(
            title = "Step up when needed",
            subtitle = "Small models can hand a hard question to a stronger one.",
            checked = stepUpWhenNeeded,
            onCheckedChange = onToggleStepUp
        )

        // Switch 2: Allow paid models
        SettingSwitchRow(
            title = "Allow paid models",
            subtitle = "Off keeps Auto strictly free. Paid models show their price.",
            checked = allowPaidModels,
            onCheckedChange = onToggleAllowPaid
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Full-width Espresso900 Apply Auto Routing pill button
        Surface(
            onClick = onApplyAutoRouting,
            shape = CircleShape,
            color = Espresso900,
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Apply Auto Routing",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PreferPill(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Espresso100 else SurfaceLowest,
        border = if (isSelected) BorderStroke(2.dp, Espresso900) else BorderStroke(1.dp, Espresso200),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (isSelected) Espresso950 else Espresso700
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = Inter,
                fontSize = 11.sp,
                color = Espresso400
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Espresso950
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = Inter,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = Espresso700
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SurfaceLowest,
                checkedTrackColor = Espresso900,
                uncheckedThumbColor = Espresso400,
                uncheckedTrackColor = Espresso100,
                uncheckedBorderColor = Espresso200
            )
        )
    }
}

/**
 * Manual tab panel with search bar, filter chips, and LazyColumn of live ModelInfo items.
 */
@Composable
private fun ManualModelsPanel(
    models: List<ModelInfo>,
    selectedManualModelId: String,
    searchQuery: String,
    activeFilter: ModelFilter,
    starredModelIds: Set<String>,
    allowPaid: Boolean,
    catalogStatus: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (ModelFilter) -> Unit,
    onSelectManualModel: (String) -> Unit,
    onToggleStarModel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
    ) {
        // Search bar
        Surface(
            shape = CircleShape,
            color = Espresso100,
            border = BorderStroke(1.dp, Espresso200),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Espresso400,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = Espresso950
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(Espresso500),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search models...",
                                    fontFamily = Inter,
                                    fontSize = 14.sp,
                                    color = Espresso400
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = Espresso500,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Horizontal filter chips: All, Vision, Reasoning, Starred
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChipPill(
                label = "All",
                isSelected = activeFilter == ModelFilter.ALL,
                onClick = { onSelectFilter(ModelFilter.ALL) }
            )

            FilterChipPill(
                label = "Vision",
                isSelected = activeFilter == ModelFilter.VISION,
                onClick = { onSelectFilter(ModelFilter.VISION) }
            )

            FilterChipPill(
                label = "Reasoning",
                isSelected = activeFilter == ModelFilter.REASONING,
                onClick = { onSelectFilter(ModelFilter.REASONING) }
            )

            FilterChipPill(
                label = "Starred",
                isSelected = activeFilter == ModelFilter.STARRED,
                onClick = { onSelectFilter(ModelFilter.STARRED) }
            )
        }

        if (catalogStatus.isNotEmpty()) {
            Text(
                text = catalogStatus,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = Espresso400,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Models list
        if (models.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No models match your search or filter",
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    color = Espresso400,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = models,
                    key = { it.id }
                ) { model ->
                    ModelCard(
                        model = model,
                        isSelected = selectedManualModelId == model.id,
                        isStarred = starredModelIds.contains(model.id),
                        onSelect = { onSelectManualModel(model.id) },
                        onToggleStar = { onToggleStarModel(model.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) Espresso900 else Espresso100,
        border = if (isSelected) null else BorderStroke(1.dp, Espresso200),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 12.sp,
                color = if (isSelected) Color.White else Espresso900
            )
        }
    }
}

/**
 * Individual model card: 16.dp radius, 1.dp Espresso200 border, capability status dot,
 * model name, tier/capability badges, description, and interactive star toggle.
 */
@Composable
private fun ModelCard(
    model: ModelInfo,
    isSelected: Boolean,
    isStarred: Boolean,
    onSelect: () -> Unit,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tier = ChatViewModel.tierOf(model)

    Surface(
        onClick = onSelect,
        shape = CardShape,
        color = if (isSelected) Espresso100.copy(alpha = 0.5f) else SurfaceLowest,
        border = if (isSelected) BorderStroke(2.dp, Espresso900) else BorderStroke(1.dp, Espresso200),
        shadowElevation = 0.5.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top row: Status dot, Name, Badges, Star button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Capability status dot
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (model.free) StatusOnline else Espresso500)
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Model name
                Text(
                    text = model.shortName(),
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Espresso950,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Badges
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (model.free) {
                        ModelBadge(label = "Free", bg = Color(0xFFD1FAE5), textColor = Color(0xFF065F46))
                    } else if (!model.free) {
                        ModelBadge(label = "Paid", bg = Espresso100, textColor = Espresso700)
                    }

                    if (model.supportsReasoning()) {
                        ModelBadge(label = "Reasoning", bg = Espresso100, textColor = Espresso700)
                    }

                    if (model.supportsImages()) {
                        ModelBadge(label = "Vision", bg = Espresso100, textColor = Espresso700)
                    }

                    ModelBadge(label = tier.label(), bg = Espresso100, textColor = Espresso700)
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Interactive Star Toggle
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (isStarred) "Unstar model" else "Star model",
                        tint = if (isStarred) Color(0xFFF59E0B) else Espresso300,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Description
            if (model.description.isNotEmpty()) {
                Text(
                    text = model.description,
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = Espresso700,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ModelBadge(
    label: String,
    bg: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
        }
    }
}
