package com.pdm0126.vane.data

import android.content.Context
import com.pdm0126.vane.data.local.VaneDatabase
import com.pdm0126.vane.data.remote.ExerciseApiClient
import com.pdm0126.vane.data.repository.AnalysisRepositoryImp
import com.pdm0126.vane.data.repository.ExerciseRepositoryImp
import com.pdm0126.vane.data.repository.RoutineRepositoryImp
import com.pdm0126.vane.data.repository.WorkoutRepositoryImp
import com.pdm0126.vane.domain.repository.AnalysisRepository
import com.pdm0126.vane.domain.repository.ExerciseRepository
import com.pdm0126.vane.domain.repository.RoutineRepository
import com.pdm0126.vane.domain.repository.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class VaneProvider(context: Context) {

    // Scope global necesario para el callback de población inicial de Room
    private val applicationScope = CoroutineScope(SupervisorJob())

    private val appDatabase = VaneDatabase.getDatabase(context, applicationScope)

    private val exerciseDao = appDatabase.exerciseDao()
    private val routineDao = appDatabase.routineDao()
    private val workoutDao = appDatabase.workoutDao()
    private val analysisDao = appDatabase.analysisDao()

    private val exerciseApiClient = ExerciseApiClient()

    private val exerciseRepository: ExerciseRepository = ExerciseRepositoryImp(exerciseDao, exerciseApiClient)
    private val routineRepository: RoutineRepository = RoutineRepositoryImp(routineDao)
    private val workoutRepository: WorkoutRepository = WorkoutRepositoryImp(workoutDao)
    private val analysisRepository: AnalysisRepository = AnalysisRepositoryImp(analysisDao)

    // Repartimos las dependencias
    fun provideExerciseRepository(): ExerciseRepository {
        return exerciseRepository
    }

    fun provideRoutineRepository(): RoutineRepository {
        return routineRepository
    }

    fun provideWorkoutRepository(): WorkoutRepository {
        return workoutRepository
    }
    fun provideAnalysisRepository(): AnalysisRepository {
        return analysisRepository
    }
}