package com.andreas.repbook.core.programs

import com.andreas.repbook.core.model.Program
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Result of reading program text that a user pasted or picked. */
sealed interface ProgramParseResult {
    data class Success(val program: Program) : ProgramParseResult
    data class Invalid(val errors: List<String>) : ProgramParseResult
    data class NotJson(val message: String) : ProgramParseResult
}

/** Reads program JSON text and writes programs back to JSON. */
object ProgramParser {

    /** Pretty JSON, used for sharing and storing programs. */
    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun parse(text: String): ProgramParseResult {
        val element = try {
            Json.parseToJsonElement(text)
        } catch (e: SerializationException) {
            return ProgramParseResult.NotJson(e.message?.lineSequence()?.firstOrNull() ?: "")
        }
        return when (val result = ProgramValidator.validate(element)) {
            is ProgramValidator.Result.Valid -> ProgramParseResult.Success(result.program)
            is ProgramValidator.Result.Invalid -> ProgramParseResult.Invalid(result.errors)
        }
    }

    fun toJson(program: Program): String = json.encodeToString(Program.serializer(), program)

    /** Reads JSON that this app wrote itself (already validated). */
    fun fromStoredJson(text: String): Program = json.decodeFromString(Program.serializer(), text)
}
