package com.example.repbook.core.database

import com.example.repbook.core.model.LastTime
import com.example.repbook.core.model.LoggedExercise
import com.example.repbook.core.model.LoggedSet
import com.example.repbook.core.model.Workout

/*
 * Turning database rows into the app's model classes.
 * Room doesn't keep the order of @Relation lists, so they are sorted here.
 */

fun WorkoutWithExercises.toModel(): Workout = Workout(
    id = workout.id,
    programId = workout.programId,
    programName = workout.programName,
    dayIndex = workout.dayIndex,
    dayName = workout.dayName,
    dayTitle = workout.dayTitle,
    dayColor = workout.dayColor,
    isFinished = workout.status == WorkoutEntity.FINISHED,
    startedAt = workout.startedAt,
    finishedAt = workout.finishedAt,
    exercises = exercises.sortedBy { it.exercise.position }.map { it.toModel() },
)

fun ExerciseWithSets.toModel(): LoggedExercise = exercise.toModel(sets)

fun ExerciseWithDate.toLastTime(): LastTime = LastTime(
    date = finishedAt,
    sets = sets.sortedBy { it.setIndex }.map { it.toModel() },
)

private fun LoggedExerciseEntity.toModel(sets: List<LoggedSetEntity>) = LoggedExercise(
    id = id,
    position = position,
    plannedName = plannedName,
    performedName = performedName,
    localName = localName,
    targetSets = targetSets,
    optionalSets = optionalSets,
    targetReps = targetReps,
    restSeconds = restSeconds,
    sets = sets.sortedBy { it.setIndex }.map { it.toModel() },
)

private fun LoggedSetEntity.toModel() = LoggedSet(
    id = id,
    setIndex = setIndex,
    isOptional = isOptional,
    weightKg = weightKg,
    reps = reps,
    done = done,
    completedAt = completedAt,
)
