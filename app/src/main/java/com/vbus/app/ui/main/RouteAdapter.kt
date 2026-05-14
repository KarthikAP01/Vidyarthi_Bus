package com.vbus.app.ui.main

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vbus.app.data.model.Route
import com.vbus.app.databinding.ItemRouteBinding

class RouteAdapter(
    private val routes: List<Route>,
    private val onRouteClick: (Route, android.view.View) -> Unit
) : RecyclerView.Adapter<RouteAdapter.RouteViewHolder>() {

    inner class RouteViewHolder(val binding: ItemRouteBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RouteViewHolder {
        val binding = ItemRouteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RouteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RouteViewHolder, position: Int) {
        val route = routes[position]
        holder.binding.apply {
            // Extract only the code (e.g., "R101") if the field contains multiple words
            val routeCode = route.number.trim().split(" ").last()
            tvRouteNumber.text = routeCode
            tvDestination.text = route.collegeName
            tvSubText.text = route.destination
            tvTime.text = route.estimatedTime
            tvDestination.transitionName = "route_name_transition_${route.id}"
            
            val colorRes = when {
                route.estimatedTime.contains("Empty", true) -> com.vbus.app.R.color.status_empty
                route.estimatedTime.contains("Seated", true) -> com.vbus.app.R.color.status_seated
                route.estimatedTime.contains("Full", true) -> com.vbus.app.R.color.status_full
                route.estimatedTime.contains("Stale", true) -> com.vbus.app.R.color.text_muted
                else -> com.vbus.app.R.color.blue_primary
            }
            tvTime.setTextColor(holder.itemView.context.getColor(colorRes))
            
            root.setOnClickListener { onRouteClick(route, tvDestination) }
        }
    }

    override fun getItemCount(): Int = routes.size

    fun updateStatuses(statusMap: Map<String, String>) {
        routes.forEachIndexed { index, route ->
            val newStatus = statusMap[route.id]
            if (newStatus != null) {
                val display = if (newStatus == "EMPTY") "Started: Empty" else "Status: $newStatus"
                if (route.estimatedTime != display) {
                    route.estimatedTime = display
                    notifyItemChanged(index)
                }
            }
        }
    }

    override fun onBindViewHolder(holder: RouteViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads)
        } else {
            val route = routes[position]
            holder.binding.tvTime.text = route.estimatedTime
            val colorRes = when {
                route.estimatedTime.contains("Empty", true) -> com.vbus.app.R.color.status_empty
                route.estimatedTime.contains("Seated", true) -> com.vbus.app.R.color.status_seated
                route.estimatedTime.contains("Full", true) -> com.vbus.app.R.color.status_full
                route.estimatedTime.contains("Stale", true) -> com.vbus.app.R.color.text_muted
                else -> com.vbus.app.R.color.blue_primary
            }
            holder.binding.tvTime.setTextColor(holder.itemView.context.getColor(colorRes))
        }
    }
}
