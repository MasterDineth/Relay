package app.relay.chat.ui.composer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.relay.chat.core.chat.Skills
import app.relay.chat.ui.components.ConnectedButtonItem
import app.relay.chat.ui.components.ConnectedButtonLayout
import app.relay.chat.ui.components.ExpressiveConnectedButtonGroup
import app.relay.chat.ui.theme.BadgeDocx
import app.relay.chat.ui.theme.BadgePdf
import app.relay.chat.ui.theme.BadgePptx
import app.relay.chat.ui.theme.BadgeXlsx
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso50
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SurfaceLowest

/**
 * Material 3 Expressive ModalBottomSheet with animated Connected Button Groups for:
 * - Attachment picker actions (Camera | Photos | File)
 * - Multi-select file-creation skills (Word | Slides | PDF | Sheets | Files)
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
 * Standalone/reusable content for attachment and skill selection using M3 Expressive Connected Button Groups.
 */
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
        // Section 1: Attachment Picker Connected Button Group
        Text(
            text = "ATTACH",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.08.em,
            color = Espresso500,
            modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
        )

        val attachmentItems = listOf(
            ConnectedButtonItem(
                id = "camera",
                label = "Camera",
                icon = Icons.Rounded.PhotoCamera,
                iconTint = Espresso800,
                onClick = onTakePhoto
            ),
            ConnectedButtonItem(
                id = "photos",
                label = "Photos",
                icon = Icons.Rounded.Image,
                iconTint = Espresso800,
                onClick = onChoosePhotos
            ),
            ConnectedButtonItem(
                id = "file",
                label = "File",
                icon = Icons.Rounded.AttachFile,
                iconTint = Espresso800,
                onClick = onAttachFile
            )
        )

        ExpressiveConnectedButtonGroup(
            items = attachmentItems,
            layout = ConnectedButtonLayout.VERTICAL,
            itemHeight = 72.dp,
            outerCorner = 24.dp,
            innerCorner = 8.dp,
            pressedCorner = 16.dp,
            fontSize = 12.5.sp,
            unselectedContainerColor = SurfaceLowest
        )

        Text(
            text = "Supports photos, PDF, Word, slides, sheets & text",
            fontFamily = Inter,
            fontSize = 11.5.sp,
            color = Espresso400,
            modifier = Modifier.padding(start = 6.dp, top = 8.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Section 2: Create a File Skills Connected Toggle Button Group
        Text(
            text = "CREATE A FILE",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.08.em,
            color = Espresso500,
            modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
        )

        val skillItems = listOf(
            ConnectedButtonItem(
                id = Skills.WORD,
                label = "Word",
                icon = Icons.Rounded.Description,
                iconTint = BadgeDocx,
                isSelected = activeSkills.contains(Skills.WORD),
                onClick = { onToggleSkill(Skills.WORD) }
            ),
            ConnectedButtonItem(
                id = Skills.SLIDES,
                label = "Slides",
                icon = Icons.Rounded.Slideshow,
                iconTint = BadgePptx,
                isSelected = activeSkills.contains(Skills.SLIDES),
                onClick = { onToggleSkill(Skills.SLIDES) }
            ),
            ConnectedButtonItem(
                id = Skills.PDF,
                label = "PDF",
                icon = Icons.Rounded.PictureAsPdf,
                iconTint = BadgePdf,
                isSelected = activeSkills.contains(Skills.PDF),
                onClick = { onToggleSkill(Skills.PDF) }
            ),
            ConnectedButtonItem(
                id = Skills.SHEETS,
                label = "Sheets",
                icon = Icons.Rounded.TableChart,
                iconTint = BadgeXlsx,
                isSelected = activeSkills.contains(Skills.SHEETS),
                onClick = { onToggleSkill(Skills.SHEETS) }
            ),
            ConnectedButtonItem(
                id = Skills.FILES,
                label = "Files",
                icon = Icons.Rounded.Folder,
                iconTint = Espresso700,
                isSelected = activeSkills.contains(Skills.FILES),
                onClick = { onToggleSkill(Skills.FILES) }
            )
        )

        ExpressiveConnectedButtonGroup(
            items = skillItems,
            layout = ConnectedButtonLayout.VERTICAL,
            itemHeight = 64.dp,
            outerCorner = 22.dp,
            innerCorner = 6.dp,
            pressedCorner = 14.dp,
            fontSize = 11.5.sp,
            unselectedContainerColor = SurfaceLowest
        )
    }
}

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
