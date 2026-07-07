package com.pdm0126.overload

import com.pdm0126.overload.data.local.entity.ExerciseEntity
import com.pdm0126.overload.data.local.entity.WorkoutSessionEntity
import com.pdm0126.overload.data.local.entity.WorkoutSetEntity
import com.pdm0126.overload.data.local.relation.DayWithSlots
import com.pdm0126.overload.data.local.relation.MicrocycleWithDays
import com.pdm0126.overload.data.local.relation.SessionWithSets
import com.pdm0126.overload.data.local.relation.SlotWithExercise
import com.pdm0126.overload.data.remote.dto.ExerciseDto
import com.pdm0126.overload.domain.TechnicalDictionary
import com.pdm0126.overload.domain.model.Exercise
import com.pdm0126.overload.domain.model.RoutineDay
import com.pdm0126.overload.domain.model.RoutineMicrocycle
import com.pdm0126.overload.domain.model.RoutineSlot
import com.pdm0126.overload.domain.model.WorkoutSession
import com.pdm0126.overload.domain.model.WorkoutSet

// =================================================================================================
// MAPEOS DE CATÁLOGO DE EJERCICIOS
// =================================================================================================

/** Convierte los datos locales de SQLite al modelo que la UI entiende. */
fun ExerciseEntity.toDomainModel() : Exercise {
    return Exercise(
        id = exerciseId,
        name = name,
        muscleGroup = mainMuscleGroup,
        mechanic = mechanic,
        targetMuscles = targetMuscles,
        secondaryMuscles = secondaryMuscles,
        equipment = equipment,
        instructions = instructions,
        remoteImages = remoteImagesUrls
    )
}

/** Inverso: Cuando la UI quiere guardar un ejercicio, lo convierte al formato de SQLite. */
fun Exercise.toEntity() : ExerciseEntity {
    return ExerciseEntity(
        exerciseId = id,
        name = name,
        mainMuscleGroup = muscleGroup,
        mechanic = mechanic,
        targetMuscles = targetMuscles,
        secondaryMuscles = secondaryMuscles,
        equipment = equipment,
        instructions = instructions,
        remoteImagesUrls = remoteImages
    )
}

/** * Convierte el JSON crudo que viene de la API de internet (DTO) a nuestro modelo de dominio.
 * AQUÍ SUCEDE LA NORMALIZACIÓN: Usa "TechnicalDictionary" para estandarizar textos (ej. traducir
 * "barbell" a "Barra" o categorizar músculos) antes de que la app los procese.
 */
fun ExerciseDto.toDomainModel(): Exercise {
    return Exercise(
        id = id.lowercase(),
        name = name,
        muscleGroup = TechnicalDictionary.getGeneralGroup(primaryMuscles.first()),
        mechanic = TechnicalDictionary.getMechanic(mechanic),
        targetMuscles = primaryMuscles.map { muscle -> TechnicalDictionary.getSpecificMuscle(muscle) },
        secondaryMuscles = secondaryMuscles.map {muscle -> TechnicalDictionary.getSpecificMuscle(muscle) },
        equipment = TechnicalDictionary.getEquipment(equipment),
        instructions = instructions,
        remoteImages = images
    )
}

// =================================================================================================
// MAPEOS DE RUTINAS (Desensamblando los árboles de relaciones)
// =================================================================================================

/** Aísla la configuración del slot y anida el ejercicio limpio */
fun SlotWithExercise.toDomainModel(): RoutineSlot {
    return RoutineSlot(
        slotId = slot.slotId,
        order = slot.order,
        targetSets = slot.targetSets,
        targetReps = slot.targetReps,
        exercise = exercise.toDomainModel()
    )
}

/** * Extrae un Día y mapea todos sus Slots.
 * ORDENAMIENTO EN ORIGEN: Usa `.sortedBy { it.order }` para garantizar que la UI
 * reciba siempre los ejercicios en la secuencia en la que el usuario los planificó.
 */
fun DayWithSlots.toDomainModel(): RoutineDay {
    return RoutineDay(
        dayId = day.dayId,
        order = day.order,
        focus = day.focus,
        slots = slots.map { it.toDomainModel() }.sortedBy { it.order }
    )
}

/** Igual que el anterior, pero ordena los días cronológicamente para armar el microciclo. */
fun MicrocycleWithDays.toDomainModel(): RoutineMicrocycle {
    return RoutineMicrocycle(
        microcycleId = microcycle.microcycleId,
        name = microcycle.name,
        blueprintType = microcycle.blueprintType,
        isActive = microcycle.isActive,
        days = days.map { it.toDomainModel() }.sortedBy { it.order }
    )
}

// =================================================================================================
// MAPEOS DE HISTORIAL DE ENTRENAMIENTO
// =================================================================================================

fun WorkoutSetEntity.toDomainModel(): WorkoutSet {
    return WorkoutSet(
        setId = setId,
        sessionId = sessionId,
        slotId = slotId,
        exerciseId = exerciseId,
        setNumber = setNumber,
        weightKg = weightKg,
        reps = reps,
        rir = rir,
        isRirEnabled = isRirEnabled,
        rirFactor = rirFactor
    )
}

fun WorkoutSessionEntity.toDomainModel(sets: List<WorkoutSet> = emptyList()): WorkoutSession {
    return WorkoutSession(
        sessionId = sessionId,
        dayId = dayId,
        startTimestamp = startTimestamp,
        endTimestamp = endTimestamp,
        sets = sets
    )
}

/**
 * Toma la sesión con todas las series que hizo el usuario.
 * ORDENAMIENTO COMPUESTO: Usa `.sortedWith(compareBy({ it.slotId }, { it.setNumber }))`.
 * Esto agrupa las series de forma lógica: primero por el ejercicio que estaba haciendo (slot),
 * y dentro de ese ejercicio, por el orden en el que hizo cada serie.
 */
fun SessionWithSets.toDomainModel(): WorkoutSession {
    return WorkoutSession(
        sessionId = session.sessionId,
        dayId = session.dayId,
        startTimestamp = session.startTimestamp,
        endTimestamp = session.endTimestamp,
        sets = sets.map { it.toDomainModel() }.sortedWith(compareBy({ it.slotId }, { it.setNumber }))
    )
}