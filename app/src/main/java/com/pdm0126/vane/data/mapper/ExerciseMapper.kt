package com.pdm0126.vane.data.mapper

import com.pdm0126.vane.data.local.entity.ExerciseEntity
import com.pdm0126.vane.data.remote.dto.ExerciseDto
import com.pdm0126.vane.domain.TechnicalDictionary
import com.pdm0126.vane.domain.model.Exercise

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