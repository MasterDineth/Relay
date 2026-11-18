package app.relay.chat.ui.model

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
import androidx.compose.foundation.layout.fillMaxSize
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
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.ui.ModelFilter
import app.relay.chat.ui.ModelSheetTab
import app.relay.chat.ui.ModelSheetUiState
import app.relay.chat.ui.theme.warmShadow
import app.relay.chat.ui.ModelUiItem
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
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.StatusOnline
import app.relay.chat.ui.theme.SurfaceLow
import app.relay.chat.ui.theme.SurfaceLowest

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
                    border = BorderStroke(0.5.dp, Espresso200),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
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
                        modelItems = state.modelUiItems,
                        selectedManualModelId = state.selectedManualModelId,
                        searchQuery = state.searchQuery,
                        activeFilter = state.filter,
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
 * Segmented control switching between Auto and Manual:
 * Outer track: Espresso100, RoundedCornerShape(16.dp), padding(4.dp)
 * Active tab: SurfaceLowest (#FFFFFF) with shadowElevation = 2.dp, RoundedCornerShape(12.dp), Espresso950 bold 12.sp text
 * Inactive tab: transparent background, Espresso600 12.sp text
 */
@Composable
private fun ModelTabSegmentedControl(
    selectedTab: ModelSheetTab,
    onSelectTab: (ModelSheetTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Espresso100,
        modifier = modifier.height(42.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Auto Tab
            val isAuto = selectedTab == ModelSheetTab.AUTO
            Surface(
                onClick = { onSelectTab(ModelSheetTab.AUTO) },
                shape = RoundedCornerShape(12.dp),
                color = if (isAuto) SurfaceLowest else Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(if (isAuto) Modifier.warmShadow(elevation = 1.5.dp, shape = RoundedCornerShape(12.dp)) else Modifier)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = "Auto",
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isAuto) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (isAuto) Espresso950 else Espresso600
                    )
                }
            }

            // Manual Tab
            val isManual = selectedTab == ModelSheetTab.MANUAL
            Surface(
                onClick = { onSelectTab(ModelSheetTab.MANUAL) },
                shape = RoundedCornerShape(12.dp),
                color = if (isManual) SurfaceLowest else Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(if (isManual) Modifier.warmShadow(elevation = 1.5.dp, shape = RoundedCornerShape(12.dp)) else Modifier)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = "Manual",
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isManual) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (isManual) Espresso950 else Espresso600
                    )
                }
            }
        }
    }
}

/**
 * Auto tab panel with routing description, 3-column Prefer selector pills (Speed, Balanced, Quality),
 * clean Material 3 switches on modal background, and Apply Auto Routing button.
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

        // 3-Column Prefer Selector Pills: compact 40.dp height pills, single-line labels, no subtitles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PreferPill(
                title = "Speed",
                isSelected = bias == RoutePrefs.Bias.SPEED,
                onClick = { onSelectBias(RoutePrefs.Bias.SPEED) },
                modifier = Modifier.weight(1f)
            )

            PreferPill(
                title = "Balanced",
                isSelected = bias == RoutePrefs.Bias.BALANCED,
                onClick = { onSelectBias(RoutePrefs.Bias.BALANCED) },
                modifier = Modifier.weight(1f)
            )

            PreferPill(
                title = "Quality",
                isSelected = bias == RoutePrefs.Bias.QUALITY,
                onClick = { onSelectBias(RoutePrefs.Bias.QUALITY) },
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = Espresso100, thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

        // Switch 1: Step up when needed (clean background, no gray gradient)
        SettingSwitchRow(
            title = "Step up when needed",
            subtitle = "Small models can hand a hard question to a stronger one.",
            checked = stepUpWhenNeeded,
            onCheckedChange = onToggleStepUp
        )

        // Switch 2: Allow paid models (clean background)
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
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .warmShadow(elevation = 1.5.dp, shape = CircleShape)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = "Apply Auto Routing",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Compact 40.dp height pill displaying only the single-line label without subtitles.
 */
@Composable
private fun PreferPill(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) Espresso100 else SurfaceLowest,
        border = if (isSelected) BorderStroke(2.dp, Espresso900) else BorderStroke(0.5.dp, Espresso200),
        modifier = modifier.height(40.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = if (isSelected) Espresso950 else Espresso700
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
 * Manual tab panel with search bar, filter chips, and high-performance LazyColumn of pre-formatted ModelUiItem cards.
 */
@Composable
private fun ManualModelsPanel(
    modelItems: List<ModelUiItem>,
    selectedManualModelId: String,
    searchQuery: String,
    activeFilter: ModelFilter,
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
        // Search bar: 40.dp height, borderless Espresso100
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Espresso100,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Espresso400,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontSize = 13.5.sp,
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
                                    fontSize = 13.5.sp,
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
                label = "\u2B50 Starred",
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

        // Models list: Single LazyColumn with stable keys, no nested verticalScroll parent
        if (modelItems.isEmpty()) {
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
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = modelItems,
                    key = { it.id },
                    contentType = { "model_card" }
                ) { item ->
                    ModelCardItem(
                        item = item,
                        onSelect = { onSelectManualModel(item.id) },
                        onToggleStar = { onToggleStarModel(item.id) }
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
                fontSize = 11.5.sp,
                color = if (isSelected) Color.White else Espresso900
            )
        }
    }
}

/**
 * Individual pre-formatted Model card:
 * 16.dp rounded card, 12.dp padding, 8.dp capability status dot,
 * full model name with weight(1f, fill = false), at most 1 compact badge,
 * concise 1-line description, and 32.dp star IconButton.
 */
@Composable
private fun ModelCardItem(
    item: ModelUiItem,
    onSelect: () -> Unit,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (item.isSelected) Espresso100.copy(alpha = 0.5f) else SurfaceLowest,
        border = if (item.isSelected) BorderStroke(1.5.dp, Espresso900) else BorderStroke(0.5.dp, Espresso200),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left/Center Column
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Row 1: Status dot, Full Model Name (never clipped), compact tier/free badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 8.dp capability status dot
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (item.primaryBadge == "Free") StatusOnline else Espresso500)
                    )

                    Text(
                        text = item.name,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Espresso950,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (item.primaryBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = item.primaryBadgeBg
                        ) {
                            Text(
                                text = item.primaryBadge,
                                fontFamily = JetBrainsMono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = item.primaryBadgeTextColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Row 2: Concise 1-line description
                val desc = when {
                    item.description.isNotEmpty() && item.secondarySubtitle != null ->
                        "${item.secondarySubtitle} \u00B7 ${item.description}"
                    item.description.isNotEmpty() -> item.description
                    item.secondarySubtitle != null -> item.secondarySubtitle
                    else -> "General intelligence"
                }
                Text(
                    text = desc,
                    fontFamily = Inter,
                    fontSize = 11.sp,
                    color = Espresso500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: 32.dp Star IconButton
            IconButton(
                onClick = onToggleStar,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (item.isStarred) "Unstar model" else "Star model",
                    tint = if (item.isStarred) Color(0xFFF59E0B) else Espresso300,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
