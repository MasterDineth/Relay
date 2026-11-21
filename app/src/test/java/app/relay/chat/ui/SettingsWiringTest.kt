package app.relay.chat.ui

import app.relay.chat.BuildConfig
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.data.SecureStore
import app.relay.chat.data.UsageLog
import app.relay.chat.ui.settings.AccentOption
import app.relay.chat.ui.settings.DirectProvider
import app.relay.chat.ui.settings.LockTimeout
import app.relay.chat.ui.settings.ModelUsageRow
import app.relay.chat.ui.settings.SettingControlCard
import app.relay.chat.ui.settings.SettingsCategory
import app.relay.chat.ui.settings.SettingsUiState
import app.relay.chat.ui.settings.UsageMetrics
import app.relay.chat.ui.settings.UsageTimeframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsWiringTest {

    @Test
    fun testSecureStoreMasking() {
        assertEquals("Not configured", SecureStore.mask(null))
        assertEquals("Not configured", SecureStore.mask(""))
        assertEquals("Not configured", SecureStore.mask("   "))
        assertEquals("••••••••", SecureStore.mask("short-key"))
        
        val testKey = "sk-or-v1-abcdef1234567890wxyz"
        val masked = SecureStore.mask(testKey)
        assertTrue("Masked key should start with prefix", masked.startsWith("sk-or-v1-"))
        assertTrue("Masked key should end with suffix", masked.endsWith("wxyz"))
        assertEquals("sk-or-v1-••••••••wxyz", masked)
    }

    @Test
    fun testAccentsMapping() {
        assertEquals(6, Accents.ALL.size)
        assertTrue(Accents.ALL.contains(Accents.ESPRESSO))
        assertTrue(Accents.ALL.contains(Accents.TERRACOTTA))
        assertTrue(Accents.ALL.contains(Accents.CARAMEL))
        assertTrue(Accents.ALL.contains(Accents.COCOA))
        assertTrue(Accents.ALL.contains(Accents.OLIVE))
        assertTrue(Accents.ALL.contains(Accents.INK))

        assertEquals("Espresso", Accents.label("espresso"))
        assertEquals("Terracotta", Accents.label("terracotta"))
        assertEquals("Caramel", Accents.label("caramel"))
        assertEquals("Cocoa", Accents.label("cocoa"))
        assertEquals("Olive", Accents.label("olive"))
        assertEquals("Ink", Accents.label("ink"))

        // Verify AccentOption mapping matches Accents.java constants
        assertEquals(AccentOption.ESPRESSO, AccentOption.fromId("espresso"))
        assertEquals(AccentOption.TERRACOTTA, AccentOption.fromId("terracotta"))
        assertEquals(AccentOption.CARAMEL, AccentOption.fromId("caramel"))
        assertEquals(AccentOption.COCOA, AccentOption.fromId("cocoa"))
        assertEquals(AccentOption.OLIVE, AccentOption.fromId("olive"))
        assertEquals(AccentOption.INK, AccentOption.fromId("ink"))
        assertEquals(AccentOption.ESPRESSO, AccentOption.fromId("unknown"))
    }

    @Test
    fun testSettingsCategoryAndVersionBinding() {
        val aboutCategory = SettingsCategory.ABOUT_RELAY
        assertTrue(aboutCategory.subtitle.contains(BuildConfig.VERSION_NAME))
        assertTrue(aboutCategory.subtitle.startsWith("v${BuildConfig.VERSION_NAME}"))

        val state = SettingsUiState()
        assertEquals(BuildConfig.VERSION_NAME, state.versionName)
    }

    @Test
    fun testRoutePrefsOptimizationValues() {
        assertEquals("SPEED", RoutePrefs.Bias.SPEED.name)
        assertEquals("BALANCED", RoutePrefs.Bias.BALANCED.name)
        assertEquals("QUALITY", RoutePrefs.Bias.QUALITY.name)
    }

    @Test
    fun testSearchPreferenceIndexMatchesRequiredKeywords() {
        val keywords = listOf(
            "api" to SettingsCategory.API_KEYS,
            "openrouter" to SettingsCategory.API_KEYS,
            "anthropic" to SettingsCategory.API_KEYS,
            "token" to SettingsCategory.USAGE_STATS,
            "cost" to SettingsCategory.USAGE_STATS,
            "csv" to SettingsCategory.USAGE_STATS,
            "step up" to SettingsCategory.ROUTING_MODELS,
            "paid" to SettingsCategory.ROUTING_MODELS,
            "instructions" to SettingsCategory.CHAT_REASONING,
            "reasoning" to SettingsCategory.CHAT_REASONING,
            "theme" to SettingsCategory.APPEARANCE_THEME,
            "dark" to SettingsCategory.APPEARANCE_THEME,
            "accent" to SettingsCategory.APPEARANCE_THEME,
            "biometric" to SettingsCategory.SECURITY,
            "pin" to SettingsCategory.SECURITY,
            "lock" to SettingsCategory.SECURITY,
            "haptic" to SettingsCategory.HAPTICS_FEEDBACK,
            "export" to SettingsCategory.DATA_PRIVACY,
            "cache" to SettingsCategory.DATA_PRIVACY,
            "delete" to SettingsCategory.DATA_PRIVACY
        )

        for ((keyword, expectedCategory) in keywords) {
            assertTrue(
                "Keyword '$keyword' should match expected category $expectedCategory",
                expectedCategory.matches(keyword)
            )
        }

        // Empty query matches all categories
        for (category in SettingsCategory.entries) {
            assertTrue("Empty query should match category $category", category.matches(""))
            assertTrue("Blank query should match category $category", category.matches("   "))
        }
    }

    @Test
    fun testSettingControlCardSearchMatches() {
        assertTrue(SettingControlCard.USAGE_SUMMARY.matches("cost"))
        assertTrue(SettingControlCard.USAGE_SUMMARY.matches("requests"))
        assertTrue(SettingControlCard.USAGE_TOKEN_BREAKDOWN.matches("reasoning"))
        assertTrue(SettingControlCard.USAGE_TOP_MODELS.matches("csv"))

        assertTrue(SettingControlCard.API_OPENROUTER_KEY.matches("openrouter"))
        assertTrue(SettingControlCard.API_DIRECT_PROVIDERS.matches("anthropic"))
        assertTrue(SettingControlCard.API_DIRECT_PROVIDERS.matches("openai"))

        assertTrue(SettingControlCard.ROUTING_STEP_UP.matches("step up"))
        assertTrue(SettingControlCard.ROUTING_ALLOW_PAID.matches("paid"))

        assertTrue(SettingControlCard.CHAT_INSTRUCTIONS.matches("instructions"))
        assertTrue(SettingControlCard.CHAT_REASONING_TRACE.matches("reasoning"))

        assertTrue(SettingControlCard.THEME_MODE.matches("dark"))
        assertTrue(SettingControlCard.THEME_ACCENT.matches("accent"))

        assertTrue(SettingControlCard.SECURITY_APP_LOCK.matches("lock"))
        assertTrue(SettingControlCard.SECURITY_BIOMETRICS.matches("biometric"))
        assertTrue(SettingControlCard.SECURITY_MASTER_PIN.matches("pin"))

        assertTrue(SettingControlCard.HAPTICS_TOGGLE_STRENGTH.matches("haptic"))
        assertTrue(SettingControlCard.DATA_DATABASE_STORAGE.matches("cache"))
        assertTrue(SettingControlCard.DATA_EXPORT_CHATS.matches("export"))
        assertTrue(SettingControlCard.DATA_DELETE_ALL.matches("delete"))
    }

    @Test
    fun testUsageLogCreationAndMetrics() {
        val log = UsageLog(
            1731970000000L,
            "anthropic/claude-3.5-sonnet",
            "Claude 3.5 Sonnet",
            false,
            1200,
            450,
            250,
            0.0095
        )

        assertEquals(1731970000000L, log.timestamp)
        assertEquals("anthropic/claude-3.5-sonnet", log.modelId)
        assertEquals("Claude 3.5 Sonnet", log.modelName)
        assertFalse(log.isFreeTier)
        assertEquals(1200, log.inputTokens)
        assertEquals(450, log.outputTokens)
        assertEquals(250, log.reasoningTokens)
        assertEquals(0.0095, log.estimatedCostUsd, 0.00001)

        val row = ModelUsageRow(
            modelId = log.modelId,
            displayName = log.modelName,
            badgeLabel = "PAID",
            requests = 1,
            totalTokens = (log.inputTokens + log.outputTokens).toLong(),
            reasoningTokens = log.reasoningTokens.toLong(),
            estimatedCost = log.estimatedCostUsd,
            isFree = false,
            isReasoning = true
        )
        assertEquals("Claude 3.5 Sonnet", row.displayName)
        assertTrue(row.isReasoning)
        assertEquals(1650L, row.totalTokens)
    }

    @Test
    fun testProfileStateInitialsAndSubtitle() {
        val state1 = SettingsUiState(
            userName = "Alice Bob",
            userInitials = "AB",
            userEmail = "alice@example.com",
            userSubtitle = "alice@example.com",
            openRouterKeyMasked = "sk-or-v1-••••••••1234"
        )
        assertEquals("AB", state1.userInitials)
        assertEquals("alice@example.com", state1.userSubtitle)
        assertEquals("Alice Bob", state1.userName)

        val state2 = SettingsUiState(
            userName = "Relay",
            userInitials = "RE",
            userEmail = "",
            userSubtitle = "sk-or-v1-••••••••1234",
            openRouterKeyMasked = "sk-or-v1-••••••••1234"
        )
        assertEquals("RE", state2.userInitials)
        assertEquals("sk-or-v1-••••••••1234", state2.userSubtitle)

        val defaultState = SettingsUiState()
        assertEquals("Relay User", defaultState.userName)
        assertEquals("RU", defaultState.userInitials)
        assertTrue(defaultState.userSubtitle.contains("Direct client"))
    }

    @Test
    fun testLockTimeoutModes() {
        assertEquals("IMMEDIATELY", LockTimeout.IMMEDIATELY.name)
        assertEquals("Immediately", LockTimeout.IMMEDIATELY.label)
        assertEquals("ONE_MIN", LockTimeout.ONE_MIN.name)
        assertEquals("1 min", LockTimeout.ONE_MIN.label)
        assertEquals("FIVE_MINS", LockTimeout.FIVE_MINS.name)
        assertEquals("5 mins", LockTimeout.FIVE_MINS.label)
        assertEquals("FIFTEEN_MINS", LockTimeout.FIFTEEN_MINS.name)
        assertEquals("15 mins", LockTimeout.FIFTEEN_MINS.label)

        assertEquals(LockTimeout.IMMEDIATELY, LockTimeout.fromPref("immediate"))
        assertEquals(LockTimeout.ONE_MIN, LockTimeout.fromPref("1m"))
        assertEquals(LockTimeout.FIVE_MINS, LockTimeout.fromPref("5m"))
        assertEquals(LockTimeout.FIFTEEN_MINS, LockTimeout.fromPref("15m"))
        assertEquals(LockTimeout.IMMEDIATELY, LockTimeout.fromPref("invalid"))
    }

    @Test
    fun testSecureStoreSaltedSha256PinHashing() {
        val salt = "0123456789abcdef0123456789abcdef"
        val hash1 = SecureStore.computePinHash(salt, "123456")
        val hash2 = SecureStore.computePinHash(salt, "123456")
        val hashWrong = SecureStore.computePinHash(salt, "654321")

        assertEquals("Hash must be deterministic for the same salt and PIN", hash1, hash2)
        assertNotEquals("Hash must differ for a different PIN", hash1, hashWrong)
        assertEquals(64, hash1.length) // SHA-256 produces 64 hex characters
    }

    @Test
    fun testDirectProvidersConfig() {
        assertEquals("Anthropic Direct", DirectProvider.ANTHROPIC.displayName)
        assertEquals("sk-ant-...", DirectProvider.ANTHROPIC.keyHint)
        assertEquals("OpenAI Direct", DirectProvider.OPENAI.displayName)
        assertEquals("sk-proj-...", DirectProvider.OPENAI.keyHint)
    }

    @Test
    fun testRoutingAndModelPreferencesSyncValues() {
        // Ensure RoutePrefs.Bias enum values map accurately between Chat and Settings
        val speed = RoutePrefs.Bias.SPEED
        val balanced = RoutePrefs.Bias.BALANCED
        val quality = RoutePrefs.Bias.QUALITY

        assertEquals("SPEED", speed.name)
        assertEquals("BALANCED", balanced.name)
        assertEquals("QUALITY", quality.name)

        assertEquals(RoutePrefs.Bias.SPEED, RoutePrefs.Bias.valueOf("SPEED"))
        assertEquals(RoutePrefs.Bias.BALANCED, RoutePrefs.Bias.valueOf("BALANCED"))
        assertEquals(RoutePrefs.Bias.QUALITY, RoutePrefs.Bias.valueOf("QUALITY"))

        // Verify ModelSheetUiState and SettingsUiState represent matching default routing state
        val modelState = ModelSheetUiState(
            bias = RoutePrefs.Bias.BALANCED,
            stepUpWhenNeeded = true,
            allowPaidModels = false
        )
        val settingsState = SettingsUiState(
            routingBias = RoutePrefs.Bias.BALANCED,
            stepUpWhenNeeded = true,
            allowPaidModels = false
        )

        assertEquals(modelState.bias, settingsState.routingBias)
        assertEquals(modelState.stepUpWhenNeeded, settingsState.stepUpWhenNeeded)
        assertEquals(modelState.allowPaidModels, settingsState.allowPaidModels)
    }
}
