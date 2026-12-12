package com.example.testbluetooth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ConnectViewModel(app: Application) : AndroidViewModel(app) {

    private val discovery = BluetoothDiscovery(app)
    private val _uiState = MutableStateFlow(ConnectUiState())
    val uiState: StateFlow<ConnectUiState> = _uiState.asStateFlow()
    private var scanJob: Job? = null

    fun loadPaired() {
        _uiState.update {
            it.copy(paired = discovery.pairedDevices())
        }
    }

    // Démarre la recherche des devices Bluetooth
    fun startDiscovery() {

        scanJob?.cancel()   // Annule une éventuelle recherche précédente

        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(discovered = emptyList(), scanning = true, searched = true)
            }

            try {
                discovery.discover().collect { device ->

                    _uiState.update { s ->
                        // Évite d'ajouter plusieurs fois le même périphérique
                        if (device in s.discovered) {
                            s
                        } else {
                            s.copy(
                                discovered = s.discovered + device
                            )
                        }
                    }
                }

            } finally {
                // Indique que la recherche est terminée ou interrompue
                _uiState.update {
                    it.copy(scanning = false)
                }
            }
        }
    }

    fun stopDiscovery() {
        scanJob?.cancel()
        scanJob = null
    }
}