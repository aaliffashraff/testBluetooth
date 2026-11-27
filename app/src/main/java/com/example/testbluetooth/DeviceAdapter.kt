
package com.example.testbluetooth

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.testbluetooth.databinding.ItemDeviceBinding

class DeviceAdapter(
    private val onClick: (BtDevice) -> Unit
) : ListAdapter<DeviceListItem, DeviceAdapter.Holder>(Diff) {

    class Holder(
        val binding: ItemDeviceBinding
    ) : RecyclerView.ViewHolder(binding.root)

    object Diff : DiffUtil.ItemCallback<DeviceListItem>() {

        override fun areItemsTheSame(a: DeviceListItem, b: DeviceListItem): Boolean {
            return when {
                a is DeviceListItem.Device &&
                        b is DeviceListItem.Device ->
                    a.device.address == b.device.address

                a is DeviceListItem.Empty &&
                        b is DeviceListItem.Empty -> true

                else -> false
            }
        }

        override fun areContentsTheSame(a: DeviceListItem, b: DeviceListItem): Boolean {
            return a == b
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {

        val binding = ItemDeviceBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {

        val item = getItem(position)

        when (item) {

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
