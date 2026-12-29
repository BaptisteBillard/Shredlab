package com.shredlab.core.data.db

import com.shredlab.core.domain.model.Muscle
import com.shredlab.core.domain.model.TargetStatus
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

/** All values are made up. */
@RunWith(RobolectricTestRunner::class)
class DaosTest {
    @get:Rule
    val room = InMemoryDatabase()

    @Test
    fun `profile is created, then replaced, for its user only`() = runTest {
        val dao = room.database.userProfileDao()
        assertNull(dao.observe(ME).first())

        val profile = UserProfileEntity(ME, 170.0, DAY, Sex.FEMALE, mapOf("a" to 1.5))
        dao.upsert(profile)
        assertEquals(profile, dao.observe(ME).first())

        val changed = UserProfileEntity(ME, null, null, null, emptyMap())
        dao.upsert(changed)
        assertEquals(changed, dao.observe(ME).first())
        assertNull(dao.observe(OTHER).first())
    }

    @Test
    fun `days are read by inclusive range, in date order, for one user`() = runTest {
        val dao = room.database.dailyMetricsDao()
        // Around a new year: dates are compared as text.
        val days = listOf("2025-12-30", "2025-12-31", "2026-01-01", "2026-01-02").map(LocalDate::parse)
        dao.upsertHealth(days.reversed().map { health(it) } + health(days[1], user = OTHER))

        val read = dao.observe(ME, days[1], days[2]).first()

        assertEquals(listOf(days[1], days[2]), read.map { it.health.date })
        assertEquals(setOf(ME), read.map { it.health.userId }.toSet())
    }

    @Test
    fun `synchronization replaces health data and keeps the manual correction`() = runTest {
        val dao = room.database.dailyMetricsDao()
        dao.upsertHealth(listOf(health(DAY, calories = 2000.0)))
        dao.upsertCompleteOverride(CompleteOverrideColumns(ME, DAY, true))
        assertEquals(DailyMetricsEntity(health(DAY, calories = 2000.0), true), day(dao))

        // Deleted at the source.
        dao.upsertHealth(listOf(health(DAY, calories = null)))
        assertEquals(DailyMetricsEntity(health(DAY, calories = null), true), day(dao))
    }

    @Test
    fun `correction works before any synchronization and can be removed`() = runTest {
        val dao = room.database.dailyMetricsDao()
        dao.upsertCompleteOverride(CompleteOverrideColumns(ME, DAY, false))
        assertEquals(DailyMetricsEntity(health(DAY), false), day(dao))

        dao.upsertCompleteOverride(CompleteOverrideColumns(ME, DAY, null))
        assertEquals(DailyMetricsEntity(health(DAY), null), day(dao))
    }

    @Test
    fun `several sessions on the same day`() = runTest {
        val dao = room.database.workoutSessionDao()
        val first = dao.save(session(), listOf(volume(Muscle.BACK, 4)))
        val second = dao.save(session(), listOf(volume(Muscle.LEGS, 6), volume(Muscle.ABS, 3)))

        val read = dao.observe(ME, DAY, DAY).first()

        assertEquals(listOf(first, second), read.map { it.session.id })
        assertEquals(listOf(1, 2), read.map { it.volumes.size })
        assertEquals(emptyList<SessionWithVolumes>(), dao.observe(OTHER, DAY, DAY).first())
    }

    @Test
    fun `saving a session again replaces it and its volumes`() = runTest {
        val dao = room.database.workoutSessionDao()
        val id = dao.save(session(), listOf(volume(Muscle.BACK, 4), volume(Muscle.LEGS, 6)))

        val changed = session().copy(id = id, feeling = 3, comment = "test")
        assertEquals(id, dao.save(changed, listOf(volume(Muscle.BACK, 5))))

        val expected = SessionWithVolumes(changed, listOf(volume(Muscle.BACK, 5).copy(sessionId = id)))
        assertEquals(listOf(expected), dao.observe(ME, DAY, DAY).first())
    }

    @Test
    fun `deleting a session deletes its volumes, for its user only`() = runTest {
        val dao = room.database.workoutSessionDao()
        val id = dao.save(session(), listOf(volume(Muscle.BACK, 4)))

        dao.delete(OTHER, id)
        assertEquals(1, volumeCount())

        dao.delete(ME, id)
        assertNull(dao.get(ME, id))
        assertEquals(0, volumeCount())
    }

    @Test
    fun `current phase is the one started last`() = runTest {
        val dao = room.database.phaseDao()
        assertNull(dao.observeCurrent(ME).first())

        val cutting = phase(Mode.CUTTING, DAY)
        val maintenance = phase(Mode.MAINTENANCE, DAY.plusDays(30))
        val maintenanceId = dao.insert(maintenance)
        val cuttingId = dao.insert(cutting)
        dao.insert(phase(Mode.BULKING, DAY.plusDays(60)).copy(userId = OTHER))

        assertEquals(maintenance.copy(id = maintenanceId), dao.observeCurrent(ME).first())
        assertEquals(listOf(cuttingId, maintenanceId), dao.observeAll(ME).first().map { it.id })
    }

    @Test
    fun `of two phases started the same day, the second is current`() = runTest {
        val dao = room.database.phaseDao()
        dao.insert(phase(Mode.CUTTING, DAY))
        dao.insert(phase(Mode.MAINTENANCE, DAY))

        assertEquals(Mode.MAINTENANCE, dao.observeCurrent(ME).first()?.mode)
    }

    @Test
    fun `accepted target stays the one to follow until another is accepted`() = runTest {
        val dao = room.database.calorieTargetDao()
        val oldId = dao.insert(target(DAY))
        dao.decide(ME, oldId, TargetStatus.ACCEPTED, DAY)
        val newId = dao.insert(target(DAY.plusDays(7)))

        val old = target(DAY).copy(id = oldId, status = TargetStatus.ACCEPTED, decidedOn = DAY)
        assertEquals(target(DAY.plusDays(7)).copy(id = newId), dao.observeLatest(ME).first())
        assertEquals(old, dao.observeLatestAccepted(ME).first())
        assertEquals(old, dao.observeLatestDecided(ME).first())

        dao.decide(OTHER, newId, TargetStatus.ACCEPTED, DAY.plusDays(8))
        assertEquals(oldId, dao.observeLatestAccepted(ME).first()?.id)

        dao.decide(ME, newId, TargetStatus.ACCEPTED, DAY.plusDays(8))
        assertEquals(newId, dao.observeLatestAccepted(ME).first()?.id)
        assertNull(dao.observeLatest(OTHER).first())
    }

    @Test
    fun `refusing keeps the old target and records the day of the refusal`() = runTest {
        val dao = room.database.calorieTargetDao()
        assertNull(dao.observeLatestDecided(ME).first())
        val oldId = dao.insert(target(DAY))
        dao.decide(ME, oldId, TargetStatus.ACCEPTED, DAY)
        val refusedId = dao.insert(target(DAY.plusDays(5)))

        // Answered two days after the proposal.
        dao.decide(ME, refusedId, TargetStatus.REJECTED, DAY.plusDays(7))

        assertEquals(oldId, dao.observeLatestAccepted(ME).first()?.id)
        val decided = dao.observeLatestDecided(ME).first()
        assertEquals(refusedId, decided?.id)
        assertEquals(DAY.plusDays(7), decided?.decidedOn)
    }

    private suspend fun day(dao: DailyMetricsDao) = dao.observe(ME, DAY, DAY).first().single()

    private fun volumeCount(): Int =
        room.database.query("SELECT COUNT(*) FROM session_volume", null).use {
            it.moveToFirst()
            it.getInt(0)
        }

    private fun health(date: LocalDate, calories: Double? = null, user: String = ME) =
        DailyHealthColumns(user, date, calories, null, null, null, null, null)

    private fun session() = WorkoutSessionEntity(0, ME, DAY, feeling = 7, comment = null)

    private fun volume(muscle: Muscle, sets: Int) = SessionVolumeEntity(0, muscle, ME, sets)

    private fun phase(mode: Mode, start: LocalDate) = PhaseEntity(0, ME, mode, start, null, null)

    private fun target(date: LocalDate) = CalorieTargetEntity(
        id = 0,
        userId = ME,
        date = date,
        caloriesKcal = 2000,
        proteinG = 100,
        fatG = 50,
        carbsG = 287,
        status = TargetStatus.PROPOSED,
        decidedOn = null,
        reason = ReasonJson("SITUATION", setOf("NOTE")),
        rulesVersion = 1,
        ruleParameters = mapOf("a" to 1.5),
    )

    private companion object {
        const val ME = "me"
        const val OTHER = "other"
        val DAY: LocalDate = LocalDate.of(2026, 1, 15)
    }
}
