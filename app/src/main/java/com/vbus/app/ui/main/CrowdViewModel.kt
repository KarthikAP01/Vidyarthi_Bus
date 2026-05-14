package com.vbus.app.ui.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.vbus.app.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

class CrowdViewModel : ViewModel() {
    private val repository = FirebaseRepository()
    private var currentRouteId: String? = null

    companion object {
        private const val TTL_MILLIS = 15 * 60 * 1000L // 15 Minutes
    }

    // Wrap status with stale flag
    data class CrowdStatusUiState(
        val status: String?,
        val isStale: Boolean
    )

    private val _crowdStatus = MutableLiveData<CrowdStatusUiState>()
    val crowdStatus: LiveData<CrowdStatusUiState> get() = _crowdStatus

    fun observeRoute(routeId: String) {
        currentRouteId = routeId
        viewModelScope.launch {
            repository.getCrowdStatusFlow(routeId).collect { data ->
                val currentTime = System.currentTimeMillis()
                // If no data exists yet, start journey as EMPTY and not stale
                val lastUpdated = data.lastUpdated ?: currentTime
                val status = data.status ?: "EMPTY"
                
                // TTL Logic: Check if data is older than 15 minutes
                val isStale = (currentTime - lastUpdated) > TTL_MILLIS
                
                _crowdStatus.postValue(CrowdStatusUiState(status, isStale))
            }
        }
    }

    fun reportStatus(status: String) {
        val routeId = currentRouteId ?: return
        viewModelScope.launch {
            repository.updateCrowdStatus(routeId, status)
        }
    }
}
