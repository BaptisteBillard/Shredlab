package com.shredlab.core.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun `version 2 keeps the weights already read`() {
        helper.createDatabase(NAME, 1).use {
            it.execSQL("INSERT INTO daily_metrics (user_id, date, weight_kg) VALUES ('me', '2026-01-15', 70.5)")
        }

        helper.runMigrationsAndValidate(NAME, 2, true).use { database ->
            database.query("SELECT user_id, date, weight_kg, manual_weight_kg FROM daily_metrics").use {
                assertEquals(1, it.count)
                it.moveToFirst()
                assertEquals("me", it.getString(0))
                assertEquals("2026-01-15", it.getString(1))
                assertEquals(70.5, it.getDouble(2), 0.0)
                assertTrue(it.isNull(3))
            }
        }
    }

    private companion object {
        const val NAME = "schema-test"
        const val CURRENT_VERSION = 2
    }
}
