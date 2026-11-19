package app.relay.chat.ui

import app.relay.chat.BuildConfig
import app.relay.chat.core.model.RoutePrefs
import app.relay.chat.data.SecureStore
import app.relay.chat.ui.settings.AccentOption
import app.relay.chat.ui.settings.SettingsCategory
import app.relay.chat.ui.settings.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
