package com.shredlab.core.data.db

import androidx.room.Room
import org.junit.rules.ExternalResource
import org.robolectric.RuntimeEnvironment

class InMemoryDatabase : ExternalResource() {
    lateinit var database: ShredlabDatabase
        private set

    override fun before() {
        database = Room
            .inMemoryDatabaseBuilder(
                RuntimeEnvironment.getApplication(),
                ShredlabDatabase::class.java,
            )
            .allowMainThreadQueries()
            .build()
    }

    override fun after() = database.close()
}
