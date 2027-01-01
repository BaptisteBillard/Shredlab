package com.shredlab.core.data.sync

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class LastSyncStore(private val preferences: DataStore<Preferences>) {
    val lastSync: Flow<Instant?> = preferences.data.map { it[KEY]?.let(Instant::ofEpochMilli) }

    suspend fun save(instant: Instant) {
        preferences.edit { it[KEY] = instant.toEpochMilli() }
    }

    private companion object {
        val KEY = longPreferencesKey("last_health_sync")
    }
}
