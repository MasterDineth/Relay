package app.relay.chat.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.ui.components.ConnectedButtonItem
import app.relay.chat.ui.components.ExpressiveConnectedButtonGroup
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

// ----------------------------------------------------------------------
// Section 1: Usage & Stats
// ----------------------------------------------------------------------

@Composable
fun UsageStatsSection(
    usage: UsageMetrics,
    timeframe: UsageTimeframe,
    onSelectTimeframe: (UsageTimeframe) -> Unit,
    onExportUsageCsv: () -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    val showSummary = searchQuery.isEmpty() || SettingControlCard.USAGE_SUMMARY.matches(searchQuery)
    val showTokens = searchQuery.isEmpty() || SettingControlCard.USAGE_TOKEN_BREAKDOWN.matches(searchQuery)
    val showTopModels = searchQuery.isEmpty() || SettingControlCard.USAGE_TOP_MODELS.matches(searchQuery)
    val forceAll = !showSummary && !showTokens && !showTopModels

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Usage & Stats",
            subtitle = "Monitor your local query counts, token throughput across models, and estimated compute costs.",
            palette = palette
        )

        // 3 Summary Metric Cards (24.dp radius)
        if (showSummary || forceAll) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 420.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SummaryMetricCard(
                            label = "Requests",
                            value = formatCount(usage.totalRequests.toLong()),
                            caption = "${usage.freeToday} free today \u00B7 ${usage.historicalRequests} historical",
                            icon = Icons.AutoMirrored.Rounded.Send,
                            iconBg = palette.primaryFixed,
                            iconTint = palette.onPrimaryFixed,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricCard(
                            label = "Tokens",
                            value = formatCompactNumber(usage.totalTokens),
                            caption = "In ${formatCompactNumber(usage.inputTokens)} \u00B7 Out ${formatCompactNumber(usage.outputTokens)} \u00B7 Reason ${formatCompactNumber(usage.reasoningTokens)}",
                            icon = Icons.Rounded.DataUsage,
                            iconBg = palette.surfaceContainer,
                            iconTint = palette.primaryText,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricCard(
                            label = "Est. Cost",
                            value = formatCurrency(usage.estimatedCost),
                            caption = "Saved ${formatCurrency(usage.freeTierSavings)} via free tier",
                            icon = Icons.Rounded.Payments,
                            iconBg = palette.primaryFixed,
                            iconTint = palette.onPrimaryFixed,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryMetricCard(
                                label = "Requests",
                                value = formatCount(usage.totalRequests.toLong()),
                                caption = "${usage.freeToday} free today \u00B7 ${usage.historicalRequests} historical",
                                icon = Icons.AutoMirrored.Rounded.Send,
                                iconBg = palette.primaryFixed,
                                iconTint = palette.onPrimaryFixed,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricCard(
                                label = "Est. Cost",
                                value = formatCurrency(usage.estimatedCost),
                                caption = "Saved ${formatCurrency(usage.freeTierSavings)} via free tier",
                                icon = Icons.Rounded.Payments,
                                iconBg = palette.primaryFixed,
                                iconTint = palette.onPrimaryFixed,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        SummaryMetricCard(
                            label = "Tokens",
                            value = formatCompactNumber(usage.totalTokens),
                            caption = "In ${formatCompactNumber(usage.inputTokens)} \u00B7 Out ${formatCompactNumber(usage.outputTokens)} \u00B7 Reason ${formatCompactNumber(usage.reasoningTokens)}",
                            icon = Icons.Rounded.DataUsage,
                            iconBg = palette.surfaceContainer,
                            iconTint = palette.primaryText,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Token Breakdown 28.dp Card
        if (showTokens || forceAll) {
            TokenBreakdownCard(usage = usage, palette = palette)
        }

        // Top Models by Usage 28.dp Card
        if (showTopModels || forceAll) {
            TopModelsUsageCard(
                models = usage.topModels,
                timeframe = timeframe,
                onSelectTimeframe = onSelectTimeframe,
                onExportUsageCsv = onExportUsageCsv,
                palette = palette
            )
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    caption: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    SettingsSurfaceCard(
        palette = palette,
        cornerRadius = 24.dp,
        elevation = 2.dp,
        contentPadding = 16.dp,
        verticalSpacing = 10.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label.uppercase(),
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = value,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 26.sp,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = palette.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TokenBreakdownCard(
    usage: UsageMetrics,
    palette: SettingsPalette
) {
    val total = usage.totalTokens
    val inputPct = if (total > 0L) ((usage.inputTokens * 100.0) / total).roundToInt() else 0
    val outputPct = if (total > 0L) ((usage.outputTokens * 100.0) / total).roundToInt() else 0
    val reasonPct = if (total > 0L) max(0, 100 - inputPct - outputPct) else 0

    val inputWeight = if (total > 0L) (usage.inputTokens.toFloat() / total.toFloat()).coerceAtLeast(0.02f) else 0.34f
    val outputWeight = if (total > 0L) (usage.outputTokens.toFloat() / total.toFloat()).coerceAtLeast(0.02f) else 0.33f
    val reasonWeight = if (total > 0L && usage.reasoningTokens > 0L) {
        (usage.reasoningTokens.toFloat() / total.toFloat()).coerceAtLeast(0.02f)
    } else if (total == 0L) {
        0.33f
    } else {
        0f
    }

    SettingsSurfaceCard(
        palette = palette,
        cornerRadius = 28.dp,
        elevation = 2.dp,
        contentPadding = 20.dp,
        verticalSpacing = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Token Breakdown",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = palette.onSurface
                )
                Text(
                    text = "Distribution between prompt input, generation output, and deep thinking",
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = palette.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = CircleShape,
                color = palette.surfaceContainer
            ) {
                Text(
                    text = "${formatCount(total)} total",
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // 3-segment horizontal progress bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(CircleShape)
                .background(palette.surfaceContainer)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (total == 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(palette.surfaceContainerHighest)
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(inputWeight)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 999.dp, bottomStart = 999.dp))
                        .background(PrimaryEspresso)
                )
                Box(
                    modifier = Modifier
                        .weight(outputWeight)
                        .fillMaxHeight()
                        .clip(
                            if (reasonWeight <= 0f) {
                                RoundedCornerShape(topEnd = 999.dp, bottomEnd = 999.dp)
                            } else {
                                RoundedCornerShape(0.dp)
                            }
                        )
                        .background(AmberDeep)
                )
                if (reasonWeight > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(reasonWeight)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 999.dp, bottomEnd = 999.dp))
                            .background(Terracotta)
                    )
                }
            }
        }

        // 3 Legend Metric Boxes
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val rowLayout = maxWidth >= 380.dp
            if (rowLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TokenLegendBox(
                        dotColor = PrimaryEspresso,
                        title = "Input Tokens",
                        count = formatCount(usage.inputTokens),
                        percent = inputPct,
                        highlighted = false,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    TokenLegendBox(
                        dotColor = AmberDeep,
                        title = "Output Tokens",
                        count = formatCount(usage.outputTokens),
                        percent = outputPct,
                        highlighted = false,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    TokenLegendBox(
                        dotColor = Terracotta,
                        title = "Reasoning",
                        count = formatCount(usage.reasoningTokens),
                        percent = reasonPct,
                        highlighted = true,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TokenLegendBox(
                        dotColor = PrimaryEspresso,
                        title = "Input Tokens",
                        count = formatCount(usage.inputTokens),
                        percent = inputPct,
                        highlighted = false,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TokenLegendBox(
                        dotColor = AmberDeep,
                        title = "Output Tokens",
                        count = formatCount(usage.outputTokens),
                        percent = outputPct,
                        highlighted = false,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TokenLegendBox(
                        dotColor = Terracotta,
                        title = "Reasoning",
                        count = formatCount(usage.reasoningTokens),
                        percent = reasonPct,
                        highlighted = true,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun TokenLegendBox(
    dotColor: Color,
    title: String,
    count: String,
    percent: Int,
    highlighted: Boolean,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) palette.primaryFixed.copy(alpha = 0.72f) else palette.surfaceLow,
        border = if (highlighted) BorderStroke(1.dp, palette.onPrimaryFixed.copy(alpha = 0.22f)) else null,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = Inter,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 11.sp,
                        color = if (highlighted) palette.onPrimaryFixed else palette.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (highlighted) {
                        Icon(
                            imageVector = Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = palette.onPrimaryFixed,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.onSurface)) {
                            append(count)
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = palette.onSurfaceVariant)) {
                            append(" ($percent%)")
                        }
                    },
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TopModelsUsageCard(
    models: List<ModelUsageRow>,
    timeframe: UsageTimeframe,
    onSelectTimeframe: (UsageTimeframe) -> Unit,
    onExportUsageCsv: () -> Unit,
    palette: SettingsPalette
) {
    SettingsSurfaceCard(
        palette = palette,
        cornerRadius = 28.dp,
        elevation = 2.dp,
        contentPadding = 20.dp,
        verticalSpacing = 14.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Top Models by Usage",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = palette.onSurface
                    )
                    Text(
                        text = "Breakdown of requests, token volume and spend",
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant
                    )
                }
            }

            ExpressiveConnectedButtonGroup(
                items = listOf(
                    ConnectedButtonItem(
                        id = "tf_30d",
                        label = UsageTimeframe.LAST_30_DAYS.label,
                        isSelected = timeframe == UsageTimeframe.LAST_30_DAYS,
                        onClick = { onSelectTimeframe(UsageTimeframe.LAST_30_DAYS) }
                    ),
                    ConnectedButtonItem(
                        id = "tf_all",
                        label = UsageTimeframe.ALL_TIME.label,
                        isSelected = timeframe == UsageTimeframe.ALL_TIME,
                        onClick = { onSelectTimeframe(UsageTimeframe.ALL_TIME) }
                    )
                ),
                itemHeight = 38.dp,
                outerCorner = 19.dp,
                innerCorner = 6.dp,
                pressedCorner = 12.dp,
                unselectedContainerColor = palette.surfaceContainer,
                selectedContainerColor = palette.primaryFill,
                unselectedContentColor = palette.onSurfaceVariant,
                selectedContentColor = palette.onPrimaryFill,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (models.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No model usage recorded for this timeframe yet. Send a message in Chat to track live token and cost telemetry.",
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                models.forEachIndexed { index, row ->
                    if (index > 0) {
                        SettingsDivider(palette = palette)
                    }
                    ModelUsageItemRow(row = row, palette = palette)
                }
            }
        }

        Surface(
            onClick = onExportUsageCsv,
            shape = CircleShape,
            color = palette.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = palette.primaryText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Export Usage Logs (CSV)",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.primaryText
                )
            }
        }
    }
}

@Composable
private fun ModelUsageItemRow(
    row: ModelUsageRow,
    palette: SettingsPalette
) {
    val icon = when {
        row.isReasoning -> Icons.Rounded.Psychology
        row.isFree -> Icons.Rounded.Bolt
        else -> Icons.Rounded.Hub
    }
    val iconBg = if (row.isReasoning) palette.primaryFixed else palette.surfaceContainer
    val iconTint = if (row.isReasoning) palette.onPrimaryFixed else palette.primaryText
    val badgeBg = when {
        row.isReasoning -> palette.primaryFixed
        row.isFree -> palette.surfaceContainer
        else -> palette.surfaceContainerHigh
    }
    val badgeText = if (row.isReasoning) palette.onPrimaryFixed else palette.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = row.displayName,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    shape = CircleShape,
                    color = badgeBg
                ) {
                    Text(
                        text = row.badgeLabel.uppercase(),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            val thoughtsSuffix = if (row.reasoningTokens > 0L) {
                " (${formatCompactNumber(row.reasoningTokens)} thoughts)"
            } else {
                ""
            }
            Text(
                text = "${row.requests} requests \u2022 ${formatCount(row.totalTokens)} tokens$thoughtsSuffix",
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                color = palette.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = formatCurrency(row.estimatedCost),
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = palette.onSurface
        )
    }
}

// ----------------------------------------------------------------------
// Section 2: API Keys
// ----------------------------------------------------------------------

@Composable
fun ApiKeysSection(
    openRouterKeyMasked: String,
    anthropicKeyMasked: String?,
    openAiKeyMasked: String?,
    requestsToday: Int,
    dailyFreeLimit: Int,
    onCopyOpenRouterKey: () -> Unit,
    onEditOpenRouterKey: () -> Unit,
    onEditDirectProvider: (DirectProvider) -> Unit,
    onRemoveDirectProvider: (DirectProvider) -> Unit = {},
    onOpenOpenRouterDashboard: () -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    val showOpenRouter = searchQuery.isEmpty() || SettingControlCard.API_OPENROUTER_KEY.matches(searchQuery)
    val showDirect = searchQuery.isEmpty() || SettingControlCard.API_DIRECT_PROVIDERS.matches(searchQuery)
    val showQuota = searchQuery.isEmpty() || SettingControlCard.API_DAILY_QUOTA.matches(searchQuery)
    val showDashboard = searchQuery.isEmpty() || SettingControlCard.API_DASHBOARD_LINK.matches(searchQuery)
    val forceAll = !showOpenRouter && !showDirect && !showQuota && !showDashboard

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "API Keys",
            subtitle = "Configure direct encrypted provider keys (OpenRouter, Anthropic, OpenAI) for zero-intermediary AI routing.",
            palette = palette
        )

        // OpenRouter API Key Card
        if (showOpenRouter || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "OpenRouter API Key",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = palette.primaryFixed
                    ) {
                        Text(
                            text = "PRIMARY",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = palette.onPrimaryFixed,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Inset rounded-full monospace masked key box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(palette.surfaceContainer)
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = openRouterKeyMasked,
                        fontFamily = JetBrainsMono,
                        fontSize = 13.sp,
                        letterSpacing = 0.4.sp,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onCopyOpenRouterKey),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy API key",
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Surface(
                            onClick = onEditOpenRouterKey,
                            shape = CircleShape,
                            color = palette.surfaceContainerHigh
                        ) {
                            Text(
                                text = "Change",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = palette.primaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Your key never passes through proxy servers; direct device-to-OpenRouter protocol.",
                    fontFamily = Inter,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    color = palette.onSurfaceVariant
                )
            }
        }

        // Direct Provider Credentials Card
        if (showDirect || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Direct Provider Credentials",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "Optional",
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                DirectProviderRow(
                    provider = DirectProvider.ANTHROPIC,
                    maskedKey = anthropicKeyMasked,
                    onClick = { onEditDirectProvider(DirectProvider.ANTHROPIC) },
                    onRemove = { onRemoveDirectProvider(DirectProvider.ANTHROPIC) },
                    palette = palette
                )

                DirectProviderRow(
                    provider = DirectProvider.OPENAI,
                    maskedKey = openAiKeyMasked,
                    onClick = { onEditDirectProvider(DirectProvider.OPENAI) },
                    onRemove = { onRemoveDirectProvider(DirectProvider.OPENAI) },
                    palette = palette
                )
            }
        }

        // Daily Quota Card
        if (showQuota || forceAll) {
            val safeLimit = max(1, dailyFreeLimit)
            val fraction = (requestsToday.toFloat() / safeLimit.toFloat()).coerceIn(0f, 1f)
            val remainingPct = ((1f - fraction) * 100f).roundToInt().coerceIn(0, 100)

            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$requestsToday requests today",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = palette.onSurface
                        )
                        Text(
                            text = "Free models have a daily limit that resets at 00:00 UTC",
                            fontFamily = Inter,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = palette.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.primaryFixed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = palette.onPrimaryFixed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceContainer)
                            .padding(2.dp)
                    ) {
                        if (fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction.coerceAtLeast(0.05f))
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(PrimaryEspresso, SecondaryCocoa, AmberDeep)
                                        )
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$requestsToday of $safeLimit daily free queries",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant
                        )
                        Text(
                            text = "$remainingPct% remaining",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Open OpenRouter Dashboard 24.dp Link Card
        if (showDashboard || forceAll) {
            val linkShape = RoundedCornerShape(24.dp)
            Surface(
                onClick = onOpenOpenRouterDashboard,
                shape = linkShape,
                color = palette.surfaceLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .warmShadow(
                        elevation = 1.dp,
                        shape = linkShape,
                        ambientColor = palette.shadowAmbient,
                        spotColor = palette.shadowSpot
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = palette.primaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Open OpenRouter Dashboard",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.onSurface
                        )
                        Text(
                            text = "Manage credits, track telemetry and tokens",
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectProviderRow(
    provider: DirectProvider,
    maskedKey: String?,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    palette: SettingsPalette
) {
    val isConfigured = !maskedKey.isNullOrBlank()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = provider.badgeLetter,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.onSurfaceVariant
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.displayName,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.onSurface
                )
                Text(
                    text = maskedKey ?: "Not configured",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isConfigured) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onRemove,
                        shape = CircleShape,
                        color = palette.surfaceContainer
                    ) {
                        Text(
                            text = "Remove",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        onClick = onClick,
                        shape = CircleShape,
                        color = palette.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Change",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = palette.primaryText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onClick,
                    shape = CircleShape,
                    color = palette.surfaceContainer
                ) {
                    Text(
                        text = "Add",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = palette.primaryText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

private fun formatCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.US).format(value)

private fun formatCompactNumber(value: Long): String {
    return when {
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 1_000L -> String.format(Locale.US, "%.1fk", value / 1_000.0)
        else -> value.toString()
    }
}

private fun formatCurrency(amount: Double): String =
    String.format(Locale.US, "$%.2f", amount)
