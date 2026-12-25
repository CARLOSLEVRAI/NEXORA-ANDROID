package com.example.data.billing

/**
 * Play Billing contract for Nexora Plus.
 * Per Google Play policy and user requirements, NO payments are simulated here.
 * All premium entitlements remain disabled until real Google Play Billing Library
 * products and server-side purchase token verification are connected.
 */
object BillingConfig {
    const val IS_BILLING_CONFIGURED: Boolean = false
    const val SUB_MONTHLY_ID: String = "nexora_plus_monthly"
    const val SUB_ANNUAL_ID: String = "nexora_plus_annual"
}

data class PremiumFeatureItem(
    val title: String,
    val description: String,
)

val NexoraPlusFeatures = listOf(
    PremiumFeatureItem("See Who Liked You", "View full profiles of everyone who liked you immediately."),
    PremiumFeatureItem("Advanced Filters", "Filter by relationship intentions, languages, and active recency."),
    PremiumFeatureItem("Incognito Browsing", "Explore nearby zones while only appearing to people you like."),
    PremiumFeatureItem("Unlimited Favorites", "Bookmark unlimited profiles with private priority sorting."),
    PremiumFeatureItem("Profile Boosts", "Highlight your card in your local zone for 30 minutes."),
    PremiumFeatureItem("Read Receipt Controls", "Choose when to share message read indicators."),
    PremiumFeatureItem("Nexora Plus Badge", "Stand out with a refined verified supporter badge."),
)
