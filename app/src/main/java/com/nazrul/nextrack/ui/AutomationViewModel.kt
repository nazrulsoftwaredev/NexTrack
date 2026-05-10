package com.nazrul.nextrack.ui

import androidx.lifecycle.ViewModel
import com.nazrul.nextrack.core.automation.AutomationManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AutomationViewModel @Inject constructor(
    val automationManager: AutomationManager
) : ViewModel()
