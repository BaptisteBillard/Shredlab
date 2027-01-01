package com.shredlab.app.di

import com.shredlab.core.domain.repository.CalorieTargetRepository
import com.shredlab.core.domain.repository.DailyMetricsRepository
import com.shredlab.core.domain.repository.PhaseRepository
import com.shredlab.core.domain.repository.UserProfileRepository
import com.shredlab.core.domain.usecase.TargetPlanner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** `core/domain` is pure Kotlin: its use cases are built here. */
@Module
@InstallIn(SingletonComponent::class)
internal object PlannerModule {
    @Provides
    @Singleton
    fun targetPlanner(
        phases: PhaseRepository,
        targets: CalorieTargetRepository,
        metrics: DailyMetricsRepository,
        profile: UserProfileRepository,
    ) = TargetPlanner(phases, targets, metrics, profile)
}
