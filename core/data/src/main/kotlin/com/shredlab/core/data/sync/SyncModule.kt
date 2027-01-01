package com.shredlab.core.data.sync

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.health.HealthSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object SyncModule {
    @Provides
    @Singleton
    fun synchronizer(
        @ApplicationContext context: Context,
        source: HealthSource,
        metrics: DailyMetricsRepository,
    ): HealthSynchronizer = DefaultHealthSynchronizer(
        source = source,
        metrics = metrics,
        store = LastSyncStore(
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("health_sync") },
        ),
    )
}
