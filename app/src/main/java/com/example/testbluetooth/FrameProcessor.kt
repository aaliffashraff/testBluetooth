package com.example.testbluetooth

object FrameProcessor {

    private const val HEADER = 0x05
    private const val TAIL = 0x04
    private const val ESC = 0x06

    fun toFrame(payload: ByteArray): ByteArray {

        val length = payload.size
        val lengthHigh = (length shr 8) and 0xFF
        val lengthLow = length and 0xFF


        var sum = lengthHigh + lengthLow

        for (b in payload) {
            sum += b.toInt() and 0xFF
        }

        val control = (-sum) and 0xFF
        val body = mutableListOf<Int>()

        body.add(lengthHigh)
        body.add(lengthLow)

        for (b in payload) {
            body.add(b.toInt() and 0xFF)
        }

        body.add(control)

        val result = mutableListOf<Byte>()

        result.add(HEADER.toByte())

        for (value in body) {

            if (value == 0x04 || value == 0x05 || value == 0x06) {
                result.add(ESC.toByte())
                result.add((value + ESC).toByte())
            } else {
                result.add(value.toByte())
            }
        }

        result.add(TAIL.toByte())

        return result.toByteArray()
    }
}