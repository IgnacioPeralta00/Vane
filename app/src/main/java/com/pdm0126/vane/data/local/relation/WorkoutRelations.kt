package com.pdm0126.vane.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.pdm0126.vane.data.local.entity.WorkoutSessionEntity
import com.pdm0126.vane.data.local.entity.WorkoutSetEntity

// Una sesión de entrenamiento con todas sus series registradas
data class SessionWithSets(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(
        parentColumn = "sessionId",
        entityColumn = "sessionId"
    )
    val sets: List<WorkoutSetEntity>
)
