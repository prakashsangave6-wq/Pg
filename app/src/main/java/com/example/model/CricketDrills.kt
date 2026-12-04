package com.example.model

data class FitnessTestSpec(
    val testName: String,
    val defaultProtocol: String,
    val defaultUnit: String,
    val higherIsBetter: Boolean
)

object CricketDrills {
    val workoutCategories = listOf(
        "Warm-up",
        "Strength Training",
        "Speed Training",
        "Agility Training",
        "Balance & Coordination",
        "Mobility Training",
        "Core Training",
        "Conditioning",
        "Recovery",
        "Cool-down"
    )

    // 18 cricket-specific drills with safe youth-appropriate default loads (weightKg = 0.0 by default)
    val sampleDrills: List<ExerciseEntry> = listOf(
        ExerciseEntry("Dynamic Warm-up", "Warm-up", sets = 1, reps = 1, durationSec = 480, restSec = 30, rpe = 3),
        ExerciseEntry("Bodyweight Squat", "Strength Training", sets = 3, reps = 12, weightKg = 0.0, restSec = 60, rpe = 5),
        ExerciseEntry("Squat Variation", "Strength Training", sets = 3, reps = 10, weightKg = 0.0, restSec = 60, rpe = 6),
        ExerciseEntry("Push-up", "Strength Training", sets = 3, reps = 10, weightKg = 0.0, restSec = 60, rpe = 5),
        ExerciseEntry("Plank", "Core Training", sets = 3, reps = 1, durationSec = 45, restSec = 45, rpe = 5),
        ExerciseEntry("Lunges", "Strength Training", sets = 3, reps = 10, weightKg = 0.0, restSec = 60, rpe = 5),
        ExerciseEntry("Resistance Band Row", "Strength Training", sets = 3, reps = 12, weightKg = 0.0, restSec = 45, rpe = 5),
        ExerciseEntry("10m Sprint", "Speed Training", sets = 4, reps = 1, distanceM = 10.0, restSec = 90, rpe = 7),
        ExerciseEntry("20m Sprint", "Speed Training", sets = 4, reps = 1, distanceM = 20.0, restSec = 120, rpe = 7),
        ExerciseEntry("Shuttle Run", "Conditioning", sets = 4, reps = 1, distanceM = 60.0, restSec = 90, rpe = 7),
        ExerciseEntry("Agility Ladder", "Agility Training", sets = 4, reps = 2, durationSec = 30, restSec = 45, rpe = 6),
        ExerciseEntry("Cone Drills", "Agility Training", sets = 4, reps = 2, distanceM = 20.0, restSec = 60, rpe = 6),
        ExerciseEntry("Balance Drills", "Balance & Coordination", sets = 3, reps = 1, durationSec = 40, restSec = 30, rpe = 4),
        ExerciseEntry("Medicine Ball Drills", "Conditioning", sets = 3, reps = 10, weightKg = 2.0, restSec = 60, rpe = 6),
        ExerciseEntry("Shoulder Mobility", "Mobility Training", sets = 2, reps = 12, durationSec = 45, restSec = 30, rpe = 3),
        ExerciseEntry("Hip Mobility", "Mobility Training", sets = 2, reps = 12, durationSec = 45, restSec = 30, rpe = 3),
        ExerciseEntry("Core Stability", "Core Training", sets = 3, reps = 10, durationSec = 30, restSec = 45, rpe = 5),
        ExerciseEntry("Cool-down Stretching", "Cool-down", sets = 1, reps = 1, durationSec = 600, restSec = 0, rpe = 2)
    )

    val fitnessTestSpecs: List<FitnessTestSpec> = listOf(
        FitnessTestSpec("Height", "Stadiometer Barefoot Standing", "cm", higherIsBetter = true),
        FitnessTestSpec("Body Weight", "Calibrated Digital Scale Morning", "kg", higherIsBetter = false),
        FitnessTestSpec("10 Metre Sprint", "Standing Split Start 10m", "sec", higherIsBetter = false),
        FitnessTestSpec("20 Metre Sprint", "Standing Split Start 20m", "sec", higherIsBetter = false),
        FitnessTestSpec("Agility Test", "5-0-5 Cricket Agility Shuttle", "sec", higherIsBetter = false),
        FitnessTestSpec("Vertical Jump", "Countermovement Jump Reach", "cm", higherIsBetter = true),
        FitnessTestSpec("Standing Broad Jump", "Two-Foot Takeoff Tape Measure", "cm", higherIsBetter = true),
        FitnessTestSpec("Balance Test", "Single-Leg Stork Balance Hold", "sec", higherIsBetter = true),
        FitnessTestSpec("Plank Hold", "Forearm Neutral Spine Plank", "sec", higherIsBetter = true),
        FitnessTestSpec("Mobility Assessment", "Sit-and-Reach Flexibility Box", "cm", higherIsBetter = true),
        FitnessTestSpec("Endurance Test", "Yo-Yo Intermittent Recovery L1", "level", higherIsBetter = true),
        FitnessTestSpec("Functional Strength Test", "Bodyweight Push-up 60s Cadence", "reps", higherIsBetter = true)
    )
}
