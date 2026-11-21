package app.relay.chat.ui.model

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.MaterialTheme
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
import app.relay.chat.ui.components.ConnectedButtonItem
import app.relay.chat.ui.components.ConnectedButtonLayout
import app.relay.chat.ui.components.ExpressiveConnectedButtonGroup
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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        onClick = onRefreshCatalog,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh models",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 36.dp Borderless Circular Close Button
                Surface(
                    onClick = onDismissRequest,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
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
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Material 3 Expressive Connected Button Group: Auto | Manual
            ExpressiveConnectedButtonGroup(
                items = listOf(
                    ConnectedButtonItem(
                        id = "tab_auto",
                        label = "Auto",
                        isSelected = state.selectedTab == ModelSheetTab.AUTO,
                        onClick = { onSelectTab(ModelSheetTab.AUTO) }
                    ),
                    ConnectedButtonItem(
                        id = "tab_manual",
                        label = "Manual",
                        isSelected = state.selectedTab == ModelSheetTab.MANUAL,
                        onClick = { onSelectTab(ModelSheetTab.MANUAL) }
                    )
                ),
                itemHeight = 44.dp,
                outerCorner = 22.dp,
                innerCorner = 6.dp,
                pressedCorner = 14.dp,
                showCheckOnSelected = true,
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            // Animated panel transition between Auto and Manual tabs
            AnimatedContent(
                targetState = state.selectedTab,
                transitionSpec = {
                    val direction = if (targetState == ModelSheetTab.MANUAL) 1 else -1
                    (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 8 * direction }) togetherWith
                        (fadeOut(tween(120)) + slideOutHorizontally(tween(180)) { -it / 8 * direction })
                },
                label = "ModelSheetTabContent"
            ) { tab ->
                when (tab) {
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
}

/**
 * Auto tab panel with M3 Expressive Connected Button Group for Prefer (Speed | Balanced | Quality)
 * and combined switch card list (zero borders/dividers).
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PREFER",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.08.em,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )

            // Material 3 Expressive Connected Button Group (Speed | Balanced | Quality)
            ExpressiveConnectedButtonGroup(
                items = listOf(
                    ConnectedButtonItem(
                        id = "bias_speed",
                        label = "Speed",
                        isSelected = bias == RoutePrefs.Bias.SPEED,
                        onClick = { onSelectBias(RoutePrefs.Bias.SPEED) }
                    ),
                    ConnectedButtonItem(
                        id = "bias_balanced",
                        label = "Balanced",
                        isSelected = bias == RoutePrefs.Bias.BALANCED,
                        onClick = { onSelectBias(RoutePrefs.Bias.BALANCED) }
                    ),
                    ConnectedButtonItem(
                        id = "bias_quality",
                        label = "Quality",
                        isSelected = bias == RoutePrefs.Bias.QUALITY,
                        onClick = { onSelectBias(RoutePrefs.Bias.QUALITY) }
                    )
                ),
                itemHeight = 44.dp,
                outerCorner = 22.dp,
                innerCorner = 6.dp,
                pressedCorner = 14.dp,
                showCheckOnSelected = true,
                unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            )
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

        // Full-width Apply Auto Routing stadium button
        Surface(
            onClick = onApplyAutoRouting,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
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
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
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
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainer,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}

/**
 * Manual tab panel with stadium search bar, Connected Button Group filter bar, and Combined Card List of models.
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
        // Search bar: 42.dp borderless stadium surfaceContainer
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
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
                    tint = MaterialTheme.colorScheme.outline,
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
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search models...",
                                    fontFamily = Inter,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.outline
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Material 3 Expressive Connected Button Group for model filters
        ExpressiveConnectedButtonGroup(
            items = listOf(
                ConnectedButtonItem(
                    id = "filter_all",
                    label = "All",
                    isSelected = activeFilter == ModelFilter.ALL,
                    onClick = { onSelectFilter(ModelFilter.ALL) }
                ),
                ConnectedButtonItem(
                    id = "filter_vision",
                    label = "Vision",
                    isSelected = activeFilter == ModelFilter.VISION,
                    onClick = { onSelectFilter(ModelFilter.VISION) }
                ),
                ConnectedButtonItem(
                    id = "filter_reasoning",
                    label = "Reason",
                    isSelected = activeFilter == ModelFilter.REASONING,
                    onClick = { onSelectFilter(ModelFilter.REASONING) }
                ),
                ConnectedButtonItem(
                    id = "filter_starred",
                    label = "Starred",
                    icon = Icons.Rounded.Star,
                    iconTint = Color(0xFFD97706),
                    isSelected = activeFilter == ModelFilter.STARRED,
                    onClick = { onSelectFilter(ModelFilter.STARRED) }
                )
            ),
            layout = ConnectedButtonLayout.HORIZONTAL,
            itemHeight = 38.dp,
            outerCorner = 19.dp,
            innerCorner = 6.dp,
            pressedCorner = 12.dp,
            fontSize = 11.5.sp,
            unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )

        if (catalogStatus.isNotEmpty()) {
            Text(
                text = catalogStatus,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Models Combined Card List
        if (modelItems.isEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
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
                        color = MaterialTheme.colorScheme.outline,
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
            containerColor = if (item.isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLowest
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
                            .background(if (item.primaryBadge == "Free") StatusOnline else MaterialTheme.colorScheme.outline)
                    )

                    Text(
                        text = item.name,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    tint = if (item.isStarred) Color(0xFFD97706) else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
