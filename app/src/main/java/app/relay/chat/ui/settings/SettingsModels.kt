package app.relay.chat.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import app.relay.chat.BuildConfig
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.data.Prefs
import app.relay.chat.ui.Accents

enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val keywords: List<String>
) {
    USAGE_STATS(
        title = "Usage & Stats",
        subtitle = "Requests, tokens, compute costs",
        icon = Icons.Rounded.QueryStats,
        keywords = listOf("usage", "stats", "requests", "tokens", "cost", "spend", "csv", "export", "models", "reasoning")
    ),
    API_KEYS(
        title = "API Keys",
        subtitle = "Provider keys, credentials, relay",
        icon = Icons.Rounded.Key,
        keywords = listOf("api", "key", "openrouter", "anthropic", "openai", "quota", "credentials", "encrypted", "dashboard")
    ),
    ROUTING_MODELS(
        title = "Routing & Models",
        subtitle = "Speed vs quality, step-up routing",
        icon = Icons.AutoMirrored.Rounded.AltRoute,
        keywords = listOf("routing", "models", "speed", "balanced", "quality", "step up", "paid", "catalog", "hidden", "unhide")
    ),
    CHAT_REASONING(
        title = "Chat & Reasoning",
        subtitle = "Thought trace, file know-how",
        icon = Icons.Rounded.Psychology,
        keywords = listOf("chat", "reasoning", "instructions", "custom", "thought", "file", "word", "pdf", "slides", "sheets")
    ),
    APPEARANCE_THEME(
        title = "Appearance & Theme",
        subtitle = "Espresso palette, dark mode",
        icon = Icons.Rounded.Palette,
        keywords = listOf("appearance", "theme", "light", "dark", "system", "accent", "color", "espresso", "terracotta")
    ),
    SECURITY(
        title = "Security",
        subtitle = "App lock, biometrics, PIN fallback",
        icon = Icons.Rounded.Lock,
        keywords = listOf("security", "lock", "biometric", "fingerprint", "pin", "keystore", "strongbox", "timeout")
    ),
    HAPTICS_FEEDBACK(
        title = "Haptics & Feedback",
        subtitle = "Tactile clicks, strength level",
        icon = Icons.Rounded.Vibration,
        keywords = listOf("haptics", "feedback", "vibration", "strength", "typing", "light", "normal", "firm")
    ),
    DATA_PRIVACY(
        title = "Data & Privacy",
        subtitle = "Export chats, purge local storage",
        icon = Icons.Rounded.Shield,
        keywords = listOf("data", "privacy", "export", "markdown", "database", "storage", "cache", "prune", "delete")
    ),
    ABOUT_RELAY(
        title = "About Relay",
        subtitle = "v${BuildConfig.VERSION_NAME} \u2022 Direct device client",
        icon = Icons.Rounded.Info,
        keywords = listOf("about", "relay", "version", "mit", "license", "openrouter", "expressive")
    );

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return title.lowercase().contains(q) ||
            subtitle.lowercase().contains(q) ||
            keywords.any { it.contains(q) } ||
            SettingControlCard.entries.filter { it.category == this }.any { it.matches(q) }
    }
}

enum class SettingControlCard(
    val category: SettingsCategory,
    val title: String,
    val keywords: List<String>
) {
    USAGE_SUMMARY(
        SettingsCategory.USAGE_STATS,
        "Usage Summary",
        listOf("requests", "tokens", "cost", "spend", "usage", "stats", "today", "free", "historical")
    ),
    USAGE_TOKEN_BREAKDOWN(
        SettingsCategory.USAGE_STATS,
        "Token Breakdown",
        listOf("tokens", "input", "output", "reasoning", "thoughts", "breakdown", "distribution")
    ),
    USAGE_TOP_MODELS(
        SettingsCategory.USAGE_STATS,
        "Top Models & CSV Export",
        listOf("top models", "models", "usage", "csv", "export", "30 days", "all time", "logs", "spend", "cost")
    ),
    API_OPENROUTER_KEY(
        SettingsCategory.API_KEYS,
        "OpenRouter API Key",
        listOf("api", "key", "openrouter", "credentials", "token", "primary", "copy", "change")
    ),
    API_DIRECT_PROVIDERS(
        SettingsCategory.API_KEYS,
        "Direct Provider Credentials",
        listOf("api", "key", "anthropic", "openai", "direct", "claude", "gpt", "provider", "credentials", "remove", "change")
    ),
    API_DAILY_QUOTA(
        SettingsCategory.API_KEYS,
        "Daily Quota",
        listOf("quota", "free", "limit", "queries", "requests", "rate limit")
    ),
    API_DASHBOARD_LINK(
        SettingsCategory.API_KEYS,
        "OpenRouter Dashboard",
        listOf("dashboard", "openrouter", "credits", "account", "web")
    ),
    ROUTING_BIAS(
        SettingsCategory.ROUTING_MODELS,
        "Routing Bias",
        listOf("routing", "bias", "speed", "balanced", "quality", "models")
    ),
    ROUTING_STEP_UP(
        SettingsCategory.ROUTING_MODELS,
        "Step-Up Routing",
        listOf("step up", "escalation", "smart", "reasoning", "models")
    ),
    ROUTING_ALLOW_PAID(
        SettingsCategory.ROUTING_MODELS,
        "Allow Paid Models",
        listOf("paid", "free", "pricing", "cost", "models")
    ),
    ROUTING_CATALOG(
        SettingsCategory.ROUTING_MODELS,
        "Model Catalog & Unhide",
        listOf("catalog", "refresh", "models", "hidden", "unhide", "sync")
    ),
    CHAT_INSTRUCTIONS(
        SettingsCategory.CHAT_REASONING,
        "Custom Instructions",
        listOf("instructions", "custom", "system prompt", "persona", "rules", "chat")
    ),
    CHAT_REASONING_TRACE(
        SettingsCategory.CHAT_REASONING,
        "Show Reasoning Trace",
        listOf("reasoning", "trace", "thought", "thinking", "deep", "chain of thought")
    ),
    CHAT_FILE_REQUESTS(
        SettingsCategory.CHAT_REASONING,
        "Detect File Requests",
        listOf("file", "detection", "word", "pdf", "slides", "sheets", "documents", "docx", "pptx", "xlsx")
    ),
    THEME_MODE(
        SettingsCategory.APPEARANCE_THEME,
        "Theme Mode",
        listOf("theme", "mode", "light", "dark", "system", "appearance", "espresso")
    ),
    THEME_ACCENT(
        SettingsCategory.APPEARANCE_THEME,
        "Accent Palette",
        listOf("accent", "palette", "color", "espresso", "terracotta", "caramel", "cocoa", "olive", "ink")
    ),
    SECURITY_HARDWARE_KEYSTORE(
        SettingsCategory.SECURITY,
        "Hardware Keystore Enclave",
        listOf("keystore", "strongbox", "hardware", "enclave", "encryption", "security", "chip")
    ),
    SECURITY_APP_LOCK(
        SettingsCategory.SECURITY,
        "Enable App Lock & Timeout",
        listOf("lock", "app lock", "timeout", "immediate", "1m", "5m", "15m", "security")
    ),
    SECURITY_BIOMETRICS(
        SettingsCategory.SECURITY,
        "Biometric Unlock",
        listOf("biometric", "fingerprint", "face", "prompt", "sensor", "security")
    ),
    SECURITY_MASTER_PIN(
        SettingsCategory.SECURITY,
        "6-Digit Master PIN",
        listOf("pin", "master pin", "digits", "passcode", "fallback", "security")
    ),
    SECURITY_PROTECT_API_KEYS(
        SettingsCategory.SECURITY,
        "Protect API Keys with Biometrics",
        listOf("protect", "api keys", "biometric", "reveal", "copy", "security")
    ),
    HAPTICS_TOGGLE_STRENGTH(
        SettingsCategory.HAPTICS_FEEDBACK,
        "Haptic Feedback & Strength",
        listOf("haptic", "feedback", "vibration", "strength", "light", "normal", "firm", "tactile")
    ),
    HAPTICS_TYPING(
        SettingsCategory.HAPTICS_FEEDBACK,
        "Typing Haptics",
        listOf("typing", "haptics", "tick", "streaming", "vibration")
    ),
    DATA_EXPORT_CHATS(
        SettingsCategory.DATA_PRIVACY,
        "Export All Chats",
        listOf("export", "markdown", "chats", "conversations", "backup", "data")
    ),
    DATA_DATABASE_STORAGE(
        SettingsCategory.DATA_PRIVACY,
        "Database Storage & Prune Cache",
        listOf("storage", "database", "sqlite", "cache", "prune", "clear", "vacuum", "free space")
    ),
    DATA_DELETE_ALL(
        SettingsCategory.DATA_PRIVACY,
        "Delete All Chats",
        listOf("delete", "purge", "clear all", "remove", "destructive", "reset")
    ),
    ABOUT_RELAY_INFO(
        SettingsCategory.ABOUT_RELAY,
        "Relay Information & License",
        listOf("about", "version", "mit", "license", "open source", "zero intermediary", "specs")
    );

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return title.lowercase().contains(q) || keywords.any { it.contains(q) }
    }
}

enum class UsageTimeframe(val label: String) {
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Time")
}

enum class LockTimeout(val prefKey: String, val label: String) {
    IMMEDIATELY("immediate", "Immediately"),
    ONE_MIN("1m", "1 min"),
    FIVE_MINS("5m", "5 mins"),
    FIFTEEN_MINS("15m", "15 mins");

    companion object {
        fun fromPref(value: String?): LockTimeout =
            entries.firstOrNull { it.prefKey == value } ?: IMMEDIATELY
    }
}

enum class AccentOption(val id: String, val label: String, val color: Color) {
    ESPRESSO(Accents.ESPRESSO, "Espresso", Color(0xFF3E2723)),
    TERRACOTTA(Accents.TERRACOTTA, "Terracotta", Color(0xFF8C3A27)),
    CARAMEL(Accents.CARAMEL, "Caramel", Color(0xFFB45309)),
    COCOA(Accents.COCOA, "Cocoa", Color(0xFF5D4037)),
    OLIVE(Accents.OLIVE, "Olive", Color(0xFF4E5D37)),
    INK(Accents.INK, "Ink", Color(0xFF1C1B1F));

    companion object {
        fun fromId(id: String?): AccentOption =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ESPRESSO
    }
}

enum class DirectProvider(val keyPref: String, val displayName: String, val badgeLetter: String, val keyHint: String) {
    ANTHROPIC("direct_key_anthropic", "Anthropic Direct", "A", "sk-ant-..."),
    OPENAI("direct_key_openai", "OpenAI Direct", "O", "sk-proj-...")
}

@Immutable
data class ModelUsageRow(
    val modelId: String,
    val displayName: String,
    val badgeLabel: String,
    val requests: Int,
    val totalTokens: Long,
    val reasoningTokens: Long,
    val estimatedCost: Double,
    val isFree: Boolean,
    val isReasoning: Boolean
)

@Immutable
data class UsageMetrics(
    val totalRequests: Int = 0,
    val freeToday: Int = 0,
    val historicalRequests: Int = 0,
    val totalTokens: Long = 0L,
    val inputTokens: Long = 0L,
    val outputTokens: Long = 0L,
    val reasoningTokens: Long = 0L,
    val estimatedCost: Double = 0.0,
    val freeTierSavings: Double = 0.0,
    val topModels: List<ModelUsageRow> = emptyList()
)

@Immutable
data class SettingsUiState(
    val userName: String = "Relay User",
    val userInitials: String = "RU",
    val userSubtitle: String = "openrouter.ai \u2022 Direct client",
    val userEmail: String = "",
    val requestsToday: Int = 0,
    val dailyFreeLimit: Int = 20,
    val usageTimeframe: UsageTimeframe = UsageTimeframe.LAST_30_DAYS,
    val usage30Days: UsageMetrics = UsageMetrics(),
    val usageAllTime: UsageMetrics = UsageMetrics(),
    val openRouterKeyRaw: String = "",
    val openRouterKeyMasked: String = "Not configured",
    val isKeyConnected: Boolean = false,
    val keyBadgeText: String = "PRO",
    val anthropicKeyRaw: String = "",
    val anthropicKeyMasked: String? = null,
    val openAiKeyRaw: String = "",
    val openAiKeyMasked: String? = null,
    val routingBias: RoutePrefs.Bias = RoutePrefs.Bias.BALANCED,
    val stepUpWhenNeeded: Boolean = true,
    val allowPaidModels: Boolean = false,
    val modelCatalogCount: Int = 0,
    val modelCatalogUpdatedText: String = "Not synced yet",
    val isRefreshingModels: Boolean = false,
    val hiddenModelCount: Int = 0,
    val customInstructions: String = "",
    val showReasoning: Boolean = true,
    val detectFileRequests: Boolean = true,
    val themeMode: String = Prefs.THEME_SYSTEM,
    val accentOption: AccentOption = AccentOption.ESPRESSO,
    val appLockEnabled: Boolean = false,
    val lockTimeout: LockTimeout = LockTimeout.IMMEDIATELY,
    val biometricUnlockEnabled: Boolean = true,
    val hasMasterPin: Boolean = false,
    val protectApiKeysWithBiometrics: Boolean = true,
    val hardwareKeystoreActive: Boolean = true,
    val hardwareKeystoreDescription: String = "Keys & tokens encrypted via Android Keystore StrongBox",
    val hapticFeedbackEnabled: Boolean = true,
    val hapticStrength: Int = 1,
    val typingHapticsEnabled: Boolean = false,
    val conversationCount: Int = 0,
    val storageSizeLabel: String = "0 KB local storage",
    val databaseSizeBytes: Long = 0L,
    val cacheSizeBytes: Long = 0L,
    val filesSizeBytes: Long = 0L,
    val totalStorageBytes: Long = 0L,
    val versionName: String = BuildConfig.VERSION_NAME
) {
    val activeUsage: UsageMetrics
        get() = if (usageTimeframe == UsageTimeframe.LAST_30_DAYS) usage30Days else usageAllTime
}
