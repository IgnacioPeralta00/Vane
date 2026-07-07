package com.pdm0126.overload.data.local

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pdm0126.overload.data.local.converter.Converters
import com.pdm0126.overload.data.local.dao.AnalysisDao
import com.pdm0126.overload.data.local.dao.ExerciseDao
import com.pdm0126.overload.data.local.dao.RoutineDao
import com.pdm0126.overload.data.local.dao.WorkoutDao
import com.pdm0126.overload.data.local.entity.ExerciseEntity
import com.pdm0126.overload.data.local.entity.DayEntity
import com.pdm0126.overload.data.local.entity.MicrocycleEntity
import com.pdm0126.overload.data.local.entity.SlotEntity
import com.pdm0126.overload.data.local.entity.WorkoutSessionEntity
import com.pdm0126.overload.data.local.entity.WorkoutSetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

// =================================================================================================
// CONFIGURACIÓN PRINCIPAL DE LA BASE DE DATOS
// =================================================================================================

/**
 * [@Database]
 * Define la estructura global de SQLite.
 * - entities: Enumera todas las tablas (Entities) que existirán en la base de datos.
 * - version: Fundamental para las migraciones. Si agregas una columna nueva en el futuro, este número debe subir.
 */
@Database(
    entities = [
        ExerciseEntity::class,
        MicrocycleEntity::class,
        DayEntity::class,
        SlotEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class
    ],
    version = 4,
    exportSchema = false
)
/**
 * [@TypeConverters]
 * Le inyecta a Room la clase "Converters" que creamos antes, enseñándole cómo
 * leer y escribir tipos de datos complejos (como List<String>) usando JSON.
 */
@TypeConverters(Converters::class)
abstract class OverloadDatabase : RoomDatabase() {

    // Declaración de los DAOs: Son las "puertas" de acceso a las tablas.
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun analysisDao(): AnalysisDao

    // =================================================================================================
    // PATRÓN SINGLETON (Gestión de Memoria)
    // =================================================================================================
    companion object {
        /**
         * [@Volatile]
         * Asegura que el valor de INSTANCE sea siempre el mismo y esté actualizado para todos los
         * hilos (Threads) de ejecución al mismo tiempo.
         */
        @Volatile
        private var INSTANCE: OverloadDatabase? = null

        /**
         * [getDatabase]
         * Única forma de instanciar la base de datos en toda la app.
         * 'synchronized(this)' crea un candado: si dos partes de la app intentan pedir la base de datos
         * exactamente al mismo milisegundo, una se pone en pausa hasta que la otra termine.
         * Esto evita crear dos conexiones a SQLite, lo cual crashearía la app o causaría fugas de memoria.
         */
        fun getDatabase(context: Context, scope: CoroutineScope): OverloadDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext, // Usa el contexto de la App, no de una pantalla, para que no muera.
                    OverloadDatabase::class.java,
                    "overload_database"
                )
                    // Como la app está en desarrollo, si el esquema cambia, destruye todo y vuelve a crear
                    // las tablas limpias en lugar de pedir migraciones manuales complejas.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    // Engancha el Callback de inicialización (Día Cero).
                    .addCallback(OverloadDatabaseCallback(context, scope) { INSTANCE!! })
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }

    // =================================================================================================
    // ESTRATEGIA DEL "DÍA CERO" (Pre-población)
    // =================================================================================================

    /**
     * [OverloadDatabaseCallback]
     * Escucha los eventos del ciclo de vida de la propia base de datos.
     */
    private class OverloadDatabaseCallback(
        private val context: Context,
        private val scope: CoroutineScope,
        private val provider: () -> OverloadDatabase
    ) : Callback() {

        /**
         * [onCreate]
         * Este método se dispara UNA SOLA VEZ en la vida: justo después de que Room
         * crea las tablas vacías tras instalar la app.
         */
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            // Lanza una corrutina en Dispatchers.IO (hilo de fondo).
            // Leer un JSON e insertarlo bloquearía la pantalla si se hiciera en el hilo principal.
            scope.launch(Dispatchers.IO) {
                populateDatabase(provider().exerciseDao(), context)
            }
        }

        /**
         * [populateDatabase]
         * Lee el archivo "basic_exercises.json" guardado físicamente en la carpeta 'assets' del teléfono.
         * Lo convierte en una lista de ExerciseEntity y los inserta de golpe usando el DAO.
         * Esto garantiza que el usuario tenga un catálogo básico listo para usar aunque
         * abra la app por primera vez en Modo Avión.
         */
        suspend fun populateDatabase(exerciseDao: ExerciseDao, context: Context) {
            try {
                val inputStream = context.assets.open("basic_exercises.json")
                val jsonString = inputStream.bufferedReader().use { it.readText() }

                val jsonParser = Json { ignoreUnknownKeys = true }
                val exercises = jsonParser.decodeFromString<List<ExerciseEntity>>(jsonString)

                exerciseDao.insertAll(exercises)
                Log.d("OverloadDB", "Éxito: Base de datos inicializada con ${exercises.size} ejercicios.")
            } catch (e: Exception) {
                Log.e("OverloadDB", "Error fatal poblando la base de datos: ${e.localizedMessage}")
            }
        }
    }
}