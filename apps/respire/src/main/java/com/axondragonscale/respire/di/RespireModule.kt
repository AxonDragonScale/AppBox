package com.axondragonscale.respire.di

import com.axondragonscale.respire.backup.BackupService
import com.axondragonscale.respire.database.RespireDatabase
import com.axondragonscale.respire.permission.ReminderPermissions
import com.axondragonscale.respire.reminder.ReminderScheduler
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespireDataRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import com.axondragonscale.respire.ui.RespireAppVM
import com.axondragonscale.respire.ui.history.HistoryDayVM
import com.axondragonscale.respire.ui.history.HistoryVM
import com.axondragonscale.respire.ui.onboarding.OnboardingVM
import com.axondragonscale.respire.ui.session.BodyResetVM
import com.axondragonscale.respire.ui.session.BreathingVM
import com.axondragonscale.respire.ui.session.EyeBreakVM
import com.axondragonscale.respire.ui.session.WindDownVM
import com.axondragonscale.respire.ui.settings.SettingsNoticeStore
import com.axondragonscale.respire.ui.settings.SettingsVM
import com.axondragonscale.respire.ui.settings.schedule.ScheduleEditorVM
import com.axondragonscale.respire.ui.today.TodayVM
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Respire's whole Koin graph, in one module — one module per Gradle module is the house rule. */
val RespireModule = module {

    // Database
    single<RespireDatabase> { RespireDatabase.create() }
    single { get<RespireDatabase>().waterDao() }
    single { get<RespireDatabase>().practiceDao() }

    // Repositories
    singleOf(::WaterRepository)
    singleOf(::PracticeRepository)
    singleOf(::RespirePrefsRepository)
    singleOf(::RespireDataRepository)

    // Reminders, permissions and backup
    singleOf(::ReminderScheduler)
    singleOf(::ReminderPermissions)
    singleOf(::BackupService)
    singleOf(::SettingsNoticeStore)

    // ViewModels
    viewModelOf(::RespireAppVM)
    viewModel { OnboardingVM(prefsRepository = get(), permissions = get(), reminderScheduler = get()) }
    viewModelOf(::TodayVM)
    viewModelOf(::HistoryVM)
    viewModel { params ->
        HistoryDayVM(
            date = params.get(),
            prefsRepository = get(),
            waterRepository = get(),
            practiceRepository = get(),
        )
    }
    viewModelOf(::SettingsVM)
    viewModel {
        ScheduleEditorVM(
            prefsRepository = get(),
            reminderScheduler = get(),
            noticeStore = get(),
        )
    }
    viewModelOf(::EyeBreakVM)
    viewModelOf(::BreathingVM)
    viewModelOf(::BodyResetVM)
    viewModelOf(::WindDownVM)
}
