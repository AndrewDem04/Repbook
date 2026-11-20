package com.example.repbook.core.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/*
 * The backup file formats, exactly as described in docs/BACKUP_FORMAT.md.
 * Version 1 is written by the web app; version 2 is written by this app.
 */

const val BACKUP_FORMAT = "repbook-backup"

// ---- Version 1 (web app) ----

@Serializable
data class BackupV1(
    val format: String = "",
    val version: Int = 1,
    /** Imported programs, in program format plus an "id". */
    val programs: List<JsonObject> = emptyList(),
    val history: List<HistoryV1> = emptyList(),
)

@Serializable
data class HistoryV1(
    /** Finished at, epoch ms. */
    val date: Long,
    /** Started at, epoch ms. May be missing. */
    val started: Long? = null,
    val programId: String = "",
    val programName: String = "",
    val dayIndex: Int = 0,
    val dayName: String = "",
    val dayTitle: String = "",
    val color: String = "",
    val exercises: List<ExerciseV1> = emptyList(),
)

@Serializable
data class ExerciseV1(
    /** The name performed (an alternative if one was picked). */
    val name: String,
    /** Blank if an alternative was used. */
    val local: String = "",
    val sets: List<SetV1> = emptyList(),
)

/** Weight and reps are text in version 1, possibly empty. */
@Serializable
data class SetV1(val w: String = "", val r: String = "")

// ---- Version 2 (Android) ----

@Serializable
data class BackupV2(
    val format: String = BACKUP_FORMAT,
    val version: Int = 2,
    val exportedAt: String,
    val app: AppInfo,
    val programs: List<ProgramV2> = emptyList(),
    val workouts: List<WorkoutV2> = emptyList(),
)

@Serializable
data class AppInfo(val versionName: String)

@Serializable
data class ProgramV2(
    val id: String,
    val source: String = "IMPORTED",
    val definition: JsonObject,
)

@Serializable
data class WorkoutV2(
    val programId: String,
    val programName: String,
    val dayIndex: Int,
    val dayName: String,
    val dayTitle: String,
    val dayColor: String,
    val startedAt: Long,
    val finishedAt: Long,
    val exercises: List<ExerciseV2>,
)

@Serializable
data class ExerciseV2(
    val position: Int,
    val plannedName: String,
    val performedName: String,
    val localName: String? = null,
    val targetSets: Int,
    val optionalSets: Int,
    val targetReps: String,
    val restSeconds: Int,
    val sets: List<SetV2>,
)

@Serializable
data class SetV2(
    val setIndex: Int,
    val isOptional: Boolean,
    val weightKg: Double? = null,
    val reps: Int? = null,
    val done: Boolean,
)
