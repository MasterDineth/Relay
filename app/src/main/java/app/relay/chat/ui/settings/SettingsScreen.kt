package app.relay.chat.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.relay.chat.RelayApp
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.data.Prefs
import app.relay.chat.data.SecureStore
import app.relay.chat.engine.Async
import app.relay.chat.engine.FileOps
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SurfaceLowest
import app.relay.chat.ui.theme.expressiveGroupItemShape

/**
 * Material 3 Expressive Settings & Preferences screen using borderless Combined Card Lists
 * for each settings section (OpenRouter, Routing, Chat, Appearance, Haptics, Data).
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = remember { RelayApp.get(context) }
    val prefs = app.prefs

    var keyDialogVisible by remember { mutableStateOf(false) }
    var instructionsDialogVisible by remember { mutableStateOf(false) }
    var deleteAllDialogVisible by remember { mutableStateOf(false) }
    var selectThemeDialogVisible by remember { mutableStateOf(false) }
    var selectBiasDialogVisible by remember { mutableStateOf(false) }
    var selectHapticStrengthDialogVisible by remember { mutableStateOf(false) }

    // State bindings
    var currentKey by remember { mutableStateOf(app.secure.key ?: "") }
    var instructions by remember { mutableStateOf(prefs.instructions()) }
    var bias by remember { mutableStateOf(prefs.bias()) }
    var stepUp by remember { mutableStateOf(prefs.selfEscalation()) }
    var allowPaid by remember { mutableStateOf(prefs.allowPaid()) }
    var showReasoning by remember { mutableStateOf(prefs.showReasoning()) }
    var autoSkills by remember { mutableStateOf(prefs.autoSkills()) }
    var themeMode by remember { mutableStateOf(prefs.themeMode()) }
    var haptics by remember { mutableStateOf(prefs.haptics()) }
    var hapticStrength by remember { mutableIntStateOf(prefs.hapticStrength()) }
    var typingHaptics by remember { mutableStateOf(prefs.typingHaptics()) }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onNavigateBack,
                        shape = CircleShape,
                        color = Espresso100,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Navigate back",
                                tint = Espresso900,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Settings",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Espresso950
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // ---- OpenRouter Combined Card List
            SettingsCardSection(title = "OpenRouter") {
                SettingsRowCard(
                    title = "API key",
                    subtitle = "Stored encrypted on this phone",
                    value = if (currentKey.isNotEmpty()) SecureStore.mask(currentKey) else "Not set",
                    shape = expressiveGroupItemShape(0, 3),
                    onClick = { keyDialogVisible = true }
                )
                SettingsRowCard(
                    title = "Requests today",
                    subtitle = "Free models have a daily limit that resets at 00:00 UTC",
                    value = "${prefs.requestsToday()}",
                    shape = expressiveGroupItemShape(1, 3)
                )
                SettingsRowCard(
                    title = "Open OpenRouter",
                    subtitle = "Keys, credits and privacy settings",
                    showOpenInNew = true,
                    shape = expressiveGroupItemShape(2, 3),
                    onClick = {
                        openBrowser(context, "https://openrouter.ai/settings/privacy")
                    }
                )
            }

            // ---- Routing Combined Card List
            SettingsCardSection(title = "Routing") {
                SettingsRowCard(
                    title = "Prefer",
                    subtitle = "How Auto trades speed against quality",
                    value = when (bias) {
                        RoutePrefs.Bias.SPEED -> "Speed"
                        RoutePrefs.Bias.BALANCED -> "Balanced"
                        RoutePrefs.Bias.QUALITY -> "Quality"
                    },
                    shape = expressiveGroupItemShape(0, 4),
                    onClick = { selectBiasDialogVisible = true }
                )
                SettingsSwitchCard(
                    title = "Step up when needed",
                    subtitle = "Small models can hand a hard question to a stronger one.",
                    checked = stepUp,
                    shape = expressiveGroupItemShape(1, 4),
                    onCheckedChange = {
                        stepUp = it
                        prefs.setSelfEscalation(it)
                    }
                )
                SettingsSwitchCard(
                    title = "Allow paid models",
                    subtitle = "Off keeps Auto on free models only. Paid ones show their price.",
                    checked = allowPaid,
                    shape = expressiveGroupItemShape(2, 4),
                    onCheckedChange = {
                        allowPaid = it
                        prefs.setAllowPaid(it)
                    }
                )
                SettingsRowCard(
                    title = "Refresh model list",
                    subtitle = "Free models change often",
                    shape = expressiveGroupItemShape(3, 4),
                    onClick = { app.models.refreshAsync() }
                )
            }

            // ---- Chat Combined Card List
            SettingsCardSection(title = "Chat") {
                SettingsRowCard(
                    title = "Custom instructions",
                    subtitle = "Added to every conversation",
                    value = if (instructions.isEmpty()) "Off" else "On",
                    shape = expressiveGroupItemShape(0, 3),
                    onClick = { instructionsDialogVisible = true }
                )
                SettingsSwitchCard(
                    title = "Show reasoning",
                    subtitle = "Display a model's thinking when it shares it.",
                    checked = showReasoning,
                    shape = expressiveGroupItemShape(1, 3),
                    onCheckedChange = {
                        showReasoning = it
                        prefs.setShowReasoning(it)
                    }
                )
                SettingsSwitchCard(
                    title = "Detect file requests",
                    subtitle = "Adds Word, Slides, PDF and Sheets know-how when you ask for a file.",
                    checked = autoSkills,
                    shape = expressiveGroupItemShape(2, 3),
                    onCheckedChange = {
                        autoSkills = it
                        prefs.setAutoSkills(it)
                    }
                )
            }

            // ---- Appearance Card
            SettingsCardSection(title = "Appearance") {
                SettingsRowCard(
                    title = "Theme",
                    value = when (themeMode) {
                        Prefs.THEME_LIGHT -> "Light"
                        Prefs.THEME_DARK -> "Dark"
                        else -> "System"
                    },
                    shape = expressiveGroupItemShape(0, 1),
                    onClick = { selectThemeDialogVisible = true }
                )
            }

            // ---- Haptics Combined Card List
            SettingsCardSection(title = "Haptics") {
                SettingsSwitchCard(
                    title = "Haptic feedback",
                    subtitle = "Crisp taps for sends, choices and results.",
                    checked = haptics,
                    shape = expressiveGroupItemShape(0, 3),
                    onCheckedChange = {
                        haptics = it
                        prefs.setHaptics(it)
                    }
                )
                SettingsRowCard(
                    title = "Haptic strength",
                    value = when (hapticStrength) {
                        0 -> "Subtle"
                        2 -> "Strong"
                        else -> "Normal"
                    },
                    shape = expressiveGroupItemShape(1, 3),
                    onClick = { selectHapticStrengthDialogVisible = true }
                )
                SettingsSwitchCard(
                    title = "Typing haptics",
                    subtitle = "A faint tick while an answer streams in.",
                    checked = typingHaptics,
                    shape = expressiveGroupItemShape(2, 3),
                    onCheckedChange = {
                        typingHaptics = it
                        prefs.setTypingHaptics(it)
                    }
                )
            }

            // ---- Data Card
            SettingsCardSection(title = "Data") {
                SettingsRowCard(
                    title = "Delete all chats",
                    subtitle = "Removes every conversation and attachment from this phone",
                    isDestructive = true,
                    shape = expressiveGroupItemShape(0, 1),
                    onClick = { deleteAllDialogVisible = true }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    // Key Edit Dialog
    if (keyDialogVisible) {
        var keyInput by remember { mutableStateOf(currentKey) }
        AlertDialog(
            onDismissRequest = { keyDialogVisible = false },
            title = { Text("OpenRouter API key", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Paste your API key from openrouter.ai/keys.",
                        fontFamily = Inter,
                        fontSize = 13.sp,
                        color = Espresso700
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BasicTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Espresso100)
                            .padding(12.dp),
                        textStyle = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, color = Espresso950)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = keyInput.trim()
                        app.secure.key = trimmed
                        currentKey = trimmed
                        keyDialogVisible = false
                    }
                ) {
                    Text("Save", color = Espresso900, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { keyDialogVisible = false }) {
                    Text("Cancel", color = Espresso400)
                }
            }
        )
    }

    // Custom Instructions Dialog
    if (instructionsDialogVisible) {
        var tempInstructions by remember { mutableStateOf(instructions) }
        AlertDialog(
            onDismissRequest = { instructionsDialogVisible = false },
            title = { Text("Custom instructions", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Instructions are included with every message. For example: \"Answer concisely and use code examples.\"",
                        fontFamily = Inter,
                        fontSize = 13.sp,
                        color = Espresso700
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BasicTextField(
                        value = tempInstructions,
                        onValueChange = { tempInstructions = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Espresso100)
                            .padding(12.dp),
                        textStyle = TextStyle(fontFamily = Inter, fontSize = 14.sp, color = Espresso950)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        prefs.setInstructions(tempInstructions.trim())
                        instructions = tempInstructions.trim()
                        instructionsDialogVisible = false
                    }
                ) {
                    Text("Save", color = Espresso900, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { instructionsDialogVisible = false }) {
                    Text("Cancel", color = Espresso400)
                }
            }
        )
    }

    // Routing Bias Dialog
    if (selectBiasDialogVisible) {
        val biases = listOf(
            Pair("Speed", RoutePrefs.Bias.SPEED),
            Pair("Balanced", RoutePrefs.Bias.BALANCED),
            Pair("Quality", RoutePrefs.Bias.QUALITY)
        )
        AlertDialog(
            onDismissRequest = { selectBiasDialogVisible = false },
            title = { Text("Prefer", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    biases.forEachIndexed { idx, item ->
                        Card(
                            onClick = {
                                prefs.setBias(item.second)
                                bias = item.second
                                selectBiasDialogVisible = false
                            },
                            shape = expressiveGroupItemShape(idx, biases.size, outerRadius = 16.dp, innerRadius = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (bias == item.second) Espresso100 else SurfaceLowest
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = item.first,
                                fontFamily = PlusJakartaSans,
                                fontSize = 15.sp,
                                fontWeight = if (bias == item.second) FontWeight.Bold else FontWeight.Medium,
                                color = if (bias == item.second) Espresso950 else Espresso700,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Haptic Strength Dialog
    if (selectHapticStrengthDialogVisible) {
        val strengths = listOf(
            Pair("Subtle", 0),
            Pair("Normal", 1),
            Pair("Strong", 2)
        )
        AlertDialog(
            onDismissRequest = { selectHapticStrengthDialogVisible = false },
            title = { Text("Haptic strength", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    strengths.forEachIndexed { idx, item ->
                        Card(
                            onClick = {
                                prefs.setHapticStrength(item.second)
                                hapticStrength = item.second
                                selectHapticStrengthDialogVisible = false
                            },
                            shape = expressiveGroupItemShape(idx, strengths.size, outerRadius = 16.dp, innerRadius = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (hapticStrength == item.second) Espresso100 else SurfaceLowest
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = item.first,
                                fontFamily = PlusJakartaSans,
                                fontSize = 15.sp,
                                fontWeight = if (hapticStrength == item.second) FontWeight.Bold else FontWeight.Medium,
                                color = if (hapticStrength == item.second) Espresso950 else Espresso700,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Theme Selection Dialog
    if (selectThemeDialogVisible) {
        val themes = listOf(
            Pair("System", Prefs.THEME_SYSTEM),
            Pair("Light", Prefs.THEME_LIGHT),
            Pair("Dark", Prefs.THEME_DARK)
        )
        AlertDialog(
            onDismissRequest = { selectThemeDialogVisible = false },
            title = { Text("Theme", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    themes.forEachIndexed { idx, t ->
                        Card(
                            onClick = {
                                prefs.setThemeMode(t.second)
                                themeMode = t.second
                                RelayApp.applyNightMode(t.second)
                                selectThemeDialogVisible = false
                            },
                            shape = expressiveGroupItemShape(idx, themes.size, outerRadius = 16.dp, innerRadius = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (themeMode == t.second) Espresso100 else SurfaceLowest
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = t.first,
                                fontFamily = PlusJakartaSans,
                                fontSize = 15.sp,
                                fontWeight = if (themeMode == t.second) FontWeight.Bold else FontWeight.Medium,
                                color = if (themeMode == t.second) Espresso950 else Espresso700,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }

    // Delete All Dialog
    if (deleteAllDialogVisible) {
        AlertDialog(
            onDismissRequest = { deleteAllDialogVisible = false },
            title = { Text("Delete all chats?", fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This permanently deletes all chats and generated files on this phone.",
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    color = Espresso700
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        Async.io {
                            app.store.deleteAll()
                            FileOps.deleteAllChatFiles(app)
                        }
                        deleteAllDialogVisible = false
                    }
                ) {
                    Text("Delete all", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteAllDialogVisible = false }) {
                    Text("Cancel", color = Espresso400)
                }
            }
        )
    }
}

@Composable
private fun SettingsCardSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.08.em,
            color = Espresso500,
            modifier = Modifier.padding(start = 10.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsRowCard(
    title: String,
    shape: Shape,
    subtitle: String? = null,
    value: String? = null,
    showOpenInNew: Boolean = false,
    isDestructive: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isDestructive) Color(0xFFFEE2E2).copy(alpha = 0.45f) else SurfaceLowest
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = if (isDestructive) Color(0xFFDC2626) else Espresso950
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (isDestructive) Color(0xFFB91C1C).copy(alpha = 0.85f) else Espresso700
                    )
                }
            }

            if (value != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = Espresso100
                ) {
                    Text(
                        text = value,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        color = Espresso700,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (showOpenInNew) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = Espresso400,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchCard(
    title: String,
    shape: Shape,
    subtitle: String? = null,
    checked: Boolean,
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
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = Espresso700
                    )
                }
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

private fun openBrowser(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {}
}
