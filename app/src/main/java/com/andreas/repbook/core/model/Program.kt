package com.andreas.repbook.core.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * A training program. The serializable fields are exactly the program JSON format
 * (docs/PROGRAM_FORMAT.md), so the same class is used for files, storage and sharing.
 *
 * [id] and [isBundled] are not part of the JSON; they are filled in by the repository.
 */
@Serializable
data class Program(
    val name: String,
    val author: String = "",
    val description: String = "",
    val days: List<Day>,
    val extras: List<Extra> = emptyList(),
    @Transient val id: String = "",
    @Transient val isBundled: Boolean = false,
)

/** One training session in a program, e.g. "Day 1 · Push". */
@Serializable
data class Day(
    val name: String,
    val title: String = "",
    val subtitle: String = "",
    /** Hex color such as "#ff6b4a". */
    val color: String,
    val exercises: List<Exercise>,
) {
    /** Number of base sets in the day (optional sets don't count). */
    val baseSetCount: Int get() = exercises.sumOf { it.sets }
}

@Serializable
data class Exercise(
    /** English name. History and "last time" are matched on this name. */
    val name: String,
    /** Name in the user's own language, shown as the title when present. */
    val local: String = "",
    val group: String = "",
    val sets: Int = 3,
    val optionalSets: Int = 0,
    val reps: String = "10",
    /** Rest time in seconds. */
    val rest: Int = 90,
    val alternatives: List<String> = emptyList(),
    val note: String = "",
)

/** A read-only reference list in a program, such as "Core" or "Stretching". */
@Serializable
data class Extra(
    val title: String,
    val subtitle: String = "",
    val groups: List<ExtraGroup> = emptyList(),
)

@Serializable
data class ExtraGroup(
    val name: String = "",
    val items: List<ExtraItem> = emptyList(),
)

/** One row of an extra. In JSON it is written as a two-item array: ["Plank", "3 × 60 s"]. */
@Serializable(with = ExtraItemSerializer::class)
data class ExtraItem(
    val name: String,
    val detail: String = "",
)

internal object ExtraItemSerializer : KSerializer<ExtraItem> {
    private val listSerializer = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = listSerializer.descriptor

    override fun serialize(encoder: Encoder, value: ExtraItem) {
        encoder.encodeSerializableValue(listSerializer, listOf(value.name, value.detail))
    }

    override fun deserialize(decoder: Decoder): ExtraItem {
        val parts = decoder.decodeSerializableValue(listSerializer)
        return ExtraItem(name = parts.getOrElse(0) { "" }, detail = parts.getOrElse(1) { "" })
    }
}

/** Colors used for days that don't set their own color. Same as the web app. */
val DefaultDayColors = listOf("#ff6b4a", "#3d8bfd", "#1fb877", "#e8a317", "#9b6cf0", "#e0559b")

/** The key used to match exercises across workouts: trimmed and lowercase. */
fun exerciseKey(name: String): String = name.trim().lowercase()
