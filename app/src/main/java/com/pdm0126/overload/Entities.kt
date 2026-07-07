package com.pdm0126.overload

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// =================================================================================================
// SECCIÓN 1: PLANIFICACIÓN (El "Blueprint" o plantilla de la rutina)
// =================================================================================================

/**
 * [MicrocycleEntity]
 * Representa un programa de entrenamiento a nivel macro (ej. "Rutina de Fuerza 2026").
 * Es la raíz de la jerarquía de rutinas. Solo un microciclo puede estar activo a la vez.
 */
@Entity(tableName = "microcycles_table")
data class MicrocycleEntity(
    @PrimaryKey(autoGenerate = true)
    val microcycleId: Long = 0,
    val name: String,           // Nombre dado por el usuario
    val blueprintType: String,  // Plantilla base usada (ej. "PPL"). Es metadato para la UI.
    val isActive: Boolean = false // Indica si es el plan que el usuario está siguiendo actualmente
)

/**
 * [DayEntity]
 * Representa un día de entrenamiento dentro de un Microciclo (ej. Día 1: "Empuje").
 * Regla de negocio: Si se elimina el Microciclo padre, se eliminan todos sus días (CASCADE).
 */
@Entity(
    tableName = "days_table",
    foreignKeys = [
        ForeignKey(
            entity = MicrocycleEntity::class,
            parentColumns = ["microcycleId"],
            childColumns = ["microcycleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("microcycleId")]
)
data class DayEntity(
    @PrimaryKey(autoGenerate = true)
    val dayId: Long = 0,
    val microcycleId: Long, // ID del programa al que pertenece
    val order: Int,         // Orden de ejecución en la semana (1, 2, 3...)
    val focus: String       // Etiqueta del día (ej. "Push", "Pull", "Legs")
)

/**
 * [SlotEntity]
 * Representa el "espacio" o "bloque" reservado para un ejercicio dentro de un Día.
 * Regla de negocio: Un slot depende tanto del Día como del Ejercicio del catálogo.
 * Si se borra el Día, se borra el Slot. Si se borra el Ejercicio del catálogo, también se borra el Slot (CASCADE).
 */
@Entity(
    tableName = "slots_table",
    foreignKeys = [
        ForeignKey(
            entity = DayEntity::class,
            parentColumns = ["dayId"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["exerciseId"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dayId"), Index("exerciseId")]
)
data class SlotEntity(
    @PrimaryKey(autoGenerate = true)
    val slotId: Long = 0,
    val dayId: Long,
    val exerciseId: String,   // Vínculo con el catálogo de ejercicios
    val order: Int,           // Orden en el que se ejecuta el ejercicio en ese día
    val targetSets: Int,      // Objetivo de series planificadas
    val targetReps: Int? = null // Objetivo de repeticiones (null = libre/autoregulado)
)

// =================================================================================================
// SECCIÓN 2: CATÁLOGO DE EJERCICIOS
// =================================================================================================

/**
 * [ExerciseEntity]
 * El diccionario estático de ejercicios disponibles en la app.
 * No guarda datos de rendimiento, solo información anatómica y técnica.
 */
@Serializable
@Entity(tableName = "exercises_table")
data class ExerciseEntity(
    @PrimaryKey
    val exerciseId: String,
    val name: String,
    val mainMuscleGroup: String, // Usado para agrupar estadísticas en Análisis
    val mechanic: String,        // ej. "Compuesto" o "Aislamiento"
    val targetMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val instructions: List<String>,
    val remoteImagesUrls: List<String>
)

// =================================================================================================
// SECCIÓN 3: EJECUCIÓN (El historial real de entrenamiento)
// =================================================================================================

/**
 * [WorkoutSessionEntity]
 * Representa la visita al gimnasio de un usuario en un momento específico.
 * Regla de negocio CLAVE: Si el usuario elimina el Día de la rutina (DayEntity),
 * usamos SET_NULL. Esto desvincula la sesión del plan, pero NO borra el historial
 * para no arruinar las gráficas de progreso del usuario.
 */
@Entity(
    tableName = "workout_sessions_table",
    foreignKeys = [
        ForeignKey(
            entity = DayEntity::class,
            parentColumns = ["dayId"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.SET_NULL // Conserva el historial si la rutina original se borra
        )
    ],
    indices = [Index("dayId")]
)
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val sessionId: Long = 0,
    val dayId: Long?,               // Día de la rutina que inspiró este entrenamiento
    val startTimestamp: Long,       // Timestamp de cuando le dio a "Iniciar"
    val endTimestamp: Long? = null  // Timestamp de fin. Si es NULL, la sesión sigue en curso.
)

/**
 * [WorkoutSetEntity]
 * El nivel de granularidad más bajo. Representa un levantamiento físico real (una serie).
 * Regla de negocio: Si se borra la Sesión, se borran sus series (CASCADE).
 * Si se borra el Slot del plan original, la serie sobrevive (SET_NULL) como registro histórico.
 */
@Entity(
    tableName = "workout_sets_table",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SlotEntity::class,
            parentColumns = ["slotId"],
            childColumns = ["slotId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["exerciseId"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("slotId"), Index("exerciseId")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true)
    val setId: Long = 0,
    val sessionId: Long,        // A qué sesión pertenece
    val slotId: Long?,          // Qué bloque de la rutina estaba completando
    val exerciseId: String,     // Qué ejercicio físico realizó
    val setNumber: Int,         // Ordinal (Serie 1, Serie 2, etc.)
    val weightKg: Float,        // Peso levantado
    val reps: Int,              // Repeticiones logradas
    val rir: Int? = null,       // Repeticiones en Reserva (intensidad percibida)
    val isRirEnabled: Boolean,  // Bandera para saber si el RIR fue medido
    val rirFactor: Float        // Factor matemático pre-calculado para facilitar consultas de análisis
)