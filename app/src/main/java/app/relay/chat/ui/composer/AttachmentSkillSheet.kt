package app.relay.chat.ui.composer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Shape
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
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SurfaceLowest
import app.relay.chat.ui.theme.expressiveGroupItemShape

/**
 * Material 3 Expressive ModalBottomSheet with borderless Combined Card List for attachment actions
 * and tonal stadium pills for file-creation skills.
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
        containerColor = Espresso50,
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
        // Top section: Combined Card List of 3 attachment actions
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AttachmentActionCard(
                icon = Icons.Rounded.PhotoCamera,
                title = "Take a photo",
                shape = expressiveGroupItemShape(0, 3, outerRadius = 20.dp, innerRadius = 6.dp),
                onClick = onTakePhoto
            )

            AttachmentActionCard(
                icon = Icons.Rounded.Image,
                title = "Choose photos",
                shape = expressiveGroupItemShape(1, 3, outerRadius = 20.dp, innerRadius = 6.dp),
                onClick = onChoosePhotos
            )

            AttachmentActionCard(
                icon = Icons.Rounded.AttachFile,
                title = "Attach a file",
                subtitle = "PDF, Word, slides, sheets, text",
                shape = expressiveGroupItemShape(2, 3, outerRadius = 20.dp, innerRadius = 6.dp),
                onClick = onAttachFile
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Bottom section: Create a File skills
        Text(
            text = "CREATE A FILE",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.08.em,
            color = Espresso500,
            modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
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
                    shape = CircleShape,
                    color = if (isSelected) Espresso900 else SurfaceLowest,
                    border = null,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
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
                            fontSize = 12.5.sp,
                            color = if (isSelected) Color.White else Espresso900
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentActionCard(
    icon: ImageVector,
    title: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = SurfaceLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Espresso100),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Espresso800,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Espresso900
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontFamily = Inter,
                        fontSize = 11.5.sp,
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
