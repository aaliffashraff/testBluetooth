package com.example.testbluetooth

object FrameProcessor {

    // Constantes définissant le début, la fin et le caractère d'échappement
    private const val HEADER = 0x05
    private const val TAIL = 0x04
    private const val ESC = 0x06

    // Transforme les données utiles en une trame complète
    fun toFrame(payload: ByteArray): ByteArray {

        val length = payload.size
        val lengthHigh = (length shr 8) and 0xFF
        val lengthLow = length and 0xFF


        var sum = lengthHigh + lengthLow

        for (b in payload) {
            sum += b.toInt() and 0xFF
        }

        // Calcule l'octet de contrôle par complément à deux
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

        // Parcourt le contenu afin de traiter les caractères réservés
        for (value in body) {

            // Échappe les octets pouvant être confondus avec les délimiteurs
            if (value == 0x04 || value == 0x05 || value == 0x06) {
                result.add(ESC.toByte())
                result.add((value + ESC).toByte())
            } else {
                result.add(value.toByte())
            }
        }

        result.add(TAIL.toByte())

        // Convertit la liste en tableau d'octets
        return result.toByteArray()
    }
}