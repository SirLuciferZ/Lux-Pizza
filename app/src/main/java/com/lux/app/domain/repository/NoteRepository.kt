package com.lux.app.domain.repository

import kotlinx.coroutines.flow.Flow

/** Page ids for notes, so notes of different recipes never mix. */
object NotePages {
    fun recipe(recipeId: String): String = "recipe:$recipeId"
}

/** "My note" text, stored on the phone. One note per page. */
interface NoteRepository {
    /** The saved note for [pageId], or null when there is none. */
    fun observeNote(pageId: String): Flow<String?>

    /** Saves [text] as the note. Blank text removes the note. */
    suspend fun setNote(pageId: String, text: String)

    /** Every recipe note keyed by recipe id, so search can look inside notes. */
    fun observeAllNotes(): Flow<Map<String, String>>
}
