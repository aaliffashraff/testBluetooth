package com.example.testbluetooth

import kotlinx.coroutines.flow.StateFlow

interface Transceiver {

    val state: StateFlow<ConnectionState>
    suspend fun connect(address: String)
    fun disconnect()
    fun send(data: ByteArray)
}
