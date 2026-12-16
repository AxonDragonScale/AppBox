package com.axondragonscale.respire.di

import com.axondragonscale.respire.database.RespireDatabase
import com.axondragonscale.respire.permission.ReminderPermissions
import com.axondragonscale.respire.repository.PracticeRepository
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.repository.WaterRepository
import com.axondragonscale.respire.ui.RespireAppVM
import com.axondragonscale.respire.ui.onboarding.OnboardingVM
import com.axondragonscale.respire.ui.today.TodayVM
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Respire's whole Koin graph, in one module; one module per Gradle module is the house rule. The
 * alarm wiring joins this list when reminders land.
 */
val RespireModule = module {

    // Database
    single<RespireDatabase> { RespireDatabase.create() }
    single { get<RespireDatabase>().waterDao() }
    single { get<RespireDatabase>().practiceDao() }

    // Repositories
    singleOf(::WaterRepository)
    singleOf(::PracticeRepository)
    singleOf(::RespirePrefsRepository)

    // Permissions
    singleOf(::ReminderPermissions)

    // ViewModels
    viewModelOf(::RespireAppVM)
    viewModelOf(::OnboardingVM)
    viewModelOf(::TodayVM)
}
