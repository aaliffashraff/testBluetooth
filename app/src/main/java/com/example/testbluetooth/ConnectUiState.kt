package com.example.testbluetooth

data class ConnectUiState (
    val paired: List<BtDevice> = emptyList(),
    val discovered: List<BtDevice> = emptyList(),
    val scanning: Boolean = false,
    val searched: Boolean = false,
)