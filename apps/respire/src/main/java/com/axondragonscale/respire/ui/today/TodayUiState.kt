package com.axondragonscale.respire.ui.today

import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.model.RespireSettings
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.ui.practice.TechniqueTarget
import com.axondragonscale.respire.ui.practice.WaterLogRowUi
import kotlin.time.Instant

enum class NowWidgetId { Hydration, EyeBreaks, BodyReset, Breathing, WindDown }

enum class EyeBeadUi { Taken, Next, Ahead }

enum class NowBannerAction { OpenPermissions, Resume, OpenDndSettings }

sealed interface NowBanner {
    val title: String
    val reason: String
    val actionLabel: String
    val action: NowBannerAction

    data object NotificationsOff : NowBanner {
        override val title = "Reminders can't appear yet"
        override val reason = "Notifications are off."
        override val actionLabel = "Turn on"
        override val action = NowBannerAction.OpenPermissions
    }

    data class Paused(override val title: String) : NowBanner {
        override val reason = "Every practice still works by hand."
        override val actionLabel = "Resume"
        override val action = NowBannerAction.Resume
    }

    data object DoNotDisturb : NowBanner {
        override val title = "Do Not Disturb is on"
        override val reason = "Reminders stay silent until it ends."
        override val actionLabel = "Open settings"
        override val action = NowBannerAction.OpenDndSettings
    }
}

data class NowHeaderUi(
    val actionLabel: String = "Pause",
    val sillText: String = "Day · next 14:20",
    val nightGlyph: Boolean = false,
    val quietNote: String? = null,
)

data class HydrationUi(
    val totalMl: Int = 0,
    val goalMl: Int = 2000,
    val totalText: String = "0 ml",
    val goalText: String = "of 2.0 L",
    val fillFraction: Float = 0f,
    val meta: String? = null,
    val quickAdds: List<Int> = listOf(250, 500, 750),
)

data class EyeBreaksUi(
    val countText: String = "0 of 0",
    val meta: String = "",
    val beads: List<EyeBeadUi> = emptyList(),
)

data class BodyResetUi(
    val meta: String = "",
    val nextRoutine: DeskRoutine? = null,
)

data class BreathingUi(
    val label: String = "2 min · 4-7-8",
    val stateNote: String? = null,
    val support: String = "Inhale 4 · hold 7 · exhale 8",
)

data class WindDownUi(
    val meta: String = "21:30",
    val done: Boolean = false,
)

sealed interface NowOverlay {
    data object None : NowOverlay
    data object Pause : NowOverlay
    data object Permissions : NowOverlay
    data object WaterLog : NowOverlay
    data object LogAmount : NowOverlay
    data class EditLog(val id: Long, val amountMl: Int) : NowOverlay
    data object HydrationSettings : NowOverlay
    data object EyeSettings : NowOverlay
    data object BodySettings : NowOverlay
    data object BreathingSettings : NowOverlay
    data object WindSettings : NowOverlay
    data object BreathingTimePicker : NowOverlay
    data object WindTimePicker : NowOverlay
    data object TechniquePicker : NowOverlay
    data class CustomTechnique(val returnTo: NowOverlay, val target: TechniqueTarget) : NowOverlay
}

sealed interface WaterNotice {
    val message: String

    data class Logged(val id: Long) : WaterNotice {
        override val message = "Water logged"
    }

    data class Deleted(val amountMl: Int, val at: Instant) : WaterNotice {
        override val message = "$amountMl ml log deleted"
    }
}

data class TodayUiState(
    val settings: RespireSettings = RespireSettings(),
    val header: NowHeaderUi = NowHeaderUi(),
    val banners: List<NowBanner> = emptyList(),
    val widgetOrder: List<NowWidgetId> = NowWidgetId.entries.toList(),
    val hydration: HydrationUi = HydrationUi(),
    val eyeBreaks: EyeBreaksUi = EyeBreaksUi(),
    val bodyReset: BodyResetUi = BodyResetUi(),
    val breathing: BreathingUi = BreathingUi(),
    val windDown: WindDownUi = WindDownUi(),
    val overlay: NowOverlay = NowOverlay.None,
    val notice: WaterNotice? = null,
    val waterLogs: List<WaterLogRowUi> = emptyList(),
    val permissions: ReminderPermissionState = ReminderPermissionState(),
    val notificationsAsked: Boolean = false,
    val pauseHourEnd: String = "16:00",
)
