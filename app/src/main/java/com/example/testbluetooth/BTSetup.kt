package com.example.testbluetooth

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface BTReadiness {
    data object Ready : BTReadiness
    data object NoAdapter : BTReadiness
    data object PermissionDenied : BTReadiness
    data object NotEnabled : BTReadiness
}
class BTSetup (caller: ActivityResultCaller, private val activity: () -> Activity) {
    private var pending: CompletableDeferred<Boolean>? = null
    // Permissions nécessaires pour rechercher et communiquer avec les devices
    private val permissions = arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)

    // Récupère le résultat de la demande de permissions
    private val permissionLauncher = caller.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted -> pending?.complete(granted.values.all { it }) }

    // Récupère le résultat de la demande d'activation du Bluetooth
    private val enableLauncher = caller.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        pending?.complete(result.resultCode == Activity.RESULT_OK)
    }

    // Lance une opération et attend son résultat
    private suspend fun awaitResult(launch: () -> Unit): Boolean {
        val answer = CompletableDeferred<Boolean>().also { pending = it }
        try {
            launch()
            return answer.await()
        } finally {
            pending = null
        }
    }

    // Affiche une boîte de dialogue demandant une autorisation à l'utilisateur
    private suspend fun confirm(message: String, ok: String): Boolean =
        suspendCancellableCoroutine { cont ->
            val dialog = AlertDialog.Builder(activity())
                .setTitle("Autorisationrequise").setMessage(message).setCancelable(false)
                .setPositiveButton(ok) { _, _ -> cont.resume(true) }
                .setNegativeButton("Non,quitter") { _, _ -> cont.resume(false) }
                .show()
            cont.invokeOnCancellation { dialog.dismiss() }
        }

    // Vérifie que toutes les permissions Bluetooth sont accordées
    private fun hasPermissions(): Boolean {
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(activity(), permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
    }

    // Demande l'activation du Bluetooth si celui-ci est désactivé
    private suspend fun requestEnable(): Boolean{
        val adapter = activity().getSystemService(android.bluetooth.BluetoothManager::class.java).adapter
        if (adapter?.isEnabled == true) return true
        return awaitResult {
            enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    private suspend fun requestPermissions(): Boolean {

        val granted = awaitResult {
            permissionLauncher.launch(permissions)
        }

        if(granted){
            return true
        }

        // Vérifie si Android permet encore d'afficher une explication
        val explain = permissions.any { ActivityCompat.shouldShowRequestPermissionRationale(activity(), it) }

        if (explain){
            val accepted = confirm("Les permissions Bluetooth sont necessaires pour rechercher et connecter les appareils", "Réessayer")

            if (accepted){
                return requestPermissions()
            }
            return false
        }

        // Propose à l'utilisateur d'ouvrir les paramètres de l'application
        val openSettings = confirm("Les permission Bluetooth ont été refusées. Vous pouvez les activer dans les paramètres de l'application.", "Paramètres")

        if(openSettings){
            val intent =Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.fromParts("package", activity().packageName, null))
            activity().startActivity(intent)
        }

        return false
    }

    // Vérifie successivement les conditions nécessaires à l'utilisation du Bluetooth
    suspend fun ensureReady(): BTReadiness {

        val adapter = activity()
            .getSystemService<BluetoothManager>()
            ?.adapter

        // 1. Vérifie la présence d'un adaptateur Bluetooth
        if (adapter == null) {
            return BTReadiness.NoAdapter
        }

        // 2. Vérifie et demande les permissions si nécessaire
        if (!hasPermissions()) {

            if (!requestPermissions()) {
                return BTReadiness.PermissionDenied
            }
        }

        // 3. Vérifie que le Bluetooth est activé
        if (!adapter.isEnabled) {

            if (!requestEnable()) {
                return BTReadiness.NotEnabled
            }
        }

        // Toutes les conditions sont réunies
        return BTReadiness.Ready
    }

}