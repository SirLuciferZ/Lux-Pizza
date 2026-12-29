package com.lux.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lux.app.domain.model.PROFILE_NAME_MAX_LENGTH
import com.lux.app.domain.model.UserProfile
import com.lux.app.domain.repository.UserProfileRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Profile name, profile picture and the welcome-flow flag live in the app preferences file. */
@Singleton
class UserProfileRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : UserProfileRepository {

    override val profile: Flow<UserProfile> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserProfile(
                name = preferences[NAME].orEmpty(),
                picturePath = preferences[PICTURE]?.takeIf { it.isNotBlank() },
                onboardingDone = preferences[ONBOARDING_DONE] ?: false,
            )
        }

    override suspend fun setName(name: String) {
        dataStore.edit { preferences -> writeName(preferences, name) }
    }

    override suspend fun setPicture(path: String?) {
        dataStore.edit { preferences -> writePicture(preferences, path) }
    }

    override suspend fun completeOnboarding(name: String, picturePath: String?) {
        dataStore.edit { preferences ->
            writeName(preferences, name)
            writePicture(preferences, picturePath)
            preferences[ONBOARDING_DONE] = true
        }
    }

    private fun writeName(preferences: MutablePreferences, name: String) {
        val trimmed = name.trim().take(PROFILE_NAME_MAX_LENGTH)
        if (trimmed.isEmpty()) {
            preferences.remove(NAME)
        } else {
            preferences[NAME] = trimmed
        }
    }

    private fun writePicture(preferences: MutablePreferences, path: String?) {
        if (path.isNullOrBlank()) {
            preferences.remove(PICTURE)
        } else {
            preferences[PICTURE] = path
        }
    }

    private companion object {
        val NAME = stringPreferencesKey("profile_name")
        val PICTURE = stringPreferencesKey("profile_picture")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
