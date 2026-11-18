package app.relay.chat.ui.composer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.core.chat.Skills
import app.relay.chat.data.Att
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.OnSecondaryContainer
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SecondaryContainer
import app.relay.chat.ui.theme.SoftGlassElevatedTint
import app.relay.chat.ui.theme.SoftGlassTint
import app.relay.chat.ui.theme.StatusStop
import app.relay.chat.ui.theme.StatusStreaming
import app.relay.chat.ui.theme.softGlass
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/**
 * Translucent, borderless floating composer dock with animated 1-row <-> 2-row morphing:
 * - Unselected & empty: single translucent pill row (+ | Ask anything | mic | send).
 * - Selected/focused (or with text, skills, or attachments): smoothly animates into two rows
 *   without dropping focus:
 *   Row 1 (top): full-width text entry.
 *   Row 2 (bottom): +, horizontally scrollable selected skills & attachments, voice, and send/stop.
 */
@Composable
fun FloatingComposerDock(
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    isGenerating: Boolean,
    modifier: Modifier = Modifier,
    activeSkills: Set<String> = emptySet(),
    onRemoveSkill: (String) -> Unit = {},
    pendingAttachments: List<Att> = emptyList(),
    onRemoveAttachment: (Att) -> Unit = {},
    isAttachmentSheetOpen: Boolean = false,
    onToggleAttachmentSheet: () -> Unit = {},
    isRecordingVoice: Boolean = false,
    onVoiceClick: () -> Unit = {},
    onFocusChanged: (Boolean) -> Unit = {},
    hazeState: HazeState? = null
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    val hasContext = activeSkills.isNotEmpty() || pendingAttachments.isNotEmpty()
    val isExpanded = isFocused || inputText.isNotEmpty() || hasContext || isRecordingVoice

    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ComposerExpandProgress"
    )

    val cornerRadius by animateDpAsState(
        targetValue = if (isExpanded) 24.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "ComposerCornerRadius"
    )

    val glassTint by animateColorAsState(
        targetValue = if (isExpanded) {
            SoftGlassElevatedTint.copy(alpha = 0.86f)
        } else {
            SoftGlassTint.copy(alpha = 0.76f)
        },
        animationSpec = tween(durationMillis = 200),
        label = "ComposerGlassTint"
    )

    val glassBlurRadius by animateDpAsState(
        targetValue = if (isExpanded) 30.dp else 26.dp,
        animationSpec = tween(durationMillis = 200),
        label = "ComposerGlassBlur"
    )

    val plusRotation by animateFloatAsState(
        targetValue = if (isAttachmentSheetOpen) 45f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "PlusRotation"
    )

    val dockShape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .softGlass(
                hazeState = hazeState,
                shape = dockShape,
                tint = glassTint,
                fallbackColor = if (isExpanded) SoftGlassElevatedTint.copy(alpha = 0.96f) else SoftGlassTint.copy(alpha = 0.94f),
                blurRadius = glassBlurRadius.coerceAtLeast(0.dp)
            ),
        shape = dockShape,
        color = Color.Transparent,
        shadowElevation = 0.dp,
        border = null
    ) {
        val t = expandProgress.coerceIn(0f, 1f)
        val textStartPad = (4f + 8f * t).dp
        val textEndPad = (4f + 8f * t).dp
        val textTopPad = (6f + 4f * t).dp
        val textBottomPad = (6f - 2f * t).dp

        Layout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            content = {
                // Slot 0: Rotating + Button
                IconButton(
                    onClick = onToggleAttachmentSheet,
                    modifier = Modifier
                        .size(38.dp)
                        .graphicsLayer { rotationZ = plusRotation }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (isAttachmentSheetOpen) "Close attachment sheet" else "Add attachment or skill",
                        tint = Espresso700,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Slot 1: Text input field (persistent instance so focus never drops during animation)
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    modifier = Modifier
                        .padding(
                            start = textStartPad,
                            end = textEndPad,
                            top = textTopPad,
                            bottom = textBottomPad
                        )
                        .onFocusChanged { focusState ->
                            isFocused = focusState.isFocused
                            onFocusChanged(focusState.isFocused)
                        },
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = Espresso950
                    ),
                    maxLines = 6,
                    cursorBrush = SolidColor(Espresso500),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Ask anything",
                                    fontFamily = Inter,
                                    fontSize = 15.sp,
                                    color = Espresso400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                // Slot 2: Selected skills & attachments row (inside bottom action row)
                Box(
                    modifier = Modifier.graphicsLayer {
                        alpha = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f)
                    },
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (hasContext) {
                        ActiveContextChipsRow(
                            skills = activeSkills,
                            attachments = pendingAttachments,
                            onRemoveSkill = onRemoveSkill,
                            onRemoveAttachment = onRemoveAttachment
                        )
                    }
                }

                // Slot 3: Voice Dictation & Send/Stop actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(end = 2.dp)
                ) {
                    VoiceDictationButton(
                        isRecording = isRecordingVoice,
                        onClick = onVoiceClick
                    )

                    SendStopButton(
                        isGenerating = isGenerating,
                        canSend = inputText.isNotBlank() || pendingAttachments.isNotEmpty(),
                        onSend = {
                            onSend(inputText)
                            focusManager.clearFocus()
                        },
                        onStop = onStop
                    )
                }
            }
        ) { measurables, constraints ->
            val totalWidth = constraints.maxWidth.coerceAtLeast(0)
            val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)

            val plusPlaceable = measurables[0].measure(looseConstraints)
            val trailingPlaceable = measurables[3].measure(looseConstraints)

            val compactTextWidth = (totalWidth - plusPlaceable.width - trailingPlaceable.width)
                .coerceAtLeast(0)
            val textWidth = lerpInt(compactTextWidth, totalWidth, t).coerceIn(0, totalWidth)

            val textPlaceable = measurables[1].measure(
                Constraints(
                    minWidth = textWidth,
                    maxWidth = textWidth,
                    minHeight = 0,
                    maxHeight = Constraints.Infinity
                )
            )

            val chipHorizontalGapPx = 4.dp.roundToPx()
            val chipsMaxWidth = (totalWidth - plusPlaceable.width - trailingPlaceable.width - chipHorizontalGapPx * 2)
                .coerceAtLeast(0)
            val minActionRowHeightPx = 40.dp.roundToPx()

            val chipsPlaceable = measurables[2].measure(
                Constraints(
                    minWidth = 0,
                    maxWidth = chipsMaxWidth,
                    minHeight = 0,
                    maxHeight = minActionRowHeightPx
                )
            )

            val minCompactHeightPx = 44.dp.roundToPx()
            val rowGapPx = 6.dp.roundToPx()
            val actionRowHeightPx = maxOf(
                minActionRowHeightPx,
                plusPlaceable.height,
                trailingPlaceable.height,
                chipsPlaceable.height
            )

            val compactTotalHeight = maxOf(
                minCompactHeightPx,
                textPlaceable.height,
                plusPlaceable.height,
                trailingPlaceable.height
            )
            val expandedTotalHeight = textPlaceable.height + rowGapPx + actionRowHeightPx
            val layoutHeight = lerpInt(compactTotalHeight, expandedTotalHeight, t)
                .coerceAtLeast(minCompactHeightPx)

            layout(totalWidth, layoutHeight) {
                // Text row: slides from between icons (compact) to full-width top row (expanded)
                val textX = lerpInt(plusPlaceable.width, 0, t)
                val compactTextY = (compactTotalHeight - textPlaceable.height) / 2
                val textY = lerpInt(compactTextY, 0, t)
                textPlaceable.placeRelative(textX, textY)

                val expandedActionRowTop = textPlaceable.height + rowGapPx

                // + Button: slides down into bottom row
                val compactPlusY = (compactTotalHeight - plusPlaceable.height) / 2
                val expandedPlusY = expandedActionRowTop + (actionRowHeightPx - plusPlaceable.height) / 2
                plusPlaceable.placeRelative(0, lerpInt(compactPlusY, expandedPlusY, t))

                // Selected skills & attachments chips: nestled between + and voice/send in bottom row
                if (t > 0.05f && chipsPlaceable.width > 0) {
                    val chipsX = plusPlaceable.width + chipHorizontalGapPx
                    val chipsY = expandedActionRowTop + (actionRowHeightPx - chipsPlaceable.height) / 2
                    chipsPlaceable.placeRelative(chipsX, chipsY)
                }

                // Voice & Send/Stop buttons: slide down into bottom row
                val compactTrailingY = (compactTotalHeight - trailingPlaceable.height) / 2
                val expandedTrailingY = expandedActionRowTop + (actionRowHeightPx - trailingPlaceable.height) / 2
                trailingPlaceable.placeRelative(
                    totalWidth - trailingPlaceable.width,
                    lerpInt(compactTrailingY, expandedTrailingY, t)
                )
            }
        }
    }
}

private fun lerpInt(start: Int, stop: Int, fraction: Float): Int {
    return (start + (stop - start) * fraction).roundToInt()
}

/**
 * Compact horizontal LazyRow showing selected skills and pending attachments inside the bottom action row.
 */
@Composable
private fun ActiveContextChipsRow(
    skills: Set<String>,
    attachments: List<Att>,
    onRemoveSkill: (String) -> Unit,
    onRemoveAttachment: (Att) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Active Skills
        items(skills.toList(), key = { "skill_$it" }) { skillId ->
            val skill = Skills.byId(skillId)
            val (icon, label) = when (skillId) {
                Skills.WORD -> Pair(Icons.Rounded.Description, "Word")
                Skills.SLIDES -> Pair(Icons.Rounded.Slideshow, "Slides")
                Skills.PDF -> Pair(Icons.Rounded.PictureAsPdf, "PDF")
                Skills.SHEETS -> Pair(Icons.Rounded.TableChart, "Sheets")
                Skills.FILES -> Pair(Icons.Rounded.Folder, "Files")
                else -> Pair(Icons.Rounded.Description, skill?.name ?: skillId)
            }

            Surface(
                shape = CircleShape,
                color = SecondaryContainer.copy(alpha = 0.72f),
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp, end = 5.dp, top = 5.dp, bottom = 5.dp)
                        .widthIn(max = 150.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OnSecondaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = label,
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Espresso900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .clickable { onRemoveSkill(skillId) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove skill",
                            tint = Espresso700,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }

        // Pending Attachments
        items(attachments, key = { "att_${it.name}_${it.size}" }) { att ->
            Surface(
                shape = CircleShape,
                color = Espresso100,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp, end = 5.dp, top = 5.dp, bottom = 5.dp)
                        .widthIn(max = 160.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (att.isImage) Icons.Rounded.Image else Icons.Rounded.AttachFile,
                        contentDescription = null,
                        tint = Espresso700,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = att.name,
                        fontFamily = PlusJakartaSans,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Espresso900,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .clickable { onRemoveAttachment(att) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove attachment",
                            tint = Espresso500,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Voice dictation button with animated 4-bar amber waveform while listening.
 */
@Composable
private fun VoiceDictationButton(
    isRecording: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isRecording) {
        val infiniteTransition = rememberInfiniteTransition(label = "VoiceWaveform")

        val bar1Height by infiniteTransition.animateFloat(
            initialValue = 4f,
            targetValue = 16f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "WaveBar1"
        )
        val bar2Height by infiniteTransition.animateFloat(
            initialValue = 14f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "WaveBar2"
        )
        val bar3Height by infiniteTransition.animateFloat(
            initialValue = 6f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "WaveBar3"
        )
        val bar4Height by infiniteTransition.animateFloat(
            initialValue = 12f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "WaveBar4"
        )

        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color(0xFFFEF3C7),
            modifier = modifier.size(38.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(bar1Height.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(StatusStreaming)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(bar2Height.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(StatusStreaming)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(bar3Height.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(StatusStreaming)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(bar4Height.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(StatusStreaming)
                )
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier.size(38.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Voice dictation",
                tint = Espresso700,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Circular 38.dp Espresso900 Send button that morphs into crimson StatusStop during streaming.
 */
@Composable
private fun SendStopButton(
    isGenerating: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isGenerating) {
        val infiniteTransition = rememberInfiniteTransition(label = "StopPingAnim")
        val pingScale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.45f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "StopPingScale"
        )
        val pingAlpha by infiniteTransition.animateFloat(
            initialValue = 0.6f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "StopPingAlpha"
        )

        Box(
            modifier = modifier.size(38.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = pingScale
                        scaleY = pingScale
                        alpha = pingAlpha
                    }
                    .background(StatusStop, CircleShape)
            )

            Surface(
                onClick = onStop,
                shape = CircleShape,
                color = StatusStop,
                shadowElevation = 0.dp,
                modifier = Modifier.size(38.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White)
                    )
                }
            }
        }
    } else {
        Surface(
            onClick = onSend,
            enabled = canSend,
            shape = CircleShape,
            color = if (canSend) Espresso900 else Espresso900.copy(alpha = 0.35f),
            shadowElevation = 0.dp,
            modifier = modifier.size(38.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Send message",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
