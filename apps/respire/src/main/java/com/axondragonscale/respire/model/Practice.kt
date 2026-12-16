package com.axondragonscale.respire.model

/** The practices that record an outcome rather than an amount; hydration has its own log. */
enum class PracticeKind(val label: String) {
    EYE_BREAK("Eye breaks"),
    DESK_BODY("Desk body"),
    BREATHING("Breathing"),
    WIND_DOWN("Wind-down"),
}

/** A desk reset: its name and how long the steps take. */
enum class DeskRoutine(val label: String, val seconds: Int) {
    StandAndMove("Stand and move", 60),
    NeckAndShoulders("Neck and shoulders", 30),
    WristsAndForearms("Wrists and forearms", 30),
    JawRelease("Jaw release", 20),
}

/** How a reminder was answered, or that its slot ended unanswered. */
enum class PracticeOutcome { DONE, SKIPPED, MISSED }
