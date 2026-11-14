package app.relay.chat.ui.composer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.relay.chat.core.chat.Skills
import app.relay.chat.ui.theme.BadgeDocx
import app.relay.chat.ui.theme.BadgePdf
import app.relay.chat.ui.theme.BadgePptx
import app.relay.chat.ui.theme.BadgeXlsx
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SurfaceLow
import app.relay.chat.ui.theme.SurfaceLowest

/**
 * Material 3 ModalBottomSheet on SurfaceLow (#FDFBF9).
 * - Top section: 3 rows with 36.dp Espresso100 rounded icon boxes:
 *   Take a photo, Choose photos, Attach a file (with subtitle "PDF, Word, slides, sheets, text").
 * - Bottom section: 1.dp Espresso100 divider with uppercase "CREATE A FILE" header
 *   and 5 tonal pills (Word, Slides, PDF, Sheets, Files) wired to skill selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentSkillSheet(
    onDismissRequest: () -> Unit,
    onTakePhoto: () -> Unit,
    onChoosePhotos: () -> Unit,
    onAttachFile: () -> Unit,
    activeSkills: Set<String>,
    onToggleSkill: (String) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = SurfaceLow,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Espresso200,
                shape = CircleShape
            ) {
                Box(modifier = Modifier.size(width = 38.dp, height = 4.dp))
            }
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        AttachmentSkillContent(
            onTakePhoto = {
                onTakePhoto()
                onDismissRequest()
            },
            onChoosePhotos = {
                onChoosePhotos()
                onDismissRequest()
            },
            onAttachFile = {
                onAttachFile()
                onDismissRequest()
            },
            activeSkills = activeSkills,
            onToggleSkill = onToggleSkill,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        )
    }
}

/**
 * Standalone/reusable content for attachment and skill selection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttachmentSkillContent(
    onTakePhoto: () -> Unit,
    onChoosePhotos: () -> Unit,
    onAttachFile: () -> Unit,
    activeSkills: Set<String>,
    onToggleSkill: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
    ) {
        // Top section: 3 attachment rows
        AttachmentActionRow(
            icon = Icons.Rounded.PhotoCamera,
            title = "Take a photo",
            onClick = onTakePhoto
        )

        Spacer(modifier = Modifier.height(4.dp))

        AttachmentActionRow(
            icon = Icons.Rounded.Image,
            title = "Choose photos",
            onClick = onChoosePhotos
        )

        Spacer(modifier = Modifier.height(4.dp))

        AttachmentActionRow(
            icon = Icons.Rounded.AttachFile,
            title = "Attach a file",
            subtitle = "PDF, Word, slides, sheets, text",
            onClick = onAttachFile
        )

        // Divider
        HorizontalDivider(
            color = Espresso100,
            thickness = 1.dp,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // Bottom section: Create a File skills
        Text(
            text = "CREATE A FILE",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.08.em,
            color = Espresso400,
            modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val skillItems = listOf(
                SkillPillItem(Skills.WORD, "Word", Icons.Rounded.Description, BadgeDocx),
                SkillPillItem(Skills.SLIDES, "Slides", Icons.Rounded.Slideshow, BadgePptx),
                SkillPillItem(Skills.PDF, "PDF", Icons.Rounded.PictureAsPdf, BadgePdf),
                SkillPillItem(Skills.SHEETS, "Sheets", Icons.Rounded.TableChart, BadgeXlsx),
                SkillPillItem(Skills.FILES, "Files", Icons.Rounded.Folder, Espresso700)
            )

            for (item in skillItems) {
                val isSelected = activeSkills.contains(item.id)
                Surface(
                    onClick = { onToggleSkill(item.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) Espresso900 else Espresso100.copy(alpha = 0.8f),
                    border = if (isSelected) BorderStroke(1.dp, Espresso900) else BorderStroke(1.dp, Espresso200),
                    shadowElevation = if (isSelected) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else item.color,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = item.label,
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (isSelected) Color.White else Espresso900
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 36.dp Espresso100 rounded icon box
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Espresso100),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Espresso800,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = Espresso900
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = Inter,
                        fontSize = 11.sp,
                        color = Espresso400
                    )
                }
            }
        }
    }
}

private data class SkillPillItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val color: Color
)

/**
 * Helper to remember launchers for camera, photos, and file attachments.
 */
@Composable
fun rememberAttachmentLaunchers(
    onPhotosPicked: (List<Uri>) -> Unit,
    onFilesPicked: (List<Uri>) -> Unit
): AttachmentLaunchers {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
        onResult = onPhotosPicked
    )

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = onFilesPicked
    )

    return AttachmentLaunchers(
        launchPhotos = { photoPickerLauncher.launch("image/*") },
        launchFiles = { filePickerLauncher.launch(arrayOf("*/*")) }
    )
}

class AttachmentLaunchers(
    val launchPhotos: () -> Unit,
    val launchFiles: () -> Unit
)
