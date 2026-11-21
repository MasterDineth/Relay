package app.relay.chat.ui.composer

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.relay.chat.core.chat.Skills
import app.relay.chat.core.docs.FileNames
import app.relay.chat.data.Att
import app.relay.chat.ui.ChatViewModel
import app.relay.chat.ui.theme.BadgeDocx
import app.relay.chat.ui.theme.BadgePdf
import app.relay.chat.ui.theme.BadgePptx
import app.relay.chat.ui.theme.BadgeXlsx
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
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
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Translucent, borderless floating composer dock with animated 1-row <-> multi-row morphing:
 * - Unselected & empty: single translucent pill row (+ | Ask anything | mic | send).
 * - Selected/focused (or with text, skills, or attachments): smoothly animates without dropping focus:
 *   - Optional Top Row (above text): pending attachments (Material 3 Expressive Carousel when images
 *     are present, or a compact horizontal document strip for document-only attachments; up to 5 total).
 *   - Middle Row: full-width text entry.
 *   - Bottom Row: +, selected skills in a connected button group (up to 2), voice, and send/stop.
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

    val hasSkills = activeSkills.isNotEmpty()
    val hasAttachments = pendingAttachments.isNotEmpty()
    val hasContext = hasSkills || hasAttachments
    val isExpanded = isFocused || inputText.isNotEmpty() || hasContext || isRecordingVoice

    // Preserve last non-empty list briefly during AnimatedVisibility exit so the carousel fades smoothly.
    var lastRenderedAttachments by remember { mutableStateOf(pendingAttachments) }
    if (pendingAttachments.isNotEmpty()) {
        lastRenderedAttachments = pendingAttachments
    }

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

    val isDarkBg = (0.299f * MaterialTheme.colorScheme.background.red + 0.587f * MaterialTheme.colorScheme.background.green + 0.114f * MaterialTheme.colorScheme.background.blue) < 0.5f
    val glassTint by animateColorAsState(
        targetValue = if (isDarkBg) {
            if (isExpanded) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f)
            else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.80f)
        } else {
            if (isExpanded) SoftGlassElevatedTint.copy(alpha = 0.86f)
            else SoftGlassTint.copy(alpha = 0.76f)
        },
        animationSpec = tween(durationMillis = 200),
        label = "ComposerGlassTint"
    )

    val glassFallback = if (isDarkBg) {
        if (isExpanded) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.98f)
        else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
    } else {
        if (isExpanded) SoftGlassElevatedTint.copy(alpha = 0.96f)
        else SoftGlassTint.copy(alpha = 0.94f)
    }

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
                fallbackColor = glassFallback,
                backgroundColor = MaterialTheme.colorScheme.background,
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
        val textTopPad = if (hasAttachments) 4.dp else (6f + 4f * t).dp
        val textBottomPad = (6f - 2f * t).dp

        Column(modifier = Modifier.fillMaxWidth()) {
            // Dedicated attachment preview row ABOVE the text input row
            AnimatedVisibility(
                visible = hasAttachments,
                enter = fadeIn(tween(180)) + expandVertically(
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    expandFrom = Alignment.Top
                ),
                exit = fadeOut(tween(140)) + shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    shrinkTowards = Alignment.Top
                )
            ) {
                if (lastRenderedAttachments.isNotEmpty()) {
                    ComposerAttachmentsRow(
                        attachments = lastRenderedAttachments,
                        onRemoveAttachment = onRemoveAttachment,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 2.dp)
                    )
                }
            }

            Layout(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 8.dp,
                        end = 8.dp,
                        top = if (hasAttachments) 2.dp else 6.dp,
                        bottom = 6.dp
                    ),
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 6,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
                                        color = MaterialTheme.colorScheme.outline,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    // Slot 2: Selected skills displayed in a Material 3 Expressive Connected Button Group
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = ((t - 0.15f) / 0.85f).coerceIn(0f, 1f)
                        },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (hasSkills) {
                            ConnectedSelectedSkillsGroup(
                                skills = activeSkills,
                                onRemoveSkill = onRemoveSkill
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
                val skillsMaxWidth = (totalWidth - plusPlaceable.width - trailingPlaceable.width - chipHorizontalGapPx * 2)
                    .coerceAtLeast(0)
                val minActionRowHeightPx = 40.dp.roundToPx()

                val skillsPlaceable = measurables[2].measure(
                    Constraints(
                        minWidth = 0,
                        maxWidth = skillsMaxWidth,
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
                    skillsPlaceable.height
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

                    // Selected skills connected button group: nestled between + and voice/send in bottom row
                    if (t > 0.05f && skillsPlaceable.width > 0) {
                        val skillsX = plusPlaceable.width + chipHorizontalGapPx
                        val skillsY = expandedActionRowTop + (actionRowHeightPx - skillsPlaceable.height) / 2
                        skillsPlaceable.placeRelative(skillsX, skillsY)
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
}

private fun lerpInt(start: Int, stop: Int, fraction: Float): Int {
    return (start + (stop - start) * fraction).roundToInt()
}

/**
 * Material 3 Expressive Connected Button Group displaying up to 2 selected file-creation skills
 * inside the composer's bottom action bar.
 */
@Composable
private fun ConnectedSelectedSkillsGroup(
    skills: Set<String>,
    onRemoveSkill: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val skillList = remember(skills) {
        skills.take(ChatViewModel.MAX_ACTIVE_SKILLS)
    }
    if (skillList.isEmpty()) return

    val outerCorner = 17.dp
    val innerCorner = 5.dp
    val pressedCorner = 11.dp

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        skillList.forEachIndexed { index, skillId ->
            val interactionSource = remember(skillId) { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val skill = Skills.byId(skillId)
            val (icon, label) = when (skillId) {
                Skills.WORD -> Pair(Icons.Rounded.Description, "Word")
                Skills.SLIDES -> Pair(Icons.Rounded.Slideshow, "Slides")
                Skills.PDF -> Pair(Icons.Rounded.PictureAsPdf, "PDF")
                Skills.SHEETS -> Pair(Icons.Rounded.TableChart, "Sheets")
                Skills.FILES -> Pair(Icons.Rounded.Folder, "Files")
                else -> Pair(Icons.Rounded.Description, skill?.name ?: skillId)
            }

            val startRadius by animateDpAsState(
                targetValue = when {
                    skillList.size <= 1 || index == 0 -> outerCorner
                    isPressed -> pressedCorner
                    else -> innerCorner
                },
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "SelectedSkillStartRadius_$skillId"
            )
            val endRadius by animateDpAsState(
                targetValue = when {
                    skillList.size <= 1 || index == skillList.lastIndex -> outerCorner
                    isPressed -> pressedCorner
                    else -> innerCorner
                },
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "SelectedSkillEndRadius_$skillId"
            )
            val containerColor by animateColorAsState(
                targetValue = if (isPressed) {
                    SecondaryContainer
                } else {
                    SecondaryContainer.copy(alpha = 0.78f)
                },
                animationSpec = tween(durationMillis = 150),
                label = "SelectedSkillBg_$skillId"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (isPressed) 1.08f else 1f,
                animationSpec = spring(
                    dampingRatio = 0.65f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "SelectedSkillIconScale_$skillId"
            )

            val segmentShape = RoundedCornerShape(
                topStart = startRadius.coerceAtLeast(0.dp),
                bottomStart = startRadius.coerceAtLeast(0.dp),
                topEnd = endRadius.coerceAtLeast(0.dp),
                bottomEnd = endRadius.coerceAtLeast(0.dp)
            )

            Surface(
                onClick = { onRemoveSkill(skillId) },
                interactionSource = interactionSource,
                shape = segmentShape,
                color = containerColor,
                shadowElevation = 0.dp,
                border = null,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(34.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(14.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                    Text(
                        text = label,
                        fontFamily = PlusJakartaSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove $label skill",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Attachment row displayed ABOVE the composer's text input row:
 * - When any image is selected: renders previews in a Material 3 Expressive Multi-Browse Carousel
 *   (images as full-bleed photo thumbnails, mixed documents as matching expressive cards).
 * - When only documents are selected: renders a compact horizontal row of document cards.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposerAttachmentsRow(
    attachments: List<Att>,
    onRemoveAttachment: (Att) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasImages = attachments.any { it.isImage }

    if (hasImages) {
        // Key by count so M3 Carousel recalculates expressive keylines cleanly on add/remove.
        key(attachments.size) {
            val carouselState = rememberCarouselState { attachments.size }
            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = 116.dp,
                itemSpacing = 8.dp,
                minSmallItemWidth = 44.dp,
                maxSmallItemWidth = 60.dp,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .height(94.dp)
            ) { index ->
                val att = attachments.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
                val itemShape = RoundedCornerShape(18.dp)
                val showRemoveButton = carouselItemInfo.maxSize <= 0f ||
                    (carouselItemInfo.size / carouselItemInfo.maxSize) >= 0.52f

                if (att.isImage) {
                    CarouselImagePreviewCard(
                        att = att,
                        showRemoveButton = showRemoveButton,
                        onRemove = { onRemoveAttachment(att) },
                        modifier = Modifier
                            .fillMaxSize()
                            .maskClip(itemShape)
                    )
                } else {
                    CarouselDocumentPreviewCard(
                        att = att,
                        showRemoveButton = showRemoveButton,
                        onRemove = { onRemoveAttachment(att) },
                        modifier = Modifier
                            .fillMaxSize()
                            .maskClip(itemShape)
                    )
                }
            }
        }
    } else {
        LazyRow(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(
                items = attachments,
                key = { index, att -> att.path.ifEmpty { "doc_${att.name}_${att.size}_$index" } }
            ) { _, att ->
                CompactDocumentAttachmentCard(
                    att = att,
                    onRemove = { onRemoveAttachment(att) }
                )
            }
        }
    }
}

@Composable
private fun CarouselImagePreviewCard(
    att: Att,
    showRemoveButton: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbnail by rememberAttachmentThumbnail(path = att.path, maxPx = 360)
    val removeAlpha by animateFloatAsState(
        targetValue = if (showRemoveButton) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "ImgRemoveAlpha"
    )

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumbnail
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = att.name.ifEmpty { "Attached image" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(26.dp)
            )
        }

        if (removeAlpha > 0.05f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .graphicsLayer { alpha = removeAlpha }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(enabled = showRemoveButton, onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove ${att.name}",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun CarouselDocumentPreviewCard(
    att: Att,
    showRemoveButton: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = remember(att.name) { docBadgeStyle(att.name) }
    val subtitle = remember(att.summary, att.size) { formatAttachmentSubtitle(att) }
    val removeAlpha by animateFloatAsState(
        targetValue = if (showRemoveButton) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "DocRemoveAlpha"
    )

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(style.badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = style.shortLabel,
                        fontFamily = PlusJakartaSans,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                if (removeAlpha > 0.05f) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { alpha = removeAlpha }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(enabled = showRemoveButton, onClick = onRemove),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${att.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = att.name.ifEmpty { "Document" },
                    fontFamily = PlusJakartaSans,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        fontFamily = Inter,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactDocumentAttachmentCard(
    att: Att,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = remember(att.name) { docBadgeStyle(att.name) }
    val subtitle = remember(att.summary, att.size) { formatAttachmentSubtitle(att) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 0.dp,
        modifier = modifier
            .height(50.dp)
            .widthIn(min = 136.dp, max = 196.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(style.badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = style.shortLabel,
                    fontFamily = PlusJakartaSans,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = att.name.ifEmpty { "Document" },
                    fontFamily = PlusJakartaSans,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        fontFamily = Inter,
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove ${att.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

private data class DocBadgeStyle(
    val badgeColor: Color,
    val shortLabel: String
)

private fun docBadgeStyle(fileName: String): DocBadgeStyle {
    val ext = FileNames.extension(fileName).lowercase(Locale.ROOT)
    return when (ext) {
        "pdf" -> DocBadgeStyle(BadgePdf, "PDF")
        "doc", "docx" -> DocBadgeStyle(BadgeDocx, "DOC")
        "ppt", "pptx" -> DocBadgeStyle(BadgePptx, "PPT")
        "xls", "xlsx", "csv" -> DocBadgeStyle(BadgeXlsx, if (ext == "csv") "CSV" else "XLS")
        else -> DocBadgeStyle(
            Espresso700,
            ext.uppercase(Locale.ROOT).take(4).ifEmpty { "DOC" }
        )
    }
}

private fun formatAttachmentSubtitle(att: Att): String {
    if (!att.summary.isNullOrBlank()) return att.summary
    val bytes = att.size
    if (bytes <= 0L) return ""
    return when {
        bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024 -> "${bytes / 1024} KB"
        else -> "$bytes B"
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
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

/**
 * Circular 38.dp Send button that morphs into crimson StatusStop during streaming.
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
        val sendBtnColor = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        val sendIconTint = MaterialTheme.colorScheme.onPrimary
        Surface(
            onClick = onSend,
            enabled = canSend,
            shape = CircleShape,
            color = sendBtnColor,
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
                    tint = sendIconTint,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
