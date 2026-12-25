package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.location.ApproxLocationHelper
import com.example.data.model.DiscoverMode
import com.example.data.model.LikeAction
import com.example.data.model.LookingFor
import com.example.data.model.NexoraConstants
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.ui.components.NexoraBrandLogoMark
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.ProfileGridCard
import com.example.ui.components.UserAvatar
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.LuminousCyan
import com.example.viewmodel.DiscoveryCardItem
import com.example.viewmodel.NexoraViewModel
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    viewModel: NexoraViewModel,
    onOpenProfile: (PublicProfile) -> Unit,
    onGoToProfileEdit: () -> Unit,
) {
    val cardsState by viewModel.discoverCardsState.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val lastPassed by viewModel.lastPassedProfile.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    var showMapView by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NexoraBrandLogoMark(size = 30.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "NEXORA",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (lastPassed != null) {
                    IconButton(
                        onClick = { viewModel.undoLastPass() },
                        modifier = Modifier.testTag("discover_undo_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo last pass",
                            tint = LuminousCyan,
                        )
                    }
                }
                IconButton(
                    onClick = { showMapView = !showMapView },
                    modifier = Modifier.testTag("discover_toggle_map_button"),
                ) {
                    Icon(
                        imageVector = if (showMapView) Icons.Filled.GridView else Icons.Outlined.Radar,
                        contentDescription = if (showMapView) "Switch to grid view" else "Switch to zone radar map",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = { viewModel.refreshPresence() },
                    modifier = Modifier.testTag("discover_refresh_button"),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Refresh nearby profiles",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                IconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.testTag("discover_filter_button"),
                ) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "Open discovery filters",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = filters.query,
            onValueChange = { q -> viewModel.updateFilters { it.copy(query = q) } },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text("Search name, city, or interest...") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("discover_search_input"),
        )

        Spacer(Modifier.height(10.dp))

        // Quick Mode Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(DiscoverMode.entries) { mode ->
                FilterChip(
                    selected = filters.mode == mode,
                    onClick = { viewModel.updateFilters { it.copy(mode = mode) } },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("discover_mode_${mode.name.lowercase()}"),
                )
            }
            if (filters.selectedInterest != null) {
                item {
                    FilterChip(
                        selected = true,
                        onClick = { viewModel.updateFilters { it.copy(selectedInterest = null) } },
                        label = { Text("${filters.selectedInterest} ×") },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (val state = cardsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LuminousCyan)
                }
            }
            is UiState.Error -> {
                NexoraEmptyState(
                    icon = Icons.Outlined.Explore,
                    title = "Unable to load nearby",
                    message = state.message,
                    ctaLabel = "Retry",
                    onCtaClick = { viewModel.refreshPresence() },
                )
            }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        NexoraEmptyState(
                            icon = Icons.Outlined.Explore,
                            title = "No profiles in this zone yet",
                            message = "Nexora only shows real verified adult accounts—never fake profiles. Adjust your filters or invite someone to join your zone.",
                            ctaLabel = "Update My Profile",
                            onCtaClick = onGoToProfileEdit,
                        )
                    }
                } else if (showMapView) {
                    ApproximateZoneRadarView(
                        items = state.data,
                        onSelectProfile = onOpenProfile,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 158.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.data, key = { it.profile.userId }) { cardItem ->
                            ProfileGridCard(
                                item = cardItem,
                                onOpen = { onOpenProfile(cardItem.profile) },
                                onLike = {
                                    viewModel.likeOrPass(cardItem.profile, LikeAction.LIKE)
                                },
                                onFavorite = {
                                    viewModel.toggleFavorite(cardItem.profile, cardItem.isFavorite)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Discovery Filters", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { viewModel.resetFilters() }) { Text("Reset") }
                }

                Column {
                    Text(
                        "Age range: ${filters.minAge} – ${filters.maxAge}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    RangeSlider(
                        value = filters.minAge.toFloat()..filters.maxAge.toFloat(),
                        onValueChange = { range ->
                            viewModel.updateFilters {
                                it.copy(
                                    minAge = range.start.roundToInt().coerceAtLeast(18),
                                    maxAge = range.endInclusive.roundToInt().coerceAtMost(99),
                                )
                            }
                        },
                        valueRange = 18f..80f,
                    )
                }

                Column {
                    Text(
                        "Max approximate distance: ${filters.maxDistanceKm} km",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Slider(
                        value = filters.maxDistanceKm.toFloat(),
                        onValueChange = { dist ->
                            viewModel.updateFilters { it.copy(maxDistanceKm = dist.roundToInt()) }
                        },
                        valueRange = 5f..250f,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Show me", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LookingFor.entries.forEach { lf ->
                            FilterChip(
                                selected = filters.genderFilter == lf,
                                onClick = { viewModel.updateFilters { it.copy(genderFilter = lf) } },
                                label = { Text(lf.label) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Interest", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        NexoraConstants.INTEREST_OPTIONS.forEach { tag ->
                            val selected = filters.selectedInterest == tag
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    viewModel.updateFilters {
                                        it.copy(selectedInterest = if (selected) null else tag)
                                    }
                                },
                                label = { Text(tag) },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f),
                    ) { Text("Close") }
                    Button(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("apply_filters_button"),
                    ) { Text("Apply") }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Privacy-preserving approximate zone radar map.
 * Displays distance rings only — NEVER exact GPS pins or street addresses.
 */
@Composable
private fun ApproximateZoneRadarView(
    items: List<DiscoveryCardItem>,
    onSelectProfile: (PublicProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Approximate Zone Radar", style = MaterialTheme.typography.titleLarge)
            Text(
                "Privacy-safe rings show general proximity only. Exact GPS coordinates are never exposed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val maxRadiusPx = constraints.maxWidth.coerceAtMost(constraints.maxHeight) / 2.2f
                val density = androidx.compose.ui.platform.LocalDensity.current
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val base = size.minDimension / 2.2f
                    listOf(0.32f, 0.62f, 0.92f).forEachIndexed { idx, factor ->
                        drawCircle(
                            color = (if (idx == 0) LuminousCyan else ElectricViolet).copy(alpha = 0.28f),
                            radius = base * factor,
                            center = center,
                            style = Stroke(width = 2f),
                        )
                    }
                    drawCircle(color = LuminousCyan, radius = 10f, center = center)
                }

                // Place nearby users evenly along ring corresponding to approximate distance
                items.take(12).forEachIndexed { index, item ->
                    val angleRad = (index * 53.0) * (Math.PI / 180.0)
                    val ringFraction = when {
                        item.distanceKm == null -> 0.72f
                        item.distanceKm < 10.0 -> 0.34f
                        item.distanceKm < 40.0 -> 0.62f
                        else -> 0.86f
                    }
                    val offsetX = (cos(angleRad) * maxRadiusPx * ringFraction).roundToInt()
                    val offsetY = (sin(angleRad) * maxRadiusPx * ringFraction).roundToInt()

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset { IntOffset(offsetX, offsetY) }
                            .clickable { onSelectProfile(item.profile) },
                    ) {
                        UserAvatar(
                            photoUrl = item.profile.photoUrls.firstOrNull(),
                            displayName = item.profile.displayName,
                            size = 44.dp,
                            showOnlineDot = true,
                            isOnline = item.isOnline,
                        )
                        Surface(
                            color = Color(0xCC0A0F1F),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = ApproxLocationHelper.formatApproxDistance(item.distanceKm),
                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
