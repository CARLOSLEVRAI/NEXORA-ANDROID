package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Gender
import com.example.data.model.Intention
import com.example.data.model.LikeAction
import com.example.data.model.LookingFor
import com.example.data.model.PublicProfile
import com.example.data.model.ReportTargetType
import com.example.ui.components.SafetyReportDialog
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.NexoraGradients
import com.example.ui.theme.RoseAccent
import com.example.viewmodel.NexoraViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileDetailScreen(
    profile: PublicProfile,
    isFavorite: Boolean,
    viewModel: NexoraViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var showReportDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 110.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.85f),
            ) {
                val photos = profile.photoUrls.filter { it.startsWith("https://") }
                if (photos.isNotEmpty()) {
                    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { photos.size })
                    androidx.compose.foundation.pager.HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        AsyncImage(
                            model = photos[page],
                            contentDescription = "${profile.displayName} photo ${page + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (photos.size > 1) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 62.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            repeat(photos.size) { index ->
                                Box(
                                    modifier = Modifier
                                        .height(4.dp)
                                        .width(if (pagerState.currentPage == index) 26.dp else 14.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (pagerState.currentPage == index) Color.White
                                            else Color.White.copy(alpha = 0.4f)
                                        ),
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(ElectricViolet.copy(alpha = 0.7f), LuminousCyan.copy(alpha = 0.45f))
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            profile.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "N",
                            style = MaterialTheme.typography.displayLarge.copy(color = Color.White),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NexoraGradients.cardOverlay),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(color = Color(0x990A0F1F), shape = CircleShape) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = Color(0x990A0F1F), shape = CircleShape) {
                            IconButton(onClick = { showReportDialog = true }) {
                                Icon(Icons.Outlined.Shield, contentDescription = "Report profile", tint = Color.White)
                            }
                        }
                        Surface(color = Color(0x990A0F1F), shape = CircleShape) {
                            IconButton(onClick = {
                                viewModel.blockUser(profile.userId)
                                onBack()
                            }) {
                                Icon(Icons.Filled.Block, contentDescription = "Block user", tint = Color.White)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (profile.showAge) "${profile.displayName}, ${profile.age}" else profile.displayName,
                            style = MaterialTheme.typography.displayMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        if (profile.verified) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = LuminousCyan)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (profile.showCity && profile.city.isNotBlank()) profile.city else "Approximate zone",
                            style = MaterialTheme.typography.bodyLarge.copy(color = Color.White.copy(alpha = 0.9f)),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DetailMeta("Gender", Gender.fromWire(profile.gender).label)
                        DetailMeta("Looking for", LookingFor.fromWire(profile.lookingFor).label)
                        DetailMeta("Intention", Intention.fromWire(profile.intention).label)
                    }
                }

                if (profile.bio.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("About", style = MaterialTheme.typography.titleLarge)
                        Text(profile.bio, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                if (profile.interests.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Interests", style = MaterialTheme.typography.titleLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            profile.interests.forEach { tag ->
                                AssistChip(onClick = {}, label = { Text(tag) })
                            }
                        }
                    }
                }

                if (profile.languages.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Languages", style = MaterialTheme.typography.titleLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            profile.languages.forEach { lang ->
                                AssistChip(onClick = {}, label = { Text(lang) })
                            }
                        }
                    }
                }
            }
        }

        // Bottom Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        viewModel.likeOrPass(profile, LikeAction.PASS)
                        onBack()
                    },
                    modifier = Modifier.testTag("detail_pass_button"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Pass", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                }
                IconButton(
                    onClick = { viewModel.toggleFavorite(profile, isFavorite) },
                    modifier = Modifier.testTag("detail_fav_button"),
                ) {
                    Icon(
                        if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favorite",
                        tint = LuminousCyan,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Surface(
                    color = RoseAccent,
                    shape = CircleShape,
                    modifier = Modifier.clip(CircleShape),
                ) {
                    IconButton(
                        onClick = {
                            viewModel.likeOrPass(profile, LikeAction.LIKE)
                            onBack()
                        },
                        modifier = Modifier.testTag("detail_like_button"),
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = "Like", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        SafetyReportDialog(
            targetName = profile.displayName,
            targetType = ReportTargetType.PROFILE,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                viewModel.submitReport(profile.userId, ReportTargetType.PROFILE, profile.userId, reason, details)
                showReportDialog = false
            },
        )
    }
}

@Composable
private fun DetailMeta(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
