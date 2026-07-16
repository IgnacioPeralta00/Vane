package com.pdm0126.overload.data.mapper

import com.pdm0126.overload.data.local.relation.DayWithExercises
import com.pdm0126.overload.data.local.relation.RoutineWithDays
import com.pdm0126.overload.data.local.relation.DayExerciseWithExercise
import com.pdm0126.overload.domain.model.RoutineDay
import com.pdm0126.overload.domain.model.Routine
import com.pdm0126.overload.domain.model.DayExercise

fun DayExerciseWithExercise.toDomainModel(): DayExercise {
    return DayExercise(
        dayExerciseId = dayExercise.dayExerciseId,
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
        dayExercises = slots.map { it.toDomainModel() }.sortedBy { it.order }
    )
}

fun RoutineWithDays.toDomainModel(): Routine {
    return Routine(
        routineId = microcycle.routineId,
        name = microcycle.name,
        splitType = microcycle.splitType,
        isActive = microcycle.isActive,
        // Ordenamos los días cronológicamente
        days = days.map { it.toDomainModel() }.sortedBy { it.order }
    )
}

