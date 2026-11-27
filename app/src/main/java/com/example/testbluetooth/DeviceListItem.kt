package com.example.testbluetooth

sealed class DeviceListItem {

    data class Device(val device: BtDevice) : DeviceListItem()

    data class Empty(val message: String) : DeviceListItem()
}

fun List<BtDevice>.toListItems(emptyMessage: String): List<DeviceListItem> {

    return if (isEmpty()) {
        listOf(DeviceListItem.Empty(emptyMessage))
    } else {
        map {DeviceListItem.Device(it)}
    }
}