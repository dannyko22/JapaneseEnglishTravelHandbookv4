package com.japaneseenglishtravelhandbook.data

import kotlinx.coroutines.flow.Flow

interface HandbookRepository {
    fun observeCategories(): Flow<List<CategorySummary>>
    fun observePhrasesByCategory(category: String): Flow<List<PhraseEntity>>
    fun searchPhrases(query: String): Flow<List<PhraseEntity>>
    fun observeFavorites(): Flow<List<PhraseEntity>>
    suspend fun toggleFavorite(phraseId: Int)

    fun observeNotes(): Flow<List<NoteEntity>>
    suspend fun getNoteById(noteId: Int): NoteEntity?
    suspend fun saveNote(id: Int, title: String, body: String): Long
    suspend fun savePhraseToNotepad(phrase: PhraseEntity): Long
    suspend fun deleteNote(noteId: Int)
}

class RoomHandbookRepository(
    private val phraseDao: PhraseDao,
    private val noteDao: NoteDao
) : HandbookRepository {

    override fun observeCategories(): Flow<List<CategorySummary>> = phraseDao.observeCategories()

    override fun observePhrasesByCategory(category: String): Flow<List<PhraseEntity>> =
        phraseDao.observeByCategory(category)

    override fun searchPhrases(query: String): Flow<List<PhraseEntity>> =
        phraseDao.searchPhrases(query.trim())

    override fun observeFavorites(): Flow<List<PhraseEntity>> = phraseDao.observeFavorites()

    override suspend fun toggleFavorite(phraseId: Int) = phraseDao.toggleFavorite(phraseId)

    override fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeAll()

    override suspend fun getNoteById(noteId: Int): NoteEntity? = noteDao.getById(noteId)

    override suspend fun saveNote(id: Int, title: String, body: String): Long {
        val trimmedTitle = title.trim()
        val trimmedBody = body.trim()
        if (trimmedTitle.isEmpty() && trimmedBody.isEmpty()) return -1L
        val resolvedTitle = trimmedTitle.ifEmpty { trimmedBody.lines().first().take(40) }
        return noteDao.upsert(
            NoteEntity(
                id = id,
                title = resolvedTitle,
                body = trimmedBody,
                modifiedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun savePhraseToNotepad(phrase: PhraseEntity): Long {
        val body = "${phrase.travelPhrase}\n${phrase.pronunciation}\n(${phrase.category})"
        return noteDao.upsert(
            NoteEntity(
                title = phrase.homePhrase,
                body = body,
                modifiedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun deleteNote(noteId: Int) = noteDao.deleteById(noteId)
}
