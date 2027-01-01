package com.japaneseenglishtravelhandbook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.japaneseenglishtravelhandbook.data.CategorySummary
import com.japaneseenglishtravelhandbook.data.HandbookRepository
import com.japaneseenglishtravelhandbook.data.NoteEntity
import com.japaneseenglishtravelhandbook.data.PhraseEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HandbookViewModel(
    private val repository: HandbookRepository
) : ViewModel() {

    val categories: StateFlow<List<CategorySummary>> = repository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favorites: StateFlow<List<PhraseEntity>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.observeNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<PhraseEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(emptyList())
            } else {
                repository.searchPhrases(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observePhrasesByCategory(category: String): Flow<List<PhraseEntity>> =
        repository.observePhrasesByCategory(category)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(phraseId: Int) {
        viewModelScope.launch {
            repository.toggleFavorite(phraseId)
        }
    }

    fun savePhraseToNotepad(phrase: PhraseEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.savePhraseToNotepad(phrase)
            onSaved()
        }
    }

    suspend fun getNoteById(noteId: Int): NoteEntity? = repository.getNoteById(noteId)

    fun saveNote(id: Int, title: String, body: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveNote(id = id, title = title, body = body)
            onSaved()
        }
    }

    fun deleteNote(noteId: Int) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    companion object {
        fun factory(repository: HandbookRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HandbookViewModel(repository) as T
                }
            }
    }
}
