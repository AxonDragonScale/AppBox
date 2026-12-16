package com.axondragonscale.respire.ui.today

sealed interface TodayUiEvent {
    data object Refresh : TodayUiEvent
    data object AllowNotifications : TodayUiEvent
    data object NotificationsAsked : TodayUiEvent
    data class QuickAdd(val amountMl: Int) : TodayUiEvent
    data class Undo(val id: Long) : TodayUiEvent
    data object DismissNotice : TodayUiEvent
}
