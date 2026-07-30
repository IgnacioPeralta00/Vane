package com.pdm0126.vane.data.repository

import com.pdm0126.vane.data.local.dao.RoutineDao
import com.pdm0126.vane.data.local.entity.RoutineDayEntity
import com.pdm0126.vane.data.local.entity.RoutineEntity
import com.pdm0126.vane.data.local.entity.DayExerciseEntity
import com.pdm0126.vane.data.mapper.toDomainModel
import com.pdm0126.vane.domain.model.Exercise
import com.pdm0126.vane.domain.model.RoutineDay
import com.pdm0126.vane.domain.model.Routine
import com.pdm0126.vane.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoutineRepositoryImp(
    private val routineDao: RoutineDao
) : RoutineRepository {

    override fun getActiveRoutine(): Flow<Routine?> {
        return routineDao.getActiveRoutine().map { relation ->
            relation?.toDomainModel()
        }
    }

    override fun getAllRoutines(): Flow<List<Routine>> {
        return routineDao.getAllRoutines().map { list ->
            list.map { it.toDomainModel() }
        }
    }

    override fun getRoutineById(routineId: Long): Flow<Routine?> {
        return routineDao.getRoutineById(routineId).map { it?.toDomainModel() }
    }

    override fun getRoutineDay(dayId: Long?): Flow<RoutineDay?> {
        return routineDao.getDayWithExercises(dayId).map { it?.toDomainModel() }
    }

    override suspend fun updateTargetSets(dayExerciseId: Long, targetSets: Int) {
        routineDao.updateTargetSets(dayExerciseId, targetSets)
    }

    override suspend fun updateTargetReps(dayExerciseId: Long, targetReps: Int?) {
        routineDao.updateTargetReps(dayExerciseId, targetReps)
    }

    override suspend fun deleteRoutine(routineId: Long) {
        routineDao.deleteMicrocycle(routineId)
    }

    override suspend fun deleteDay(dayId: Long) {
        routineDao.deleteDay(dayId)
    }
    override suspend fun updateDayFocus(dayId: Long, newFocus: String) {
        routineDao.updateDayFocus(dayId, newFocus)
    }
    override suspend fun updateRoutineName(routineId: Long, newName: String) {
        routineDao.updateRoutineName(routineId, newName)
    }

    override suspend fun createRoutine(name: String, trainingSplit: String, isActive: Boolean): Long {
        val newRoutine = RoutineEntity(
            name = name,
            splitType = trainingSplit,
            isActive = isActive
        )
        return routineDao.insertRoutine(newRoutine)
    }

    override suspend fun addDay(routineId: Long, order: Int, focus: String): Long {
        val newDay = RoutineDayEntity(
            routineId = routineId,
            order = order,
            focus = focus
        )
        return routineDao.insertDay(newDay)
    }

    override suspend fun addExercise(dayId: Long, exerciseId: String, order: Int, targetSets: Int, targetReps: Int?): Long {
        val newDayExercise = DayExerciseEntity(
            dayId = dayId,
            exerciseId = exerciseId,
            order = order,
            targetSets = targetSets,
            targetReps = targetReps
        )
        return routineDao.insertExercise(newDayExercise)
    }

    override suspend fun addExercises(dayId: Long, exercises: List<Exercise>, startingOrder: Int) {
        val exerciseIds = exercises.map { it.id }
        val newDayExercises = exerciseIds
            .mapIndexed { index, exerciseId ->
                DayExerciseEntity(
                    dayId = dayId,
                    exerciseId = exerciseId,
                    order = startingOrder + index + 1,
                    targetSets = 3,
                    targetReps = null
                )
            }
        routineDao.insertExercises(newDayExercises)
    }


    override suspend fun removeExercise(exerciseId: Long?) {
        routineDao.deleteExercise(exerciseId)
    }
    override suspend fun updateActiveRoutine(routineId: Long) {
        routineDao.updateActiveRoutine(routineId)
    }
}