package com.japaneseenglishtravelhandbook.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhraseDao {

    @Query(
        """
        SELECT category, MIN(iconAsset) AS iconAsset, COUNT(*) AS phraseCount
        FROM phrases
        GROUP BY category
        ORDER BY MIN(id) ASC
        """
    )
    fun observeCategories(): Flow<List<CategorySummary>>

    @Query("SELECT * FROM phrases WHERE category = :category ORDER BY id ASC")
    fun observeByCategory(category: String): Flow<List<PhraseEntity>>

    @Query(
        """
        SELECT * FROM phrases
        WHERE homePhrase LIKE '%' || :query || '%'
           OR travelPhrase LIKE '%' || :query || '%'
           OR pronunciation LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
        ORDER BY category ASC, id ASC
        """
    )
    fun searchPhrases(query: String): Flow<List<PhraseEntity>>

    @Query("SELECT * FROM phrases WHERE isFavorite = 1 ORDER BY category ASC, id ASC")
    fun observeFavorites(): Flow<List<PhraseEntity>>

    @Query("UPDATE phrases SET isFavorite = NOT isFavorite WHERE id = :phraseId")
    suspend fun toggleFavorite(phraseId: Int)

    @Query("SELECT COUNT(*) FROM phrases")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(phrases: List<PhraseEntity>)
}
