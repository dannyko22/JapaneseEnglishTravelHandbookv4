package com.japaneseenglishtravelhandbook.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "phrases")
data class PhraseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val category: String,
    val homePhrase: String,
    val travelPhrase: String,
    val pronunciation: String,
    val iconAsset: String,
    val isFavorite: Boolean = false
)

data class CategorySummary(
    val category: String,
    val iconAsset: String,
    val phraseCount: Int
)
