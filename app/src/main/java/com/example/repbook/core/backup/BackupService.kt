package com.example.repbook.core.backup

import com.example.repbook.core.data.ProgramRepository
import com.example.repbook.core.data.WorkoutRepository
import com.example.repbook.core.model.DefaultDayColors
import com.example.repbook.core.model.Exercise
import com.example.repbook.core.model.LoggedExercise
import com.example.repbook.core.model.LoggedSet
import com.example.repbook.core.model.Program
import com.example.repbook.core.model.Workout
import com.example.repbook.core.model.exerciseKey
import com.example.repbook.core.programs.ProgramParser
import com.example.repbook.core.programs.ProgramValidator
import com.example.repbook.core.util.Parse
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant

sealed interface ImportResult {
    data class Success(val workoutsAdded: Int, val programsAdded: Int, val skipped: Int) : ImportResult
    data class Invalid(val message: String) : ImportResult
    data class NotJson(val message: String) : ImportResult
}

/**
 * Exports the user's data to a backup file and imports backups (see docs/BACKUP_FORMAT.md).
 *
 * Importing never deletes or overwrites anything. Workouts that are already here are skipped,
 * so importing the same backup twice changes nothing.
 */
class BackupService(
    private val programRepository: ProgramRepository,
    private val workoutRepository: WorkoutRepository,
    private val appVersionName: String,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true // version 1 files may have numbers where text is expected
        coerceInputValues = true // null → the default value
        prettyPrint = true
        encodeDefaults = true
    }

    // ---- Export ----

    /** A version 2 backup with every finished workout and every imported program. */
    suspend fun export(): String {
        val backup = BackupV2(
            exportedAt = Instant.ofEpochMilli(now()).toString(),
            app = AppInfo(appVersionName),
            programs = programRepository.getImportedPrograms().map { program ->
                ProgramV2(
                    id = program.id,
                    definition = json.encodeToJsonElement(Program.serializer(), program).jsonObject,
                )
            },
            workouts = workoutRepository.getFinished().map { it.toV2() },
        )
        return json.encodeToString(BackupV2.serializer(), backup)
    }

    private fun Workout.toV2() = WorkoutV2(
        programId = programId,
        programName = programName,
        dayIndex = dayIndex,
        dayName = dayName,
        dayTitle = dayTitle,
        dayColor = dayColor,
        startedAt = startedAt,
        finishedAt = finishedAt ?: startedAt,
        exercises = exercises.map { exercise ->
            ExerciseV2(
                position = exercise.position,
                plannedName = exercise.plannedName,
                performedName = exercise.performedName,
                localName = exercise.localName,
                targetSets = exercise.targetSets,
                optionalSets = exercise.optionalSets,
                targetReps = exercise.targetReps,
                restSeconds = exercise.restSeconds,
                sets = exercise.sets.map { SetV2(it.setIndex, it.isOptional, it.weightKg, it.reps, it.done) },
            )
        },
    )

    // ---- Import ----

    suspend fun import(text: String): ImportResult {
        val root = try {
            json.parseToJsonElement(text) as? JsonObject
        } catch (e: SerializationException) {
            return ImportResult.NotJson(e.message?.lineSequence()?.firstOrNull() ?: "")
        } ?: return ImportResult.Invalid(NOT_A_BACKUP)

        if (root["format"]?.jsonPrimitive?.content != BACKUP_FORMAT) return ImportResult.Invalid(NOT_A_BACKUP)
        val version = root["version"]?.jsonPrimitive?.intOrNull

        return try {
            when (version) {
                1 -> importV1(json.decodeFromJsonElement(BackupV1.serializer(), root))
                2 -> importV2(json.decodeFromJsonElement(BackupV2.serializer(), root))
                else -> ImportResult.Invalid(NEWER_VERSION)
            }
        } catch (e: SerializationException) {
            ImportResult.Invalid("This backup file is damaged: ${e.message?.lineSequence()?.firstOrNull()}")
        } catch (e: IllegalArgumentException) {
            ImportResult.Invalid("This backup file is damaged: ${e.message?.lineSequence()?.firstOrNull()}")
        }
    }

    /** Counts what an import did. */
    private class Tally {
        var workoutsAdded = 0
        var programsAdded = 0
        var skipped = 0
        fun result() = ImportResult.Success(workoutsAdded, programsAdded, skipped)
    }

    /**
     * Adds a program from a backup and returns the id it has in this app.
     * Keeps its id when free. If the same program is already here it is skipped.
     * If the id is taken by a different program, it gets a new id.
     */
    private suspend fun importProgram(id: String, definition: JsonObject, tally: Tally): String? {
        val program = (ProgramValidator.validate(definition) as? ProgramValidator.Result.Valid)?.program
            ?: return null
        val existing = programRepository.getProgram(id)
        return when {
            existing == null -> programRepository.addImported(program, id).also { tally.programsAdded++ }
            ProgramParser.toJson(existing) == ProgramParser.toJson(program) -> id.also { tally.skipped++ }
            else -> programRepository.addImported(program).also { tally.programsAdded++ }
        }
    }

    private suspend fun importV2(backup: BackupV2): ImportResult {
        val tally = Tally()
        val newIds = mutableMapOf<String, String>()
        backup.programs.forEach { p -> importProgram(p.id, p.definition, tally)?.let { newIds[p.id] = it } }

        backup.workouts.forEach { w ->
            val workout = Workout(
                id = 0,
                programId = newIds[w.programId] ?: w.programId,
                programName = w.programName,
                dayIndex = w.dayIndex,
                dayName = w.dayName,
                dayTitle = w.dayTitle,
                dayColor = w.dayColor,
                isFinished = true,
                startedAt = w.startedAt,
                finishedAt = w.finishedAt,
                exercises = w.exercises.map { e ->
                    LoggedExercise(
                        id = 0, position = e.position, plannedName = e.plannedName, performedName = e.performedName,
                        localName = e.localName, targetSets = e.targetSets, optionalSets = e.optionalSets,
                        targetReps = e.targetReps, restSeconds = e.restSeconds,
                        sets = e.sets.map { s -> LoggedSet(0, s.setIndex, s.isOptional, s.weightKg, s.reps, s.done, null) },
                    )
                },
            )
            if (workoutRepository.importFinished(workout)) tally.workoutsAdded++ else tally.skipped++
        }
        return tally.result()
    }

    private suspend fun importV1(backup: BackupV1): ImportResult {
        val tally = Tally()
        val newIds = mutableMapOf(WEB_BUILTIN_ID to ProgramRepository.BUNDLED_PROGRAM_ID)
        backup.programs.forEach { p ->
            val id = p["id"]?.jsonPrimitive?.content ?: return@forEach
            importProgram(id, p, tally)?.let { newIds[id] = it }
        }

        backup.history.forEach { h ->
            val programId = newIds[h.programId] ?: h.programId
            val day = programRepository.getProgram(programId)?.days?.getOrNull(h.dayIndex)
            val workout = Workout(
                id = 0,
                programId = programId,
                programName = h.programName,
                dayIndex = h.dayIndex,
                dayName = h.dayName,
                dayTitle = h.dayTitle,
                dayColor = h.color.takeIf { HexColor.matches(it) } ?: DefaultDayColors[0],
                isFinished = true,
                startedAt = h.started ?: h.date,
                finishedAt = h.date,
                exercises = h.exercises.mapIndexed { position, e ->
                    v1Exercise(position, e, day?.exercises?.let { findPlanned(e.name, it) })
                },
            )
            if (workoutRepository.importFinished(workout)) tally.workoutsAdded++ else tally.skipped++
        }
        return tally.result()
    }

    /** Version 1 has no targets, so they come from the matching program exercise when there is one. */
    private fun v1Exercise(position: Int, e: ExerciseV1, planned: Exercise?): LoggedExercise {
        val targetSets = planned?.sets ?: e.sets.size
        return LoggedExercise(
            id = 0,
            position = position,
            plannedName = planned?.name ?: e.name,
            performedName = e.name,
            localName = e.local.ifBlank { null },
            targetSets = targetSets,
            optionalSets = planned?.optionalSets ?: 0,
            targetReps = planned?.reps ?: "10",
            restSeconds = planned?.rest ?: 90,
            sets = e.sets.mapIndexed { index, s ->
                LoggedSet(
                    id = 0, setIndex = index, isOptional = index >= targetSets,
                    weightKg = Parse.weight(s.w), reps = Parse.reps(s.r),
                    done = true, // version 1 has no done flag: every saved set counts as done
                    completedAt = null,
                )
            },
        )
    }

    /** The program exercise that was planned when [performedName] was done: same name, or one of its alternatives. */
    private fun findPlanned(performedName: String, exercises: List<Exercise>): Exercise? {
        val key = exerciseKey(performedName)
        return exercises.find { exerciseKey(it.name) == key }
            ?: exercises.find { e -> e.alternatives.any { exerciseKey(it) == key } }
    }

    private companion object {
        const val WEB_BUILTIN_ID = "builtin"
        const val NOT_A_BACKUP = "This isn't a Repbook backup file."
        const val NEWER_VERSION = "This backup is from a newer version of Repbook. Update the app and try again."
        val HexColor = Regex("^#[0-9a-fA-F]{6}$")
    }
}
