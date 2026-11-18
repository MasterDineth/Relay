package app.relay.chat.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
    modifier: Modifier = Modifier
) {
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
                        color = EmeraldActive,
                        pingColor = EmeraldPing,
                        size = 11.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Device Hardware Keystore Enclave Active",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = palette.onSurface
                        )
                        Text(
                            text = "Keys & tokens encrypted via Android Keystore StrongBox",
                            fontFamily = Inter,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "Hardware Keystore active",
                    tint = EmeraldActive,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Enable App Lock Card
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

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val fourAcross = maxWidth >= 340.dp
                    if (fourAcross) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceContainer)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LockTimeout.entries.forEach { timeout ->
                                LockTimeoutPill(
                                    label = timeout.label,
                                    selected = timeout == lockTimeout,
                                    onClick = { onSelectLockTimeout(timeout) },
                                    palette = palette,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceContainer)
                                .padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LockTimeoutPill(
                                    label = LockTimeout.IMMEDIATELY.label,
                                    selected = lockTimeout == LockTimeout.IMMEDIATELY,
                                    onClick = { onSelectLockTimeout(LockTimeout.IMMEDIATELY) },
                                    palette = palette,
                                    modifier = Modifier.weight(1f)
                                )
                                LockTimeoutPill(
                                    label = LockTimeout.ONE_MIN.label,
                                    selected = lockTimeout == LockTimeout.ONE_MIN,
                                    onClick = { onSelectLockTimeout(LockTimeout.ONE_MIN) },
                                    palette = palette,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                LockTimeoutPill(
                                    label = LockTimeout.FIVE_MINS.label,
                                    selected = lockTimeout == LockTimeout.FIVE_MINS,
                                    onClick = { onSelectLockTimeout(LockTimeout.FIVE_MINS) },
                                    palette = palette,
                                    modifier = Modifier.weight(1f)
                                )
                                LockTimeoutPill(
                                    label = LockTimeout.FIFTEEN_MINS.label,
                                    selected = lockTimeout == LockTimeout.FIFTEEN_MINS,
                                    onClick = { onSelectLockTimeout(LockTimeout.FIFTEEN_MINS) },
                                    palette = palette,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Biometric Unlock Card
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

        // Fallback & PIN Card
        SettingsSurfaceCard(
            palette = palette,
            cornerRadius = 28.dp,
            elevation = 2.dp,
            contentPadding = 20.dp,
            verticalSpacing = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onChangeMasterPin)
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

            SettingsDivider(palette = palette)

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

@Composable
private fun LockTimeoutPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.primaryFill else Color.Transparent,
        animationSpec = tween(180),
        label = "lockTimeoutBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.onPrimaryFill else palette.onSurfaceVariant,
        animationSpec = tween(180),
        label = "lockTimeoutText"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Inter,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Haptics & Feedback",
            subtitle = "Tactile motor response and audio ticks.",
            palette = palette
        )

        SettingsSurfaceCard(
            palette = palette,
            cornerRadius = 28.dp,
            elevation = 2.dp,
            contentPadding = 20.dp,
            verticalSpacing = 16.dp
        ) {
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
                SegmentedPillSelector(
                    options = listOf(
                        0 to "Light",
                        1 to "Normal",
                        2 to "Firm"
                    ),
                    selected = hapticStrength,
                    onSelect = onSelectHapticStrength,
                    palette = palette,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsDivider(palette = palette)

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
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "Data & Privacy",
            subtitle = "Control local conversation logs and data sovereignty.",
            palette = palette
        )

        SettingsSurfaceCard(
            palette = palette,
            cornerRadius = 28.dp,
            elevation = 2.dp,
            contentPadding = 20.dp,
            verticalSpacing = 16.dp
        ) {
            // Export all chats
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

            SettingsDivider(palette = palette)

            // Device database storage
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

            SettingsDivider(palette = palette)

            // Delete all chats (Destructive)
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

// ----------------------------------------------------------------------
// Section 9: About Relay
// ----------------------------------------------------------------------

@Composable
fun AboutRelaySection(
    versionName: String,
    palette: SettingsPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SettingsSectionHeader(
            title = "About Relay",
            subtitle = "Zero-middleman architecture built on Material 3 Expressive.",
            palette = palette
        )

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
