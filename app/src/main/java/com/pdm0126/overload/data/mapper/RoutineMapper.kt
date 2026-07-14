package com.pdm0126.overload.data.mapper

import com.pdm0126.overload.data.local.relation.DayWithExercises
import com.pdm0126.overload.data.local.relation.RoutineWithDays
import com.pdm0126.overload.data.local.relation.DayExerciseWithExercise
import com.pdm0126.overload.domain.model.RoutineDay
import com.pdm0126.overload.domain.model.RoutineMicrocycle
import com.pdm0126.overload.domain.model.RoutineSlot

fun DayExerciseWithExercise.toDomainModel(): RoutineSlot {
    return RoutineSlot(
        slotId = dayExercise.dayExerciseId,
        order = dayExercise.order,
        targetSets = dayExercise.targetSets,
        targetReps = dayExercise.targetReps,
        exercise = exercise.toDomainModel()
    )
}

fun DayWithExercises.toDomainModel(): RoutineDay {
    return RoutineDay(
        dayId = day.dayId,
        order = day.order,
        focus = day.focus,
        slots = slots.map { it.toDomainModel() }.sortedBy { it.order }
    )
}

fun RoutineWithDays.toDomainModel(): RoutineMicrocycle {
    return RoutineMicrocycle(
        microcycleId = microcycle.routineId,
        name = microcycle.name,
        blueprintType = microcycle.splitType,
        isActive = microcycle.isActive,
        // Ordenamos los días cronológicamente
        days = days.map { it.toDomainModel() }.sortedBy { it.order }
    )
}

