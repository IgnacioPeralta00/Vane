package com.pdm0126.overload

import com.pdm0126.overload.data.local.dao.AnalysisDao
import com.pdm0126.overload.data.local.dao.ExerciseDao
import com.pdm0126.overload.data.local.dao.RoutineDao
import com.pdm0126.overload.data.local.dao.WorkoutDao
import com.pdm0126.overload.data.local.entity.DayEntity
import com.pdm0126.overload.data.local.entity.MicrocycleEntity
import com.pdm0126.overload.data.local.entity.SlotEntity
import com.pdm0126.overload.data.local.entity.WorkoutSessionEntity
import com.pdm0126.overload.data.local.entity.WorkoutSetEntity
import com.pdm0126.overload.data.mapper.toDomainModel
import com.pdm0126.overload.data.mapper.toEntity
import com.pdm0126.overload.data.remote.ExerciseApiClient
import com.pdm0126.overload.data.remote.dto.ExerciseDto
import com.pdm0126.overload.domain.model.Exercise
import com.pdm0126.overload.domain.model.ExerciseVolumeRecord
import com.pdm0126.overload.domain.model.MuscleDistribution
import com.pdm0126.overload.domain.model.MuscleProgressionRecord
import com.pdm0126.overload.domain.model.RoutineDay
import com.pdm0126.overload.domain.model.RoutineMicrocycle
import com.pdm0126.overload.domain.model.WorkoutSession
import com.pdm0126.overload.domain.model.WorkoutSet
import com.pdm0126.overload.domain.repository.AnalysisRepository
import com.pdm0126.overload.domain.repository.ExerciseRepository
import com.pdm0126.overload.domain.repository.RoutineRepository
import com.pdm0126.overload.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// =================================================================================================
// WORKOUT REPOSITORY (Gestión de la sesión de entrenamiento actual)
// =================================================================================================

/**
 * [WorkoutRepositoryImp]
 * Implementa las operaciones para llevar el registro del entrenamiento en tiempo real.
 * Toma los datos crudos del WorkoutDao y los convierte en modelos puros de Kotlin.
 */
class WorkoutRepositoryImp(
    private val workoutDao: WorkoutDao
) : WorkoutRepository {

    /**
     * REGLA DE NEGOCIO AISLADA:
     * Calcula el multiplicador de fatiga/intensidad basado en las Repeticiones en Reserva (RIR).
     * Esto está aquí (en el repositorio) y no en la UI, porque es una regla matemática pura del dominio de la app.
     */
    private fun computeRirFactor(rir: Int?, isRirEnabled: Boolean): Float {
        if (!isRirEnabled) return 0.5f // Valor por defecto si el usuario no trackea RIR
        return when (rir) {
            0, 1 -> 1.0f  // Máxima intensidad = 100% del volumen cuenta
            2, 3 -> 0.8f  // Intensidad media = 80%
            4, 5 -> 0.4f  // Baja intensidad = 40%
            else -> 0.5f
        }
    }

    // El uso del operador '.map {}' intercepta el Flow (flujo continuo de datos de Room),
    // convierte las entidades de base de datos a modelos de dominio usando nuestros Mappers,
    // y envía el resultado limpio a la Interfaz de Usuario.
    override fun getActiveSession(): Flow<WorkoutSession?> {
        return workoutDao.getActiveSession().map { relation ->
            relation?.toDomainModel()
        }
    }

    override fun getSetsForSession(sessionId: Long): Flow<List<WorkoutSet>> {
        return workoutDao.getSetsForSession(sessionId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getSetsBySlotAndSession(slotId: Long, sessionId: Long): Flow<List<WorkoutSet>> {
        return workoutDao.getSetsBySlotAndSession(slotId, sessionId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getLastSetsForExercise(exerciseId: String): List<WorkoutSet> {
        return workoutDao.getLastSetsForExercise(exerciseId)
            .map { it.toDomainModel() }
    }

    // Funciones de control de ciclo de vida de la sesión
    override suspend fun startSession(dayId: Long): Long {
        val newSession = WorkoutSessionEntity(
            dayId = dayId,
            startTimestamp = System.currentTimeMillis() // Asigna la hora actual del sistema
        )
        return workoutDao.insertSession(newSession)
    }

    override suspend fun endSession(sessionId: Long) {
        val currentSession = workoutDao.getSessionSnapshot(sessionId) ?: return
        workoutDao.updateSession(
            currentSession.copy(endTimestamp = System.currentTimeMillis()) // Sella la sesión
        )
    }

    override suspend fun cancelSession(sessionId: Long) {
        workoutDao.deleteSessionById(sessionId)
    }

    // Intercepta los datos introducidos por el usuario en la UI,
    // calcula la regla de negocio (RIR), empaqueta todo en una Entidad y lo guarda en Room.
    override suspend fun logSet(
        sessionId: Long,
        slotId: Long?,
        exerciseId: String,
        setNumber: Int,
        weightKg: Float,
        reps: Int,
        rir: Int?,
        isRirEnabled: Boolean
    ): Long {
        val factor = computeRirFactor(rir, isRirEnabled)
        val newSet = WorkoutSetEntity(
            sessionId = sessionId,
            slotId = slotId,
            exerciseId = exerciseId,
            setNumber = setNumber,
            weightKg = weightKg,
            reps = reps,
            rir = rir,
            isRirEnabled = isRirEnabled,
            rirFactor = factor
        )
        return workoutDao.insertSet(newSet)
    }

    override suspend fun deleteSet(setId: Long) {
        workoutDao.deleteSetById(setId)
    }
}

// =================================================================================================
// ROUTINE REPOSITORY (Gestión del Blueprint / Planificación)
// =================================================================================================

/**
 * [RoutineRepositoryImp]
 * Administra la creación, lectura, actualización y borrado de la estructura de las rutinas.
 * Todo lo que sale de aquí ya viene desensamblado gracias a los mappers (de Relations a Models).
 */
class RoutineRepositoryImp(
    private val routineDao: RoutineDao
) : RoutineRepository {

    override fun getActiveMicrocycle(): Flow<RoutineMicrocycle?> {
        return routineDao.getActiveMicrocycle().map { relation ->
            relation?.toDomainModel()
        }
    }

    override fun getAllMicrocycles(): Flow<List<RoutineMicrocycle>> {
        return routineDao.getAllMicrocycles().map { list ->
            list.map { it.toDomainModel() }
        }
    }

    override fun getMicrocycleById(microcycleId: Long): Flow<RoutineMicrocycle?> {
        return routineDao.getMicrocycleById(microcycleId).map { it?.toDomainModel() }
    }

    override fun getRoutineDay(dayId: Long?): Flow<RoutineDay?> {
        return routineDao.getDayWithSlots(dayId).map { it?.toDomainModel() }
    }

    // Funciones granulares de actualización. Solo afectan una pequeña parte de la base de datos.
    override suspend fun updateSlotTargetSets(slotId: Long, targetSets: Int) {
        routineDao.updateSlotTargetSets(slotId, targetSets)
    }

    override suspend fun updateSlotTargetReps(slotId: Long, targetReps: Int?) {
        routineDao.updateSlotTargetReps(slotId, targetReps)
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
        routineDao.updateMicrocycleName(microcycleId, newName)
    }

    // Funciones de Inserción. Convierten los parámetros sueltos en Entidades antes de guardarlos.
    override suspend fun createMicrocycle(name: String, blueprintType: String, isActive: Boolean): Long {
        val newMicrocycle = MicrocycleEntity(
            name = name,
            blueprintType = blueprintType,
            isActive = isActive
        )
        return routineDao.insertMicrocycle(newMicrocycle)
    }

    override suspend fun addDayToMicrocycle(microcycleId: Long, order: Int, focus: String): Long {
        val newDay = DayEntity(
            microcycleId = microcycleId,
            order = order,
            focus = focus
        )
        return routineDao.insertDay(newDay)
    }

    override suspend fun addExerciseSlot(dayId: Long, exerciseId: String, order: Int, targetSets: Int, targetReps: Int?): Long {
        val newSlot = SlotEntity(
            dayId = dayId,
            exerciseId = exerciseId,
            order = order,
            targetSets = targetSets,
            targetReps = targetReps
        )
        return routineDao.insertSlot(newSlot)
    }

    override suspend fun removeExerciseSlot(slotId: Long?) {
        routineDao.deleteSlotById(slotId)
    }

    override suspend fun updateActiveMicrocycle(microcycleId: Long) {
        routineDao.updateActiveMicrocycle(microcycleId)
    }
}

// =================================================================================================
// EXERCISE REPOSITORY (Gestión del catálogo local y remoto)
// =================================================================================================

/**
 * [ExerciseRepositoryImp]
 * SINGLE SOURCE OF TRUTH (Única fuente de la verdad): Este es el único lugar de la app
 * que sabe que existen dos fuentes de datos distintas (Room para lo local, Ktor para internet).
 */
class ExerciseRepositoryImp(
    private val exerciseDao: ExerciseDao,
    private val ktorClient: ExerciseApiClient
) : ExerciseRepository {

    // 1. Operaciones Locales (Devuelven Flows para actualizar la UI en tiempo real)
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

    // 2. Operaciones de Persistencia (Guardar de la red a la base de datos)
    override suspend fun saveRemoteExerciseToLocal(exercise: Exercise) {
        val entity = exercise.toEntity() // Invierte el mapeo (de Dominio a Entidad)
        exerciseDao.insertExercise(entity)
    }

    override suspend fun deleteLocalExercise(exercise: Exercise) {
        val entity = exercise.toEntity()
        exerciseDao.deleteExercise(entity)
    }

    override suspend fun getExerciseById(id: String): Exercise? {
        return exerciseDao.getExerciseById(id)?.toDomainModel()
    }

    // 3. Operaciones Remotas (Consumo de la API)
    override suspend fun getRemoteExercises(query: String): Result<List<Exercise>> {
        return try {
            // Descarga el JSON y lo convierte a DTOs
            val remoteDtos: List<ExerciseDto> = ktorClient.fetchRemoteExercises()
            // Aplica el buscador (filtra por nombre ignorando mayúsculas)
            val filteredDtos = remoteDtos.filter { dto -> dto.name.contains(query, ignoreCase = true) }
            // Mapea los DTOs filtrados a Modelos de Dominio puros
            val domainModels = filteredDtos.map { dto -> dto.toDomainModel() }

            // Envuelve el resultado en un objeto Result.success para manejo seguro en la UI
            Result.success(domainModels)
        }
        catch (e: Exception) {
            // Si el teléfono no tiene internet o el servidor cae, atrapa el error elegantemente
            Result.failure(e)
        }
    }
}

// =================================================================================================
// ANALYSIS REPOSITORY (Puente de Estadísticas)
// =================================================================================================

/**
 * [AnalysisRepositoryImp]
 * Este repositorio actúa como un simple pasamanos.
 * ¿Por qué existe si solo llama al DAO directamente? Para mantener la coherencia de la arquitectura.
 * Si la UI llamara directamente al AnalysisDao, rompería la regla de que la vista no debe
 * comunicarse jamás con las capas de bases de datos.
 */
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