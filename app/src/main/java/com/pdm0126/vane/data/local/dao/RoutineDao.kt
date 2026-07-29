package com.pdm0126.vane.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.pdm0126.vane.data.local.entity.RoutineDayEntity
import com.pdm0126.vane.data.local.entity.RoutineEntity
import com.pdm0126.vane.data.local.entity.DayExerciseEntity
import com.pdm0126.vane.data.local.relation.DayWithExercises
import com.pdm0126.vane.data.local.relation.RoutineWithDays
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDay(day: RoutineDayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: DayExerciseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<DayExerciseEntity>)

    // Actualizaciones/Borrados
    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Update
    suspend fun updateDay(day: RoutineDayEntity)

    @Query("UPDATE day_exercises_table SET targetReps = :targetReps WHERE dayExerciseId = :dayExerciseId")
    suspend fun updateTargetReps(dayExerciseId: Long, targetReps: Int?)

    @Query("DELETE FROM day_exercises_table WHERE dayExerciseId = :dayExerciseId")
    suspend fun deleteExercise(dayExerciseId: Long?)

    @Query("UPDATE day_exercises_table SET targetSets = :targetSets WHERE dayExerciseId = :dayExerciseId")
    suspend fun updateTargetSets(dayExerciseId: Long, targetSets: Int)

    @Query("DELETE FROM routine_days_table WHERE dayId = :dayId")
    suspend fun deleteDay(dayId: Long)

    @Query("UPDATE routine_days_table SET focus = :newFocus WHERE dayId = :dayId")
    suspend fun updateDayFocus(dayId: Long, newFocus: String)
    @Query("UPDATE routines_table SET name = :newName WHERE routineId = :routineId")
    suspend fun updateRoutineName(routineId: Long, newName: String)
    @Query("DELETE FROM routines_table WHERE routineId = :routineId")
    suspend fun deleteMicrocycle(routineId: Long)

    // Consultas principales
    // Con @Transaction room lee nuestras clases de relación y arma el arbol completo
    @Transaction
    @Query("SELECT * FROM routines_table WHERE isActive = 1 LIMIT 1")
    fun getActiveRoutine(): Flow<RoutineWithDays?>

    @Transaction
    @Query("SELECT * FROM routines_table")
    fun getAllRoutines(): Flow<List<RoutineWithDays>>

    @Transaction
    @Query("SELECT * FROM routines_table WHERE routineId = :routineId")
    fun getRoutineById(routineId: Long): Flow<RoutineWithDays?>

    @Transaction
    @Query("SELECT * FROM routine_days_table WHERE dayId = :dayId LIMIT 1")
    fun getDayWithExercises(dayId: Long?): Flow<DayWithExercises?>

    @Transaction
    suspend fun updateActiveRoutine(routineId: Long) {
        deactivateAllRoutines()
        setRoutineActive(routineId)
    }

    @Query("UPDATE routines_table SET isActive = 0")
    suspend fun deactivateAllRoutines()

    @Query("UPDATE routines_table SET isActive = 1 WHERE routineId = :routineId")
    suspend fun setRoutineActive(routineId: Long)
}