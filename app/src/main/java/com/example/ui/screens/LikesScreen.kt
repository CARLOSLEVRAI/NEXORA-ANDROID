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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.billing.BillingConfig
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.RoseAccent
import com.example.viewmodel.NexoraViewModel

@Composable
fun LikesScreen(
    viewModel: NexoraViewModel,
    onOpenProfileByUid: (String) -> Unit,
    onOpenPremium: () -> Unit,
) {
    val incomingState by viewModel.incomingLikesState.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Text(
            text = "Likes & Favorites",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Liked You") },
                modifier = Modifier.testTag("likes_tab_incoming"),
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Favorites") },
                modifier = Modifier.testTag("likes_tab_favorites"),
            )
        }

        if (selectedTab == 0) {
            // Honest Play Billing notice banner for full "See Who Liked You" unlock
            if (!BillingConfig.IS_BILLING_CONFIGURED) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .clickable(onClick = onOpenPremium),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = LuminousCyan)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Nexora Plus • Pending Billing", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Google Play Billing is not configured yet. Tap to view subscription readiness.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            when (val state = incomingState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LuminousCyan)
                }
                is UiState.Error -> NexoraEmptyState(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = "Couldn't load likes",
                    message = state.message,
                )
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            NexoraEmptyState(
                                icon = Icons.Outlined.FavoriteBorder,
                                title = "No likes yet",
                                message = "When someone likes your profile, they'll appear here so you can match instantly.",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.data, key = { it.id.ifBlank { it.fromUid } }) { like ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenProfileByUid(like.fromUid) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        UserAvatar(
                                            photoUrl = like.fromPhotoUrl,
                                            displayName = like.fromDisplayName,
                                            size = 56.dp,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${like.fromDisplayName}, ${like.fromAge}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            )
                                            Text(
                                                like.fromCity.ifBlank { "Nearby zone" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { viewModel.passByUid(like.fromUid) }) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Pass",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { viewModel.likeBackByUid(like.fromUid) }) {
                                            Icon(
                                                Icons.Filled.Favorite,
                                                contentDescription = "Like back",
                                                tint = RoseAccent,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            when (val state = favoritesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LuminousCyan)
                }
                is UiState.Error -> NexoraEmptyState(
                    icon = Icons.Outlined.StarOutline,
                    title = "Couldn't load favorites",
                    message = state.message,
                )
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            NexoraEmptyState(
                                icon = Icons.Outlined.StarOutline,
                                title = "No favorites saved",
                                message = "Tap the star on any profile in Discover to keep them close.",
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.data, key = { it.targetUid }) { fav ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenProfileByUid(fav.targetUid) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        UserAvatar(
                                            photoUrl = fav.photoUrl,
                                            displayName = fav.displayName,
                                            size = 56.dp,
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${fav.displayName}, ${fav.age}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            )
                                            Text(
                                                fav.city.ifBlank { "Saved favorite" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.toggleFavorite(
                                                    PublicProfile(
                                                        userId = fav.targetUid,
                                                        displayName = fav.displayName,
                                                        age = fav.age,
                                                        city = fav.city,
                                                    ),
                                                    isFavorite = true,
                                                )
                                            },
                                        ) {
                                            Icon(
                                                Icons.Filled.Star,
                                                contentDescription = "Remove favorite",
                                                tint = LuminousCyan,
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
