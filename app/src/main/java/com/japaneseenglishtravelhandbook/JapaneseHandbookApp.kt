package com.japaneseenglishtravelhandbook

import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.japaneseenglishtravelhandbook.data.DatabaseSeeder
import com.japaneseenglishtravelhandbook.data.HandbookDatabase
import com.japaneseenglishtravelhandbook.data.HandbookRepository
import com.japaneseenglishtravelhandbook.data.RoomHandbookRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JapaneseHandbookApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: HandbookDatabase
        private set

    lateinit var repository: HandbookRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = HandbookDatabase.getInstance(this)
        repository = RoomHandbookRepository(
            phraseDao = database.phraseDao(),
            noteDao = database.noteDao()
        )
        appScope.launch {
            DatabaseSeeder.seedIfEmpty(this@JapaneseHandbookApp, database)
        }
        appScope.launch {
            MobileAds.initialize(this@JapaneseHandbookApp) {}
        }
    }
}
