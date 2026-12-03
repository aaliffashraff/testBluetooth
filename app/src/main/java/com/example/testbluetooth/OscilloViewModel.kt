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

    private val _alpha = MutableStateFlow(0.5f)
    val alpha: StateFlow<Float> = _alpha.asStateFlow()

    fun onAlphaChanged(value: Float) { _alpha.value = value }
    fun connect(address: String) { viewModelScope.launch { oscillo.connect(address) } }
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

                        flow {
                            // Send the current value when connected
                            emit(_alpha.value)

                            // Observe subsequent changes
                            emitAll(_alpha.drop(1))
                        }
                            .map { (it * 100).roundToInt() }
                            .distinctUntilChanged()
                            .sample(50.milliseconds)

                    } else {
                        emptyFlow<Int>()
                    }
                }
                .onEach { dutyCycle ->
                    oscillo.setCalibrationDutyCycle(
                        dutyCycle / 100f
                    )
                }
                .collect()
        }
    }
}