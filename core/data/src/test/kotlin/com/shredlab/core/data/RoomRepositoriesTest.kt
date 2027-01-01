package com.shredlab.core.data

import com.shredlab.core.data.db.InMemoryDatabase
import com.shredlab.core.domain.model.CalorieTarget
import com.shredlab.core.domain.model.DailyMetrics
import com.shredlab.core.domain.model.Muscle
import com.shredlab.core.domain.model.Phase
import com.shredlab.core.domain.model.RuleParameterOverrides
import com.shredlab.core.domain.model.TargetReason
import com.shredlab.core.domain.model.TargetStatus
import com.shredlab.core.domain.model.UserId
import com.shredlab.core.domain.model.UserProfile
import com.shredlab.core.domain.model.WorkoutSession
import com.shredlab.core.rules.Mode
import com.shredlab.core.rules.Sex
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Every field has its own value, so that two swapped columns fail. All values are made up. */
@RunWith(RobolectricTestRunner::class)
class RoomRepositoriesTest {
    @get:Rule
    val room = InMemoryDatabase()

    private val user = UserId("me")

    @Test
    fun `profile is empty, then comes back as saved`() = runTest {
        val repository = RoomUserProfileRepository(room.database.userProfileDao(), user)
        assertEquals(UserProfile(), repository.observe().first())

        val profile = UserProfile(
            heightCm = 170.5,
            birthDate = LocalDate.of(1990, 2, 3),
            sex = Sex.MALE,
            parameterOverrides = RuleParameterOverrides(mapOf("changed" to 0.5)),
        )
        repository.save(profile)

        val read = repository.observe().first()
        assertEquals(profile, read)
        assertEquals(
            mapOf("changed" to 0.5, "untouched" to 2.0),
            read.parameterOverrides.resolve(mapOf("changed" to 1.0, "untouched" to 2.0)),
        )
    }

    @Test
    fun `daily metrics come back as saved`() = runTest {
        val repository = RoomDailyMetricsRepository(room.database.dailyMetricsDao(), user)
        repository.saveMeasured(mapOf(DAY to 70.5))
        repository.saveManual(DAY, 71.5)

        val read = repository.observe(DAY, DAY).first().single()
        assertEquals(DailyMetrics(DAY, measuredWeightKg = 70.5, manualWeightKg = 71.5), read)
        assertEquals(71.5, read.weightKg)
    }

    @Test
    fun `a manual weight survives every synchronization until it is removed`() = runTest {
        val repository = RoomDailyMetricsRepository(room.database.dailyMetricsDao(), user)
        suspend fun weight() = repository.observe(DAY, DAY).first().single().weightKg

        // No weigh-in that day.
        repository.saveManual(DAY, 71.5)
        assertEquals(71.5, weight())
        assertNull(repository.observeLatestMeasured().first())

        repository.saveMeasured(mapOf(DAY to 70.5))
        assertEquals(71.5, weight())
        repository.saveMeasured(mapOf(DAY to null))
        assertEquals(71.5, weight())
        repository.saveMeasured(mapOf(DAY to 70.0))

        repository.saveManual(DAY, 72.0)
        assertEquals(72.0, weight())
        repository.saveManual(DAY, null)
        assertEquals(70.0, weight())
    }

    @Test
    fun `session comes back as saved, then is deleted`() = runTest {
        val repository = RoomWorkoutSessionRepository(room.database.workoutSessionDao(), user)
        val session = WorkoutSession(
            date = DAY,
            setsByMuscle = Muscle.entries.associateWith { it.ordinal + 1 },
        )
        val id = repository.save(session)
        assertEquals(session.copy(id = id), repository.get(id))
        assertEquals(listOf(session.copy(id = id)), repository.observe(DAY, DAY).first())

        repository.delete(id)
        assertNull(repository.get(id))
    }

    @Test
    fun `phase comes back as saved`() = runTest {
        val repository = RoomPhaseRepository(room.database.phaseDao(), user)
        val phase = Phase(
            mode = Mode.CUTTING,
            startDate = DAY,
            referenceWeightKg = 70.5,
        )
        val id = repository.start(phase)

        assertEquals(phase.copy(id = id), repository.observeCurrent().first())
        assertEquals(listOf(phase.copy(id = id)), repository.observeAll().first())
    }

    @Test
    fun `target comes back as saved, then is accepted or refused`() = runTest {
        val repository = RoomCalorieTargetRepository(room.database.calorieTargetDao(), user)
        val target = CalorieTarget(
            date = DAY,
            caloriesKcal = 2000,
            status = TargetStatus.PROPOSED,
            reason = TargetReason("SITUATION", setOf("NOTE_1", "NOTE_2")),
            rulesVersion = 4,
            parameters = mapOf("a" to 1.5, "b" to -2.0),
        )
        val id = repository.add(target)
        assertEquals(target.copy(id = id), repository.observeLatest().first())
        assertNull(repository.observeLatestAccepted().first())

        repository.accept(id, DAY.plusDays(1))
        val accepted =
            target.copy(id = id, status = TargetStatus.ACCEPTED, decidedOn = DAY.plusDays(1))
        assertEquals(accepted, repository.observeLatestAccepted().first())
        assertEquals(accepted, repository.observeLatestDecided().first())

        repository.refuse(id, DAY.plusDays(2))
        assertNull(repository.observeLatestAccepted().first())
        assertEquals(
            target.copy(id = id, status = TargetStatus.REJECTED, decidedOn = DAY.plusDays(2)),
            repository.observeLatestDecided().first(),
        )
    }

    @Test
    fun `a phase is saved with its first target, and accepted targets come in order`() = runTest {
        val phases = RoomPhaseRepository(room.database.phaseDao(), user)
        val targets = RoomCalorieTargetRepository(room.database.calorieTargetDao(), user)
        val first = CalorieTarget(
            date = DAY,
            caloriesKcal = 2000,
            status = TargetStatus.ACCEPTED,
            decidedOn = DAY,
            reason = TargetReason("SITUATION"),
            rulesVersion = 4,
            parameters = mapOf("a" to 1.5),
        )
        phases.start(Phase(mode = Mode.CUTTING, startDate = DAY), first)
        // Computed before the next one, accepted after it.
        val late = targets.add(
            first.copy(caloriesKcal = 1800, status = TargetStatus.PROPOSED, decidedOn = null),
        )
        targets.add(first.copy(caloriesKcal = 1900, decidedOn = DAY.plusDays(1)))
        targets.add(first.copy(status = TargetStatus.REJECTED))
        targets.accept(late, DAY.plusDays(2))

        assertEquals(1, phases.observeAll().first().size)
        assertEquals(
            listOf(2000, 1900, 1800),
            targets.observeAccepted().first().map { it.caloriesKcal },
        )
    }

    private companion object {
        val DAY: LocalDate = LocalDate.of(2026, 1, 15)
    }
}
