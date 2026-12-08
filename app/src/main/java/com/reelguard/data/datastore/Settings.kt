package com.reelguard.data.datastore

/**
 * One supported app: the name shown for its short-video feed and its fixed colour (ARGB) in light and dark.
 * Colours are fixed per app so that charts, tiles, the widget and the block screen always agree.
 */
data class AppInfo(
    val pkg: String,
    val label: String,
    val shortLabel: String,
    val colorLight: Long,
    val colorDark: Long,
)

object Apps {
    const val YOUTUBE = "com.google.android.youtube"
    const val INSTAGRAM = "com.instagram.android"
    const val SNAPCHAT = "com.snapchat.android"
    const val FACEBOOK = "com.facebook.katana"

    val info =
        listOf(
            AppInfo(YOUTUBE, "YouTube Shorts", "Shorts", 0xFF2A78D6, 0xFF3987E5),
            AppInfo(INSTAGRAM, "Instagram Reels", "Reels", 0xFFEB6834, 0xFFD95926),
            AppInfo(SNAPCHAT, "Snapchat Spotlight", "Spotlight", 0xFF8A4FD8, 0xFFA977E8),
            AppInfo(FACEBOOK, "Facebook Reels", "Facebook", 0xFF0E9F8E, 0xFF2DB8A6),
        )
    val all = info.map { it.pkg }

    private fun of(pkg: String) = info.firstOrNull { it.pkg == pkg }

    fun shortLabel(pkg: String) = of(pkg)?.shortLabel ?: pkg

    fun label(pkg: String) = of(pkg)?.label ?: pkg

    /** ARGB colour of [pkg] for the series charts, tiles, widget and block screen. */
    fun color(
        pkg: String,
        night: Boolean,
    ): Long = of(pkg)?.let { if (night) it.colorDark else it.colorLight } ?: (if (night) 0xFFD95926 else 0xFFEB6834)
}

enum class FrictionMode { NONE, WAIT, PHRASE }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** All user settings. [combinedLimit] is the one daily limit: it applies to the sum of monitored apps. */
data class Settings(
    val combinedLimit: Int = 50,
    /** Minutes after local midnight at which the day rolls over. */
    val resetMinutes: Int = 0,
    val frictionMode: FrictionMode = FrictionMode.WAIT,
    /** Percent of the limit at which to warn; 0 turns the warning off. */
    val warnAt: Int = 80,
    val monitoredApps: Set<String> = Apps.all.toSet(),
    val structuralFallbackEnabled: Boolean = false,
    val avgDurationSeconds: Int = 30,
    val onboardingDone: Boolean = false,
    /** The user accepted the accessibility disclosure but has not finished setup; reopening the app resumes at the permission step. */
    val onboardingConsent: Boolean = false,
    val blockingEnabled: Boolean = true,
    val snoozeEnabled: Boolean = false,
    val snoozeUntil: Long = 0,
    val snoozeUsedDay: String = "",
    val limitRaisedDay: String = "",
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val notifyWarn: Boolean = true,
    val notifyServiceStop: Boolean = true,
    /** Show a small live counter over Reels/Shorts while watching. */
    val showCounter: Boolean = true,
    /** The user closed the "add the widget" card on the Today screen. */
    val widgetPromptDismissed: Boolean = false,
    /** Share anonymous usage statistics (Google Analytics for Firebase). On by default; switched off in Settings. */
    val shareUsage: Boolean = true,
    /** Google Play said at the last check that a Pro subscription is active. */
    val proSubscribed: Boolean = false,
    /** Set up before ReelGuard had a paid plan: blocking stays free on this install. */
    val earlyUser: Boolean = false,
) {
    val hasPro: Boolean get() = proSubscribed || earlyUser

    /** Whether reaching the limit actually blocks: the user wants it and it is unlocked. */
    val blockingActive: Boolean get() = blockingEnabled && hasPro

    fun snoozeActive(now: Long) = snoozeUntil > now

    companion object {
        const val FRICTION_PHRASE = "I choose to watch more"
        const val WAIT_SECONDS = 30
        const val SNOOZE_MINUTES = 5
    }
}
