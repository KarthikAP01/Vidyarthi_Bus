package com.vbus.app.ui.main

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.vbus.app.utils.ConnectionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.LinearLayoutManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import com.vbus.app.data.model.Route
import com.vbus.app.databinding.ActivityMainBinding

import androidx.appcompat.widget.SearchView
import android.content.SharedPreferences
import android.content.Context
import android.net.Uri
import androidx.core.app.ActivityOptionsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var connectionManager: ConnectionManager
    private lateinit var adapter: RouteAdapter
    private var firebaseRoutes: List<Route> = emptyList()
    private var currentFilteredRoutes: List<Route> = emptyList()
    
    private lateinit var sharedPrefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        sharedPrefs = getSharedPreferences("vbus_favorites", Context.MODE_PRIVATE)

        connectionManager = ConnectionManager(this)
        
        setupRecyclerView()
        handleConnectivity()
        observeData()
        setupInteractions()
    }

    private fun handleConnectivity() {
        lifecycleScope.launch {
            connectionManager.observeConnection.collect { isConnected ->
                binding.layoutOffline.visibility = if (isConnected) View.GONE else View.VISIBLE
            }
        }
    }
    
    private fun setupInteractions() {
        binding.fabFeedback.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@vbus.com")
                putExtra(Intent.EXTRA_SUBJECT, "V-Bus App Feedback")
            }
            startActivity(Intent.createChooser(intent, "Send Feedback"))
        }

        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                filterRoutes(query, binding.btnFavorites.isChecked)
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filterRoutes(newText, binding.btnFavorites.isChecked)
                return true
            }
        })

        binding.btnFavorites.setOnCheckedChangeListener { _, isChecked ->
            filterRoutes(binding.searchView.query.toString(), isChecked)
        }
    }
    
    private fun filterRoutes(query: String?, showFavoritesOnly: Boolean) {
        val selectedCollege = binding.spinnerCollege.selectedItem as? String ?: return
        
        var filtered = if (selectedCollege == "All") {
            firebaseRoutes
        } else {
            firebaseRoutes.filter { it.collegeName == selectedCollege }
        }
        
        if (!query.isNullOrBlank()) {
            filtered = filtered.filter { 
                it.id.contains(query, ignoreCase = true) ||
                it.number.contains(query, ignoreCase = true) || 
                it.destination.contains(query, ignoreCase = true) ||
                com.vbus.app.utils.SearchUtils.isFuzzyMatch(query, it.destination) ||
                com.vbus.app.utils.SearchUtils.isFuzzyMatch(query, it.number)
            }
        }
        
        if (showFavoritesOnly) {
            val favorites = sharedPrefs.getStringSet("fav_ids", emptySet()) ?: emptySet()
            filtered = filtered.filter { it.id in favorites }
        }
        
        currentFilteredRoutes = filtered
        updateAdapterData()
    }

    private fun observeData() {
        // Initial setup for UI
        binding.rvRoutes.visibility = View.GONE
        binding.spinnerCollege.visibility = View.GONE
        binding.pbLoading.visibility = View.VISIBLE
        binding.layoutSearch.visibility = View.GONE

        viewModel.user.observe(this) { user ->
            if (user != null) {
                binding.tvTitle.text = "Hello, ${user.name}"
            } else {
                binding.tvTitle.text = "Select Your Route"
            }
        }

        viewModel.allRoutes.observe(this) { routes ->
            if (routes.isNotEmpty()) {
                firebaseRoutes = routes
                setupSpinner()
                
                binding.pbLoading.visibility = View.GONE
                binding.rvRoutes.visibility = View.VISIBLE
                binding.spinnerCollege.visibility = View.VISIBLE
                binding.layoutSearch.visibility = View.VISIBLE
                
                // Initial filter call to populate the list
                filterRoutes("", false)
            } else {
                binding.pbLoading.visibility = View.GONE
                Toast.makeText(this, "No routes found in Firebase.", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.loadUserData()
    }

    private fun setupRecyclerView() {
        binding.rvRoutes.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            setHasFixedSize(true) // Optimization for low-end devices
        }

        viewModel.routeStatuses.observe(this) { statusMap ->
            if (::adapter.isInitialized) {
                adapter.updateStatuses(statusMap)
            }
        }
    }
    
    private fun updateAdapterData() {
        adapter = RouteAdapter(currentFilteredRoutes) { route, view ->
            val intent = Intent(this@MainActivity, RouteDetailsActivity::class.java).apply {
                putExtra("ROUTE_NAME", route.number)
                putExtra("ROUTE_ID", route.id)
                putExtra("ROUTE_LAT", route.latitude)
                putExtra("ROUTE_LNG", route.longitude)
            }
            val options = ActivityOptionsCompat.makeSceneTransitionAnimation(
                this@MainActivity,
                view,
                "route_name_transition" // Target transitionName in RouteDetailsActivity
            )
            startActivity(intent, options.toBundle())
        }
        binding.rvRoutes.adapter = adapter
        viewModel.observeRoutesStatus(currentFilteredRoutes.map { it.id })
    }

    private fun setupSpinner() {
        val colleges = mutableListOf("All")
        colleges.addAll(firebaseRoutes.map { it.collegeName }.distinct())
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, colleges)
        binding.spinnerCollege.adapter = spinnerAdapter

        binding.spinnerCollege.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                filterRoutes(binding.searchView.query.toString(), binding.btnFavorites.isChecked)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
}
