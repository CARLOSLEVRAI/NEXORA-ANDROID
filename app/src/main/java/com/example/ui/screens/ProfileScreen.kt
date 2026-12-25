package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Gender
import com.example.data.model.LookingFor
import com.example.data.model.UiState
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.NexoraGradients
import com.example.viewmodel.NexoraViewModel

@Composable
fun ProfileScreen(
    viewModel: NexoraViewModel,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenPremium: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenModeration: () -> Unit,
    onSignOut: () -> Unit,
    onAccountDeleted: () -> Unit,
) {
    val myProfileState by viewModel.myProfileState.collectAsStateWithLifecycle()
    val accountState by viewModel.userAccountState.collectAsStateWithLifecycle()
    val blocksState by viewModel.blocksState.collectAsStateWithLifecycle()

    var showEditDialog by remember { mutableStateOf(false) }
    var showGalleryDialog by remember { mutableStateOf(false) }
    var showBlocksDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    val googlePhotoUrl = remember {
        Firebase.auth.currentUser?.photoUrl?.toString()?.takeIf { it.startsWith("https://") && it.length <= 500 }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            viewModel.emitMessage("Notification permission denied. You can enable it in Android Settings.")
        }
    }

    val profile = (myProfileState as? UiState.Success)?.data
    val account = (accountState as? UiState.Success)?.data
    val blocks = (blocksState as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge)

        // Hero Profile Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                UserAvatar(
                    photoUrl = profile?.photoUrls?.firstOrNull(),
                    displayName = profile?.displayName ?: "Member",
                    size = 86.dp,
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (profile != null) "${profile.displayName}, ${profile.age}" else "Loading...",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    if (profile?.verified == true) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = LuminousCyan)
                    }
                }
                if (profile != null) {
                    Text(
                        text = "${Gender.fromWire(profile.gender).label} • Looking for ${LookingFor.fromWire(profile.lookingFor).label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (profile.bio.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("profile_edit_button"),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Profile")
                    }
                    OutlinedButton(
                        onClick = { showGalleryDialog = true },
                        modifier = Modifier.testTag("profile_gallery_button"),
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery (${profile?.photoUrls?.size ?: 0}/6)")
                    }
                }
            }
        }

        // Nexora Plus Banner
        Surface(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenPremium)
                .testTag("profile_premium_card"),
        ) {
            Row(
                modifier = Modifier
                    .background(NexoraGradients.premiumGold)
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nexora Plus", style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold))
                    Text("Subscription-ready • Pending Play Billing setup", style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.85f)))
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
            }
        }

        // Privacy & Discovery Controls
        if (profile != null) {
            SettingsCard(title = "Privacy & Visibility") {
                SettingToggle("Visible in Discover", profile.discoverable) {
                    viewModel.updateProfile(mapOf("discoverable" to it))
                }
                SettingToggle("Show approximate distance", profile.showDistance) {
                    viewModel.updateProfile(mapOf("showDistance" to it))
                }
                SettingToggle("Show online status", profile.showOnlineStatus) {
                    viewModel.updateProfile(mapOf("showOnlineStatus" to it))
                }
                SettingToggle("Show my age", profile.showAge) {
                    viewModel.updateProfile(mapOf("showAge" to it))
                }
                SettingToggle("Show my city", profile.showCity) {
                    viewModel.updateProfile(mapOf("showCity" to it))
                }
            }
        }

        // Appearance & Notifications
        SettingsCard(title = "Appearance & Notifications") {
            SettingToggle("Dark midnight theme", darkThemeEnabled, icon = Icons.Outlined.DarkMode) {
                onToggleDarkTheme(it)
                viewModel.updatePreferences(mapOf("darkThemeEnabled" to it))
            }
            if (account != null) {
                SettingToggle("New message alerts", account.notifyMessages, icon = Icons.Outlined.Notifications) {
                    if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.updatePreferences(mapOf("notifyMessages" to it))
                }
                SettingToggle("New match alerts", account.notifyMatches) {
                    viewModel.updatePreferences(mapOf("notifyMatches" to it))
                }
                SettingToggle("New like alerts", account.notifyLikes) {
                    viewModel.updatePreferences(mapOf("notifyLikes" to it))
                }
                SettingToggle("Security & account alerts", account.notifySecurity) {
                    viewModel.updatePreferences(mapOf("notifySecurity" to it))
                }
                SettingToggle("Read receipts", account.readReceiptsEnabled) {
                    viewModel.updatePreferences(mapOf("readReceiptsEnabled" to it))
                }
            }
        }

        // Safety, Moderation & Legal
        SettingsCard(title = "Safety & Legal") {
            SettingNavRow("Blocked Accounts (${blocks.size})", Icons.Outlined.Block) {
                showBlocksDialog = true
            }
            SettingNavRow("Policies & 18+ Safety Guide", Icons.Outlined.Description, onClick = onOpenLegal)
            if (viewModel.isAdmin) {
                SettingNavRow(
                    "Moderation Center (Admin)",
                    Icons.Filled.AdminPanelSettings,
                    tint = LuminousCyan,
                    onClick = onOpenModeration,
                )
            }
        }

        // Sign Out & Account Deletion
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("profile_sign_out_button"),
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Sign Out")
        }

        TextButton(
            onClick = { showDeleteDialog = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_delete_account_button"),
        ) {
            Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Delete Account & Data")
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showEditDialog && profile != null) {
        var editName by remember { mutableStateOf(profile.displayName) }
        var editCity by remember { mutableStateOf(profile.city) }
        var editBio by remember { mutableStateOf(profile.bio) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { if (it.length <= 40) editName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = editCity,
                        onValueChange = { if (it.length <= 60) editCity = it },
                        label = { Text("City / Area") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { if (it.length <= 300) editBio = it },
                        label = { Text("Bio (${editBio.length}/300)") },
                        maxLines = 4,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.trim().length >= 2) {
                            viewModel.updateProfile(
                                mapOf(
                                    "displayName" to editName.trim(),
                                    "city" to editCity.trim(),
                                    "bio" to editBio.trim(),
                                )
                            )
                            showEditDialog = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showGalleryDialog && profile != null) {
        var newPhotoUrl by remember { mutableStateOf("") }
        var urlError by remember { mutableStateOf<String?>(null) }
        val currentPhotos = profile.photoUrls.filter { it.startsWith("https://") }

        AlertDialog(
            onDismissRequest = { showGalleryDialog = false },
            title = { Text("Manage Gallery (${currentPhotos.size}/6)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Free plan mode: add up to 6 HTTPS photo links (no Blaze billing required). First photo is your main card photo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (googlePhotoUrl != null && googlePhotoUrl !in currentPhotos && currentPhotos.size < 6) {
                        OutlinedButton(
                            onClick = {
                                val updated = (listOf(googlePhotoUrl) + currentPhotos).take(6)
                                viewModel.updateProfile(mapOf("photoUrls" to updated), "Google photo added")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Use My Google Photo")
                        }
                    }
                    OutlinedTextField(
                        value = newPhotoUrl,
                        onValueChange = {
                            newPhotoUrl = it
                            urlError = null
                        },
                        label = { Text("HTTPS Image URL") },
                        placeholder = { Text("https://example.com/photo.jpg") },
                        singleLine = true,
                        isError = urlError != null,
                        supportingText = urlError?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gallery_url_input"),
                    )
                    Button(
                        enabled = currentPhotos.size < 6 && newPhotoUrl.isNotBlank(),
                        onClick = {
                            val clean = newPhotoUrl.trim()
                            when {
                                !clean.startsWith("https://") -> urlError = "Link must start with https://"
                                clean.length > 500 -> urlError = "URL must be 500 characters or fewer"
                                clean in currentPhotos -> urlError = "Photo already in your gallery"
                                else -> {
                                    viewModel.updateProfile(
                                        mapOf("photoUrls" to (currentPhotos + clean).take(6)),
                                        "Photo added to gallery",
                                    )
                                    newPhotoUrl = ""
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gallery_add_button"),
                    ) {
                        Text(if (currentPhotos.size >= 6) "Gallery Full (6/6)" else "Add Photo Link")
                    }
                    if (currentPhotos.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        currentPhotos.forEachIndexed { idx, url ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Gallery photo ${idx + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (idx == 0) "Main Photo" else "Photo ${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                        if (idx > 0) {
                                            TextButton(
                                                onClick = {
                                                    val reordered = listOf(url) + currentPhotos.filterIndexed { i, _ -> i != idx }
                                                    viewModel.updateProfile(mapOf("photoUrls" to reordered), "Main photo updated")
                                                },
                                            ) { Text("Set Main") }
                                        }
                                    }
                                    TextButton(
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        onClick = {
                                            val updated = currentPhotos.filterIndexed { i, _ -> i != idx }
                                            viewModel.updateProfile(mapOf("photoUrls" to updated), "Photo removed")
                                        },
                                    ) { Text("Remove") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGalleryDialog = false }) { Text("Done") }
            },
        )
    }

    if (showBlocksDialog) {
        AlertDialog(
            onDismissRequest = { showBlocksDialog = false },
            title = { Text("Blocked Accounts") },
            text = {
                if (blocks.isEmpty()) {
                    Text("You haven't blocked any accounts.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blocks.forEach { b ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(b.blockedUid.take(16) + "...", style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { viewModel.unblockUser(b.blockedUid) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlocksDialog = false }) { Text("Done") }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteDialog = false },
            icon = { Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete Account Permanently?") },
            text = {
                Text("This removes your public profile, favorites, blocks, likes, and private account record from Nexora. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    enabled = !isDeleting,
                    onClick = {
                        isDeleting = true
                        viewModel.deleteAccount { ok, err ->
                            isDeleting = false
                            if (ok) {
                                showDeleteDialog = false
                                onAccountDeleted()
                            } else {
                                viewModel.emitMessage(err ?: "Could not delete account")
                            }
                        }
                    },
                ) {
                    if (isDeleting) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(enabled = !isDeleting, onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun SettingToggle(
    label: String,
    checked: Boolean,
    icon: ImageVector? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
            }
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingNavRow(
    label: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
