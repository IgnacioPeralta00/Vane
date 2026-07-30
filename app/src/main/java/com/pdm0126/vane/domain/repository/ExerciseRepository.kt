package com.pdm0126.vane.domain.repository

import com.pdm0126.vane.domain.model.Exercise
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    fun getLocalExercises(): Flow<List<Exercise>>

    fun getExercisesByMuscleGroup(muscleGroup: String): Flow<List<Exercise>>

    suspend fun saveRemoteExerciseToLocal(exercise: Exercise)

    suspend fun saveExercisesToLocal(exercises: List<Exercise>)

    suspend fun deleteLocalExercise(exercise: Exercise)

    suspend fun getExerciseById(id: String): Exercise?

    suspend fun getRemoteExercises(query: String): Result<List<Exercise>>
}