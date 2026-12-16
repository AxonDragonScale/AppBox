package com.axondragonscale.respire.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.respire.repository.RespirePrefsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * First run shows onboarding, every later launch the tab shell. Null is the one frame before the
 * stored flag has been read — the screen stays on the ground colour rather than flashing Today.
 */
class RespireAppVM(prefsRepository: RespirePrefsRepository) : ViewModel() {

    val onboardingDone: StateFlow<Boolean?> = prefsRepository.onboardingDone
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
