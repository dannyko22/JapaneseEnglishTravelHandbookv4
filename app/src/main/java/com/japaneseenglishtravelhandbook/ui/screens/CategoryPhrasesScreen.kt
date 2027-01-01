package com.japaneseenglishtravelhandbook.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.japaneseenglishtravelhandbook.data.PhraseEntity
import com.japaneseenglishtravelhandbook.ui.components.PhraseCard

@Composable
fun CategoryPhrasesScreen(
    phrases: List<PhraseEntity>,
    speakingPhraseId: Int?,
    ttsReady: Boolean,
    onSpeakClick: (PhraseEntity) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onCopyClick: (PhraseEntity) -> Unit,
    onSaveToNotepadClick: (PhraseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedPhraseId by rememberSaveable { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(phrases, key = { it.id }) { phrase ->
            val isExpanded = expandedPhraseId == phrase.id
            PhraseCard(
                phrase = phrase,
                expanded = isExpanded,
                isSpeaking = speakingPhraseId == phrase.id,
                ttsReady = ttsReady,
                onToggleExpand = {
                    expandedPhraseId = if (isExpanded) null else phrase.id
                },
                onSpeakClick = { onSpeakClick(phrase) },
                onToggleFavorite = { onToggleFavorite(phrase.id) },
                onCopyClick = { onCopyClick(phrase) },
                onSaveToNotepadClick = { onSaveToNotepadClick(phrase) }
            )
        }
    }
}
