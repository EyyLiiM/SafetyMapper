
package com.example.safetymapper

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.graphics.Color
import android.graphics.PorterDuff
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.location.FusedLocationProviderClient
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.MapEventsOverlay
import java.util.Locale

class MapActivity : AppCompatActivity() {

    private lateinit var mapView: MapView

    private lateinit var fusedLocationClient:
            FusedLocationProviderClient

    private lateinit var btnMapFilter: TextView

    private lateinit var txtMapStatus: TextView

    private var pickerMode = false

    private var selectedPoint: GeoPoint? = null

    private var pickerMarker: Marker? = null

    private var selectedFilter = "All"

    private var currentLocationMarker: Marker? = null

    private val reportMarkers = mutableListOf<Marker>()

    private val filters = arrayOf(
        "All",
        "New",
        "Verified",
        "Resolved"
    )

    // Location Permission

    private val locationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fineLocation =
                permissions[
                    Manifest.permission.ACCESS_FINE_LOCATION
                ] == true

            val coarseLocation =
                permissions[
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ] == true

            if (fineLocation || coarseLocation) {

                getCurrentLocation()

            } else {

                showMessage("Location permission denied")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        // OpenStreetMap Configuration

        Configuration.getInstance().load(
            applicationContext,
            getSharedPreferences(
                "osmdroid",
                MODE_PRIVATE
            )
        )

        Configuration.getInstance().userAgentValue =
            "SafetyMapper/1.0 ($packageName)"

        setContentView(R.layout.activity_map)

        mapView = findViewById(R.id.mapView)

        btnMapFilter =
            findViewById(R.id.btnMapFilter)

        txtMapStatus =
            findViewById(R.id.txtMapStatus)

        fusedLocationClient =
            LocationServices
                .getFusedLocationProviderClient(this)

        // Check Map Mode

        pickerMode = intent.getBooleanExtra(
            "pickerMode",
            false
        )

        setupMap()

        // Back Button

        findViewById<TextView>(R.id.btnBack)
            .setOnClickListener {

                finish()
            }

        // Current Location Button

        findViewById<Button>(R.id.btnCurrentLocation)
            .setOnClickListener {

                checkLocationPermission()
            }

        // Refresh Map Button

        findViewById<Button>(R.id.btnRefreshMap)
            .setOnClickListener {

                FirestoreRepository.refresh(this) { loadReportMarkers() }

                showMessage("Map refreshed")
            }

        // Filter Button

        btnMapFilter.setOnClickListener {

            showFilterDialog()
        }

        // Enable Location Picker Mode

        if (pickerMode) {

            setupLocationPicker(savedInstanceState)
        }
    }

    // Setup OpenStreetMap

    private fun setupMap() {

        mapView.setTileSource(
            XYTileSource(
                "SafetyMapperOSM",
                0,
                19,
                256,
                ".png",
                arrayOf(
                    "https://tile.openstreetmap.org/"
                )
            )
        )

        mapView.setMultiTouchControls(true)

        mapView.minZoomLevel = 3.0

        mapView.maxZoomLevel = 19.0

        // Default Map Location: Malaysia

        val defaultLocation = GeoPoint(
            4.2105,
            101.9758
        )

        mapView.controller.setZoom(6.0)

        mapView.controller.setCenter(
            defaultLocation
        )

        txtMapStatus.text =
            "Explore safety reports on the map"
    }

    // Setup Location Picker

    private fun setupLocationPicker(
        state: Bundle?
    ) {

        btnMapFilter.visibility = View.GONE


        findViewById<TextView>(R.id.txtMapTitle).text =
            "Select Report Location"

        findViewById<TextView>(R.id.txtMapSubtitle).text =
            "Tap the map to select the hazard location."

        findViewById<View>(R.id.mapLegend).visibility =
            View.GONE

        findViewById<View>(R.id.pickerInstructions).visibility =
            View.VISIBLE

        findViewById<Button>(R.id.btnCurrentLocation).text =
            "Use Current Location"


        val confirmButton =
            findViewById<Button>(R.id.btnRefreshMap)

        confirmButton.text = "Confirm Location"

        confirmButton.isEnabled = false

        txtMapStatus.text =
            "Tap the map to select a hazard location"

        // Confirm Location Button

        confirmButton.setOnClickListener {

            confirmSelectedLocation()
        }

        // Map Tap Event

        val mapEventsOverlay =
            MapEventsOverlay(

                object : MapEventsReceiver {

                    override fun singleTapConfirmedHelper(
                        p: GeoPoint
                    ): Boolean {

                        selectPoint(p)

                        return true
                    }

                    override fun longPressHelper(
                        p: GeoPoint
                    ): Boolean {

                        return false
                    }
                }
            )

        mapView.overlays.add(
            0,
            mapEventsOverlay
        )

        // Restore Previously Selected Location

        val latitude =
            state?.getDouble(
                "pickedLat",
                Double.NaN
            ) ?: intent.getDoubleExtra(
                "latitude",
                Double.NaN
            )

        val longitude =
            state?.getDouble(
                "pickedLon",
                Double.NaN
            ) ?: intent.getDoubleExtra(
                "longitude",
                Double.NaN
            )

        if (
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
        ) {

            val point = GeoPoint(
                latitude,
                longitude
            )

            selectPoint(point)

            mapView.controller.setZoom(17.0)

            mapView.controller.setCenter(point)
        }
    }

    // Select Location on Map

    private fun selectPoint(
        point: GeoPoint
    ) {

        selectedPoint = point

        // Remove Previous Marker

        pickerMarker?.let {

            mapView.overlays.remove(it)
        }

        // Create Selected Location Marker

        val marker = Marker(mapView)

        marker.position = point

        marker.title =
            "Selected Report Location"

        marker.setAnchor(
            Marker.ANCHOR_CENTER,
            Marker.ANCHOR_BOTTOM
        )

        marker.icon =
            marker.icon?.mutate()?.apply {

                setColorFilter(
                    Color.parseColor("#16A34A"),
                    PorterDuff.Mode.SRC_IN
                )
            }

        pickerMarker = marker

        mapView.overlays.add(marker)

        // Enable Confirm Button

        findViewById<Button>(
            R.id.btnRefreshMap
        ).isEnabled = true

        // Display Selected Coordinates

        txtMapStatus.text = String.format(
            Locale.US,
            "Location Selected\nLatitude: %.6f\nLongitude: %.6f",
            point.latitude,
            point.longitude
        )

        mapView.invalidate()
    }

    // Confirm Selected Location

    private fun confirmSelectedLocation() {

        val point = selectedPoint

        if (point == null) {

            showMessage(
                "Please select a location on the map"
            )

            return
        }

        val locationText = String.format(
            Locale.US,
            "Latitude: %.6f\nLongitude: %.6f",
            point.latitude,
            point.longitude
        )

        AlertDialog.Builder(this)

            .setTitle("Confirm Location")

            .setMessage(
                "$locationText\n\n" +
                        "Use this hazard location for your report?\n\n" +
                        "Avoid private or personal locations."
            )

            .setPositiveButton("Confirm") { _, _ ->

                val resultIntent = Intent()

                resultIntent.putExtra(
                    "latitude",
                    point.latitude
                )

                resultIntent.putExtra(
                    "longitude",
                    point.longitude
                )

                setResult(
                    RESULT_OK,
                    resultIntent
                )

                finish()
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Save Selected Location State

    override fun onSaveInstanceState(
        outState: Bundle
    ) {

        selectedPoint?.let {

            outState.putDouble(
                "pickedLat",
                it.latitude
            )

            outState.putDouble(
                "pickedLon",
                it.longitude
            )
        }

        super.onSaveInstanceState(outState)
    }

    // Check Location Permission

    private fun checkLocationPermission() {

        val finePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            )

        val coarsePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )

        if (
            finePermission ==
            PackageManager.PERMISSION_GRANTED ||

            coarsePermission ==
            PackageManager.PERMISSION_GRANTED
        ) {

            getCurrentLocation()

        } else {

            locationPermissionLauncher.launch(

                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Get Current GPS Location

    private fun getCurrentLocation() {

        val finePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarsePermission =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!finePermission && !coarsePermission) {

            return
        }

        txtMapStatus.text =
            "Getting current location..."

        val priority = if (finePermission) {

            Priority.PRIORITY_HIGH_ACCURACY

        } else {

            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        fusedLocationClient.getCurrentLocation(
            priority,
            null
        ).addOnSuccessListener { location ->

            if (location != null) {

                val currentPoint = GeoPoint(
                    location.latitude,
                    location.longitude
                )

                // Check Map Mode

                if (pickerMode) {

                    selectPoint(currentPoint)

                } else {

                    showCurrentLocationMarker(
                        currentPoint
                    )
                }

                mapView.controller.setZoom(17.0)

                mapView.controller.animateTo(
                    currentPoint
                )

                if (!pickerMode) {

                    txtMapStatus.text =
                        "Current location detected"
                }

            } else {

                txtMapStatus.text =
                    "Unable to detect location"

                showMessage(
                    "Please enable GPS and try again"
                )
            }

        }.addOnFailureListener {

            txtMapStatus.text =
                "Location unavailable"

            showMessage(
                "Failed to get current location"
            )
        }
    }

    // Current Location Marker

    private fun showCurrentLocationMarker(
        point: GeoPoint
    ) {

        currentLocationMarker?.let {

            mapView.overlays.remove(it)
        }

        val marker = Marker(mapView)

        marker.position = point

        marker.title = "My Current Location"

        marker.setAnchor(
            Marker.ANCHOR_CENTER,
            Marker.ANCHOR_BOTTOM
        )

        marker.icon =
            marker.icon?.mutate()?.apply {

                setColorFilter(
                    Color.parseColor("#3B82F6"),
                    PorterDuff.Mode.SRC_IN
                )
            }

        currentLocationMarker = marker

        mapView.overlays.add(marker)

        mapView.invalidate()
    }

    // Load Safety Report Markers

    private fun loadReportMarkers() {

        if (pickerMode) {

            return
        }

        reportMarkers.forEach { marker ->

            mapView.overlays.remove(marker)
        }

        reportMarkers.clear()

        val reports =
            FirestoreRepository.cached()

        val filteredReports =
            if (selectedFilter == "All") {

                reports

            } else {

                reports.filter {

                    it.status == selectedFilter
                }
            }

        filteredReports.forEach { report ->

            val latitude = report.latitude

            val longitude = report.longitude

            if (
                latitude != null &&
                longitude != null &&
                latitude in -90.0..90.0 &&
                longitude in -180.0..180.0
            ) {

                val marker = Marker(mapView)

                marker.position = GeoPoint(
                    latitude.toDouble(),
                    longitude.toDouble()
                )

                marker.title = report.name

                marker.snippet =
                    "${report.category}\n" +
                            "${report.status}"

                marker.setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )

                marker.icon =
                    marker.icon?.mutate()?.apply {

                        setColorFilter(
                            getStatusColor(
                                report.status
                            ),
                            PorterDuff.Mode.SRC_IN
                        )
                    }

                marker.setOnMarkerClickListener { _, _ ->

                    showReportInformation(report)

                    true
                }

                reportMarkers.add(marker)

                mapView.overlays.add(marker)
            }
        }

        txtMapStatus.text =
            "${reportMarkers.size} reports on map"

        mapView.invalidate()
    }

    // Report Information Dialog

    private fun showReportInformation(
        report: SafetyReport
    ) {

        AlertDialog.Builder(this)

            .setTitle(report.name)

            .setMessage(

                "Category: ${report.category}\n\n" +

                        "Status: ${report.status}\n\n" +

                        "Description:\n${report.note}"
            )

            .setPositiveButton("Close", null)

            .show()
    }

    // Filter Reports

    private fun showFilterDialog() {

        AlertDialog.Builder(this)

            .setTitle("Filter Map Reports")

            .setItems(filters) { _, which ->

                selectedFilter = filters[which]

                btnMapFilter.text =
                    "$selectedFilter ▼"

                FirestoreRepository.refresh(this) { loadReportMarkers() }
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Marker Status Colour

    private fun getStatusColor(
        status: String
    ): Int {

        return Color.parseColor(

            when (status) {

                "New" -> "#EAB308"

                "Verified" -> "#60A5FA"

                "Resolved" -> "#16A34A"

                else -> "#64748B"
            }
        )
    }

    // Map Lifecycle

    private var stopLive: (() -> Unit)? = null

    override fun onStop() {
        stopLive?.invoke()
        stopLive = null
        super.onStop()
    }

    override fun onResume() {

        super.onResume()

        mapView.onResume()

        if (!pickerMode) {

            stopLive?.invoke()
            stopLive = FirestoreRepository.observe(this) { loadReportMarkers() }
        }
    }

    override fun onPause() {

        super.onPause()

        mapView.onPause()
    }

    override fun onDestroy() {

        mapView.onDetach()

        super.onDestroy()
    }

    // Toast Message

    private fun showMessage(
        message: String
    ) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}

