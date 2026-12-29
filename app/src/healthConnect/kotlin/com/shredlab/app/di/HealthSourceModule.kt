package com.shredlab.app.di

import android.content.Context
import com.shredlab.core.health.HealthConnectSource
import com.shredlab.core.health.HealthSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** `staging` and `prod` read Health Connect. */
@Module
@InstallIn(SingletonComponent::class)
object HealthSourceModule {
    @Provides
    @Singleton
    fun healthSource(@ApplicationContext context: Context): HealthSource = HealthConnectSource(context)
}
