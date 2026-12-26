package com.lux.app.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedSyncPolicyTest {

    @Test
    fun firstRunWithoutStoredVersionReplacesSeed() {
        assertTrue(
            shouldReplacePreloaded(appliedVersion = null, seedVersion = 3, preloadedRecipeCount = 0),
        )
        assertTrue(
            shouldReplacePreloaded(appliedVersion = null, seedVersion = 3, preloadedRecipeCount = 24),
        )
    }

    @Test
    fun sameVersionWithPreloadedRecipesSkipsRewrite() {
        assertFalse(
            shouldReplacePreloaded(appliedVersion = 3, seedVersion = 3, preloadedRecipeCount = 24),
        )
    }

    @Test
    fun newerSeedVersionReplacesPreloadedRecipes() {
        assertTrue(
            shouldReplacePreloaded(appliedVersion = 2, seedVersion = 3, preloadedRecipeCount = 12),
        )
    }

    @Test
    fun missingPreloadedRecipesForceRewriteEvenAtSameVersion() {
        assertTrue(
            shouldReplacePreloaded(appliedVersion = 3, seedVersion = 3, preloadedRecipeCount = 0),
        )
    }

    @Test
    fun olderSeedVersionAlsoReplacesSoDowngradesMatchTheBundledJson() {
        assertTrue(
            shouldReplacePreloaded(appliedVersion = 3, seedVersion = 2, preloadedRecipeCount = 24),
        )
    }
}
