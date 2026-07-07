package com.inputmapper.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.inputmapper.data.ActionMapping
import com.inputmapper.data.ActionMappingRepository
import com.inputmapper.data.TriggerType
import com.inputmapper.utils.CoordinateMapper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One-shot messages surfaced to the UI as toasts/snackbars. */
sealed interface UiEvent {
    data class Success(val message: String) : UiEvent
    data class Error(val message: String) : UiEvent
}

class ActionMappingViewModel(
    private val repository: ActionMappingRepository,
) : ViewModel() {

    val mappings: StateFlow<List<ActionMapping>> = repository.mappings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    /**
     * Validates and persists a mapping. [existingId] > 0 updates in place; 0 inserts a new row.
     * Returns true when the save succeeded so the caller can dismiss the dialog.
     */
    fun saveMapping(
        triggerType: TriggerType,
        xText: String,
        yText: String,
        existingId: Long = 0,
        isEnabled: Boolean = true,
    ) {
        val point = CoordinateMapper.parse(xText, yText)
        if (point == null) {
            _events.tryEmit(UiEvent.Error(ERROR_INVALID_COORDS))
            return
        }
        viewModelScope.launch {
            try {
                val mapping = ActionMapping(
                    id = existingId,
                    triggerType = triggerType.storageValue,
                    coordinateX = point.x,
                    coordinateY = point.y,
                    isEnabled = isEnabled,
                )
                repository.save(mapping)
                _events.emit(UiEvent.Success(SUCCESS_SAVED))
            } catch (t: Throwable) {
                _events.emit(UiEvent.Error(ERROR_GENERIC))
            }
        }
    }

    fun deleteMapping(mapping: ActionMapping) {
        viewModelScope.launch {
            try {
                repository.delete(mapping)
                _events.emit(UiEvent.Success(SUCCESS_DELETED))
            } catch (t: Throwable) {
                _events.emit(UiEvent.Error(ERROR_GENERIC))
            }
        }
    }

    fun toggleEnabled(mapping: ActionMapping) {
        viewModelScope.launch {
            try {
                repository.save(mapping.copy(isEnabled = !mapping.isEnabled))
            } catch (t: Throwable) {
                _events.emit(UiEvent.Error(ERROR_GENERIC))
            }
        }
    }

    class Factory(private val repository: ActionMappingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ActionMappingViewModel(repository) as T
    }

    companion object {
        const val ERROR_INVALID_COORDS =
            "Coordinates must be within 0–2560 (x) and 0–1440 (y)"
        const val ERROR_GENERIC = "Something went wrong. Please try again."
        const val SUCCESS_SAVED = "Mapping saved"
        const val SUCCESS_DELETED = "Mapping deleted"
    }
}
