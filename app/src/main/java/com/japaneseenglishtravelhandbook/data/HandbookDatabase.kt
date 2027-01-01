package com.japaneseenglishtravelhandbook.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PhraseEntity::class, NoteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HandbookDatabase : RoomDatabase() {
    abstract fun phraseDao(): PhraseDao
    abstract fun noteDao(): NoteDao

    companion object {
        @Volatile
        private var INSTANCE: HandbookDatabase? = null

        fun getInstance(context: Context): HandbookDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HandbookDatabase::class.java,
                    "japanese_travel_handbook.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
