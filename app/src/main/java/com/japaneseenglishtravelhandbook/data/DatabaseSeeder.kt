package com.japaneseenglishtravelhandbook.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

object DatabaseSeeder {

    private const val PHRASES_ASSET = "japanese_phrases.json"

    suspend fun seedIfEmpty(context: Context, database: HandbookDatabase) = withContext(Dispatchers.IO) {
        val phraseDao = database.phraseDao()
        if (phraseDao.count() == 0) {
            val jsonText = context.assets.open(PHRASES_ASSET).bufferedReader().use { it.readText() }
            val phrases = parsePhrasesJson(jsonText)
            phraseDao.insertAll(phrases)
        }

        val noteDao = database.noteDao()
        if (noteDao.count() == 0) {
            noteDao.upsert(
                NoteEntity(
                    title = "Japanese Travel Greeting Tips",
                    body = buildString {
                        appendLine("In Japan, greetings change depending on the time of day:")
                        appendLine()
                        appendLine("• Morning: おはようございます (Ohayou gozaimasu)")
                        appendLine("• Daytime: こんにちは (Konnichiwa)")
                        appendLine("• Evening: こんばんは (Konbanwa)")
                        appendLine()
                        appendLine("Tip: すみません (Sumimasen) is one of the most useful travel phrases—it works for 'Excuse me', 'I'm sorry', and politely getting a server's attention.")
                    }.trim(),
                    modifiedAt = System.currentTimeMillis()
                )
            )
        }
    }

    internal fun parsePhrasesJson(jsonText: String): List<PhraseEntity> {
        val array = JSONArray(jsonText)
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    PhraseEntity(
                        category = obj.getString("category"),
                        homePhrase = obj.getString("home"),
                        travelPhrase = obj.getString("travel"),
                        pronunciation = obj.getString("pronunciation"),
                        iconAsset = "file:///android_asset/${obj.getString("icon")}",
                        isFavorite = false
                    )
                )
            }
        }
    }
}
