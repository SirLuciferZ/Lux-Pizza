package com.lux.app.data.repository

/**
 * Decides whether the bundled seed needs to be written to Room.
 *
 * The seed is rewritten only when its version differs from the last applied version,
 * or when no preloaded recipe is left in the database (for example after a fresh install
 * or a cleared database). Otherwise every cold start would delete and re-insert all
 * preloaded recipes and links for nothing.
 */
internal fun shouldReplacePreloaded(
    appliedVersion: Int?,
    seedVersion: Int,
    preloadedRecipeCount: Int,
): Boolean = appliedVersion != seedVersion || preloadedRecipeCount == 0
