package com.example.testbluetooth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.onEach
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class OscilloViewModel(app: Application) : AndroidViewModel(app) {

    private val oscillo = OscilloManager(BluetoothTransceiver(app, viewModelScope))

    val state: StateFlow<ConnectionState> = oscillo.state

    // Valeur interne du Slider, initialisée à 0
    private val _alpha = MutableStateFlow(0f)
    val alpha: StateFlow<Float> = _alpha.asStateFlow()

    // Met à jour la valeur du Slider
    fun onAlphaChanged(value: Float) { _alpha.value = value }
    // Lance la connexion dans une coroutine
    fun connect(address: String) { viewModelScope.launch { oscillo.connect(address) } }

    // Déconnecte
    fun disconnect() { oscillo.disconnect() }

    override fun onCleared() {
        oscillo.disconnect()
        super.onCleared()
    }

    init {
        viewModelScope.launch {
            oscillo.state
                .flatMapLatest { connectionState ->

                    if (connectionState == ConnectionState.Connected) {

                        // Émet la valeur actuelle dès la connexion
                        // puis observe les changements suivants du Slider
                        flow {
                            emit(_alpha.value)
                            emitAll(_alpha.drop(1))
                        }
                            .map { (it * 100).roundToInt() }    // Convertit la valeur du Slider en pourcentage entier
                            .distinctUntilChanged()             // Évite d'envoyer plusieurs fois la même valeur
                            .sample(50.milliseconds)    // Limite la fréquence des commandes à une émission toutes les 50 m

                    } else {
                        emptyFlow<Int>()
                    }
                }
                // Transmet chaque valeur filtrée à l'OscilloManager
                .onEach { dutyCycle ->
                    oscillo.setCalibrationDutyCycle(
                        dutyCycle / 100f
                    )
                }
                .collect()  // Démarre la collecte du flux
        }
    }
}