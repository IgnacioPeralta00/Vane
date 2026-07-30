package com.pdm0126.vane.domain.repository

import com.pdm0126.vane.domain.model.Exercise
import com.pdm0126.vane.domain.model.RoutineDay
import com.pdm0126.vane.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {

    fun getActiveRoutine(): Flow<Routine?>
    fun getAllRoutines(): Flow<List<Routine>>
    fun getRoutineById(routineId: Long): Flow<Routine?>
    fun getRoutineDay(dayId: Long?): Flow<RoutineDay?>
    suspend fun updateTargetSets(dayExerciseId: Long, targetSets: Int)
    suspend fun updateTargetReps(dayExerciseId: Long, targetReps: Int?)
    suspend fun deleteRoutine(routineId: Long)
    suspend fun deleteDay(dayId: Long)
    suspend fun updateDayFocus(dayId: Long, newFocus: String)
    suspend fun updateRoutineName(routineId: Long, newName: String)
    suspend fun createRoutine(name: String, trainingSplit: String, isActive: Boolean = true): Long
    suspend fun addDay(routineId: Long, order: Int, focus: String): Long
    suspend fun addExercise(dayId: Long, exerciseId: String, order: Int, targetSets: Int, targetReps: Int?): Long
    suspend fun addExercises(dayId: Long, exercises: List<Exercise>, startingOrder: Int)
    suspend fun removeExercise(exerciseId: Long?)
    suspend fun updateActiveRoutine(routineId: Long)
}