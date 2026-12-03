package com.example.testbluetooth

import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

class OscilloManager(private val transceiver: Transceiver) {
    val state: StateFlow<ConnectionState> get() = transceiver.state

    suspend fun connect(address: String) { transceiver.connect(address) }
    fun disconnect() { transceiver.disconnect() }

    fun setCalibrationDutyCycle(alpha: Float) {

        val dutyCycle = (alpha.coerceIn(0f, 100f)).roundToInt()

        send(0x0A, dutyCycle)
    }

    private fun send(command: Int, vararg params: Int) {

        val payload = byteArrayOf(
            (command and 0xFF).toByte(),
            *params.map { (it and 0xFF).toByte() }.toByteArray()
        )

        val frame = FrameProcessor.toFrame(payload)

        transceiver.send(frame)
    }
}