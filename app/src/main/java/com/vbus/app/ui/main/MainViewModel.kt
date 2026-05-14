package com.vbus.app.ui.main

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vbus.app.data.model.User
import com.vbus.app.data.repository.FirebaseRepository
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {
    private val repository = FirebaseRepository()
    
    private val _user = MutableLiveData<User?>()
    val user: LiveData<User?> = _user

    private val _allRoutes = MutableLiveData<List<com.vbus.app.data.model.Route>>()
    val allRoutes: LiveData<List<com.vbus.app.data.model.Route>> = _allRoutes

    fun loadUserData() {
        viewModelScope.launch {
            val userData = repository.getCurrentUser()
            _user.postValue(userData)
            
            val routesData = repository.getRoutes()
            _allRoutes.postValue(routesData)
        }
    }

    private val currentStatuses = mutableMapOf<String, String>()
    private val _routeStatuses = MutableLiveData<Map<String, String>>()
    val routeStatuses: LiveData<Map<String, String>> = _routeStatuses

    private var statusObservationJob: kotlinx.coroutines.Job? = null

    fun observeRoutesStatus(routeIds: List<String>) {
        statusObservationJob?.cancel()
        statusObservationJob = viewModelScope.launch {
            val ttlMillis = 15 * 60 * 1000L
            routeIds.forEach { id ->
                launch {
                    repository.getCrowdStatusFlow(id).collect { data ->
                        val currentTime = System.currentTimeMillis()
                        val lastUpdated = data.lastUpdated ?: currentTime
                        val status = data.status ?: "EMPTY"
                        val isStale = (currentTime - lastUpdated) > ttlMillis
                        
                        val displayStatus = if (isStale) "Stale" else status
                        
                        currentStatuses[id] = displayStatus
                        _routeStatuses.postValue(currentStatuses.toMap())
                    }
                }
            }
        }
    }
}
