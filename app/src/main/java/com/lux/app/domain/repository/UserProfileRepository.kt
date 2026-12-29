package com.lux.app.domain.repository

import com.lux.app.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * The user's profile stored in the app preferences: name, profile picture path and the
 * first-launch welcome flow flag. Clearing the app data clears all three.
 */
interface UserProfileRepository {
    val profile: Flow<UserProfile>

    /** Saves the trimmed name (at most [com.lux.app.domain.model.PROFILE_NAME_MAX_LENGTH] characters; blank clears it). */
    suspend fun setName(name: String)

    /** Saves the profile picture file path, or clears it (null) so the placeholder picture shows. */
    suspend fun setPicture(path: String?)

    /** Marks the welcome flow as done and saves the name and picture the user entered. */
    suspend fun completeOnboarding(name: String, picturePath: String?)
}
