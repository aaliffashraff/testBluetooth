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
    private val pairedAdapter = DeviceAdapter { onDeviceClick(it) }

    private val discoveredAdapter = DeviceAdapter { onDeviceClick(it) }
    private val btSetup = BTSetup(this) { requireActivity() }
    private val oscilloVm: OscilloViewModel by activityViewModels()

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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onStart() {
        super.onStart()
        val screenHeight = resources.displayMetrics.heightPixels
        dialog?.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, screenHeight * 2 / 3)
    }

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

                    pairedAdapter.submitList(
                        state.paired.toListItems(
                            getString(R.string.no_paired_device)
                        )
                    )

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

        viewLifecycleOwner.lifecycleScope.launch {
            if (btReady()) {
                connectVm.loadPaired()
            }
        }

        binding.scanButton.setOnClickListener {

            viewLifecycleOwner.lifecycleScope.launch {

                if (btReady()) {
                    connectVm.startDiscovery()
                }
            }
        }
    }
}