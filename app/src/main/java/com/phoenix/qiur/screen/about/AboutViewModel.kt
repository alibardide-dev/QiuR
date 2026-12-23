package com.phoenix.qiur.screen.about

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phoenix.qiur.utils.UpdateStateHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AboutViewModel(
    private val updateStateHolder: UpdateStateHolder,
): ViewModel() {

    private val _uiState = MutableStateFlow(AboutUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            updateStateHolder.collectLastData()
            updateStateHolder.updateState.collect { state ->
                _uiState.update { it.copy(
                    updateStatus = state.updateStatus,
                    isUpdateAvailable = state.isUpdateAvailable,
                    nextUpdateVersion = state.nextUpdateVersion
                ) }
            }
        }
    }

    fun onAction(action: AboutUiAction) {
        when (action) {
            AboutUiAction.CheckForUpdates -> {
                viewModelScope.launch {
                    updateStateHolder.checkForUpdates()
                }
            }
        }
    }

}