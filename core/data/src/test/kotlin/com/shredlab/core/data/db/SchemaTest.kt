package com.shredlab.core.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Opens a database made from an exported schema. Tests of future migrations start here. */
@RunWith(RobolectricTestRunner::class)
class SchemaTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ShredlabDatabase::class.java,
    )

    @Test
    fun `a version 1 database opens with the current code`() {
        helper.createDatabase(NAME, 1).close()

        val database = Room
            .databaseBuilder(RuntimeEnvironment.getApplication(), ShredlabDatabase::class.java, NAME)
            .allowMainThreadQueries()
            .build()
        // Opening checks every table against the entities.
        assertEquals(CURRENT_VERSION, database.openHelper.writableDatabase.version)
        database.close()
    }

    private companion object {
        const val NAME = "schema-test"
        const val CURRENT_VERSION = 1
    }
}
