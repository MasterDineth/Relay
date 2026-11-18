package app.relay.chat.ui.drawer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.relay.chat.data.Chat
import app.relay.chat.ui.ChatUiState
import app.relay.chat.ui.ChatViewModel
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso600
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso800
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.StatusStreaming
import app.relay.chat.ui.theme.SurfaceLow
import app.relay.chat.ui.theme.SurfaceLowest

/**
 * ModalNavigationDrawer content sheet on SurfaceLow (#FDFBF9), width 320.dp:
 * - Header: 32.dp Espresso900 rounded-xl "R" logo badge, "Relay" bold 16.sp title, circular X close button.
 * - User Profile Card: #FBF8F5 background with top/bottom 1.dp Espresso100 dividers, 44.dp warm gradient avatar,
 *   user initials, user name, OpenRouter status, and amber PRO badge.
 * - New Chat & Search: Full-width Espresso900 "New chat" 46.dp pill + borderless Espresso100 40.dp search bar.
 * - Grouped History List: TODAY, YESTERDAY, EARLIER headers, 16.dp rounded chat rows with message icon, title, relative time.
 * - Pinned Quota & Settings Footer: top 1.dp divider, emerald dot + "<N> requests today", and Settings button.
 */
@Composable
fun NavigationDrawerContent(
    chatState: ChatUiState,
    onNewChat: () -> Unit,
    onSelectChat: (Long) -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onTogglePinChat: (Long, Boolean) -> Unit = { _, _ -> },
    onRenameChat: (Long, String) -> Unit = { _, _ -> },
    onDeleteChat: (Long) -> Unit = {}
) {
    var renameTargetChat by remember { mutableStateOf<Chat?>(null) }
    var renameText by remember { mutableStateOf("") }

    ModalDrawerSheet(
        drawerContainerColor = SurfaceLow,
        drawerContentColor = Espresso950,
        modifier = modifier
            .fillMaxHeight()
            .width(320.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header: 32.dp Espresso900 "R" badge, "Relay" title, circular X close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Espresso900),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "R",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                    }

                    Text(
                        text = "Relay",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Espresso950
                    )
                }

                Surface(
                    onClick = onCloseDrawer,
                    shape = CircleShape,
                    color = Espresso100,
                    border = BorderStroke(0.5.dp, Espresso200),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close navigation drawer",
                            tint = Espresso900,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // User Profile Card (directly below header, #FBF8F5 background, top/bottom 1.dp Espresso100 dividers)
            Surface(
                color = Color(0xFFFBF8F5),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = Espresso100, thickness = 1.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 44.dp circular avatar with warm gradient (Espresso700 to StatusStreaming) & 2.dp Espresso200 border
                        val initials = remember(chatState.userName) { initialsOf(chatState.userName) }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Espresso700, StatusStreaming)
                                    )
                                )
                                .border(BorderStroke(2.dp, Espresso200), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }

                        // Center: User name & connection status + PRO badge
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = chatState.userName.ifBlank { "Alex Rivera" },
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Espresso950,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (chatState.hasApiKey) "alex@relay.chat" else "Free connection",
                                    fontFamily = Inter,
                                    fontSize = 11.sp,
                                    color = Espresso500,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (chatState.hasApiKey) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFFEF3C7)
                                    ) {
                                        Text(
                                            text = "PRO",
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = Color(0xFF78350F),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Right: 3-dot vertical menu opening settings
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Account Settings",
                                tint = Espresso400,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Espresso100, thickness = 1.dp)
                }
            }

            // New Chat Pill Button: 46.dp height, full-width Espresso900
            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
                Surface(
                    onClick = {
                        onNewChat()
                        onCloseDrawer()
                    },
                    shape = CircleShape,
                    color = Espresso900,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "New chat",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }
            }

            // Search Chats: borderless Espresso100 rounded-2xl field (height = 40.dp)
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Espresso100,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Espresso400,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = chatState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier.weight(1f),
                            textStyle = TextStyle(
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                color = Espresso950
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(Espresso500),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (chatState.searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search chats...",
                                            fontFamily = Inter,
                                            fontSize = 13.sp,
                                            color = Espresso400
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        if (chatState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = Espresso500,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Grouped Conversation History List: LazyColumn(Modifier.weight(1f))
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                val groups = chatState.historyGroups
                if (groups.isEmpty() || groups.all { it.chats.isEmpty() }) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (chatState.searchQuery.isEmpty()) "No conversations yet" else "No matching chats",
                                fontFamily = Inter,
                                fontSize = 13.sp,
                                color = Espresso400
                            )
                        }
                    }
                } else {
                    for (group in groups) {
                        if (group.chats.isNotEmpty()) {
                            val headerTitle = when (group.title.uppercase()) {
                                "TODAY" -> "TODAY"
                                "YESTERDAY" -> "YESTERDAY"
                                else -> "EARLIER"
                            }
                            item(key = "header_${group.title}") {
                                Text(
                                    text = headerTitle,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.08.em,
                                    color = Espresso400,
                                    modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 6.dp)
                                )
                            }
                            items(
                                items = group.chats,
                                key = { it.id }
                            ) { chat ->
                                DrawerChatRow(
                                    chat = chat,
                                    isActive = chat.id == chatState.chatId,
                                    onClick = {
                                        onSelectChat(chat.id)
                                        onCloseDrawer()
                                    },
                                    onPin = { onTogglePinChat(chat.id, !chat.pinned) },
                                    onRename = {
                                        renameTargetChat = chat
                                        renameText = chat.title ?: ""
                                    },
                                    onDelete = { onDeleteChat(chat.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Quota & Settings Footer: pinned with top 1.dp Espresso100 divider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.7f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = Espresso100, thickness = 1.dp)

                // Quota row: emerald 8.dp dot + "<N> requests today" & model/key status
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Text(
                            text = "${chatState.usageToday} requests today",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = Espresso700
                        )
                    }

                    Text(
                        text = if (chatState.hasApiKey) "Pro Uncapped" else "Free Tier",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = Espresso400
                    )
                }

                // Settings & Preferences button: RoundedCornerShape(16.dp), 0.5.dp Espresso200 border
                Surface(
                    onClick = {
                        onOpenSettings()
                        onCloseDrawer()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceLowest,
                    border = BorderStroke(0.5.dp, Espresso200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = Espresso500,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Settings & Preferences",
                            fontFamily = PlusJakartaSans,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = Espresso800
                        )
                    }
                }
            }
        }
    }

    // Rename Chat Dialog
    if (renameTargetChat != null) {
        AlertDialog(
            onDismissRequest = { renameTargetChat = null },
            title = {
                Text(
                    text = "Rename chat",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                BasicTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = Espresso950
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Espresso100)
                        .padding(12.dp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val c = renameTargetChat
                        if (c != null && renameText.isNotBlank()) {
                            onRenameChat(c.id, renameText.trim())
                        }
                        renameTargetChat = null
                    }
                ) {
                    Text("Save", color = Espresso900, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTargetChat = null }) {
                    Text("Cancel", color = Espresso400)
                }
            }
        )
    }
}

/**
 * 16.dp rounded chat row with message icon, truncated title, and relative timestamp.
 */
@Composable
private fun DrawerChatRow(
    chat: Chat,
    isActive: Boolean,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) Espresso100 else Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Chat,
                contentDescription = null,
                tint = if (isActive) Espresso600 else Espresso400,
                modifier = Modifier.size(15.dp)
            )

            if (chat.pinned) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Pinned",
                    tint = Espresso700,
                    modifier = Modifier.size(13.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = if (chat.title.isNullOrBlank()) "New chat" else chat.title,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 13.sp,
                color = if (isActive) Espresso950 else Espresso700,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = if (isActive) "Active" else ChatViewModel.formatAgo(chat.updated),
                fontFamily = Inter,
                fontSize = 10.5.sp,
                color = if (isActive) Espresso500 else Espresso400
            )

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Chat options",
                        tint = Espresso400,
                        modifier = Modifier.size(14.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (chat.pinned) "Unpin" else "Pin", fontFamily = PlusJakartaSans) },
                        leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            showMenu = false
                            onPin()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Rename", fontFamily = PlusJakartaSans) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            showMenu = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", fontFamily = PlusJakartaSans) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

private fun initialsOf(name: String): String {
    val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 && parts[0].length >= 2 -> parts[0].substring(0, 2).uppercase()
        parts.size == 1 -> parts[0].uppercase()
        else -> "RW"
    }
}
