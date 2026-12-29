package com.shredlab.app.di

import com.shredlab.core.health.FakeHealthScenario
import com.shredlab.core.health.FakeHealthSource
import com.shredlab.core.health.HealthSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** `dev` never touches Health Connect. Change the scenario here to try another one. */
@Module
@InstallIn(SingletonComponent::class)
object HealthSourceModule {
    @Provides
    @Singleton
    fun healthSource(): HealthSource = FakeHealthSource(FakeHealthScenario.NORMAL_CUT)
}
