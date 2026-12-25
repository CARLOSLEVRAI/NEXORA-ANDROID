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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.UiState
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LuminousCyan
import com.example.viewmodel.MatchDisplayItem
import com.example.viewmodel.NexoraViewModel

@Composable
fun MessagesScreen(
    viewModel: NexoraViewModel,
    onOpenChat: (MatchDisplayItem) -> Unit,
) {
    val matchesState by viewModel.matchDisplayState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Text(
            text = "Messages",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        when (val state = matchesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LuminousCyan)
            }
            is UiState.Error -> NexoraEmptyState(
                icon = Icons.AutoMirrored.Outlined.Chat,
                title = "Couldn't load conversations",
                message = state.message,
            )
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        NexoraEmptyState(
                            icon = Icons.AutoMirrored.Outlined.Chat,
                            title = "No conversations yet",
                            message = "Your real-time private chats appear here as soon as you match with someone.",
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.data, key = { it.match.id }) { item ->
                            val name = item.peerProfile?.displayName ?: "Member"
                            val photo = item.peerProfile?.photoUrls?.firstOrNull()
                            val isPeerTyping = if (viewModel.currentUserId == item.match.userAId) {
                                item.match.typingB
                            } else {
                                item.match.typingA
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(item) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    UserAvatar(
                                        photoUrl = photo,
                                        displayName = name,
                                        size = 54.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                        Text(
                                            text = when {
                                                isPeerTyping -> "Typing..."
                                                item.match.lastMessageText.isBlank() -> "New match — say hello!"
                                                else -> item.match.lastMessageText
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isPeerTyping) LuminousCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (item.unreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(ElectricViolet),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = item.unreadCount.coerceAtMost(99).toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                ),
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
    }
}
