package com.andreas.repbook.core.programs

import com.andreas.repbook.core.model.Day
import com.andreas.repbook.core.model.DefaultDayColors
import com.andreas.repbook.core.model.Exercise
import com.andreas.repbook.core.model.Extra
import com.andreas.repbook.core.model.ExtraGroup
import com.andreas.repbook.core.model.ExtraItem
import com.andreas.repbook.core.model.Program
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * Checks a program file and turns it into a clean [Program].
 *
 * This is a direct port of `validate()` in the web app, with the same rules and the
 * **same error messages**, so both apps say the same thing about the same file.
 * Too-long texts are cut, missing values get defaults, and real mistakes become errors.
 */
object ProgramValidator {

    sealed interface Result {
        data class Valid(val program: Program) : Result
        data class Invalid(val errors: List<String>) : Result
    }

    fun validate(json: JsonElement): Result {
        if (json !is JsonObject) {
            return Result.Invalid(listOf("The file must contain one JSON object, starting with {."))
        }
        val errors = mutableListOf<String>()

        val name = json.string("name")?.trim()
        if (name.isNullOrEmpty()) errors += "Add a \"name\" for the program."

        val days = mutableListOf<Day>()
        val daysJson = json["days"] as? JsonArray
        if (daysJson.isNullOrEmpty()) {
            errors += "Add a \"days\" list with at least one day."
        } else {
            daysJson.forEachIndexed { dayIndex, dayJson ->
                readDay(dayJson, dayIndex, errors)?.let { days += it }
            }
        }

        if (errors.isNotEmpty()) return Result.Invalid(errors)
        return Result.Valid(
            Program(
                name = name!!.take(80),
                author = json.string("author")?.take(60) ?: "",
                description = json.string("description")?.take(200) ?: "",
                days = days,
                extras = readExtras(json["extras"]),
            ),
        )
    }

    private fun readDay(json: JsonElement, dayIndex: Int, errors: MutableList<String>): Day? {
        val where = "Day ${dayIndex + 1}"
        if (json !is JsonObject) {
            errors += "$where must be an object."
            return null
        }
        val exercisesJson = json["exercises"] as? JsonArray
        if (exercisesJson.isNullOrEmpty()) {
            errors += "$where: add an \"exercises\" list."
            return null
        }
        val exercises = exercisesJson.mapIndexedNotNull { exerciseIndex, exerciseJson ->
            readExercise(exerciseJson, "$where, exercise ${exerciseIndex + 1}", errors)
        }
        val color = json.string("color")
        return Day(
            name = json.string("name")?.trim()?.ifEmpty { null } ?: where,
            title = json.string("title") ?: "",
            subtitle = json.string("subtitle") ?: "",
            color = if (color != null && HexColor.matches(color)) color else DefaultDayColors[dayIndex % DefaultDayColors.size],
            exercises = exercises,
        )
    }

    private fun readExercise(json: JsonElement, where: String, errors: MutableList<String>): Exercise? {
        val name = (json as? JsonObject)?.string("name")
        if (name == null || name.isBlank()) {
            errors += "$where: needs a \"name\"."
            return null
        }
        val sets = json.number("sets", default = 3.0)
        val optionalSets = json.number("optionalSets", default = 0.0)
        val rest = json.number("rest", default = 90.0)

        if (!sets.isWholeNumber() || sets < 1 || sets > 20) {
            errors += "$where ($name): \"sets\" must be a whole number from 1 to 20."
        }
        if (!optionalSets.isWholeNumber() || optionalSets < 0 || optionalSets > 5) {
            errors += "$where ($name): \"optionalSets\" must be 0 to 5."
        }
        val repsJson = json["reps"]
        val reps = if (repsJson == null || repsJson is JsonNull) "10" else repsJson.asText()

        return Exercise(
            name = name.trim().take(60),
            local = json.string("local")?.take(60) ?: "",
            group = json.string("group")?.take(40) ?: "",
            sets = sets.toInt(),
            optionalSets = optionalSets.toInt(),
            reps = reps.take(20),
            rest = if (rest.isFinite() && rest > 0) minOf(rest, 600.0).toInt() else 90,
            alternatives = (json["alternatives"] as? JsonArray)
                ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content?.take(60) }
                ?.take(8)
                ?: emptyList(),
            note = json.string("note")?.take(80) ?: "",
        )
    }

    /** Extras are optional; broken ones are skipped silently, like the web app does. */
    private fun readExtras(json: JsonElement?): List<Extra> {
        if (json !is JsonArray) return emptyList()
        return json.mapNotNull { extraJson ->
            if (extraJson !is JsonObject) return@mapNotNull null
            val title = extraJson.string("title") ?: return@mapNotNull null
            val groupsJson = extraJson["groups"] as? JsonArray ?: return@mapNotNull null
            Extra(
                title = title.take(40),
                subtitle = extraJson.string("subtitle")?.take(120) ?: "",
                groups = groupsJson.mapNotNull { groupJson ->
                    val items = (groupJson as? JsonObject)?.get("items") as? JsonArray ?: return@mapNotNull null
                    ExtraGroup(
                        name = groupJson["name"]?.takeIf { it !is JsonNull }?.asText()?.take(40) ?: "",
                        items = items.mapNotNull { item ->
                            if (item !is JsonArray || item.isEmpty()) return@mapNotNull null
                            ExtraItem(
                                name = item[0].asText().take(60),
                                detail = item.getOrNull(1)?.takeIf { it !is JsonNull }?.asText()?.take(40) ?: "",
                            )
                        },
                    )
                },
            )
        }
    }

    private val HexColor = Regex("^#[0-9a-fA-F]{6}$")

    /** The field as text, only if it really is a JSON string. */
    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

    /**
     * The field as a number, the way JavaScript's `Number(x ?? default)` would read it:
     * "4" → 4, "" → 0, true → 1, anything else that isn't a number → NaN.
     */
    private fun JsonObject.number(key: String, default: Double): Double {
        val value = this[key]
        if (value == null || value is JsonNull) return default
        if (value !is JsonPrimitive) return Double.NaN
        if (value.isString) {
            val text = value.content.trim()
            return if (text.isEmpty()) 0.0 else text.toDoubleOrNull() ?: Double.NaN
        }
        value.booleanOrNull?.let { return if (it) 1.0 else 0.0 }
        return value.doubleOrNull ?: Double.NaN
    }

    private fun Double.isWholeNumber(): Boolean = isFinite() && this % 1.0 == 0.0

    /** Like JavaScript's String(x) for the simple values found in program files. */
    private fun JsonElement.asText(): String = when (this) {
        is JsonPrimitive -> if (isString) content else doubleOrNull?.let { number ->
            if (number % 1.0 == 0.0 && number.isFinite()) number.toLong().toString() else content
        } ?: content
        else -> toString()
    }
}
