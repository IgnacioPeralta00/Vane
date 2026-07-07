package com.pdm0126.overload.data.local.converter

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * [Converters]
 * Proporciona reglas de traducción para que Room pueda almacenar tipos de datos complejos.
 * Se registra en la clase principal OverloadDatabase mediante @TypeConverters.
 */
class Converters {
    private val gson = Gson()

    /**
     * Cuando Room intenta guardar un objeto que contiene una List<String>
     * (como las instrucciones o los músculos secundarios de un ejercicio),
     * esta función la convierte en una única cadena de texto con formato JSON.
     */
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return gson.toJson(value ?: emptyList<String>())
    }

    /**
     * Cuando Room lee esa cadena JSON desde la base de datos,
     * esta función hace el proceso inverso: la parsea y reconstruye la List<String> original
     * para que la aplicación en Kotlin pueda usarla normalmente.
     */
    @TypeConverter
    fun toStringList(value: String): List<String> {
        val listType = object : TypeToken<List<String>>() {}.type
        return try {
            gson.fromJson(value, listType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}