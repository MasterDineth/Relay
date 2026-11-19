package app.relay.chat.ui.security

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import app.relay.chat.ui.Haptics
import app.relay.chat.ui.settings.rememberSettingsPalette
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.warmShadow

/**
 * Full-screen Espresso-styled AppLockOverlay requiring 6-digit Master PIN or BiometricPrompt.
 */
@Composable
fun AppLockOverlay(
    isBiometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlockSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = rememberSettingsPalette()

    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun triggerBiometrics() {
        val fragmentActivity = context as? FragmentActivity ?: return
        try {
            val biometricManager = BiometricManager.from(fragmentActivity)
            val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
            if (biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS) {
                val executor = ContextCompat.getMainExecutor(fragmentActivity)
                val prompt = BiometricPrompt(
                    fragmentActivity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            Haptics.play(view, Haptics.Kind.DONE)
                            onUnlockSuccess()
                        }
                    }
                )
                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock Relay")
                    .setSubtitle("Confirm biometric identity to access chats")
                    .setNegativeButtonText("Use PIN")
                    .build()
                prompt.authenticate(promptInfo)
            }
        } catch (_: Throwable) {}
    }

    LaunchedEffect(isBiometricEnabled) {
        if (isBiometricEnabled) {
            triggerBiometrics()
        }
    }

    fun handleDigit(digit: String) {
        if (enteredPin.length < 6) {
            Haptics.play(view, Haptics.Kind.TAP)
            errorText = null
            val newPin = enteredPin + digit
            enteredPin = newPin
            if (newPin.length == 6) {
                if (onVerifyPin(newPin)) {
                    Haptics.play(view, Haptics.Kind.DONE)
                    onUnlockSuccess()
                } else {
                    Haptics.play(view, Haptics.Kind.ERROR)
                    errorText = "Incorrect PIN. Try again."
                    enteredPin = ""
                }
            }
        }
    }

    fun handleBackspace() {
        if (enteredPin.isNotEmpty()) {
            Haptics.play(view, Haptics.Kind.TAP)
            errorText = null
            enteredPin = enteredPin.dropLast(1)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.canvasTop
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Lock Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .warmShadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = palette.primaryFill.copy(alpha = 0.2f),
                            spotColor = palette.primaryFill.copy(alpha = 0.3f)
                        )
                        .clip(CircleShape)
                        .background(palette.primaryFill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = palette.onPrimaryFill,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = "Relay is Locked",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = palette.onSurface
                )

                Text(
                    text = "Enter 6-digit Master PIN to unlock",
                    fontFamily = Inter,
                    fontSize = 14.sp,
                    color = palette.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 6 Pin Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(6) { index ->
                        val isFilled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isFilled) palette.primaryFill else palette.surfaceContainerHighest
                                )
                                .then(
                                    if (!isFilled) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = palette.surfaceContainerHighest,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }

                // Error Message
                AnimatedVisibility(
                    visible = errorText != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = errorText.orEmpty(),
                        fontFamily = Inter,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = palette.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            // Keypad
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KeypadButton(digit = "1", onClick = { handleDigit("1") }, palette = palette)
                    KeypadButton(digit = "2", onClick = { handleDigit("2") }, palette = palette)
                    KeypadButton(digit = "3", onClick = { handleDigit("3") }, palette = palette)
                }
                // Row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KeypadButton(digit = "4", onClick = { handleDigit("4") }, palette = palette)
                    KeypadButton(digit = "5", onClick = { handleDigit("5") }, palette = palette)
                    KeypadButton(digit = "6", onClick = { handleDigit("6") }, palette = palette)
                }
                // Row 3
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    KeypadButton(digit = "7", onClick = { handleDigit("7") }, palette = palette)
                    KeypadButton(digit = "8", onClick = { handleDigit("8") }, palette = palette)
                    KeypadButton(digit = "9", onClick = { handleDigit("9") }, palette = palette)
                }
                // Row 4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Biometric button (or empty spacer)
                    if (isBiometricEnabled) {
                        Surface(
                            onClick = { triggerBiometrics() },
                            shape = CircleShape,
                            color = palette.surfaceLow,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "Unlock with biometrics",
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.size(72.dp))
                    }

                    KeypadButton(digit = "0", onClick = { handleDigit("0") }, palette = palette)

                    // Backspace button
                    Surface(
                        onClick = { handleBackspace() },
                        shape = CircleShape,
                        color = palette.surfaceLow,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun KeypadButton(
    digit: String,
    onClick: () -> Unit,
    palette: app.relay.chat.ui.settings.SettingsPalette
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.surfaceContainer,
        modifier = Modifier
            .size(72.dp)
            .warmShadow(
                elevation = 1.dp,
                shape = CircleShape,
                ambientColor = palette.shadowAmbient,
                spotColor = palette.shadowSpot
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = palette.onSurface
            )
        }
    }
}
