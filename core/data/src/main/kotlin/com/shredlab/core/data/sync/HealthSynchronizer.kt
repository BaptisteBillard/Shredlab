package com.shredlab.core.data.sync

import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Copies the weight from the health source to the database. Runs only when called. */
interface HealthSynchronizer {
    /** Last successful synchronization, null before the first one. */
    val lastSync: Flow<Instant?>

    suspend fun sync(): SyncResult
}

/** Anything but [SYNCED] leaves the stored data as it was. */
enum class SyncResult {
    SYNCED,

    /** The health provider must be installed or updated. */
    UPDATE_REQUIRED,

    /** This device cannot provide health data. */
    UNAVAILABLE,

    PERMISSION_MISSING,

    /** The source failed: trying again may work. */
    FAILED,
}
