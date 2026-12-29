package com.lux.app.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.lux.app.domain.model.DEFAULT_PROFILE_NAME
import com.lux.app.domain.model.PROFILE_NAME_MAX_LENGTH
import com.lux.app.domain.model.UserProfile
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserProfileRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun repository(scope: CoroutineScope): UserProfileRepositoryImpl {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(tempFolder.root, "profile.preferences_pb") },
        )
        return UserProfileRepositoryImpl(dataStore)
    }

    @Test
    fun aFreshInstallHasNoNameNoPictureAndOnboardingNotDone() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val profile = repository(scope).profile.first()
            assertEquals(UserProfile(name = "", picturePath = null, onboardingDone = false), profile)
            assertEquals(DEFAULT_PROFILE_NAME, profile.displayName)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun completeOnboardingSavesNamePictureAndFlagInOneGo() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.completeOnboarding("Ali", "/data/profile/profile_1.jpg")
            val profile = repository.profile.first()
            assertEquals("Ali", profile.name)
            assertEquals("/data/profile/profile_1.jpg", profile.picturePath)
            assertTrue(profile.onboardingDone)
            assertEquals("Ali", profile.displayName)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun skippingOnboardingStoresNoNameAndNoPictureButMarksItDone() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.completeOnboarding("   ", null)
            val profile = repository.profile.first()
            assertEquals("", profile.name)
            assertNull(profile.picturePath)
            assertTrue(profile.onboardingDone)
            assertEquals("Chef", profile.displayName)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun setNameTrimsAndKeepsAtMostThirtyCharacters() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.setName("  Ali Reza  ")
            assertEquals("Ali Reza", repository.profile.first().name)
            val longName = "A".repeat(PROFILE_NAME_MAX_LENGTH + 10)
            repository.setName(longName)
            assertEquals("A".repeat(PROFILE_NAME_MAX_LENGTH), repository.profile.first().name)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun aBlankNameClearsItAndFallsBackToChef() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.setName("Ali")
            repository.setName("   ")
            val profile = repository.profile.first()
            assertEquals("", profile.name)
            assertEquals("Chef", profile.displayName)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun setPictureSavesAndNullClearsIt() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.setPicture("/data/profile/profile_1.jpg")
            assertEquals("/data/profile/profile_1.jpg", repository.profile.first().picturePath)
            repository.setPicture(null)
            assertNull(repository.profile.first().picturePath)
            repository.setPicture("/data/profile/profile_2.jpg")
            repository.setPicture("  ")
            assertNull(repository.profile.first().picturePath)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun editingTheNameAndPictureLaterKeepsOnboardingDone() = runBlocking {
        val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val repository = repository(scope)
            repository.completeOnboarding("Ali", null)
            repository.setName("Sara")
            repository.setPicture("/data/profile/profile_9.jpg")
            val profile = repository.profile.first()
            assertEquals("Sara", profile.name)
            assertEquals("/data/profile/profile_9.jpg", profile.picturePath)
            assertTrue(profile.onboardingDone)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun displayNameUsesTheTrimmedNameOrChefWhenEmpty() {
        assertEquals("Chef", UserProfile().displayName)
        assertEquals("Chef", UserProfile(name = "   ").displayName)
        assertEquals("Ali", UserProfile(name = " Ali ").displayName)
        assertFalse(UserProfile(name = "Ali").onboardingDone)
    }
}
