package com.axondragonscale.respire.ui.today

import com.axondragonscale.respire.model.PracticeKind

/**
 * What the day looks like right now: the header's mode line, any reason reminders are silent, and
 * the cards.
 */
data class TodayUiState(
    val pill: String = "",
    val banner: TodayBanner? = null,
    val water: HydrationUi = HydrationUi(),
    val practices: List<PracticeUi> = emptyList(),
    val notificationsAsked: Boolean = false,
    val notice: LogNotice? = null,
)

/** The hydration card's copy, fill and one-tap amounts. */
data class HydrationUi(
    val total: String = "0 ml",
    val goal: String = "",
    val progress: Float = 0f,
    val quickAdds: List<Int> = emptyList(),
)

/** One practice card: what is counted, what is next, and how full the day is. */
data class PracticeUi(
    val kind: PracticeKind,
    val count: String,
    val meta: String,
    val progress: Float,
    val done: Boolean,
)

/** A glass just logged, waiting to be undone from the snackbar. */
data class LogNotice(val id: Long, val amountMl: Int)

/** One reason reminders cannot appear, named above the cards on Today. */
sealed interface TodayBanner {
    val title: String
    val body: String
    val action: String

    /** What tapping [action] sends. */
    val fix: TodayUiEvent

    data object NotificationsOff : TodayBanner {
        override val title = "Reminders can't appear yet"
        override val body = "Notifications are off."
        override val action = "Turn on"
        override val fix = TodayUiEvent.AllowNotifications
    }
}
