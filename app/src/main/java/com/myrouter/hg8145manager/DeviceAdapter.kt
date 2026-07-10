package com.myrouter.hg8145manager

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DeviceAdapter(private var devices: List<Device>) :
    RecyclerView.Adapter<DeviceAdapter.DeviceViewHolder>() {

    class DeviceViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val dot: View = view.findViewById(R.id.statusDot)
        val name: TextView = view.findViewById(R.id.deviceName)
        val ip: TextView = view.findViewById(R.id.deviceIp)
        val mac: TextView = view.findViewById(R.id.deviceMac)
        val status: TextView = view.findViewById(R.id.deviceStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_device, parent, false)
        return DeviceViewHolder(view)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        val d = devices[position]
        holder.name.text = d.host.ifBlank { "Unknown device" }
        holder.ip.text = "IP: ${d.ip}"
        holder.mac.text = "MAC: ${d.mac}"
        holder.status.text = d.status
        val ctx = holder.itemView.context
        if (d.isOnline) {
            holder.dot.setBackgroundResource(R.drawable.dot_online)
            holder.status.setTextColor(ctx.getColor(R.color.online_green))
        } else {
            holder.dot.setBackgroundResource(R.drawable.dot_offline)
            holder.status.setTextColor(ctx.getColor(R.color.offline_grey))
        }
    }

    override fun getItemCount(): Int = devices.size

    fun updateData(newDevices: List<Device>) {
        devices = newDevices
        notifyDataSetChanged()
    }
}
