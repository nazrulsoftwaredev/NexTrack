package com.nazrul.nextrack.features.work.workflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nazrul.nextrack.core.domain.model.WorkflowStep
import com.nazrul.nextrack.core.domain.model.WorkflowTemplate
import com.nazrul.nextrack.core.domain.repository.WorkflowRepository
import com.nazrul.nextrack.core.ui.components.ToastChannel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.nazrul.nextrack.core.sync.orchestrator.SyncOrchestrator
import kotlinx.coroutines.launch

@HiltViewModel
class WorkflowViewModel @Inject constructor(
    private val repository: WorkflowRepository,
    private val syncOrchestrator: SyncOrchestrator,

) : ViewModel() {

    init {
        viewModelScope.launch { syncOrchestrator.syncWork() }
    }


    val templates: StateFlow<List<WorkflowTemplate>> = repository.getAllTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveTemplate(name: String, category: String, steps: List<String>) {
        viewModelScope.launch {
            val workflowSteps = steps.mapIndexed { index, title ->
                WorkflowStep(title = title, order = index)
            }
            repository.saveTemplate(
                WorkflowTemplate(
                    name = name,
                    category = category,
                    steps = workflowSteps
                )
            )
            ToastChannel.success("Workflow saved: $name")
        }
    }

    fun deleteTemplate(template: WorkflowTemplate) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
            ToastChannel.delete("Workflow deleted")
        }
    }

    fun updateTemplate(template: WorkflowTemplate, name: String, category: String, steps: List<String>) {
        viewModelScope.launch {
            val workflowSteps = steps.mapIndexed { index, title ->
                WorkflowStep(title = title, order = index)
            }
            repository.saveTemplate(
                template.copy(name = name, category = category, steps = workflowSteps)
            )
            ToastChannel.success("Workflow updated: $name")
        }
    }
}
