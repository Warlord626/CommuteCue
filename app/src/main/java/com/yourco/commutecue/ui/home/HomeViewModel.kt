package com.yourco.commutecue.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourco.commutecue.data.local.entity.CueReminder
import com.yourco.commutecue.domain.repository.CueRepository
import com.yourco.commutecue.geofencing.GeofenceManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val cueRepository: CueRepository,
    private val geofenceManager: GeofenceManager
) : ViewModel() {

    val reminders: StateFlow<List<CueReminder>> = cueRepository.observeAllReminders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    /**
     * The switch is the single source of truth for whether a reminder's geofence should be
     * live, so flipping it updates both Room and the registered geofence together — never
     * just one, or the two would quietly drift out of sync.
     */
    fun onToggleActive(reminder: CueReminder) {
        viewModelScope.launch {
            cueRepository.toggleReminderActive(reminder.id)
            if (reminder.isActive) {
                geofenceManager.removeGeofence(reminder.id)
            } else {
                geofenceManager.registerGeofence(reminder)
            }
        }
    }

    fun onDelete(reminder: CueReminder) {
        viewModelScope.launch {
            geofenceManager.removeGeofence(reminder.id)
            cueRepository.deleteReminder(reminder)
        }
    }
}
