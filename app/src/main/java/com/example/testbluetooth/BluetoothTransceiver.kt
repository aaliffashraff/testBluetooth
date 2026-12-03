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
        private val SPP_UUID: UUID =
            UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val appContext = context.applicationContext

    private val adapter =
        appContext.getSystemService(BluetoothManager::class.java).adapter

    private val _state =
        MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)

    override val state: StateFlow<ConnectionState> =
        _state.asStateFlow()

    @Volatile
    private var socket: BluetoothSocket? = null

    private val outgoing = Channel<ByteArray>(capacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private var writer: Job? = null

    override suspend fun connect(address: String) {
        _state.value = ConnectionState.Connecting

        try {
            withContext(Dispatchers.IO) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.BLUETOOTH_SCAN) == android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    adapter.cancelDiscovery()
                }

                val device = adapter.getRemoteDevice(address)

                val newSocket =
                    device.createRfcommSocketToServiceRecord(SPP_UUID)

                socket = newSocket

                newSocket.connect()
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

    private fun stopWriter() {
        writer?.cancel()
        writer = null

        while (outgoing.tryReceive().isSuccess) {
            // Empty the channel
        }
    }
}