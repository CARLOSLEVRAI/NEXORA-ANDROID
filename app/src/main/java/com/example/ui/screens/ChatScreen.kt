package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.data.model.MessageType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.data.model.MatchStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.UiState
import com.example.ui.components.SafetyReportDialog
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LuminousCyan
import com.example.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    chatViewModel: ChatViewModel,
    peerUid: String,
    peerName: String,
    peerPhotoUrl: String?,
    readReceiptsEnabled: Boolean,
    onBack: () -> Unit,
    onBlockPeer: () -> Unit,
    onUnmatch: () -> Unit,
    onReportPeer: (com.example.data.model.ReportReason, String) -> Unit,
    onShowNotice: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val matchState by chatViewModel.matchState.collectAsStateWithLifecycle()
    val messagesState by chatViewModel.messagesState.collectAsStateWithLifecycle()
    val errorBanner by chatViewModel.errorBanner.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showSharePhotoDialog by remember { mutableStateOf(false) }
    var selectedMessageForAction by remember { mutableStateOf<ChatMessage?>(null) }
    var reportMessageTarget by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messagesState) {
        val msgs = (messagesState as? UiState.Success)?.data ?: return@LaunchedEffect
        chatViewModel.markRead(readReceiptsEnabled)
        if (msgs.isNotEmpty()) {
            listState.animateScrollToItem(msgs.lastIndex)
        }
    }

    val match = (matchState as? UiState.Success)?.data
    val isPeerTyping = match?.let {
        if (chatViewModel.currentUserId == it.userAId) it.typingB else it.typingA
    } ?: false
    val isUnmatched = match?.status == MatchStatus.UNMATCHED.wireValue

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(photoUrl = peerPhotoUrl, displayName = peerName, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(peerName, style = MaterialTheme.typography.titleMedium)
                            if (isPeerTyping) {
                                Text(
                                    "typing...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuminousCyan,
                                )
                            } else if (isUnmatched) {
                                Text(
                                    "Conversation closed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("chat_menu_button"),
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Conversation safety menu")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Report $peerName") },
                                leadingIcon = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showReportDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Block $peerName") },
                                leadingIcon = { Icon(Icons.Filled.Block, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onBlockPeer()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Unmatch") },
                                onClick = {
                                    menuExpanded = false
                                    onUnmatch()
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            if (errorBanner != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(errorBanner ?: "", color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = { chatViewModel.clearError() }) { Text("OK") }
                    }
                }
            }

            when (val state = messagesState) {
                is UiState.Loading -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator(color = LuminousCyan) }

                is UiState.Error -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(state.message, color = MaterialTheme.colorScheme.error) }

                is UiState.Success -> {
                    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.data, key = { it.id }) { msg ->
                            val mine = msg.senderId == chatViewModel.currentUserId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
                            ) {
                                Surface(
                                    color = if (mine) ElectricViolet else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (mine) 18.dp else 4.dp,
                                        bottomEnd = if (mine) 4.dp else 18.dp,
                                    ),
                                    modifier = Modifier
                                        .widthIn(max = 280.dp)
                                        .clickable { selectedMessageForAction = msg },
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        if (msg.deleted) {
                                            Text(
                                                "Message deleted",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontStyle = FontStyle.Italic,
                                                    color = if (mine) Color.White.copy(alpha = 0.72f)
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                            )
                                        } else {
                                            if (msg.type == MessageType.PHOTO.wireValue && msg.mediaUrl.startsWith("https://")) {
                                                AsyncImage(
                                                    model = msg.mediaUrl,
                                                    contentDescription = msg.text.ifBlank { "Shared photo" },
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(4f / 3f)
                                                        .clip(RoundedCornerShape(12.dp)),
                                                )
                                                Spacer(Modifier.height(6.dp))
                                            }
                                            Text(
                                                msg.text,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    color = if (mine) Color.White
                                                    else MaterialTheme.colorScheme.onSurface,
                                                ),
                                            )
                                        }
                                        Spacer(Modifier.size(2.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier.align(Alignment.End),
                                        ) {
                                            val ts = msg.createdAt?.toDate()
                                            Text(
                                                text = if (ts != null) timeFormatter.format(ts) else "Now",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (mine) Color.White.copy(alpha = 0.7f)
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                            )
                                            if (mine) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = if (msg.deliveryStatus == "READ") Icons.Filled.DoneAll else Icons.Filled.Done,
                                                    contentDescription = msg.deliveryStatus,
                                                    tint = if (msg.deliveryStatus == "READ") LuminousCyan else Color.White.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isUnmatched) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { showSharePhotoDialog = true },
                            modifier = Modifier.testTag("chat_photo_button"),
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = "Share photo link")
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = {
                                if (it.length <= 1000) {
                                    draft = it
                                    chatViewModel.setTyping(it.isNotBlank())
                                }
                            },
                            placeholder = { Text("Message...") },
                            maxLines = 3,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input"),
                        )
                        IconButton(
                            onClick = {
                                val text = draft.trim()
                                if (text.isNotEmpty()) {
                                    chatViewModel.sendText(text)
                                    draft = ""
                                }
                            },
                            enabled = draft.isNotBlank(),
                            modifier = Modifier.testTag("chat_send_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send message",
                                tint = if (draft.isNotBlank()) LuminousCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    val actionMsg = selectedMessageForAction
    if (actionMsg != null) {
        val mine = actionMsg.senderId == chatViewModel.currentUserId
        AlertDialog(
            onDismissRequest = { selectedMessageForAction = null },
            title = { Text(if (mine) "Message Options" else "Safety Action") },
            text = { Text(if (mine) "Delete this message for both participants?" else "Report this message for moderation review?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (mine && !actionMsg.deleted) {
                            chatViewModel.deleteMessage(actionMsg.id)
                        } else if (!mine) {
                            reportMessageTarget = actionMsg
                        }
                        selectedMessageForAction = null
                    },
                ) {
                    Icon(
                        if (mine) Icons.Filled.Delete else Icons.Outlined.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (mine) "Delete" else "Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedMessageForAction = null }) { Text("Cancel") }
            },
        )
    }

    if (showReportDialog) {
        SafetyReportDialog(
            targetName = peerName,
            targetType = ReportTargetType.PROFILE,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onReportPeer(reason, details)
                showReportDialog = false
            },
        )
    }

    if (showSharePhotoDialog) {
        var imageUrl by remember { mutableStateOf("") }
        var caption by remember { mutableStateOf("") }
        var urlError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showSharePhotoDialog = false },
            title = { Text("Share Photo (HTTPS)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Free plan mode: share an HTTPS image link. Recipients can tap any image to report inappropriate content.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = {
                            imageUrl = it
                            urlError = null
                        },
                        label = { Text("HTTPS Image URL") },
                        placeholder = { Text("https://example.com/image.jpg") },
                        singleLine = true,
                        isError = urlError != null,
                        supportingText = urlError?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { if (it.length <= 280) caption = it },
                        label = { Text("Optional caption") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = imageUrl.trim()
                        when {
                            !clean.startsWith("https://") -> urlError = "URL must start with https://"
                            clean.length > 500 -> urlError = "URL must be 500 characters or fewer"
                            else -> {
                                chatViewModel.sendPhoto(clean, caption)
                                showSharePhotoDialog = false
                            }
                        }
                    },
                ) { Text("Send Photo") }
            },
            dismissButton = {
                TextButton(onClick = { showSharePhotoDialog = false }) { Text("Cancel") }
            },
        )
    }

    val msgToReport = reportMessageTarget
    if (msgToReport != null) {
        SafetyReportDialog(
            targetName = "$peerName's message",
            targetType = if (msgToReport.type == MessageType.PHOTO.wireValue) ReportTargetType.IMAGE else ReportTargetType.MESSAGE,
            onDismiss = { reportMessageTarget = null },
            onSubmit = { reason, details ->
                chatViewModel.reportMessage(peerUid, msgToReport.id, reason, details)
                onShowNotice("Content reported for moderation review")
                reportMessageTarget = null
            },
        )
    }
}
