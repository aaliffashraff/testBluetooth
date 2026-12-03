package com.example.testbluetooth


fun ConnectionState.label(): String {

    return when (this) {
        ConnectionState.Disconnected ->
            "Déconnecté"

        ConnectionState.Connecting ->
            "Connexion en cours..."

        ConnectionState.Connected ->
            "Connecté"

        is ConnectionState.Failed ->
            "Échec : $message"
    }
}
