package com.example.testbluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.getSystemService
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class BluetoothDiscovery(private val context: Context) {

    private val adapter = context.getSystemService<BluetoothManager>()?.adapter

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<BtDevice> {
        return adapter?.bondedDevices?.map { device ->
            BtDevice(
                name = device.name ?: "Unknown",
                address = device.address
            )
        } ?: emptyList()
    }

    @SuppressLint("MissingPermission")
    fun discover(): Flow<BtDevice> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {

                when (intent.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val device = IntentCompat.getParcelableExtra(
                            intent,
                            BluetoothDevice.EXTRA_DEVICE,
                            BluetoothDevice::class.java
                        )

                        if (device != null) {
                            trySend(
                                BtDevice(
                                    name = device.name ?: "Unknown",
                                    address = device.address
                                )
                            )
                        }
                    }

                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        close()
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        adapter?.startDiscovery()
        awaitClose {
            Log.i("OSCILLO", "awaitClose")

            adapter?.cancelDiscovery()
            context.unregisterReceiver(receiver)
        }
    }
}