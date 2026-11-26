package com.example.testbluetooth

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import androidx.activity.result.ActivityResultCaller
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface BTReadiness {
    data object Ready : BTReadiness
    data object NotReady : BTReadiness
    data object PermissionDenied : BTReadiness
    data object NotEnabled : BTReadiness
}
class BTSetup (caller: ActivityResultCaller, private val activity: () -> Activity) {
    private var pending: CompletableDeferred<Boolean>? = null
    private val permissions = arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)

    private val permissionLauncher = caller.registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted -> pending?.complete(granted.values.all { it }) }

    private val enableLauncher = caller.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        pending?.complete(result.resultCode == Activity.RESULT_OK)
    }

    private suspend fun awaitResult(launch: () -> Unit): Boolean {
        val answer = CompletableDeferred<Boolean>().also { pending = it }
        try {
            launch()
            return answer.await()
        } finally {
            pending = null
        }
    }

    /**BoîtededialogueOK/«Non,quitter»;sefermesilacoroutineestannulée.*/
    private suspend fun confirm(message: String, ok: String): Boolean =
        suspendCancellableCoroutine { cont ->
            val dialog = AlertDialog.Builder(activity())
                .setTitle("Autorisationrequise").setMessage(message).setCancelable(false)
                .setPositiveButton(ok) { _, _ -> cont.resume(true) }
                .setNegativeButton("Non,quitter") { _, _ -> cont.resume(false) }
                .show()
            cont.invokeOnCancellation { dialog.dismiss() }
        }

    private fun hasPermissions(): Boolean {
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(activity(), permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
    }

}