package com.pdm0126.overload.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.pdm0126.overload.data.local.entity.RoutineDayEntity
import com.pdm0126.overload.data.local.entity.ExerciseEntity
import com.pdm0126.overload.data.local.entity.RoutineEntity
import com.pdm0126.overload.data.local.entity.DayExerciseEntity

// Un Slot con la metadata completa de su ejercicio
data class DayExerciseWithExercise(
    @Embedded val dayExercise: DayExerciseEntity,
    @Relation(
        parentColumn = "exerciseId",
        entityColumn = "exerciseId"
    )
    val exercise: ExerciseEntity
)

// Un día con todos sus Slots para ejercicios ordenados
data class DayWithExercises(
    @Embedded val day: RoutineDayEntity,
    @Relation(
        entity = DayExerciseEntity::class,
        parentColumn = "dayId",
        entityColumn = "dayId"
    )
    val slots: List<DayExerciseWithExercise>
)

// El microciclo final que contiene todos sus días ordenados
data class RoutineWithDays(
    @Embedded val microcycle: RoutineEntity,
    @Relation(
        entity = RoutineDayEntity::class,
        parentColumn = "routineId",
        entityColumn = "routineId"
    )
    val days: List<DayWithExercises>
)

