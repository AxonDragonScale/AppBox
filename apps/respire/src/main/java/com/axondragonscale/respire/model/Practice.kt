package com.axondragonscale.respire.model

/** The practices that record an outcome rather than an amount; hydration has its own log. */
enum class PracticeKind { EYE_BREAK, DESK_BODY, BREATHING, WIND_DOWN }

/** How a reminder was answered, or that its slot ended unanswered. */
enum class PracticeOutcome { DONE, SKIPPED, MISSED }
