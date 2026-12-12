package com.example.testbluetooth

import android.os.Bundle
import android.util.Log
import androidx.fragment.app.DialogFragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.testbluetooth.databinding.FragmentConnectBinding
import kotlinx.coroutines.launch


class ConnectFragment : DialogFragment() {
    private var _binding: FragmentConnectBinding? = null
    private val binding get() = _binding!!
    private val connectVm: ConnectViewModel by viewModels()

    // Adaptateurs pour les listes des devices associés et détectés
    private val pairedAdapter = DeviceAdapter { onDeviceClick(it) }
    private val discoveredAdapter = DeviceAdapter { onDeviceClick(it) }

    private val btSetup = BTSetup(this) { requireActivity() }   // Gestionnaire des permissions et de l'état du Bluetooth
    private val oscilloVm: OscilloViewModel by activityViewModels()

    // Action exécutée lorsqu'un device est sélectionné
    private val onDeviceClick = { device: BtDevice ->
        viewLifecycleOwner.lifecycleScope.launch {
            if (btReady()) {
                oscilloVm.connect(device.address)
                dismiss()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentConnectBinding.inflate(inflater, container, false)
        return binding.root
    }

    // Libère le binding lorsque la vue du fragment est détruite
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Définit la hauteur de la fenêtre de connexion aux deux tiers de l'écran
    override fun onStart() {
        super.onStart()
        val screenHeight = resources.displayMetrics.heightPixels
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, screenHeight * 2 / 3)
    }

    // Vérifie que toutes les conditions nécessaires au Bluetooth sont réunies
    private suspend fun btReady(): Boolean {

        val message = when (btSetup.ensureReady()) {

            BTReadiness.Ready -> return true

            BTReadiness.NoAdapter ->
                "Cette application nécessite un adaptateur Bluetooth"

            BTReadiness.PermissionDenied ->
                "Permissions Bluetooth refusées : réessayez après les avoir accordées dans les paramètres"

            BTReadiness.NotEnabled ->
                "Le Bluetooth doit être activé !"
        }

        Toast.makeText(
            requireContext(),
            message,
            Toast.LENGTH_LONG
        ).show()

        return false
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        binding.pairedDevicesList.layoutManager = LinearLayoutManager(requireContext())

        binding.pairedDevicesList.adapter = pairedAdapter

        binding.discoveredDevicesList.layoutManager = LinearLayoutManager(requireContext())

        binding.discoveredDevicesList.adapter = discoveredAdapter

        viewLifecycleOwner.lifecycleScope.launch {

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                connectVm.uiState.collect { state ->

                    // Met à jour la liste des devices déjà associés
                    pairedAdapter.submitList(
                        state.paired.toListItems(
                            getString(R.string.no_paired_device)
                        )
                    )

                    // Met à jour la liste des devices détectés
                    discoveredAdapter.submitList(
                        state.discovered.toListItems(
                            getString(R.string.no_discovered_device)
                        )
                    )

                    binding.progressBar.isVisible = state.scanning

                    binding.scanButton.isVisible = !state.scanning
                }
            }
        }

        // Charge la liste des devices déjà associés au tablet
        viewLifecycleOwner.lifecycleScope.launch {
            if (btReady()) {
                connectVm.loadPaired()
            }
        }

        // Lance la recherche des devices après vérification du Bluetooth
        binding.scanButton.setOnClickListener {

            viewLifecycleOwner.lifecycleScope.launch {

                if (btReady()) {
                    connectVm.startDiscovery()
                }
            }
        }
    }
}