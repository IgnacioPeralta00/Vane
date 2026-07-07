package com.pdm0126.overload

import androidx.room.Embedded
import androidx.room.Relation
import com.pdm0126.overload.data.local.entity.DayEntity
import com.pdm0126.overload.data.local.entity.ExerciseEntity
import com.pdm0126.overload.data.local.entity.MicrocycleEntity
import com.pdm0126.overload.data.local.entity.SlotEntity
import com.pdm0126.overload.data.local.entity.WorkoutSessionEntity
import com.pdm0126.overload.data.local.entity.WorkoutSetEntity


// -------------------------------------------------------------------------------------------------------------
// Un Slot con la metadata completa de su ejercicio
data class SlotWithExercise(
    @Embedded val slot: com.pdm0126.overload.data.local.entity.SlotEntity,
    @Relation(
        parentColumn = "exerciseId",
        entityColumn = "exerciseId"
    )
    val exercise: ExerciseEntity
)

// Un día con todos sus Slots para ejercicios ordenados
data class DayWithSlots(
    @Embedded val day: com.pdm0126.overload.data.local.entity.DayEntity,
    @Relation(
        entity = SlotEntity::class,
        parentColumn = "dayId",
        entityColumn = "dayId"
    )
    val slots: List<SlotWithExercise>
)

// El microciclo final que contiene todos sus días ordenados
data class MicrocycleWithDays(
    @Embedded val microcycle: MicrocycleEntity,
    @Relation(
        entity = DayEntity::class,
        parentColumn = "microcycleId",
        entityColumn = "microcycleId"
    )
    val days: List<DayWithSlots>
)

// -------------------------------------------------------------------------------------------------------------

data class SessionWithSets(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "sessionId",
        entityColumn = "sessionId"
    )
    val sets: List<WorkoutSetEntity>
)