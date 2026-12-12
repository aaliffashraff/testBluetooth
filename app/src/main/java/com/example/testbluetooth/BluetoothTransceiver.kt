package com.example.testbluetooth

import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.util.UUID

class BluetoothTransceiver(
    context: Context,
    private val scope: CoroutineScope
) : Transceiver {

    companion object {
        // UUID standard utilisé pour les connexions Bluetooth série (SPP)
        private val SPP_UUID: UUID =
            UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    // Utilise le contexte de l'application pour éviter de conserver une Activity
    private val appContext = context.applicationContext

    private val adapter =
        appContext.getSystemService(BluetoothManager::class.java).adapter

    // État interne de la connexion Bluetooth
    private val _state =
        MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)

    // État accessible en lecture seule par les autres classes
    override val state: StateFlow<ConnectionState> =
        _state.asStateFlow()

    // Socket utilisé pour établir la connexion avec le périphérique
    @Volatile
    private var socket: BluetoothSocket? = null

    private val outgoing = Channel<ByteArray>(capacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    // Coroutine chargée de transmettre les données
    private var writer: Job? = null

    override suspend fun connect(address: String) {
        _state.value = ConnectionState.Connecting

        try {
            // Effectue les opérations bloquantes sur le thread d'entrée-sortie
            withContext(Dispatchers.IO) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.BLUETOOTH_SCAN) == android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    adapter.cancelDiscovery()
                }

                val device = adapter.getRemoteDevice(address)   // Récupère le périphérique à partir de son adresse MAC

                // Crée un socket RFCOMM utilisant le profil SPP
                val newSocket =
                    device.createRfcommSocketToServiceRecord(SPP_UUID)

                socket = newSocket

                newSocket.connect() // Tente d'établir la connexion
            }

            _state.value = ConnectionState.Connected
            startWriter()

        } catch (e: IOException) {
            socket?.close()
            socket = null

            _state.value = ConnectionState.Failed(
                e.message ?: "Connexion impossible"
            )
        }
    }

    // Ferme la connexion et arrête l'envoi des données
    override fun disconnect() {
        stopWriter()

        try {
            socket?.close()
        } catch (_: IOException) {
        }

        socket = null
        _state.value = ConnectionState.Disconnected
    }

    override fun send(data: ByteArray) { outgoing.trySend(data) }

    // Démarre la coroutine chargée d'envoyer les trames
    private fun startWriter() {
        val currentSocket = socket ?: return

        writer = scope.launch(Dispatchers.IO) {
            try {
                val out = currentSocket.outputStream

                while (true) {
                    val frame = outgoing.receive()
                    out.write(frame)
                    out.flush()
                }

            } catch (e: IOException) {
                _state.value = ConnectionState.Failed(
                    e.message ?: "Erreur d'écriture Bluetooth"
                )
            }
        }
    }

    // Arrête la coroutine d'écriture et vide les messages en attente
    private fun stopWriter() {
        writer?.cancel()
        writer = null

        while (outgoing.tryReceive().isSuccess) {
            // Vide la file d'attente
        }
    }
}