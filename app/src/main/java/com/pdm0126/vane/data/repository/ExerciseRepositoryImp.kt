package com.pdm0126.vane.data.repository

import com.pdm0126.vane.data.local.dao.ExerciseDao
import com.pdm0126.vane.data.mapper.toDomainModel
import com.pdm0126.vane.data.mapper.toEntity
import com.pdm0126.vane.data.remote.ExerciseApiClient
import com.pdm0126.vane.data.remote.dto.ExerciseDto
import com.pdm0126.vane.domain.model.Exercise
import com.pdm0126.vane.domain.repository.ExerciseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExerciseRepositoryImp(
    private val exerciseDao: ExerciseDao,
    private val ktorClient: ExerciseApiClient
) : ExerciseRepository {

    override fun getLocalExercises(): Flow<List<Exercise>> {
        return exerciseDao.getAllExercises().map { entities ->
            entities.map { entity -> entity.toDomainModel() }
        }
    }

    override fun getExercisesByMuscleGroup(muscleGroup: String): Flow<List<Exercise>> {
        return exerciseDao.getExercisesByMuscleGroup(muscleGroup).map { entities ->
            entities.map { entity -> entity.toDomainModel() }
        }
    }
    override suspend fun saveRemoteExerciseToLocal(exercise: Exercise) {
        val entity = exercise.toEntity()
        exerciseDao.insertExercise(entity)
    }

    override suspend fun saveExercisesToLocal(exercises: List<Exercise>) {
        val entities = exercises.map { exercise -> exercise.toEntity() }
        exerciseDao.insertExercises(entities)
    }

    override suspend fun deleteLocalExercise(exercise: Exercise) {
        val entity = exercise.toEntity()
        exerciseDao.deleteExercise(entity)
    }

    override suspend fun getExerciseById(id: String): Exercise? {
        return exerciseDao.getExerciseById(id)?.toDomainModel()
    }

    override suspend fun getRemoteExercises(query: String): Result<List<Exercise>> {
        try {
            val remoteDtos: List<ExerciseDto> = ktorClient.fetchRemoteExercises()
            val filteredDtos = remoteDtos.filter { dto -> dto.name.contains(query, ignoreCase = true) }
            val domainModels = filteredDtos.map { dto -> dto.toDomainModel() }
            return Result.success(domainModels)
        }
        catch (e: Exception) {
            return Result.failure(e)
        }
    }
}