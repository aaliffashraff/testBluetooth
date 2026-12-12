package com.example.testbluetooth

import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

class OscilloManager(private val transceiver: Transceiver) {
    val state: StateFlow<ConnectionState> get() = transceiver.state

    suspend fun connect(address: String) { transceiver.connect(address) }   // Délègue la connexion au composant de communication
    fun disconnect() { transceiver.disconnect() }   // Demande la fermeture de la connexion

    // Prépare la commande permettant de modifier le rapport cyclique
    fun setCalibrationDutyCycle(alpha: Float) {

        val dutyCycle = (alpha.coerceIn(0f, 100f)).roundToInt()

        send(0x0A, dutyCycle)   // Envoie la commande 0x0A avec le rapport cyclique
    }

    // Construit le contenu de la commande et le transmet au device
    private fun send(command: Int, vararg params: Int) {

        val payload = byteArrayOf(
            (command and 0xFF).toByte(),
            *params.map { (it and 0xFF).toByte() }.toByteArray()
        )

        val frame = FrameProcessor.toFrame(payload)

        transceiver.send(frame)
    }
}