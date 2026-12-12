package com.example.testbluetooth

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.testbluetooth.databinding.ItemDeviceBinding

// Adaptateur chargé d'afficher les périphériques dans une RecyclerView
class DeviceAdapter(
    private val onClick: (BtDevice) -> Unit
) : ListAdapter<DeviceListItem, DeviceAdapter.Holder>(Diff) {

    class Holder(
        val binding: ItemDeviceBinding
    ) : RecyclerView.ViewHolder(binding.root)

    // Compare les éléments afin d'optimiser les mises à jour de la liste
    object Diff : DiffUtil.ItemCallback<DeviceListItem>() {

        // Vérifie si deux éléments représentent le même périphérique
        override fun areItemsTheSame(a: DeviceListItem, b: DeviceListItem): Boolean {
            return when {
                a is DeviceListItem.Device &&
                        b is DeviceListItem.Device ->
                    a.device.address == b.device.address

                // Deux éléments vides sont considérés comme identiques
                a is DeviceListItem.Empty &&
                        b is DeviceListItem.Empty -> true

                else -> false
            }
        }

        override fun areContentsTheSame(a: DeviceListItem, b: DeviceListItem): Boolean {
            return a == b
        }
    }

    // Crée une nouvelle ligne à partir du layout XML
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {

        val binding = ItemDeviceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return Holder(binding)
    }

    // Associe les données d'un élément aux composants graphiques
    override fun onBindViewHolder(holder: Holder, position: Int) {

        val item = getItem(position)

        when (item) {

            // Affichage d'un device Bluetooth
            is DeviceListItem.Device -> {
                holder.binding.deviceName.text = item.device.name
                holder.binding.deviceAddress.text = item.device.address

                holder.binding.deviceAddress.isVisible = true

                holder.binding.root.setOnClickListener {
                    onClick(item.device)
                }
            }

            is DeviceListItem.Empty -> {
                holder.binding.deviceName.text = item.message

                holder.binding.deviceAddress.isVisible = false

                holder.binding.root.setOnClickListener(null)
            }
        }
    }
}
