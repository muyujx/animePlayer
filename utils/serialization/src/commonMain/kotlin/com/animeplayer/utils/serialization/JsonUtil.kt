package com.animeplayer.utils.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

object JsonUtil {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    inline fun <reified T> parse(jsonString: String): T? {
        return try {
            json.decodeFromString<T>(jsonString)
        } catch (e: Exception) {
            null
        }
    }

    fun <T> stringify(obj: T, serializer: KSerializer<T>): String? {
        return try {
            json.encodeToString(serializer, obj)
        } catch (e: Exception) {
            null
        }
    }
}