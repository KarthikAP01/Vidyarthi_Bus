package com.vbus.app.ui.main

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vbus.app.data.model.Alternative
import com.vbus.app.databinding.ItemAlternativeBinding

class AlternativeAdapter(
    private val alternatives: List<Alternative>
) : RecyclerView.Adapter<AlternativeAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAlternativeBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAlternativeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = alternatives[position]
        holder.binding.apply {
            tvBusName.text = item.busName
            tvRoute.text = "Route ${item.routeNumber}"
            
            btnCall.setOnClickListener {
                val intent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:${item.phoneNumber}")
                }
                it.context.startActivity(intent)
            }
        }
    }

    override fun getItemCount(): Int = alternatives.size
}
