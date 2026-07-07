package com.pdm0126.overload

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.pdm0126.overload.domain.model.ExerciseVolumeRecord
import com.pdm0126.overload.domain.model.MuscleDistribution
import com.pdm0126.overload.domain.model.MuscleProgressionRecord
import kotlinx.coroutines.flow.Flow

// =================================================================================================
// WORKOUT DAO (Gestión del entrenamiento en tiempo real e historial)
// =================================================================================================
@Dao
interface WorkoutDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    /**
     * Busca la única sesión que no tiene fecha de fin.
     * @Transaction indica a Room que recupere la sesión junto con toda su lista de series (SessionWithSets)
     * de forma atómica (bloqueando temporalmente la DB para evitar datos corruptos).
     */
    @Transaction
    @Query("SELECT * FROM workout_sessions_table WHERE endTimestamp IS NULL LIMIT 1")
    fun getActiveSession(): Flow<SessionWithSets?>

    @Query("SELECT * FROM workout_sessions_table WHERE dayId = :dayId ORDER BY startTimestamp DESC")
    fun getSessionsByDayId(dayId: Long): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions_table WHERE dayId = :dayId AND endTimestamp IS NOT NULL ORDER BY startTimestamp DESC LIMIT 1")
    suspend fun getLastCompletedSessionForDay(dayId: Long): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: WorkoutSetEntity): Long

    @Query("DELETE FROM workout_sets_table WHERE setId = :setId")
    suspend fun deleteSetById(setId: Long)

    @Query("DELETE FROM workout_sessions_table WHERE sessionId = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("SELECT * FROM workout_sets_table WHERE sessionId = :sessionId ORDER BY slotId, setNumber")
    fun getSetsForSession(sessionId: Long): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets_table WHERE slotId = :slotId AND sessionId = :sessionId ORDER BY setNumber")
    fun getSetsBySlotAndSession(slotId: Long, sessionId: Long): Flow<List<WorkoutSetEntity>>

    /**
     * Consulta compleja para la pantalla de entrenamiento: "Objetivo a superar".
     * Propósito: Encuentra las series de un ejercicio específico, pero SOLO de la última sesión finalizada en la que se hizo dicho ejercicio.
     * Mecanismo: Usa una subconsulta (subquery) para buscar el ID de la sesión más reciente donde aparezca ese ejercicio,
     * y luego recupera las series ordenadas asociadas a ese ID.
     */
    @Query("""
        SELECT ws.* FROM workout_sets_table ws
        INNER JOIN workout_sessions_table wss ON ws.sessionId = wss.sessionId
        WHERE ws.exerciseId = :exerciseId
          AND wss.endTimestamp IS NOT NULL
          AND wss.sessionId = (
              SELECT wss2.sessionId FROM workout_sets_table ws2
              INNER JOIN workout_sessions_table wss2 ON ws2.sessionId = wss2.sessionId
              WHERE ws2.exerciseId = :exerciseId AND wss2.endTimestamp IS NOT NULL
              ORDER BY wss2.startTimestamp DESC LIMIT 1
          )
        ORDER BY ws.setNumber ASC
    """)
    suspend fun getLastSetsForExercise(exerciseId: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_sessions_table WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getSessionSnapshot(sessionId: Long): WorkoutSessionEntity?
}

// =================================================================================================
// ROUTINE DAO (Gestión del plan de entrenamiento o "Blueprint")
// =================================================================================================
@Dao
interface RoutineDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMicrocycle(microcycle: MicrocycleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: DayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlot(slot: SlotEntity): Long

    @Update
    suspend fun updateMicrocycle(microcycle: MicrocycleEntity)

    @Update
    suspend fun updateDay(day: DayEntity)

    @Query("UPDATE slots_table SET targetReps = :targetReps WHERE slotId = :slotId")
    suspend fun updateSlotTargetReps(slotId: Long, targetReps: Int?)

    @Query("DELETE FROM slots_table WHERE slotId = :slotId")
    suspend fun deleteSlotById(slotId: Long?)

    @Query("UPDATE slots_table SET targetSets = :targetSets WHERE slotId = :slotId")
    suspend fun updateSlotTargetSets(slotId: Long, targetSets: Int)

    @Query("DELETE FROM days_table WHERE dayId = :dayId")
    suspend fun deleteDay(dayId: Long)

    @Query("UPDATE days_table SET focus = :newFocus WHERE dayId = :dayId")
    suspend fun updateDayFocus(dayId: Long, newFocus: String)

    @Query("UPDATE microcycles_table SET name = :newName WHERE microcycleId = :microcycleId")
    suspend fun updateMicrocycleName(microcycleId: Long, newName: String)

    @Query("DELETE FROM microcycles_table WHERE microcycleId = :microcycleId")
    suspend fun deleteMicrocycle(microcycleId: Long)

    /**
     * Extrae el plan activo actual.
     * @Transaction es obligatorio porque devuelve una jerarquía (Microciclo -> Días -> Slots -> Ejercicios).
     */
    @Transaction
    @Query("SELECT * FROM microcycles_table WHERE isActive = 1 LIMIT 1")
    fun getActiveMicrocycle(): Flow<MicrocycleWithDays?>

    @Transaction
    @Query("SELECT * FROM microcycles_table")
    fun getAllMicrocycles(): Flow<List<MicrocycleWithDays>>

    @Transaction
    @Query("SELECT * FROM microcycles_table WHERE microcycleId = :microcycleId")
    fun getMicrocycleById(microcycleId: Long): Flow<MicrocycleWithDays?>

    @Transaction
    @Query("SELECT * FROM days_table WHERE dayId = :dayId LIMIT 1")
    fun getDayWithSlots(dayId: Long?): Flow<DayWithSlots?>

    /**
     * Transacción personalizada: Garantiza que solo un microciclo sea el "Activo" a la vez.
     * Ejecuta dos consultas secuenciales de forma segura.
     */
    @Transaction
    suspend fun updateActiveMicrocycle(microcycleId: Long) {
        clearAllActiveMicrocycles()
        setActiveMicrocycleById(microcycleId)
    }

    @Query("UPDATE microcycles_table SET isActive = 0")
    suspend fun clearAllActiveMicrocycles()

    @Query("UPDATE microcycles_table SET isActive = 1 WHERE microcycleId = :microcycleId")
    suspend fun setActiveMicrocycleById(microcycleId: Long)
}

// =================================================================================================
// EXERCISE DAO (Gestión del Catálogo Local)
// =================================================================================================
@Dao
interface ExerciseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseEntity)

    @Query("SELECT * FROM exercises_table")
    fun getAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises_table WHERE mainMuscleGroup = :muscleGroup")
    fun getExercisesByMuscleGroup(muscleGroup: String): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises_table WHERE exerciseId = :id LIMIT 1")
    suspend fun getExerciseById(id: String): ExerciseEntity?
}

// =================================================================================================
// ANALYSIS DAO (Motor estadístico por SQL)
// =================================================================================================
@Dao
interface AnalysisDao {

    /**
     * Calcula el tonelaje bruto (Volumen = Peso x Repeticiones) a lo largo del tiempo para un ejercicio.
     * Agrupa todas las series de una misma sesión (GROUP BY wss.sessionId) para dar un total por día.
     */
    @Query("""
        SELECT wss.startTimestamp AS timestamp, 
               SUM(ws.weightKg * ws.reps) AS totalVolume
        FROM workout_sets_table ws
        INNER JOIN workout_sessions_table wss ON ws.sessionId = wss.sessionId
        WHERE ws.exerciseId = :exerciseId 
          AND wss.endTimestamp IS NOT NULL
        GROUP BY wss.sessionId
        ORDER BY wss.startTimestamp ASC
    """)
    fun getVolumeProgressionForExercise(exerciseId: String): Flow<List<ExerciseVolumeRecord>>

    /**
     * Calcula el "Volumen Efectivo" de un músculo específico a lo largo del tiempo.
     * Hace un JOIN con los ejercicios para saber el músculo, y multiplica el peso x reps x el RIR (intensidad).
     */
    @Query("""
        SELECT wss.startTimestamp AS timestamp, 
               e.mainMuscleGroup AS muscleGroup, 
               SUM(ws.weightKg * ws.reps * ws.rirFactor) AS effectiveVolume
        FROM workout_sets_table ws
        INNER JOIN exercises_table e ON ws.exerciseId = e.exerciseId
        INNER JOIN workout_sessions_table wss ON ws.sessionId = wss.sessionId
        WHERE e.mainMuscleGroup = :muscleGroup 
          AND wss.endTimestamp IS NOT NULL
        GROUP BY wss.sessionId, e.mainMuscleGroup
        ORDER BY wss.startTimestamp ASC
    """)
    fun getEffectiveVolumeProgressionForMuscle(muscleGroup: String): Flow<List<MuscleProgressionRecord>>

    /**
     * Genera la distribución global de entrenamiento (Gráfico de torta/barras general).
     * Suma absolutamente todo el volumen efectivo agrupándolo por grupo muscular.
     */
    @Query("""
        SELECT e.mainMuscleGroup AS muscleGroup, 
               SUM(ws.weightKg * ws.reps * ws.rirFactor) AS totalEffectiveVolume
        FROM workout_sets_table ws
        INNER JOIN exercises_table e ON ws.exerciseId = e.exerciseId
        INNER JOIN workout_sessions_table wss ON ws.sessionId = wss.sessionId
        WHERE wss.endTimestamp IS NOT NULL
        GROUP BY e.mainMuscleGroup
        ORDER BY totalEffectiveVolume DESC
    """)
    fun getOverallMuscleDistribution(): Flow<List<MuscleDistribution>>
}