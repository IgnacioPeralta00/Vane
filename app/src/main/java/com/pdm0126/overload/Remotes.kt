package com.pdm0126.overload

import android.util.Log
import com.pdm0126.overload.data.remote.dto.ExerciseDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// =================================================================================================
// CLIENTE DE RED (El puente hacia la API externa)
// =================================================================================================

/**
 * [ExerciseApiClient]
 * Es la clase responsable de gestionar todas las peticiones HTTP hacia el backend.
 * En lugar de usar Retrofit, utiliza Ktor, que es una librería nativa de Kotlin diseñada
 * específicamente para funcionar de manera asíncrona con Corrutinas.
 */
class ExerciseApiClient {
    // La URL de tu Serverless Function alojada en Vercel.
    private val baseUrl = "https://overload-api.vercel.app/api/exercises"

    /**
     * Instancia del cliente HTTP.
     * Utiliza el motor "OkHttp" por debajo, que es el estándar de la industria en Android
     * para manejar conexiones, tiempos de espera (timeouts) y reintentos.
     */
    val client = HttpClient(OkHttp) {

        // 1. NEGOCIACIÓN DE CONTENIDO (De JSON a Objetos Kotlin)
        install(ContentNegotiation) {
            json(Json {
                // PROGRAMACIÓN DEFENSIVA CLAVE:
                // ignoreUnknownKeys = true evita que la aplicación se crashee si el día de mañana
                // la API añade campos nuevos (ej. "video_url") que tu DTO no tiene contemplados.
                ignoreUnknownKeys = true
                isLenient = true
            },
                // Acepta cualquier tipo de contenido en caso de que el servidor no envíe la cabecera estricta de JSON.
                contentType = ContentType.Any
            )
        }

        // 2. SISTEMA DE LOGS
        // Intercepta el tráfico de red y lo imprime en el Logcat de Android Studio.
        // Esencial para depurar problemas de conexión sin tener que usar herramientas externas.
        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    Log.d("KtorClient", message)
                }
            }
            level = LogLevel.ALL // Imprime todo: cabeceras, cuerpo de la petición y respuesta.
        }

        // 3. CONFIGURACIÓN POR DEFECTO
        // Aplica esta URL y estas cabeceras automáticamente a todas las peticiones que haga este cliente.
        defaultRequest {
            url(baseUrl)
            header(HttpHeaders.Accept, "application/json")
            header(HttpHeaders.ContentType, "application/json")
        }
    }

    // =================================================================================================
    // CACHÉ EN MEMORIA Y OBTENCIÓN DE DATOS
    // =================================================================================================

    /**
     * Variable privada que retiene los datos descargados mientras la app siga viva en la memoria RAM.
     */
    private var cachedExercises: List<ExerciseDto>? = null

    /**
     * [fetchRemoteExercises]
     * Función suspendida (se ejecuta en un hilo secundario) que devuelve el catálogo de internet.
     */
    suspend fun fetchRemoteExercises() : List<ExerciseDto>  {
        // PATRÓN DE OPTIMIZACIÓN: Si ya descargamos los ejercicios en esta sesión,
        // devolvemos la caché instantáneamente. Esto ahorra datos móviles al usuario
        // y reduce la carga en el servidor de Vercel.
        if (cachedExercises != null) {
            return cachedExercises!!
        }

        // Si la caché está vacía, hacemos la petición GET real a internet.
        val response: List<ExerciseDto> = client.get("").body()

        // Guardamos la respuesta en memoria para futuras consultas y la retornamos.
        cachedExercises = response
        return response
    }
}

// =================================================================================================
// DATA TRANSFER OBJECT (DTO)
// =================================================================================================

/**
 * [ExerciseDto]
 * Representa la estructura EXACTA del JSON que devuelve la API.
 * * ¿Por qué no usar ExerciseEntity directamente?
 * Por el principio de Separación de Responsabilidades. La base de datos local y la API remota
 * pueden evolucionar a ritmos distintos. Al tener un DTO intermedio, si la API cambia los nombres
 * de sus variables, solo tienes que ajustar este archivo y el Mapeador, sin necesidad de destruir
 * ni migrar las tablas de tu base de datos Room.
 * * Se asignan valores por defecto (ej. = emptyList()) para garantizar que si un campo viene nulo
 * desde la API, el objeto se construya de forma segura sin excepciones de tipo NullPointer.
 */
@Serializable
data class ExerciseDto(
    val id: String,
    val name: String,
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val equipment: String? = null,
    val mechanic: String? = null,
    val instructions: List<String> = emptyList(),
    val images: List<String> = emptyList()
)