package com.lux.app.feature.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.repository.ProfilePictureStore
import com.lux.app.domain.model.UserProfile
import com.lux.app.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The user's profile for the app gate (first-launch welcome flow) and the Home header.
 * [profile] is null until the stored values are read.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: UserProfileRepository,
    private val pictureStore: ProfilePictureStore,
) : ViewModel() {

    val profile: StateFlow<UserProfile?> = repository.profile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    /** Copies a picked picture into app storage. The callback gets the new file path, or null. */
    fun importPicture(uri: Uri, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(pictureStore.import(uri)) }
    }

    fun deletePicture(path: String?) {
        viewModelScope.launch { pictureStore.delete(path) }
    }

    /** Saves the name and picture; deletes the previous picture file when it was replaced or removed. */
    fun saveProfile(
        name: String,
        picturePath: String?,
        previousPicturePath: String?,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.setName(name)
            repository.setPicture(picturePath)
            if (previousPicturePath != null && previousPicturePath != picturePath) {
                pictureStore.delete(previousPicturePath)
            }
            onDone()
        }
    }
}
