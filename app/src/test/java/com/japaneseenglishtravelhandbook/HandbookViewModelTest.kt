package com.japaneseenglishtravelhandbook

import com.japaneseenglishtravelhandbook.data.CategorySummary
import com.japaneseenglishtravelhandbook.data.HandbookRepository
import com.japaneseenglishtravelhandbook.data.NoteEntity
import com.japaneseenglishtravelhandbook.data.PhraseEntity
import com.japaneseenglishtravelhandbook.ui.HandbookViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HandbookViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeHandbookRepository
    private lateinit var viewModel: HandbookViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeHandbookRepository()
        viewModel = HandbookViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun searchPhrases_matchesEnglishJapaneseAndRomaji() = runTest {
        val job = launch { viewModel.searchResults.collect {} }

        viewModel.updateSearchQuery("station")
        advanceUntilIdle()
        assertEquals(1, viewModel.searchResults.value.size)
        assertEquals("Where is the train station?", viewModel.searchResults.value.first().homePhrase)

        viewModel.updateSearchQuery("arigatou")
        advanceUntilIdle()
        assertEquals(1, viewModel.searchResults.value.size)
        assertEquals("ありがとうございます。", viewModel.searchResults.value.first().travelPhrase)

        viewModel.updateSearchQuery("こんにちは")
        advanceUntilIdle()
        assertEquals(1, viewModel.searchResults.value.size)

        job.cancel()
    }

    @Test
    fun toggleFavorite_updatesFavoritesList() = runTest {
        val job = launch { viewModel.favorites.collect {} }
        advanceUntilIdle()
        assertTrue(viewModel.favorites.value.isEmpty())

        viewModel.toggleFavorite(1)
        advanceUntilIdle()
        assertEquals(1, viewModel.favorites.value.size)
        assertTrue(viewModel.favorites.value.first().isFavorite)

        viewModel.toggleFavorite(1)
        advanceUntilIdle()
        assertTrue(viewModel.favorites.value.isEmpty())

        job.cancel()
    }

    @Test
    fun notepad_crudAfterDeletion_doesNotCrashAndUpdatesProperly() = runTest {
        val job = launch { viewModel.notes.collect {} }
        advanceUntilIdle()

        viewModel.saveNote(0, "Hotel", "Shinjuku Prince Hotel")
        viewModel.saveNote(0, "Flight", "JL 005")
        advanceUntilIdle()
        assertEquals(2, viewModel.notes.value.size)

        val firstNoteId = viewModel.notes.value.first().id
        val secondNote = viewModel.notes.value.last()

        viewModel.deleteNote(firstNoteId)
        advanceUntilIdle()
        assertEquals(1, viewModel.notes.value.size)

        // Updating remaining note after deletion (regression test for legacy IndexOutOfBoundsException)
        viewModel.saveNote(secondNote.id, "Flight Updated", "JL 005 Terminal 3")
        advanceUntilIdle()

        val updated = viewModel.getNoteById(secondNote.id)
        assertEquals("Flight Updated", updated?.title)
        assertEquals("JL 005 Terminal 3", updated?.body)

        job.cancel()
    }

    @Test
    fun savePhraseToNotepad_createsNoteWithJapaneseAndRomaji() = runTest {
        val phrase = repository.observePhrasesByCategory("Basics").first().first()
        viewModel.savePhraseToNotepad(phrase)
        advanceUntilIdle()

        val savedNotes = repository.observeNotes().first()
        assertEquals(1, savedNotes.size)
        assertEquals(phrase.homePhrase, savedNotes.first().title)
        assertTrue(savedNotes.first().body.contains(phrase.travelPhrase))
        assertTrue(savedNotes.first().body.contains(phrase.pronunciation))
        assertFalse(savedNotes.first().body.isBlank())
    }
}

private class FakeHandbookRepository : HandbookRepository {
    private val phrasesFlow = MutableStateFlow(
        listOf(
            PhraseEntity(1, "Basics", "Hello / Good afternoon.", "こんにちは。", "Konnichiwa.", "file:///android_asset/basics.png"),
            PhraseEntity(2, "Basics", "Thank you very much.", "ありがとうございます。", "Arigatou gozaimasu.", "file:///android_asset/basics.png"),
            PhraseEntity(3, "Getting Around", "Where is the train station?", "駅はどこですか？", "Eki wa doko desu ka?", "file:///android_asset/getting_around.png")
        )
    )
    private val notesFlow = MutableStateFlow<List<NoteEntity>>(emptyList())
    private var nextNoteId = 1

    override fun observeCategories(): Flow<List<CategorySummary>> =
        phrasesFlow.map { list ->
            list.groupBy { it.category }.map { (category, items) ->
                CategorySummary(category, items.first().iconAsset, items.size)
            }
        }

    override fun observePhrasesByCategory(category: String): Flow<List<PhraseEntity>> =
        phrasesFlow.map { list -> list.filter { it.category == category } }

    override fun searchPhrases(query: String): Flow<List<PhraseEntity>> =
        phrasesFlow.map { list ->
            val q = query.trim().lowercase()
            list.filter {
                it.homePhrase.lowercase().contains(q) ||
                    it.travelPhrase.lowercase().contains(q) ||
                    it.pronunciation.lowercase().contains(q) ||
                    it.category.lowercase().contains(q)
            }
        }

    override fun observeFavorites(): Flow<List<PhraseEntity>> =
        phrasesFlow.map { list -> list.filter { it.isFavorite } }

    override suspend fun toggleFavorite(phraseId: Int) {
        phrasesFlow.value = phrasesFlow.value.map {
            if (it.id == phraseId) it.copy(isFavorite = !it.isFavorite) else it
        }
    }

    override fun observeNotes(): Flow<List<NoteEntity>> = notesFlow

    override suspend fun getNoteById(noteId: Int): NoteEntity? =
        notesFlow.value.firstOrNull { it.id == noteId }

    override suspend fun saveNote(id: Int, title: String, body: String): Long {
        val current = notesFlow.value.toMutableList()
        return if (id == 0) {
            val assignedId = nextNoteId++
            current.add(0, NoteEntity(assignedId, title, body, System.currentTimeMillis()))
            notesFlow.value = current
            assignedId.toLong()
        } else {
            val idx = current.indexOfFirst { it.id == id }
            if (idx >= 0) {
                current[idx] = current[idx].copy(title = title, body = body, modifiedAt = System.currentTimeMillis())
                notesFlow.value = current
            }
            id.toLong()
        }
    }

    override suspend fun savePhraseToNotepad(phrase: PhraseEntity): Long =
        saveNote(0, phrase.homePhrase, "${phrase.travelPhrase}\n${phrase.pronunciation}\n(${phrase.category})")

    override suspend fun deleteNote(noteId: Int) {
        notesFlow.value = notesFlow.value.filterNot { it.id == noteId }
    }
}
