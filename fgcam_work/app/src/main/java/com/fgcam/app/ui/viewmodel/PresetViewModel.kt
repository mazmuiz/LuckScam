package com.fgcam.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fgcam.app.data.repository.PresetRepository
import com.fgcam.app.domain.model.CameraSettings
import com.fgcam.app.domain.model.Preset
import com.fgcam.app.domain.usecase.ApplyPresetUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PresetViewModel @Inject constructor(
    private val presetRepository: PresetRepository,
    private val applyPresetUseCase: ApplyPresetUseCase
) : ViewModel() {

    val presets: StateFlow<List<Preset>> = presetRepository.observePresets().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            presetRepository.ensureBuiltInPresetsSeeded()
        }
    }

    fun applyPreset(preset: Preset, currentSettings: CameraSettings) = viewModelScope.launch {
        applyPresetUseCase.applyPreset(preset, currentSettings)
    }

    fun saveCustomPreset(name: String, currentSettings: CameraSettings) = viewModelScope.launch {
        applyPresetUseCase.saveCustomPreset(name, currentSettings)
    }
}
