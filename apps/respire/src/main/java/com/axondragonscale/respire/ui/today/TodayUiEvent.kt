package com.axondragonscale.respire.ui.today

import com.axondragonscale.respire.model.BreathPhaseSpec
import com.axondragonscale.respire.model.BreathingTechnique
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.ui.practice.TechniqueTarget
import com.axondragonscale.respire.ui.practice.WaterLogRowUi

sealed interface TodayUiEvent {
    data class OpenOverlay(val overlay: NowOverlay) : TodayUiEvent
    data object CloseOverlay : TodayUiEvent
    data class UpdateSettings(val transform: (RespireSettings) -> RespireSettings) : TodayUiEvent
    data class SelectTechnique(val target: TechniqueTarget, val technique: BreathingTechnique) : TodayUiEvent
    data class UpdateCustomPhases(val phases: List<BreathPhaseSpec>) : TodayUiEvent
    data class Pause(val choice: PauseChoice) : TodayUiEvent
    data object ResumeNow : TodayUiEvent
    data class RefreshPermissions(val notificationsBlocked: Boolean) : TodayUiEvent
    data object NotificationsAsked : TodayUiEvent
    data class QuickAdd(val amountMl: Int) : TodayUiEvent
    data class ConfirmLogAmount(val amountMl: Int) : TodayUiEvent
    data class ConfirmEditLog(val id: Long, val amountMl: Int) : TodayUiEvent
    data class DeleteLog(val log: WaterLogRowUi) : TodayUiEvent
    data object UndoNotice : TodayUiEvent
    data object DismissNotice : TodayUiEvent
}
