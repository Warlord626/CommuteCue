package com.yourco.commutecue.ui.addcue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourco.commutecue.data.local.entity.CueReminder
import com.yourco.commutecue.domain.repository.CueRepository
import com.yourco.commutecue.geofencing.GeofenceManager
import com.yourco.commutecue.geofencing.GeofenceOperationResult
import com.yourco.commutecue.location.CurrentLocationProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddCueUiState(
    val title: String = "",
    val note: String = "",
    val radiusMeters: Float = 250f,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val manualLatText: String = "",
    val manualLngText: String = "",
    val useManualCoordinates: Boolean = false,
    val isFetchingLocation: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val saved: Boolean = false
) {
    val canSave: Boolean
        get() = title.isNotBlank() && latitude != null && longitude != null && !isSaving
}

@HiltViewModel
class AddCueViewModel @Inject constructor(
    private val cueRepository: CueRepository,
    private val geofenceManager: GeofenceManager,
    private val currentLocationProvider: CurrentLocationProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddCueUiState())
    val uiState: StateFlow<AddCueUiState> = _uiState.asStateFlow()

    fun onTitleChanged(value: String) {
        _uiState.update { it.copy(title = value) }
    }

    fun onNoteChanged(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun onRadiusChanged(value: Float) {
        _uiState.update { it.copy(radiusMeters = value) }
    }

    fun onUseManualCoordinatesChanged(useManual: Boolean) {
        _uiState.update { it.copy(useManualCoordinates = useManual) }
    }

    fun onManualLatChanged(value: String) {
        _uiState.update { it.copy(manualLatText = value) }
        applyManualCoordinatesIfValid()
    }

    fun onManualLngChanged(value: String) {
        _uiState.update { it.copy(manualLngText = value) }
        applyManualCoordinatesIfValid()
    }

    private fun applyManualCoordinatesIfValid() {
        val state = _uiState.value
        val lat = state.manualLatText.toDoubleOrNull()
        val lng = state.manualLngText.toDoubleOrNull()
        if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) {
            _uiState.update { it.copy(latitude = lat, longitude = lng, errorMessage = null) }
        }
    }

    fun onUseCurrentLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingLocation = true, errorMessage = null) }
            val location = currentLocationProvider.getCurrentLocation()
            if (location != null) {
                _uiState.update {
                    it.copy(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        isFetchingLocation = false,
                        useManualCoordinates = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isFetchingLocation = false,
                        errorMessage = "Couldn't get your current location. Check that location " +
                            "permission and GPS are both on, or enter coordinates manually below."
                    )
                }
            }
        }
    }

    fun onSave() {
        val state = _uiState.value
        val lat = state.latitude
        val lng = state.longitude
        if (state.title.isBlank() || lat == null || lng == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            val reminder = CueReminder(
                title = state.title.trim(),
                note = state.note.trim(),
                latitude = lat,
                longitude = lng,
                radiusMeters = state.radiusMeters,
                isActive = true
            )
            val newId = cueRepository.saveReminder(reminder)
            val savedReminder = reminder.copy(id = newId)

            when (val result = geofenceManager.registerGeofence(savedReminder)) {
                GeofenceOperationResult.Success -> {
                    _uiState.update { it.copy(isSaving = false, saved = true) }
                }
                else -> {
                    // It's already saved in Room even though the geofence didn't register —
                    // toggling the switch off/on from the home screen will retry registration,
                    // so this doesn't block the user from leaving the screen.
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            saved = true,
                            errorMessage = describeGeofenceError(result)
                        )
                    }
                }
            }
        }
    }

    private fun describeGeofenceError(result: GeofenceOperationResult): String = when (result) {
        GeofenceOperationResult.MissingForegroundLocationPermission,
        GeofenceOperationResult.MissingBackgroundLocationPermission ->
            "Saved, but this cue won't trigger yet — location permission is missing."
        GeofenceOperationResult.LocationServicesDisabled ->
            "Saved, but location services are off, so this cue won't trigger yet."
        is GeofenceOperationResult.Failure ->
            "Saved, but couldn't arm it: ${result.message}"
        GeofenceOperationResult.Success -> ""
    }
}
