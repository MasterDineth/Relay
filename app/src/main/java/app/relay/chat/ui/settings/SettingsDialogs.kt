package app.relay.chat.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow

@Composable
fun SystemSpecsDialog(
    uiState: SettingsUiState? = null,
    onDismiss: () -> Unit,
    palette: SettingsPalette
) {
    Dialog(onDismissRequest = onDismiss) {
        val shape = RoundedCornerShape(28.dp)
        Surface(
            shape = shape,
            color = palette.surfaceLowest,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .warmShadow(
                    elevation = 10.dp,
                    shape = shape,
                    ambientColor = palette.shadowAmbient,
                    spotColor = palette.shadowSpot
                )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperBoard,
                            contentDescription = null,
                            tint = palette.primaryText,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "System Specifications",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = palette.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close specifications",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = "Relay operates with a zero-intermediary architecture aligned to Material 3 Expressive warm espresso surfaces:",
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = palette.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpecBulletRow(
                            label = "Direct Routing & Encryption",
                            detail = "Zero intermediary proxies. Encrypted keys stream direct HTTPS/SSE traffic to OpenRouter, Anthropic, and OpenAI.",
                            palette = palette
                        )
                        SpecBulletRow(
                            label = "Hardware Keystore Mode",
                            detail = uiState?.hardwareKeystoreDescription
                                ?: "Keys & tokens encrypted via Android Keystore StrongBox / TEE Enclave",
                            palette = palette
                        )
                        SpecBulletRow(
                            label = "Local Database Footprint",
                            detail = if (uiState != null) {
                                "${uiState.conversationCount} conversations \u2022 ${uiState.storageSizeLabel}"
                            } else {
                                "SQLite relay.db on-device encrypted storage"
                            },
                            palette = palette
                        )
                        SpecBulletRow(
                            label = "Design & Surface System",
                            detail = "Warm cream canvas (#FDFBF7 to #F5EFEB) with espresso (#3E2723) controls and tonal elevation.",
                            palette = palette
                        )
                    }
                }

                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = palette.primaryFill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Got it",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = palette.onPrimaryFill
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileEditDialog(
    initialName: String,
    initialEmail: String,
    onDismiss: () -> Unit,
    onSave: (name: String, email: String) -> Unit,
    palette: SettingsPalette
) {
    var nameInput by remember { mutableStateOf(initialName) }
    var emailInput by remember { mutableStateOf(initialEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceLowest,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Edit Profile",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = palette.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Customize your local display name and email or handle across Relay.",
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = palette.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Display Name",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = palette.onSurface
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Relay User",
                                fontFamily = PlusJakartaSans,
                                fontSize = 14.sp,
                                color = palette.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSans,
                            fontSize = 14.sp,
                            color = palette.onSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.surfaceContainer,
                            unfocusedContainerColor = palette.surfaceLow,
                            focusedBorderColor = palette.primaryFill,
                            unfocusedBorderColor = palette.surfaceContainerHighest,
                            cursorColor = palette.primaryText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Email or Handle",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = palette.onSurface
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "user@relay.chat (optional)",
                                fontFamily = Inter,
                                fontSize = 14.sp,
                                color = palette.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = Inter,
                            fontSize = 14.sp,
                            color = palette.onSurface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.surfaceContainer,
                            unfocusedContainerColor = palette.surfaceLow,
                            focusedBorderColor = palette.primaryFill,
                            unfocusedBorderColor = palette.surfaceContainerHighest,
                            cursorColor = palette.primaryText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Surface(
                onClick = {
                    onSave(nameInput.trim().ifBlank { "Relay User" }, emailInput.trim())
                    onDismiss()
                },
                shape = CircleShape,
                color = palette.primaryFill
            ) {
                Text(
                    text = "Save Profile",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.onPrimaryFill,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
fun PinVerificationDialog(
    onDismiss: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onSuccess: () -> Unit,
    palette: SettingsPalette,
    title: String = "Verify Master PIN",
    description: String = "Enter your 6-digit Master PIN to continue."
) {
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceLowest,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = palette.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = description,
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = palette.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(6)
                        pin = digits
                        errorText = null
                        if (digits.length == 6) {
                            if (onVerifyPin(digits)) {
                                onSuccess()
                                onDismiss()
                            } else {
                                errorText = "Incorrect Master PIN."
                            }
                        }
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    placeholder = {
                        Text(
                            text = "000000",
                            fontFamily = JetBrainsMono,
                            fontSize = 15.sp,
                            color = palette.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMono,
                        fontSize = 16.sp,
                        letterSpacing = 4.sp,
                        color = palette.onSurface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceContainer,
                        unfocusedContainerColor = palette.surfaceLow,
                        focusedBorderColor = palette.primaryFill,
                        unfocusedBorderColor = palette.surfaceContainerHighest,
                        cursorColor = palette.primaryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = palette.error
                    )
                }
            }
        },
        confirmButton = {
            Surface(
                onClick = {
                    if (pin.length != 6) {
                        errorText = "Enter full 6-digit PIN"
                    } else if (onVerifyPin(pin)) {
                        onSuccess()
                        onDismiss()
                    } else {
                        errorText = "Incorrect Master PIN"
                    }
                },
                shape = CircleShape,
                color = palette.primaryFill
            ) {
                Text(
                    text = "Verify",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.onPrimaryFill,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun SpecBulletRow(
    label: String,
    detail: String,
    palette: SettingsPalette
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = palette.onSurface
        )
        Text(
            text = detail,
            fontFamily = Inter,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = palette.onSurfaceVariant
        )
    }
}

@Composable
fun ApiKeyEditDialog(
    title: String,
    description: String,
    placeholder: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    palette: SettingsPalette
) {
    var keyInput by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceLowest,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = title,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = palette.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = palette.onSurfaceVariant
                )
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = placeholder,
                            fontFamily = JetBrainsMono,
                            fontSize = 13.sp,
                            color = palette.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMono,
                        fontSize = 13.sp,
                        color = palette.onSurface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceContainer,
                        unfocusedContainerColor = palette.surfaceLow,
                        focusedBorderColor = palette.primaryFill,
                        unfocusedBorderColor = palette.surfaceContainerHighest,
                        cursorColor = palette.primaryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Surface(
                onClick = { onSave(keyInput) },
                shape = CircleShape,
                color = palette.primaryFill
            ) {
                Text(
                    text = "Save",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.onPrimaryFill,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
fun MasterPinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Boolean,
    palette: SettingsPalette
) {
    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceLowest,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "6-digit Master PIN",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = palette.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter a 6-digit numeric fallback PIN stored locally as a SHA-256 digest.",
                    fontFamily = Inter,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = palette.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(6)
                        pin = digits
                        errorText = null
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    placeholder = {
                        Text(
                            text = "000000",
                            fontFamily = JetBrainsMono,
                            fontSize = 15.sp,
                            color = palette.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    },
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMono,
                        fontSize = 16.sp,
                        letterSpacing = 4.sp,
                        color = palette.onSurface
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surfaceContainer,
                        unfocusedContainerColor = palette.surfaceLow,
                        focusedBorderColor = palette.primaryFill,
                        unfocusedBorderColor = palette.surfaceContainerHighest,
                        cursorColor = palette.primaryText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        fontFamily = Inter,
                        fontSize = 12.sp,
                        color = palette.error
                    )
                }
            }
        },
        confirmButton = {
            Surface(
                onClick = {
                    if (pin.length != 6) {
                        errorText = "PIN must be exactly 6 digits."
                    } else if (onSavePin(pin)) {
                        onDismiss()
                    }
                },
                shape = CircleShape,
                color = palette.primaryFill
            ) {
                Text(
                    text = "Update PIN",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.onPrimaryFill,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
fun DeleteAllChatsDialog(
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
    palette: SettingsPalette
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceLowest,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Delete all chats?",
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = palette.onSurface
            )
        },
        text = {
            Text(
                text = "This permanently removes every conversation, generated document, and attachment from this device. This action cannot be undone.",
                fontFamily = Inter,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = palette.onSurfaceVariant
            )
        },
        confirmButton = {
            Surface(
                onClick = onConfirmDelete,
                shape = CircleShape,
                color = palette.errorContainer
            ) {
                Text(
                    text = "Delete all",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = palette.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurfaceVariant
                )
            }
        }
    )
}
