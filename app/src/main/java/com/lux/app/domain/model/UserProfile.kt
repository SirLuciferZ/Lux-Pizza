package com.lux.app.domain.model

/** Name limit for the profile name (onboarding step 2, Edit profile sheet and the stored value). */
const val PROFILE_NAME_MAX_LENGTH = 30

/** Shown on Home when the user skipped the name step or left the name empty. */
const val DEFAULT_PROFILE_NAME = "Chef"

/**
 * The user's profile: the name shown on the Home greeting, the profile picture file path
 * (null = the default placeholder picture) and whether the first-launch welcome flow is done.
 */
data class UserProfile(
    val name: String = "",
    val picturePath: String? = null,
    val onboardingDone: Boolean = false,
) {
    /** The name shown on Home: the saved name, or [DEFAULT_PROFILE_NAME] when it is empty. */
    val displayName: String
        get() = name.trim().ifEmpty { DEFAULT_PROFILE_NAME }
}
