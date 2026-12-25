package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.HeartBroken
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LuminousCyan
import com.example.viewmodel.MatchDisplayItem
import com.example.viewmodel.NexoraViewModel

@Composable
fun MatchesScreen(
    viewModel: NexoraViewModel,
    onOpenChat: (MatchDisplayItem) -> Unit,
    onOpenProfileByUid: (String) -> Unit,
) {
    val matchesState by viewModel.matchDisplayState.collectAsStateWithLifecycle()
    var unmatchTarget by remember { mutableStateOf<MatchDisplayItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Text(
            text = "Matches",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        when (val state = matchesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LuminousCyan)
            }
            is UiState.Error -> NexoraEmptyState(
                icon = Icons.Outlined.Favorite,
                title = "Couldn't load matches",
                message = state.message,
            )
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        NexoraEmptyState(
                            icon = Icons.Outlined.Favorite,
                            title = "No mutual matches yet",
                            message = "When you and someone nearby both like each other, your match unlocks here for private chat.",
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.data, key = { it.match.id }) { item ->
                            val name = item.peerProfile?.displayName ?: "Member"
                            val photo = item.peerProfile?.photoUrls?.firstOrNull()
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenProfileByUid(item.peerUid) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    UserAvatar(
                                        photoUrl = photo,
                                        displayName = name,
                                        size = 58.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (item.peerProfile?.showAge == true) {
                                                    "$name, ${item.peerProfile.age}"
                                                } else name,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            )
                                            if (item.peerProfile?.verified == true) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    Icons.Filled.Verified,
                                                    contentDescription = "Verified",
                                                    tint = LuminousCyan,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.match.lastMessageText.ifBlank { "Say hi and start a conversation!" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                    IconButton(onClick = { onOpenChat(item) }) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.Chat,
                                            contentDescription = "Message $name",
                                            tint = LuminousCyan,
                                        )
                                    }
                                    IconButton(onClick = { unmatchTarget = item }) {
                                        Icon(
                                            Icons.Outlined.HeartBroken,
                                            contentDescription = "Unmatch $name",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

    val pending = unmatchTarget
    if (pending != null) {
        val name = pending.peerProfile?.displayName ?: "this member"
        AlertDialog(
            onDismissRequest = { unmatchTarget = null },
            title = { Text("Unmatch $name?") },
            text = { Text("This closes the conversation permanently and cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.unmatch(pending.match.id)
                    unmatchTarget = null
                }) { Text("Unmatch") }
            },
            dismissButton = {
                TextButton(onClick = { unmatchTarget = null }) { Text("Cancel") }
            },
        )
    }
}
