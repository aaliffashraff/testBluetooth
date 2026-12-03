package com.example.testbluetooth

import org.junit.Test
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals

class FrameProcessorTest {

    @Test
    fun horizontalScale200us() {

        val frame = FrameProcessor.toFrame(
            byteArrayOf(0x07, 0x06)
        )

        val expected = byteArrayOf(
            0x05,
            0x00,
            0x02,
            0x07,
            0x06,
            0x0C,
            0xF1.toByte(),
            0x04
        )

        assertArrayEquals(expected, frame)
    }

    @Test
    fun payloadContaining05() {

        val frame = FrameProcessor.toFrame(
            byteArrayOf(0x05)
        )

        val expected = byteArrayOf(
            0x05,
            0x00,
            0x01,
            0x06,
            0x0B,
            0xFA.toByte(),
            0x04
        )

        assertArrayEquals(expected, frame)
    }

    @Test
    fun controlByteMakesSumZero() {

        val payload = byteArrayOf(0x01, 0x02, 0x03)

        val frame = FrameProcessor.toFrame(payload)

        // No escaping occurs for this payload
        var sum = 0

        for (i in 1 until frame.size - 1) {
            sum += frame[i].toInt() and 0xFF
        }

        assertEquals(0, sum and 0xFF)
    }
}