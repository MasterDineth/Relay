package app.relay.chat.ui.model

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Shape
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
import app.relay.chat.ui.ModelUiItem
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso300
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso600
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SecondaryContainer
import app.relay.chat.ui.theme.StatusOnline
import app.relay.chat.ui.theme.SurfaceLowest
import app.relay.chat.ui.theme.expressiveGroupItemShape
import app.relay.chat.ui.theme.expressiveHorizontalSegmentShape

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
        containerColor = Espresso50,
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
            // Header Row: Model title, Refresh button, Borderless tonal circular close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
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
                    Surface(
                        onClick = onRefreshCatalog,
                        shape = CircleShape,
                        color = Espresso100,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh models",
                                tint = Espresso600,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 36.dp Borderless Circular Close Button
                Surface(
                    onClick = onDismissRequest,
                    shape = CircleShape,
                    color = Espresso100,
                    border = null,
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
 * Material 3 Expressive segmented control switching between Auto and Manual.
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
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isAuto = selectedTab == ModelSheetTab.AUTO
            Surface(
                onClick = { onSelectTab(ModelSheetTab.AUTO) },
                shape = CircleShape,
                color = if (isAuto) SurfaceLowest else Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = "Auto",
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isAuto) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (isAuto) Espresso950 else Espresso600
                    )
                }
            }

            val isManual = selectedTab == ModelSheetTab.MANUAL
            Surface(
                onClick = { onSelectTab(ModelSheetTab.MANUAL) },
                shape = CircleShape,
                color = if (isManual) SurfaceLowest else Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = "Manual",
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isManual) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (isManual) Espresso950 else Espresso600
                    )
                }
            }
        }
    }
}

/**
 * Auto tab panel with connected Prefer button group and combined switch card list (zero borders/dividers).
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Relay reads each message, picks the best free model for it, retries on a backup if one is busy, and steps up to a stronger model when a question needs more thinking.",
            fontFamily = Inter,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            color = Espresso700
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PREFER",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.08.em,
                color = Espresso500,
                modifier = Modifier.padding(start = 4.dp)
            )

            // Material 3 Expressive Connected Button Group (Speed | Balanced | Quality)
            val options = listOf(
                Pair("Speed", RoutePrefs.Bias.SPEED),
                Pair("Balanced", RoutePrefs.Bias.BALANCED),
                Pair("Quality", RoutePrefs.Bias.QUALITY)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                options.forEachIndexed { index, (title, value) ->
                    PreferSegmentButton(
                        title = title,
                        isSelected = bias == value,
                        shape = expressiveHorizontalSegmentShape(index, options.size, outerRadius = 20.dp, innerRadius = 6.dp),
                        onClick = { onSelectBias(value) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Combined 2-item Material 3 Expressive Switch Card List
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SettingSwitchCard(
                title = "Step up when needed",
                subtitle = "Small models can hand a hard question to a stronger one.",
                checked = stepUpWhenNeeded,
                shape = expressiveGroupItemShape(0, 2, outerRadius = 20.dp, innerRadius = 6.dp),
                onCheckedChange = onToggleStepUp
            )

            SettingSwitchCard(
                title = "Allow paid models",
                subtitle = "Off keeps Auto strictly free. Paid models show their price.",
                checked = allowPaidModels,
                shape = expressiveGroupItemShape(1, 2, outerRadius = 20.dp, innerRadius = 6.dp),
                onCheckedChange = onToggleAllowPaid
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Full-width Espresso900 Apply Auto Routing stadium button
        Surface(
            onClick = onApplyAutoRouting,
            shape = CircleShape,
            color = Espresso900,
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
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
 * Borderless connected segment button for Speed / Balanced / Quality.
 */
@Composable
private fun PreferSegmentButton(
    title: String,
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (isSelected) Espresso900 else SurfaceLowest,
        border = null,
        shadowElevation = 0.dp,
        modifier = modifier.height(44.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (isSelected) Color.White else Espresso700
            )
        }
    }
}

@Composable
private fun SettingSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = SurfaceLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    uncheckedThumbColor = SurfaceLowest,
                    uncheckedTrackColor = Espresso100,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}

/**
 * Manual tab panel with stadium search bar, filter chips, and Combined Card List of models.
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
        // Search bar: 42.dp borderless stadium Espresso100
        Surface(
            shape = CircleShape,
            color = Espresso100,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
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

        // Horizontal filter chips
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
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Models Combined Card List
        if (modelItems.isEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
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
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(
                    items = modelItems,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "model_card" }
                ) { index, item ->
                    ModelCardItem(
                        item = item,
                        shape = expressiveGroupItemShape(
                            index = index,
                            count = modelItems.size,
                            outerRadius = 20.dp,
                            innerRadius = 6.dp
                        ),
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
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
 * Borderless Material 3 Expressive combined card list item for manual model selection.
 */
@Composable
private fun ModelCardItem(
    item: ModelUiItem,
    shape: Shape,
    onSelect: () -> Unit,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onSelect,
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (item.isSelected) SecondaryContainer.copy(alpha = 0.55f) else SurfaceLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            shape = CircleShape,
                            color = item.primaryBadgeBg
                        ) {
                            Text(
                                text = item.primaryBadge,
                                fontFamily = JetBrainsMono,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = item.primaryBadgeTextColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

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

            IconButton(
                onClick = onToggleStar,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (item.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (item.isStarred) "Unstar model" else "Star model",
                    tint = if (item.isStarred) Color(0xFFF59E0B) else Espresso300,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
