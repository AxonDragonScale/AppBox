package com.axondragonscale.respire.model

import kotlinx.serialization.Serializable

/** The practices; hydration records water amounts, the rest record an outcome or session. */
@Serializable
enum class PracticeKind(val label: String) {
    EYE_BREAK("Eye breaks"),
    DESK_BODY("Body reset"),
    BREATHING("Breathing"),
    WIND_DOWN("Wind-down"),
    HYDRATION("Hydration"),
}

/** The line-art pose used by a body-reset routine. */
enum class PoseKind { Neck, Wrists, Jaw, Stand }

/** One timed step inside a body-reset routine. */
data class BodyStep(val instruction: String, val seconds: Int)

/** A body-reset routine: its copy, short tile label and in-order steps. */
@Serializable
enum class DeskRoutine(
    val label: String,
    val shortLabel: String,
    val hint: String,
    val seconds: Int,
    val pose: PoseKind,
    val steps: List<BodyStep>,
) {
    StandAndMove(
        label = "Stand and move",
        shortLabel = "Stand and move",
        hint = "60 s · stand, walk a few steps, roll the shoulders",
        seconds = 60,
        pose = PoseKind.Stand,
        steps = listOf(
            BodyStep("Stand up.", 20),
            BodyStep("Walk a few steps.", 20),
            BodyStep("Roll your shoulders.", 20),
        ),
    ),
    NeckAndShoulders(
        label = "Neck and shoulders",
        shortLabel = "Neck and shoulders",
        hint = "30 s · slow side tilt, shoulder drops",
        seconds = 30,
        pose = PoseKind.Neck,
        steps = listOf(
            BodyStep("Slow side tilt to one side.", 15),
            BodyStep("Drop your shoulders.", 15),
        ),
    ),
    WristsAndForearms(
        label = "Wrists and forearms",
        shortLabel = "Wrists",
        hint = "30 s · wrist rolls, finger stretch",
        seconds = 30,
        pose = PoseKind.Wrists,
        steps = listOf(
            BodyStep("Roll both wrists slowly.", 15),
            BodyStep("Stretch each finger back for four seconds.", 15),
        ),
    ),
    JawRelease(
        label = "Jaw release",
        shortLabel = "Jaw",
        hint = "20 s · unclench, drop the jaw, hold",
        seconds = 20,
        pose = PoseKind.Jaw,
        steps = listOf(
            BodyStep("Unclench your jaw.", 7),
            BodyStep("Drop your jaw slightly.", 7),
            BodyStep("Hold, then let go.", 6),
        ),
    ),
    ;

    companion object {
        /** Enabled routines in rotation order; an empty set falls back to every routine. */
        fun rotation(enabled: Set<DeskRoutine>): List<DeskRoutine> =
            entries.filter { it in enabled }.ifEmpty { entries }
    }
}

/** How a reminder was answered, or that its slot ended unanswered. */
@Serializable
enum class PracticeOutcome { DONE, SKIPPED, MISSED }
