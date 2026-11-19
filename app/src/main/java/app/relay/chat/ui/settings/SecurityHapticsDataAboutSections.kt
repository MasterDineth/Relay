package app.relay.chat.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

// ----------------------------------------------------------------------
// Section 6: Security
// ----------------------------------------------------------------------

@Composable
fun SecuritySection(
    appLockEnabled: Boolean,
    lockTimeout: LockTimeout,
    biometricUnlockEnabled: Boolean,
    hasMasterPin: Boolean,
    protectApiKeysWithBiometrics: Boolean,
    onToggleAppLock: (Boolean) -> Unit,
    onSelectLockTimeout: (LockTimeout) -> Unit,
    onToggleBiometricUnlock: (Boolean) -> Unit,
    onChangeMasterPin: () -> Unit,
    onToggleProtectApiKeys: (Boolean) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    hardwareKeystoreActive: Boolean = true,
    hardwareKeystoreDescription: String = "Keys & tokens encrypted via Android Keystore StrongBox",
    searchQuery: String = ""
) {
    val showHardwareKeystore = searchQuery.isEmpty() || SettingControlCard.SECURITY_HARDWARE_KEYSTORE.matches(searchQuery)
    val showAppLock = searchQuery.isEmpty() || SettingControlCard.SECURITY_APP_LOCK.matches(searchQuery)
    val showBiometrics = searchQuery.isEmpty() || SettingControlCard.SECURITY_BIOMETRICS.matches(searchQuery)
    val showMasterPin = searchQuery.isEmpty() || SettingControlCard.SECURITY_MASTER_PIN.matches(searchQuery)
    val showProtectKeys = searchQuery.isEmpty() || SettingControlCard.SECURITY_PROTECT_API_KEYS.matches(searchQuery)
    val forceAll = !showHardwareKeystore && !showAppLock && !showBiometrics && !showMasterPin && !showProtectKeys

    val dotColor = if (hardwareKeystoreActive) EmeraldActive else palette.amberDeep
    val pingColor = if (hardwareKeystoreActive) EmeraldPing else palette.amberDeep.copy(alpha = 0.35f)
    val bannerTitle = if (hardwareKeystoreActive) "Device Hardware Keystore Enclave Active" else "Software Keystore Fallback Active"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Security",
            subtitle = "Manage local access protection, authentication methods, and session timeout.",
            palette = palette
        )

        // Hardware Keystore Status Banner (16.dp radius)
        if (showHardwareKeystore || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 16.dp,
                elevation = 1.dp,
                containerColor = palette.surfaceLow,
                contentPadding = 16.dp,
                verticalSpacing = 0.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PulsingDot(
                            color = dotColor,
                            pingColor = pingColor,
                            size = 11.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = bannerTitle,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.onSurface
                            )
                            Text(
                                text = hardwareKeystoreDescription,
                                fontFamily = Inter,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = "Hardware Keystore status",
                        tint = dotColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Enable App Lock Card
        if (showAppLock || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 14.dp
            ) {
                SettingsSwitchRow(
                    title = "Enable App Lock",
                    subtitle = "Secures Relay when switching apps or closing screen",
                    checked = appLockEnabled,
                    onCheckedChange = onToggleAppLock,
                    palette = palette
                )

                SettingsDivider(palette = palette)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Require unlock after",
                        fontFamily = Inter,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant
                    )

                    ExpressiveConnectedButtonGroup(
                        items = LockTimeout.entries.map { timeout ->
                            ConnectedButtonItem(
                                id = timeout.name,
                                label = timeout.label,
                                isSelected = timeout == lockTimeout,
                                onClick = { onSelectLockTimeout(timeout) }
                            )
                        },
                        itemHeight = 38.dp,
                        outerCorner = 19.dp,
                        innerCorner = 6.dp,
                        pressedCorner = 12.dp,
                        fontSize = 12.sp,
                        unselectedContainerColor = palette.surfaceContainer,
                        selectedContainerColor = palette.primaryFill,
                        unselectedContentColor = palette.onSurfaceVariant,
                        selectedContentColor = palette.onPrimaryFill,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Biometric Unlock Card
        if (showBiometrics || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 12.dp
            ) {
                SettingsSwitchRow(
                    title = "Biometric Unlock",
                    subtitle = "Use Android BiometricPrompt for seamless authentication without entering PIN",
                    checked = biometricUnlockEnabled,
                    onCheckedChange = onToggleBiometricUnlock,
                    palette = palette
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = palette.amberDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Supports fingerprint sensors, Class 3 biometric face unlock, and hardware keys",
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = palette.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Fallback & PIN Card
        if (showMasterPin || showProtectKeys || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 14.dp
            ) {
                if (showMasterPin || forceAll) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onChangeMasterPin
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pin,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Change 6-digit Master PIN",
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = palette.onSurface
                                )
                                Text(
                                    text = if (hasMasterPin) {
                                        "Master PIN configured \u2022 Fallback when biometrics are unavailable"
                                    } else {
                                        "Fallback when biometrics are unavailable"
                                    },
                                    fontFamily = Inter,
                                    fontSize = 12.sp,
                                    color = palette.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if ((showMasterPin || forceAll) && (showProtectKeys || forceAll)) {
                    SettingsDivider(palette = palette)
                }

                if (showProtectKeys || forceAll) {
                    SettingsSwitchRow(
                        title = "Protect API Keys with Biometrics",
                        subtitle = "Require authentication to reveal or copy full provider secrets",
                        checked = protectApiKeysWithBiometrics,
                        onCheckedChange = onToggleProtectApiKeys,
                        palette = palette
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Section 7: Haptics & Feedback
// ----------------------------------------------------------------------

@Composable
fun HapticsFeedbackSection(
    hapticFeedbackEnabled: Boolean,
    hapticStrength: Int,
    typingHapticsEnabled: Boolean,
    onToggleHapticFeedback: (Boolean) -> Unit,
    onSelectHapticStrength: (Int) -> Unit,
    onToggleTypingHaptics: (Boolean) -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    val showStrength = searchQuery.isEmpty() || SettingControlCard.HAPTICS_TOGGLE_STRENGTH.matches(searchQuery)
    val showTyping = searchQuery.isEmpty() || SettingControlCard.HAPTICS_TYPING.matches(searchQuery)
    val forceAll = !showStrength && !showTyping

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Haptics & Feedback",
            subtitle = "Tactile motor response and audio ticks.",
            palette = palette
        )

        if (showStrength || showTyping || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 16.dp
            ) {
                if (showStrength || forceAll) {
                    SettingsSwitchRow(
                        title = "Haptic feedback",
                        subtitle = "Crisp taps for sends, choices and results",
                        checked = hapticFeedbackEnabled,
                        onCheckedChange = onToggleHapticFeedback,
                        palette = palette
                    )

                    SettingsDivider(palette = palette)

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Strength",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = palette.onSurface
                        )

                        ExpressiveConnectedButtonGroup(
                            items = listOf(
                                ConnectedButtonItem(
                                    id = "0",
                                    label = "Light",
                                    isSelected = hapticStrength == 0,
                                    onClick = { onSelectHapticStrength(0) }
                                ),
                                ConnectedButtonItem(
                                    id = "1",
                                    label = "Normal",
                                    isSelected = hapticStrength == 1,
                                    onClick = { onSelectHapticStrength(1) }
                                ),
                                ConnectedButtonItem(
                                    id = "2",
                                    label = "Firm",
                                    isSelected = hapticStrength == 2,
                                    onClick = { onSelectHapticStrength(2) }
                                )
                            ),
                            showCheckOnSelected = true,
                            itemHeight = 42.dp,
                            outerCorner = 21.dp,
                            innerCorner = 6.dp,
                            pressedCorner = 12.dp,
                            unselectedContainerColor = palette.surfaceContainer,
                            selectedContainerColor = palette.primaryFill,
                            unselectedContentColor = palette.onSurfaceVariant,
                            selectedContentColor = palette.onPrimaryFill,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if ((showStrength || forceAll) && (showTyping || forceAll)) {
                    SettingsDivider(palette = palette)
                }

                if (showTyping || forceAll) {
                    SettingsSwitchRow(
                        title = "Typing haptics",
                        subtitle = "A faint tick while an answer streams in",
                        checked = typingHapticsEnabled,
                        onCheckedChange = onToggleTypingHaptics,
                        palette = palette
                    )
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Section 8: Data & Privacy
// ----------------------------------------------------------------------

@Composable
fun DataPrivacySection(
    conversationCount: Int,
    storageSizeLabel: String,
    onExportAllChats: () -> Unit,
    onPruneCache: () -> Unit,
    onRequestDeleteAllChats: () -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    val showExport = searchQuery.isEmpty() || SettingControlCard.DATA_EXPORT_CHATS.matches(searchQuery)
    val showStorage = searchQuery.isEmpty() || SettingControlCard.DATA_DATABASE_STORAGE.matches(searchQuery)
    val showDelete = searchQuery.isEmpty() || SettingControlCard.DATA_DELETE_ALL.matches(searchQuery)
    val forceAll = !showExport && !showStorage && !showDelete

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Data & Privacy",
            subtitle = "Control local conversation logs and data sovereignty.",
            palette = palette
        )

        if (showExport || showStorage || showDelete || forceAll) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 16.dp
            ) {
                // Export all chats
                if (showExport || forceAll) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Export all chats",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.onSurface
                            )
                            Text(
                                text = "One Markdown file you can keep or share",
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                color = palette.onSurfaceVariant
                            )
                        }

                        Surface(
                            onClick = onExportAllChats,
                            shape = CircleShape,
                            color = palette.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Export",
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.primaryText
                                )
                            }
                        }
                    }
                }

                if ((showExport || forceAll) && (showStorage || showDelete || forceAll)) {
                    SettingsDivider(palette = palette)
                }

                // Device database storage
                if (showStorage || forceAll) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Device database storage",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.onSurface
                            )
                            Text(
                                text = "$conversationCount conversations \u2022 $storageSizeLabel",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant
                            )
                        }

                        Surface(
                            onClick = onPruneCache,
                            shape = CircleShape,
                            color = palette.surfaceContainer
                        ) {
                            Text(
                                text = "Prune Cache",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = palette.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                if ((showStorage || forceAll) && (showDelete || forceAll)) {
                    SettingsDivider(palette = palette)
                }

                // Delete all chats (Destructive)
                if (showDelete || forceAll) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Delete all chats",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.error
                            )
                            Text(
                                text = "Removes every conversation and attachment from this device",
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                color = palette.onSurfaceVariant
                            )
                        }

                        Surface(
                            onClick = onRequestDeleteAllChats,
                            shape = CircleShape,
                            color = palette.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = palette.onErrorContainer,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Delete all",
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------
// Section 9: About Relay
// ----------------------------------------------------------------------

@Composable
fun AboutRelaySection(
    versionName: String,
    palette: SettingsPalette,
    modifier: Modifier = Modifier,
    searchQuery: String = ""
) {
    val showInfo = searchQuery.isEmpty() || SettingControlCard.ABOUT_RELAY_INFO.matches(searchQuery)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "About Relay",
            subtitle = "Zero-middleman architecture built on Material 3 Expressive.",
            palette = palette
        )

        if (showInfo) {
            SettingsSurfaceCard(
                palette = palette,
                cornerRadius = 28.dp,
                elevation = 2.dp,
                contentPadding = 20.dp,
                verticalSpacing = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .warmShadow(
                            elevation = 3.dp,
                            shape = RoundedCornerShape(16.dp),
                            ambientColor = PrimaryEspresso.copy(alpha = 0.16f),
                            spotColor = PrimaryEspresso.copy(alpha = 0.24f)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(PrimaryEspresso),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Token,
                        contentDescription = "Relay emblem",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Relay",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = palette.onSurface
                    )
                    Text(
                        text = "Version $versionName (Production Release)",
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant
                    )
                }
            }

            // Direct openrouter.ai privacy callout box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceContainer)
                    .padding(16.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("Talks straight to ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.primaryText)) {
                            append("openrouter.ai")
                        }
                        append(". There is no middle server; chats stay on this phone.")
                    },
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = palette.onSurfaceVariant
                )
            }

            // 2 Metadata Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AboutMetaTile(
                    label = "Licensing",
                    value = "MIT Open Source",
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                AboutMetaTile(
                    label = "UI System",
                    value = "M3 Expressive",
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
}

@Composable
private fun AboutMetaTile(
    label: String,
    value: String,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontFamily = Inter,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = palette.onSurface
            )
        }
    }
}
