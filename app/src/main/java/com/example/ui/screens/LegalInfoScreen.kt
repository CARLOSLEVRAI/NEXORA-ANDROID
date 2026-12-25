package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalInfoScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Safety & Policies") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            LegalSection(
                "18+ Strict Adult Policy",
                "Nexora is strictly for adults aged 18 and older. Both onboarding validation and Firestore security rules reject under-18 ages. Suspected minor accounts are suspended and removed immediately.",
            )
            LegalSection(
                "Privacy & Approximate Location",
                "Nexora only requests optional coarse location (ACCESS_COARSE_LOCATION). Coordinates are rounded to ~5.5 km zone buckets before saving so exact GPS coordinates and street addresses are never stored or shared. Personal account fields such as email are isolated in owner-only documents.",
            )
            LegalSection(
                "Community Guidelines",
                "Zero tolerance for harassment, hate speech, spam, scams, impersonation, non-consensual media, or illegal activity. Use the in-app Report and Block tools from any profile or conversation.",
            )
            LegalSection(
                "Terms & Account Deletion",
                "You may delete your account and associated profile data at any time from Profile -> Delete Account & Data. For full store publication templates, see docs/PRIVACY_POLICY.md and docs/TERMS_OF_SERVICE.md in the project repository.",
            )
        }
    }
}

@Composable
private fun LegalSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
