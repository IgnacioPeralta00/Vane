package com.pdm0126.overload

import androidx.room.Embedded
import androidx.room.Relation
import com.pdm0126.overload.data.local.entity.DayEntity
import com.pdm0126.overload.data.local.entity.ExerciseEntity
import com.pdm0126.overload.data.local.entity.MicrocycleEntity
import com.pdm0126.overload.data.local.entity.SlotEntity
import com.pdm0126.overload.data.local.entity.WorkoutSessionEntity
import com.pdm0126.overload.data.local.entity.WorkoutSetEntity


// =================================================================================================
// ESTRUCTURAS JERÁRQUICAS DE PLANIFICACIÓN (Blueprint)
// =================================================================================================

/**
 * [SlotWithExercise]
 * Une un "espacio" de la rutina con la información real del ejercicio físico que lo ocupa.
 * @Embedded: Incluye todos los campos de SlotEntity en este objeto.
 * @Relation: Le dice a Room "Busca en ExerciseEntity el registro cuyo exerciseId coincida con el exerciseId de este slot".
 */
data class SlotWithExercise(
    @Embedded val slot: SlotEntity,
    @Relation(
        parentColumn = "exerciseId",
        entityColumn = "exerciseId"
    )
    val exercise: ExerciseEntity
)

/**
 * [DayWithSlots]
 * Une un día específico de la rutina con todos los ejercicios (slots) programados para ese día.
 * Relación de 1 a N (Un día tiene Muchos slots).
 */
data class DayWithSlots(
    @Embedded val day: DayEntity,
    @Relation(
        entity = SlotEntity::class,
        parentColumn = "dayId",
        entityColumn = "dayId"
    )
    val slots: List<SlotWithExercise> // Fíjate que usa la clase de relación de arriba para crear dependencias anidadas
)

/**
 * [MicrocycleWithDays]
 * La cima del árbol de planificación. Trae la rutina completa, empotrando todos sus días,
 * los cuales a su vez traen todos sus slots y ejercicios.
 * Devuelve la estructura entera de la rutina en una sola llamada a la base de datos.
 */
data class MicrocycleWithDays(
    @Embedded val microcycle: MicrocycleEntity,
    @Relation(
        entity = DayEntity::class,
        parentColumn = "microcycleId",
        entityColumn = "microcycleId"
    )
    val days: List<DayWithSlots>
)

// =================================================================================================
// ESTRUCTURAS JERÁRQUICAS DE EJECUCIÓN (Historial)
// =================================================================================================

/**
 * [SessionWithSets]
 * Agrupa una sesión de entrenamiento específica con todo el historial de series que el usuario
 * registró durante ese tiempo. Relación de 1 a N.
 */
data class SessionWithSets(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "sessionId",
        entityColumn = "sessionId"
    )
    val sets: List<WorkoutSetEntity>
)