package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.location.ApproxLocationHelper
import com.example.data.model.Gender
import com.example.data.model.Intention
import com.example.data.model.LookingFor
import com.example.data.model.NexoraConstants
import com.example.ui.components.NexoraGradientButton
import com.example.ui.theme.LuminousCyan
import com.example.viewmodel.NexoraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(
    viewModel: NexoraViewModel,
    onCompleted: () -> Unit,
    onOpenLegal: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = remember { Firebase.auth.currentUser }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }

    var displayName by remember { mutableStateOf(currentUser?.displayName?.take(40).orEmpty()) }
    var birthYearText by remember { mutableStateOf("1995") }
    var gender by remember { mutableStateOf(Gender.MAN) }
    var lookingFor by remember { mutableStateOf(LookingFor.BOTH) }
    var intention by remember { mutableStateOf(Intention.DATING) }
    var city by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf("Coffee", "Travel")) }
    var selectedLanguages by remember { mutableStateOf(setOf("English")) }
    var approxLat by remember { mutableStateOf(0.0) }
    var approxLng by remember { mutableStateOf(0.0) }
    var hasLocation by remember { mutableStateOf(false) }
    var showDistance by remember { mutableStateOf(true) }
    var showOnlineStatus by remember { mutableStateOf(true) }
    var showAge by remember { mutableStateOf(true) }
    var showCity by remember { mutableStateOf(true) }
    var confirm18Plus by remember { mutableStateOf(false) }
    var acceptTerms by remember { mutableStateOf(false) }
    var photoUrlText by remember { mutableStateOf(currentUser?.photoUrl?.toString().orEmpty()) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coarseLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch {
                val zone = ApproxLocationHelper.getApproximateZone(context)
                if (zone != null) {
                    approxLat = zone.approxLat
                    approxLng = zone.approxLng
                    hasLocation = true
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Create Your Profile", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Mandatory 18+ verification & privacy setup",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onSignOut) { Text("Sign Out") }
            }

            // Free-tier profile photo (Google photo or HTTPS link)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val trimmedPhoto = photoUrlText.trim()
                        val isValidPhotoPreview = trimmedPhoto.startsWith("https://") && trimmedPhoto.length <= 500
                        if (isValidPhotoPreview) {
                            AsyncImage(
                                model = trimmedPhoto,
                                contentDescription = "Selected profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.AddAPhoto, contentDescription = null)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Profile Photo", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Uses your Google photo or any HTTPS image link. Manage up to 6 photos in Profile → Gallery.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = photoUrlText,
                        onValueChange = { if (it.length <= 500) photoUrlText = it },
                        label = { Text("Photo HTTPS URL (optional)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_photo_url_input"),
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 40) displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_name_input"),
            )

            OutlinedTextField(
                value = birthYearText,
                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) birthYearText = it },
                label = { Text("Birth Year (must be 18+)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                supportingText = {
                    val y = birthYearText.toIntOrNull()
                    if (y != null && currentYear - y < 18) {
                        Text("Nexora is strictly for adults aged 18+.", color = MaterialTheme.colorScheme.error)
                    } else if (y != null && y in 1900..2008) {
                        Text("Age shown on profile: ${currentYear - y}")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_birth_year_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("I am a", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g.label) },
                            modifier = Modifier.testTag("setup_gender_${g.wireValue.lowercase()}"),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("I want to meet", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LookingFor.entries.forEach { lf ->
                        FilterChip(
                            selected = lookingFor == lf,
                            onClick = { lookingFor = lf },
                            label = { Text(lf.label) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Relationship intention", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Intention.entries.forEach { item ->
                        FilterChip(
                            selected = intention == item,
                            onClick = { intention = item },
                            label = { Text(item.label) },
                        )
                    }
                }
            }

            OutlinedTextField(
                value = city,
                onValueChange = { if (it.length <= 60) city = it },
                label = { Text("City / Area (never exact address)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 300) bio = it },
                label = { Text("Short Bio (${bio.length}/300)") },
                minLines = 3,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            // Approximate Location Zone
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = LuminousCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("Approximate Zone", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            if (hasLocation) "Rounded ~5.5 km zone enabled (exact GPS discarded)."
                            else "Optional coarse location for nearby distance badges.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (ApproxLocationHelper.hasCoarseLocationPermission(context)) {
                                scope.launch {
                                    val zone = ApproxLocationHelper.getApproximateZone(context)
                                    if (zone != null) {
                                        approxLat = zone.approxLat
                                        approxLng = zone.approxLng
                                        hasLocation = true
                                    }
                                }
                            } else {
                                coarseLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                    ) {
                        Text(if (hasLocation) "Updated" else "Enable")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Interests (up to 12)", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    NexoraConstants.INTEREST_OPTIONS.forEach { tag ->
                        val selected = tag in selectedInterests
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedInterests = if (selected) selectedInterests - tag
                                else if (selectedInterests.size < 12) selectedInterests + tag
                                else selectedInterests
                            },
                            label = { Text(tag) },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Languages (up to 8)", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    NexoraConstants.LANGUAGE_OPTIONS.forEach { lang ->
                        val selected = lang in selectedLanguages
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedLanguages = if (selected) selectedLanguages - lang
                                else if (selectedLanguages.size < 8) selectedLanguages + lang
                                else selectedLanguages
                            },
                            label = { Text(lang) },
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Profile Visibility Controls", style = MaterialTheme.typography.titleMedium)
                    PrivacyToggleRow("Show approximate distance", showDistance) { showDistance = it }
                    PrivacyToggleRow("Show online status", showOnlineStatus) { showOnlineStatus = it }
                    PrivacyToggleRow("Show my age", showAge) { showAge = it }
                    PrivacyToggleRow("Show my city", showCity) { showCity = it }
                }
            }

            // Mandatory 18+ & Legal consent
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = LuminousCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Required Safety Verification", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = confirm18Plus,
                            onCheckedChange = { confirm18Plus = it },
                            modifier = Modifier.testTag("setup_age_checkbox"),
                        )
                        Text(
                            "I confirm that I am at least 18 years old.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = acceptTerms,
                            onCheckedChange = { acceptTerms = it },
                            modifier = Modifier.testTag("setup_terms_checkbox"),
                        )
                        Column {
                            Text(
                                "I accept the Terms of Service, Privacy Policy, and Community Guidelines.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(onClick = onOpenLegal) {
                                Text("Read policies")
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                )
            }

            NexoraGradientButton(
                text = "Save & Enter Nexora",
                loading = isSaving,
                testTag = "setup_submit_button",
                onClick = {
                    val birthYear = birthYearText.toIntOrNull()
                    val cleanedPhotoUrl = photoUrlText.trim()
                    when {
                        displayName.trim().length < 2 -> errorMessage = "Display name must be at least 2 characters."
                        birthYear == null || birthYear !in 1900..2008 || (currentYear - birthYear) < 18 ->
                            errorMessage = "You must enter a valid birth year confirming you are 18+."
                        cleanedPhotoUrl.isNotEmpty() && (!cleanedPhotoUrl.startsWith("https://") || cleanedPhotoUrl.length > 500) ->
                            errorMessage = "Photo link must start with https:// (or leave blank)."
                        !confirm18Plus -> errorMessage = "Please confirm that you are 18 years or older."
                        !acceptTerms -> errorMessage = "Please accept the Terms & Privacy Policy."
                        else -> {
                            errorMessage = null
                            isSaving = true
                            viewModel.completeOnboarding(
                                displayName = displayName,
                                birthYear = birthYear,
                                gender = gender.wireValue,
                                lookingFor = lookingFor.wireValue,
                                bio = bio,
                                city = city,
                                intention = intention.wireValue,
                                interests = selectedInterests.toList(),
                                languages = selectedLanguages.toList(),
                                approxLat = approxLat,
                                approxLng = approxLng,
                                hasLocation = hasLocation,
                                showDistance = showDistance,
                                showOnlineStatus = showOnlineStatus,
                                showAge = showAge,
                                showCity = showCity,
                                photoUrl = cleanedPhotoUrl.ifBlank { null },
                                onDone = { ok, err ->
                                    isSaving = false
                                    if (ok) onCompleted() else errorMessage = err
                                },
                            )
                        }
                    }
                },
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
