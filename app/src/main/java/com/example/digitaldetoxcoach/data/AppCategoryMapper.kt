package com.example.digitaldetoxcoach.data

object AppCategoryMapper {
    const val SOCIAL = "Social"
    const val ENTERTAINMENT = "Entertainment"
    const val PRODUCTIVITY = "Productivity"
    const val TOOLS = "Tools"
    const val UNCATEGORIZED = "Uncategorized"

    private val packageToCategoryMap = mapOf(
        // Social
        "com.instagram.android" to SOCIAL,
        "com.zhiliaoapp.musically" to SOCIAL, // TikTok
        "com.zhiliaoapp.musically.go" to SOCIAL,
        "com.twitter.android" to SOCIAL,
        "com.facebook.katana" to SOCIAL,
        "com.facebook.lite" to SOCIAL,
        "com.reddit.frontpage" to SOCIAL,
        "com.snapchat.android" to SOCIAL,
        "com.whatsapp" to SOCIAL,
        "org.telegram.messenger" to SOCIAL,
        "com.linkedin.android" to SOCIAL,

        // Entertainment
        "com.google.android.youtube" to ENTERTAINMENT,
        "com.netflix.mediaclient" to ENTERTAINMENT,
        "com.disney.disneyplus" to ENTERTAINMENT,
        "com.spotify.music" to ENTERTAINMENT,
        "tv.twitch.android.app" to ENTERTAINMENT,
        "com.amazon.avod.thirdpartyclient" to ENTERTAINMENT, // Prime Video

        // Productivity
        "com.google.android.gm" to PRODUCTIVITY, // Gmail
        "com.slack" to PRODUCTIVITY,
        "com.notion.org" to PRODUCTIVITY,
        "com.microsoft.office.outlook" to PRODUCTIVITY,
        "com.todoist" to PRODUCTIVITY,
        "com.google.android.apps.docs" to PRODUCTIVITY, // Google Drive
        "com.google.android.apps.docs.editors.sheets" to PRODUCTIVITY,
        "com.google.android.apps.docs.editors.slides" to PRODUCTIVITY,
        "com.google.android.apps.meetings" to PRODUCTIVITY, // Meet
        "com.microsoft.teams" to PRODUCTIVITY,
        "us.zoom.videomeetings" to PRODUCTIVITY,

        // Tools
        "com.android.settings" to TOOLS,
        "com.android.chrome" to TOOLS,
        "com.google.android.apps.messaging" to TOOLS,
        "com.android.contacts" to TOOLS,
        "com.android.dialer" to TOOLS,
        "com.android.vending" to TOOLS // Play Store
    )

    fun mapPackage(packageName: String): String {
        return packageToCategoryMap[packageName] ?: UNCATEGORIZED
    }

    fun getDisplayName(packageName: String): String {
        val parts = packageName.split(".")
        if (parts.isEmpty()) return packageName
        
        // Clean up package name to make it look like a nice title
        val rawName = parts.last()
        return when {
            rawName.equals("katana", ignoreCase = true) -> "Facebook"
            rawName.equals("musically", ignoreCase = true) -> "TikTok"
            rawName.equals("gm", ignoreCase = true) -> "Gmail"
            rawName.equals("frontpage", ignoreCase = true) -> "Reddit"
            rawName.equals("avod", ignoreCase = true) -> "Prime Video"
            else -> rawName.replaceFirstChar { it.uppercase() }
        }
    }
}
