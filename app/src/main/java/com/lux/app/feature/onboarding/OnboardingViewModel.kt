package com.lux.app.feature.onboarding

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.repository.ProfilePictureStore
import com.lux.app.domain.model.PROFILE_NAME_MAX_LENGTH
import com.lux.app.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * State of the first-launch welcome flow: welcome (0), name (1) and picture (2).
 * Done and Skip both finish the flow and save whatever was entered so far.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: UserProfileRepository,
    private val pictureStore: ProfilePictureStore,
) : ViewModel() {

    var step by mutableIntStateOf(0)
        private set

    var name by mutableStateOf("")
        private set

    var picture by mutableStateOf<String?>(null)
        private set

    var saving by mutableStateOf(false)
        private set

    fun onNameChange(value: String) {
        name = value.take(PROFILE_NAME_MAX_LENGTH)
    }

    fun next() {
        if (step < LAST_STEP) step++
    }

    /** Goes back one step; returns false on the first step so the caller can leave the app. */
    fun back(): Boolean {
        if (step == 0) return false
        step--
        return true
    }

    /** Copies a picked picture (gallery URI or camera file URI) into app storage and shows it. */
    fun importPicture(uri: Uri, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            val path = pictureStore.import(uri)
            if (path != null) {
                val previous = picture
                picture = path
                if (previous != null && previous != path) pictureStore.delete(previous)
            }
            onDone?.invoke()
        }
    }

    /** Finishes the flow (Done or Skip): marks onboarding done and saves the name and picture. */
    fun finish() {
        if (saving) return
        saving = true
        viewModelScope.launch {
            repository.completeOnboarding(name, picture)
        }
    }

    companion object {
        const val LAST_STEP = 2
    }
}
