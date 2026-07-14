package com.pdm0126.overload.data.repository

import com.pdm0126.overload.data.local.dao.RoutineDao
import com.pdm0126.overload.data.local.entity.RoutineDayEntity
import com.pdm0126.overload.data.local.entity.RoutineEntity
import com.pdm0126.overload.data.local.entity.DayExerciseEntity
import com.pdm0126.overload.data.mapper.toDomainModel
import com.pdm0126.overload.domain.model.RoutineDay
import com.pdm0126.overload.domain.model.RoutineMicrocycle
import com.pdm0126.overload.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoutineRepositoryImp(
    private val routineDao: RoutineDao
) : RoutineRepository {

    override fun getActiveMicrocycle(): Flow<RoutineMicrocycle?> {
        return routineDao.getActiveRoutine().map { relation ->
            relation?.toDomainModel()
        }
    }

    override fun getAllMicrocycles(): Flow<List<RoutineMicrocycle>> {
        return routineDao.getAllRoutines().map { list ->
            list.map { it.toDomainModel() }
        }
    }

    override fun getMicrocycleById(microcycleId: Long): Flow<RoutineMicrocycle?> {
        return routineDao.getRoutineById(microcycleId).map { it?.toDomainModel() }
    }

    override fun getRoutineDay(dayId: Long?): Flow<RoutineDay?> {
        return routineDao.getDayWithExercises(dayId).map { it?.toDomainModel() }
    }

    override suspend fun updateSlotTargetSets(slotId: Long, targetSets: Int) {
        routineDao.updateTargetSets(slotId, targetSets)
    }

    override suspend fun updateSlotTargetReps(slotId: Long, targetReps: Int?) {
        routineDao.updateTargetReps(slotId, targetReps)
    }

    override suspend fun deleteMicrocycle(microcycleId: Long) {
        routineDao.deleteMicrocycle(microcycleId)
    }

    override suspend fun deleteDay(dayId: Long) {
        routineDao.deleteDay(dayId)
    }
    override suspend fun updateDayFocus(dayId: Long, newFocus: String) {
        routineDao.updateDayFocus(dayId, newFocus)
    }
    override suspend fun updateMicrocycleName(microcycleId: Long, newName: String) {
        routineDao.updateRoutineName(microcycleId, newName)
    }

    override suspend fun createMicrocycle(name: String, blueprintType: String, isActive: Boolean): Long {
        val newMicrocycle = RoutineEntity(
            name = name,
            splitType = blueprintType,
            isActive = isActive
        )
        return routineDao.insertRoutine(newMicrocycle) // Retorna el id generado
    }

    override suspend fun addDayToMicrocycle(microcycleId: Long, order: Int, focus: String): Long {
        val newDay = RoutineDayEntity(
            routineId = microcycleId,
            order = order,
            focus = focus
        )
        return routineDao.insertDay(newDay) // Retorna el id del día
    }

    override suspend fun addExerciseSlot(dayId: Long, exerciseId: String, order: Int, targetSets: Int, targetReps: Int?): Long {
        val newSlot = DayExerciseEntity(
            dayId = dayId,
            exerciseId = exerciseId,
            order = order,
            targetSets = targetSets,
            targetReps = targetReps
        )
        return routineDao.insertExercise(newSlot) // Retorna el id del slot
    }

    override suspend fun removeExerciseSlot(slotId: Long?) {
        routineDao.deleteExercise(slotId)
    }
    override suspend fun updateActiveMicrocycle(microcycleId: Long) {
        routineDao.updateActiveRoutine(microcycleId)
    }
}