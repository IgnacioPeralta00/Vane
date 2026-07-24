package com.pdm0126.vane.data.repository

import com.pdm0126.vane.data.local.dao.AnalysisDao
import com.pdm0126.vane.domain.model.ExerciseVolumeRecord
import com.pdm0126.vane.domain.model.MuscleDistribution
import com.pdm0126.vane.domain.model.MuscleProgressionRecord
import com.pdm0126.vane.domain.repository.AnalysisRepository
import kotlinx.coroutines.flow.Flow

class AnalysisRepositoryImp(
    private val analysisDao: AnalysisDao
) : AnalysisRepository {

    override fun getVolumeProgressionForExercise(exerciseId: String): Flow<List<ExerciseVolumeRecord>> {
        return analysisDao.getVolumeProgressionForExercise(exerciseId)
    }

    override fun getEffectiveVolumeProgressionForMuscle(muscleGroup: String): Flow<List<MuscleProgressionRecord>> {
        return analysisDao.getEffectiveVolumeProgressionForMuscle(muscleGroup)
    }

    override fun getOverallMuscleDistribution(): Flow<List<MuscleDistribution>> {
        return analysisDao.getOverallMuscleDistribution()
    }
}