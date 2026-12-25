package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.firebase.NexoraAuthManager
import com.example.data.firebase.authStateFlow
import com.example.data.model.PublicProfile
import com.example.data.model.ReportTargetType
import com.example.data.model.UiState
import com.example.data.model.buildPairId
import com.example.data.repository.NexoraRepository
import com.example.ui.components.MatchCelebrationDialog
import com.example.ui.screens.AdminModerationScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LegalInfoScreen
import com.example.ui.screens.LikesScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PremiumScreen
import com.example.ui.screens.ProfileDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.LuminousCyan
import com.example.viewmodel.ChatViewModel
import com.example.viewmodel.MatchDisplayItem
import com.example.viewmodel.NexoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class NexoraTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    DISCOVER("Discover", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    LIKES("Likes", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_likes"),
    MATCHES("Matches", Icons.Filled.People, Icons.Outlined.PeopleOutline, "nav_matches"),
    MESSAGES("Messages", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_messages"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.PersonOutline, "nav_profile"),
}

sealed interface SecondaryScreen {
    data class ProfileDetail(val profile: PublicProfile) : SecondaryScreen
    data class Chat(val matchId: String, val peerUid: String, val peerName: String, val peerPhotoUrl: String?) : SecondaryScreen
    data object Premium : SecondaryScreen
    data object Legal : SecondaryScreen
    data object Moderation : SecondaryScreen
}

@Composable
fun NexoraApp(
    darkThemeEnabled: Boolean,
    onboardingSeen: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onMarkOnboardingSeen: () -> Unit,
) {
    var showSplash by remember { mutableStateOf(true) }
    var showLegalPreAuth by remember { mutableStateOf(false) }

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    when {
        showSplash -> SplashScreen(onFinished = { showSplash = false })
        showLegalPreAuth -> LegalInfoScreen(onBack = { showLegalPreAuth = false })
        !onboardingSeen -> OnboardingScreen(onComplete = onMarkOnboardingSeen)
        currentUser == null -> AuthScreen(onAuthSuccess = {})
        else -> {
            val user = currentUser!!
            key(user.uid) {
                AuthenticatedNexoraHost(
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    isEmailVerified = user.isEmailVerified,
                    darkThemeEnabled = darkThemeEnabled,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onOpenLegalFallback = { showLegalPreAuth = true },
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedNexoraHost(
    currentUserId: String,
    userEmail: String,
    isEmailVerified: Boolean,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenLegalFallback: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NexoraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                NexoraViewModel(
                    repository = NexoraRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    isEmailVerified = isEmailVerified,
                )
            }
        },
    )

    val accountState by viewModel.userAccountState.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val matchPopup by viewModel.matchPopup.collectAsStateWithLifecycle()
    val favoritesState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchDisplayState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(NexoraTab.DISCOVER) }
    var secondaryScreen by remember { mutableStateOf<SecondaryScreen?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val doSignOut: () -> Unit = {
        NexoraAuthManager.signOut(credentialManager, scope)
    }

    // Loading state until account & profile resolve
    if (accountState is UiState.Loading || myProfileState is UiState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = LuminousCyan)
        }
        return
    }

    val account = (accountState as? UiState.Success)?.data
    val myProfile = (myProfileState as? UiState.Success)?.data

    // Gate behind mandatory 18+ verification & profile setup
    if (account == null || !account.onboardingCompleted || !account.ageVerified || myProfile == null) {
        if (secondaryScreen is SecondaryScreen.Legal) {
            LegalInfoScreen(onBack = { secondaryScreen = null })
        } else {
            ProfileSetupScreen(
                viewModel = viewModel,
                onCompleted = {},
                onOpenLegal = { secondaryScreen = SecondaryScreen.Legal },
                onSignOut = doSignOut,
            )
        }
        return
    }

    val openChat: (MatchDisplayItem) -> Unit = { item ->
        secondaryScreen = SecondaryScreen.Chat(
            matchId = item.match.id,
            peerUid = item.peerUid,
            peerName = item.peerProfile?.displayName ?: "Member",
            peerPhotoUrl = item.peerProfile?.photoUrls?.firstOrNull(),
        )
    }

    val openProfileByUid: (String) -> Unit = { uid ->
        scope.launch {
            val loaded = viewModel.repository.getPublicProfile(uid)
            if (loaded != null) {
                secondaryScreen = SecondaryScreen.ProfileDetail(loaded)
            } else {
                viewModel.emitMessage("Profile is unavailable or hidden.")
            }
        }
    }

    val currentSecondary = secondaryScreen
    if (currentSecondary != null) {
        when (currentSecondary) {
            is SecondaryScreen.ProfileDetail -> {
                val favs = (favoritesState as? UiState.Success)?.data ?: emptyList()
                val isFav = favs.any { it.targetUid == currentSecondary.profile.userId }
                ProfileDetailScreen(
                    profile = currentSecondary.profile,
                    isFavorite = isFav,
                    viewModel = viewModel,
                    onBack = { secondaryScreen = null },
                )
            }
            is SecondaryScreen.Chat -> {
                val chatVm: ChatViewModel = viewModel(
                    key = "${currentUserId}_${currentSecondary.matchId}",
                    factory = viewModelFactory {
                        initializer {
                            ChatViewModel(
                                repository = viewModel.repository,
                                matchId = currentSecondary.matchId,
                                currentUserId = currentUserId,
                            )
                        }
                    },
                )
                ChatScreen(
                    chatViewModel = chatVm,
                    peerUid = currentSecondary.peerUid,
                    peerName = currentSecondary.peerName,
                    peerPhotoUrl = currentSecondary.peerPhotoUrl,
                    readReceiptsEnabled = account.readReceiptsEnabled,
                    onBack = { secondaryScreen = null },
                    onBlockPeer = {
                        viewModel.blockUser(currentSecondary.peerUid)
                        secondaryScreen = null
                    },
                    onUnmatch = {
                        viewModel.unmatch(currentSecondary.matchId)
                        secondaryScreen = null
                    },
                    onReportPeer = { reason, details ->
                        viewModel.submitReport(
                            targetUid = currentSecondary.peerUid,
                            targetType = ReportTargetType.PROFILE,
                            targetRefId = currentSecondary.peerUid,
                            reason = reason,
                            details = details,
                        )
                    },
                    onShowNotice = { viewModel.emitMessage(it) },
                )
            }
            is SecondaryScreen.Premium -> PremiumScreen(onBack = { secondaryScreen = null })
            is SecondaryScreen.Legal -> LegalInfoScreen(onBack = { secondaryScreen = null })
            is SecondaryScreen.Moderation -> AdminModerationScreen(
                viewModel = viewModel,
                onBack = { secondaryScreen = null },
            )
        }
        return
    }

    val totalUnread = ((matchesState as? UiState.Success)?.data ?: emptyList()).sumOf { it.unreadCount }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        NexoraTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    if (tab == NexoraTab.MESSAGES && totalUnread > 0) {
                                        BadgedBox(badge = { Badge { Text(totalUnread.coerceAtMost(99).toString()) } }) {
                                            Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding(),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        NexoraTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label)
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        NexoraTab.DISCOVER -> DiscoverScreen(
                            viewModel = viewModel,
                            onOpenProfile = { secondaryScreen = SecondaryScreen.ProfileDetail(it) },
                            onGoToProfileEdit = { activeTab = NexoraTab.PROFILE },
                        )
                        NexoraTab.LIKES -> LikesScreen(
                            viewModel = viewModel,
                            onOpenProfileByUid = openProfileByUid,
                            onOpenPremium = { secondaryScreen = SecondaryScreen.Premium },
                        )
                        NexoraTab.MATCHES -> MatchesScreen(
                            viewModel = viewModel,
                            onOpenChat = openChat,
                            onOpenProfileByUid = openProfileByUid,
                        )
                        NexoraTab.MESSAGES -> MessagesScreen(
                            viewModel = viewModel,
                            onOpenChat = openChat,
                        )
                        NexoraTab.PROFILE -> ProfileScreen(
                            viewModel = viewModel,
                            darkThemeEnabled = darkThemeEnabled,
                            onToggleDarkTheme = onToggleDarkTheme,
                            onOpenPremium = { secondaryScreen = SecondaryScreen.Premium },
                            onOpenLegal = { secondaryScreen = SecondaryScreen.Legal },
                            onOpenModeration = { secondaryScreen = SecondaryScreen.Moderation },
                            onSignOut = doSignOut,
                            onAccountDeleted = doSignOut,
                        )
                    }
                }
            }
        }
    }

    val matchedPeer = matchPopup
    if (matchedPeer != null) {
        MatchCelebrationDialog(
            peer = matchedPeer,
            onMessageNow = {
                viewModel.dismissMatchPopup()
                secondaryScreen = SecondaryScreen.Chat(
                    matchId = buildPairId(currentUserId, matchedPeer.userId),
                    peerUid = matchedPeer.userId,
                    peerName = matchedPeer.displayName,
                    peerPhotoUrl = matchedPeer.photoUrls.firstOrNull(),
                )
            },
            onDismiss = { viewModel.dismissMatchPopup() },
        )
    }
}
