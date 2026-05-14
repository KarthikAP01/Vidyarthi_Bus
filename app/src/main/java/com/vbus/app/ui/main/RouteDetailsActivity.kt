package com.vbus.app.ui.main

import android.content.Context
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.content.Intent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.widget.Toast
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.vbus.app.databinding.ActivityRouteDetailsBinding
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.Marker
import android.preference.PreferenceManager
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

class RouteDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRouteDetailsBinding
    private val viewModel: CrowdViewModel by viewModels()
    private var routeId: String? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var routeLat: Double = 0.0
    private var routeLng: Double = 0.0
    private var isReporting = false
    
    private lateinit var sharedPrefsFavs: SharedPreferences
    
    companion object {
        private const val RATE_LIMIT_MILLIS = 3 * 60 * 1000L // 3 minutes
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRouteDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val routeName = intent.getStringExtra("ROUTE_NAME") ?: "Route Details"
        routeId = intent.getStringExtra("ROUTE_ID")
        routeLat = intent.getDoubleExtra("ROUTE_LAT", 0.0)
        routeLng = intent.getDoubleExtra("ROUTE_LNG", 0.0)
        
        sharedPrefsFavs = getSharedPreferences("vbus_favorites", Context.MODE_PRIVATE)
        setupFavoriteToggle()
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        binding.tvRouteName.text = routeName

        binding.btnBack.setOnClickListener { finish() }

        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this))
        setupMap()

        setupCrowdMeter()
        observeCrowdStatus()
    }
    
    private fun setupFavoriteToggle() {
        val favIds = sharedPrefsFavs.getStringSet("fav_ids", mutableSetOf()) ?: mutableSetOf()
        binding.btnFavorite.isChecked = routeId != null && favIds.contains(routeId)
        
        binding.btnFavorite.setOnCheckedChangeListener { _, isChecked ->
            val editor = sharedPrefsFavs.edit()
            val currentFavs = sharedPrefsFavs.getStringSet("fav_ids", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
            if (isChecked && routeId != null) {
                currentFavs.add(routeId!!)
            } else {
                currentFavs.remove(routeId)
            }
            editor.putStringSet("fav_ids", currentFavs)
            editor.apply()
        }
    }

    private fun setupCrowdMeter() {
        binding.btnEmpty.setOnClickListener {
            validateLocationAndReport("EMPTY")
        }

        binding.btnSeated.setOnClickListener {
            validateLocationAndReport("SEATED")
        }

        binding.btnFull.setOnClickListener {
            validateLocationAndReport("FULL")
        }
    }

    private fun validateLocationAndReport(status: String) {
        if (isReporting) return
        
        val sharedPrefs = getSharedPreferences("vbus_prefs", MODE_PRIVATE)
        val lastReportTime = sharedPrefs.getLong("last_report_time_$routeId", 0L)
        val currentTime = System.currentTimeMillis()

        if (currentTime - lastReportTime < RATE_LIMIT_MILLIS) {
            val remainingSeconds = (RATE_LIMIT_MILLIS - (currentTime - lastReportTime)) / 1000
            val min = remainingSeconds / 60
            val sec = remainingSeconds % 60
            Toast.makeText(this, "Please wait ${min}m ${sec}s before reporting again", Toast.LENGTH_SHORT).show()
            return
        }

        isReporting = true

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && 
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 100)
            isReporting = false
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                val results = FloatArray(1)
                Location.distanceBetween(location.latitude, location.longitude, routeLat, routeLng, results)
                val distanceInMeters = results[0]

                if (distanceInMeters <= 1000000) { // 1000km for testing phase
                    viewModel.reportStatus(status)
                    sharedPrefs.edit().putLong("last_report_time_$routeId", System.currentTimeMillis()).apply()
                    Toast.makeText(this, "Status reported successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "You must be near the route to report", Toast.LENGTH_LONG).show()
                }
                isReporting = false
            } else {
                Toast.makeText(this, "Unable to get current location", Toast.LENGTH_SHORT).show()
                isReporting = false
            }
        }.addOnFailureListener {
            Toast.makeText(this, "Location error: ${it.message}", Toast.LENGTH_SHORT).show()
            isReporting = false
        }
    }

    private fun observeCrowdStatus() {
        routeId?.let { id ->
            viewModel.observeRoute(id)
        }

        binding.btnAlternatives.setOnClickListener {
            val intent = Intent(this, AlternativesActivity::class.java)
            startActivity(intent)
        }

        viewModel.crowdStatus.observe(this) { state ->
            binding.pbLoadingMeter.visibility = View.GONE
            binding.progressBarCrowd.visibility = View.VISIBLE

            if (state.isStale) {
                updateUI(0, "#9E9E9E", "No recent data (Stale)")
                binding.btnAlternatives.visibility = View.GONE
                return@observe
            }

            when (state.status) {
                "EMPTY" -> {
                    updateUI(33, "#4CAF50", "Bus is mostly empty")
                    binding.btnAlternatives.visibility = View.GONE
                }
                "SEATED" -> {
                    updateUI(66, "#FFC107", "Seats are nearly full")
                    binding.btnAlternatives.visibility = View.GONE
                }
                "FULL" -> {
                    updateUI(100, "#F44336", "Bus is crowded")
                    binding.btnAlternatives.visibility = View.VISIBLE
                }
                else -> {
                    binding.progressBarCrowd.progress = 0
                    binding.tvCrowdStatus.text = "No status reported yet"
                    binding.btnAlternatives.visibility = View.GONE
                }
            }
        }
    }

    private fun setupMap() {
        binding.map.setMultiTouchControls(true)
        val mapController = binding.map.controller
        mapController.setZoom(13.0)
        
        val startPoint = GeoPoint(12.8650, 74.8430) // Mangaluru Central
        val endPoint = GeoPoint(routeLat, routeLng)
        
        mapController.setCenter(endPoint)

        lifecycleScope.launch {
            val roadPoints = fetchRoadPath(startPoint, endPoint)
            if (roadPoints.isNotEmpty()) {
                val line = Polyline()
                line.setPoints(roadPoints)
                line.color = Color.parseColor("#3F51B5")
                line.width = 12f
                line.outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                
                binding.map.overlays.add(line)
                binding.map.invalidate()
                
                calculateAndShowETA(roadPoints)
                startLiveTrackingDemo(roadPoints)
            }
        }
    }
    
    private fun calculateAndShowETA(points: List<GeoPoint>) {
        var distanceKm = 0.0
        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]
            val loc1 = Location("").apply { latitude = p1.latitude; longitude = p1.longitude }
            val loc2 = Location("").apply { latitude = p2.latitude; longitude = p2.longitude }
            distanceKm += loc1.distanceTo(loc2) / 1000.0
        }
        
        val speedKmH = com.vbus.app.utils.TrafficPredictor.predictCurrentSpeed()
        val hours = distanceKm / speedKmH
        val minutes = (hours * 60).toInt()
        
        runOnUiThread {
            if (minutes > 0) {
                binding.tvEta.text = "ETA: ~$minutes mins (${distanceKm.format(1)} km) • Smart Prediction"
            } else {
                binding.tvEta.text = "ETA: < 1 min"
            }
        }
    }
    
    private fun Double.format(digits: Int) = "%.${digits}f".format(this)

    private fun startLiveTrackingDemo(points: List<GeoPoint>) {
        if (points.isEmpty()) return
        
        val busMarker = Marker(binding.map)
        busMarker.position = points[0]
        busMarker.title = "Live Bus Demo"
        busMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        binding.map.overlays.add(busMarker)
        
        lifecycleScope.launch {
            var index = 0
            while (index < points.size) {
                withContext(Dispatchers.Main) {
                    busMarker.position = points[index]
                    binding.map.invalidate()
                }
                delay(1000) // Move marker every 1 second
                index += 5 // Skip a few points to make it move visibly faster
            }
        }
    }

    private suspend fun fetchRoadPath(start: GeoPoint, end: GeoPoint): List<GeoPoint> = withContext(Dispatchers.IO) {
        val url = "https://router.project-osrm.org/route/v1/driving/${start.longitude},${start.latitude};${end.longitude},${end.latitude}?overview=full&geometries=geojson"
        val client = OkHttpClient()
        val request = Request.Builder()
            .url(url)
            .addHeader("User-Agent", "VBus-Android-App") // Required by OSRM demo server
            .build()
        
        val points = mutableListOf<GeoPoint>()
        try {
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) throw Exception("Unexpected code $response")
            
            val jsonString = response.body?.string()
            if (jsonString != null) {
                val json = JSONObject(jsonString)
                val routes = json.getJSONArray("routes")
                if (routes.length() > 0) {
                    val geometry = routes.getJSONObject(0).getJSONObject("geometry")
                    val coordinates = geometry.getJSONArray("coordinates")
                    for (i in 0 until coordinates.length()) {
                        val coord = coordinates.getJSONArray(i)
                        // GeoJSON is [lng, lat]
                        points.add(GeoPoint(coord.getDouble(1), coord.getDouble(0)))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            points.clear()
            points.add(start)
            points.add(end)
        }
        points
    }

    override fun onResume() {
        super.onResume()
        binding.map.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.map.onPause()
    }

    private fun updateUI(progress: Int, hexColor: String, statusText: String) {
        binding.progressBarCrowd.progress = progress
        val color = Color.parseColor(hexColor)
        binding.progressBarCrowd.progressTintList = ColorStateList.valueOf(color)
        binding.tvCrowdStatus.text = statusText
        binding.tvCrowdStatus.setTextColor(color)
    }
}
