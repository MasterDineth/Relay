package app.relay.chat.ui.drawer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.MaterialTheme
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
import app.relay.chat.ui.HistoryGroup
import app.relay.chat.ui.theme.Espresso100
import app.relay.chat.ui.theme.Espresso200
import app.relay.chat.ui.theme.Espresso400
import app.relay.chat.ui.theme.Espresso500
import app.relay.chat.ui.theme.Espresso700
import app.relay.chat.ui.theme.Espresso900
import app.relay.chat.ui.theme.Espresso950
import app.relay.chat.ui.theme.Inter
import app.relay.chat.ui.theme.JetBrainsMono
import app.relay.chat.ui.theme.PlusJakartaSans
import app.relay.chat.ui.theme.SurfaceLow
import app.relay.chat.ui.theme.SurfaceLowest

/**
 * ModalNavigationDrawer content sheet on SurfaceLow (#FDFBF9).
 * - Relay header with circular close button.
 * - Full-width Espresso900 "New chat" pill button.
 * - 16.dp rounded "Search chats..." input bar.
 * - LazyColumn of conversations grouped under uppercase TODAY, YESTERDAY, PREVIOUS 7 DAYS, EARLIER headers,
 *   highlighting the active chat in Espresso100.
 * - Pinned footer with "Settings & Preferences" outlined button.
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
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header: Relay Brand & Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Relay",
                    fontFamily = PlusJakartaSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Espresso950
                )

                Surface(
                    onClick = onCloseDrawer,
                    shape = CircleShape,
                    color = Espresso100,
                    border = BorderStroke(1.dp, Espresso200),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close navigation drawer",
                            tint = Espresso900,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Full-width Espresso900 New Chat Pill Button
            Surface(
                onClick = {
                    onNewChat()
                    onCloseDrawer()
                },
                shape = CircleShape,
                color = Espresso900,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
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

            Spacer(modifier = Modifier.height(12.dp))

            // 16.dp Rounded Search Chats Input
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Espresso100,
                border = BorderStroke(1.dp, Espresso200),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Espresso400,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = chatState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(
                            fontFamily = Inter,
                            fontSize = 13.5.sp,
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
                                        fontSize = 13.5.sp,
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
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Espresso500,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Grouped Conversation History List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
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
                            item(key = "header_${group.title}") {
                                Text(
                                    text = group.title.uppercase(),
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

            // Divider & Pinned Footer: Settings & Preferences
            HorizontalDivider(
                color = Espresso200,
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            Surface(
                onClick = {
                    onOpenSettings()
                    onCloseDrawer()
                },
                shape = RoundedCornerShape(16.dp),
                color = SurfaceLowest,
                border = BorderStroke(1.dp, Espresso200),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = Espresso700,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Settings & Preferences",
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = Espresso900
                    )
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
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) Espresso100 else Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (chat.pinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Pinned",
                    tint = Espresso700,
                    modifier = Modifier
                        .size(14.dp)
                        .padding(end = 2.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }

            Text(
                text = if (chat.title.isNullOrBlank()) "New chat" else chat.title,
                fontFamily = PlusJakartaSans,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 13.5.sp,
                color = if (isActive) Espresso950 else Espresso900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Chat options",
                        tint = Espresso400,
                        modifier = Modifier.size(15.dp)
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
