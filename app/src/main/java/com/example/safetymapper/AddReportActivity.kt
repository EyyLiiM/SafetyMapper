
package com.example.safetymapper

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.graphics.Color
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.location.FusedLocationProviderClient
import java.util.Locale

class AddReportActivity : AppCompatActivity() {

    private lateinit var etReportName: EditText
    private lateinit var etDescription: EditText
    private lateinit var btnCategory: TextView
    private lateinit var txtLocation: TextView
    private lateinit var txtCharacterCount: TextView
    private lateinit var btnUseLocation: Button
    private lateinit var btnMovePin: Button
    private lateinit var btnSubmitReport: Button
    private lateinit var btnBack: TextView

    private lateinit var fusedLocationClient:
            FusedLocationProviderClient

    private var selectedCategory = ""

    private var locationSelected = false

    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null

    private val categories = arrayOf(
        "Pothole / Road",
        "Streetlight",
        "Safety Hazard"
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

    // Map Location Picker Result

    private val mapPickerLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val data = result.data

                val latitude = data?.getDoubleExtra(
                    "latitude",
                    Double.NaN
                ) ?: Double.NaN

                val longitude = data?.getDoubleExtra(
                    "longitude",
                    Double.NaN
                ) ?: Double.NaN

                if (
                    latitude in -90.0..90.0 &&
                    longitude in -180.0..180.0
                ) {

                    updateSelectedLocation(
                        latitude,
                        longitude
                    )
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_add_report)

        etReportName = findViewById(R.id.etReportName)
        etDescription = findViewById(R.id.etDescription)
        btnCategory = findViewById(R.id.btnCategory)
        txtLocation = findViewById(R.id.txtLocation)
        txtCharacterCount = findViewById(R.id.txtCharacterCount)
        btnUseLocation = findViewById(R.id.btnUseLocation)
        btnMovePin = findViewById(R.id.btnMovePin)
        btnSubmitReport = findViewById(R.id.btnSubmitReport)
        btnBack = findViewById(R.id.btnBack)

        fusedLocationClient =
            LocationServices
                .getFusedLocationProviderClient(this)

        // Back Button

        btnBack.setOnClickListener {

            finish()
        }

        // Category Button

        btnCategory.setOnClickListener {

            showCategoryDialog()
        }

        // Current GPS Location

        btnUseLocation.setOnClickListener {

            checkLocationPermission()
        }

        // Select Location on Map

        btnMovePin.setOnClickListener {

            openMapPicker()
        }

        // Submit Report

        btnSubmitReport.setOnClickListener {

            submitReport()
        }

        // Character Counter

        etDescription.addTextChangedListener(

            object : TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {

                    txtCharacterCount.text =
                        "${s?.length ?: 0} / 160"
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )
    }

    // Category Dialog

    private fun showCategoryDialog() {

        AlertDialog.Builder(this)

            .setTitle("Select Category")

            .setItems(categories) { _, which ->

                selectedCategory = categories[which]

                btnCategory.text = selectedCategory

                btnCategory.setTextColor(
                    Color.parseColor("#6EE7B7")
                )
            }

            .setNegativeButton("Cancel", null)

            .show()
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

        txtLocation.text =
            "Getting current location..."

        btnUseLocation.isEnabled = false
        btnMovePin.isEnabled = false
        btnSubmitReport.isEnabled = false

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

                updateSelectedLocation(
                    location.latitude,
                    location.longitude
                )

                showMessage("Location detected")

            } else {

                restoreLocationText()

                showMessage(
                    "Please enable GPS and try again"
                )
            }

        }.addOnFailureListener {

            restoreLocationText()

            showMessage(
                "Failed to get current location"
            )

        }.addOnCompleteListener {

            btnUseLocation.isEnabled = true
            btnMovePin.isEnabled = true
            btnSubmitReport.isEnabled = true
        }
    }

    // Update Selected Location

    private fun updateSelectedLocation(
        latitude: Double,
        longitude: Double
    ) {

        selectedLatitude = latitude

        selectedLongitude = longitude

        locationSelected = true

        txtLocation.text = String.format(
            Locale.US,
            "Location Selected\nLatitude: %.6f\nLongitude: %.6f",
            latitude,
            longitude
        )

        txtLocation.setTextColor(
            Color.parseColor("#6EE7B7")
        )
    }

    // Restore Location Display

    private fun restoreLocationText() {

        val latitude = selectedLatitude
        val longitude = selectedLongitude

        if (latitude != null && longitude != null) {

            updateSelectedLocation(latitude, longitude)

        } else {

            locationSelected = false

            txtLocation.text = "No location selected"

            txtLocation.setTextColor(
                Color.parseColor("#A7C4B8")
            )
        }
    }

    // Open Map Location Picker

    private fun openMapPicker() {

        val intent = Intent(
            this,
            MapActivity::class.java
        )

        intent.putExtra("pickerMode", true)

        selectedLatitude?.let {

            intent.putExtra("latitude", it)
        }

        selectedLongitude?.let {

            intent.putExtra("longitude", it)
        }

        mapPickerLauncher.launch(intent)
    }

    // Submit Safety Report

    private fun submitReport() {

        val reportName =
            etReportName.text.toString().trim()

        val description =
            etDescription.text.toString().trim()

        val latitude = selectedLatitude
        val longitude = selectedLongitude

        // Input Validation

        if (reportName.isEmpty()) {

            etReportName.error = "Enter report name"

            return
        }

        if (selectedCategory.isEmpty()) {

            showMessage("Please select a category")

            return
        }

        if (description.isEmpty()) {

            etDescription.error = "Enter description"

            return
        }

        if (description.length > 160) {

            etDescription.error =
                "Maximum 160 characters"

            return
        }

        if (
            !locationSelected ||
            latitude == null ||
            longitude == null
        ) {

            showMessage("Please select a location")

            return
        }

        val locationText = String.format(
            Locale.US,
            "Latitude: %.6f\nLongitude: %.6f",
            latitude,
            longitude
        )

        // Confirmation Dialog

        AlertDialog.Builder(this)

            .setTitle("Confirm Report")

            .setMessage(

                "Name: $reportName\n\n" +

                        "Category: $selectedCategory\n\n" +

                        "Description: $description\n\n" +

                        "$locationText\n\n" +

                        "Status: New\n\n" +

                        "The selected hazard location will be saved online. Do not report private or personal locations."
            )

            .setPositiveButton("Submit") { _, _ ->

                val uid = FirestoreRepository.uid()
                if (uid.isEmpty()) { showMessage("Please sign in again"); return@setPositiveButton }
                val report = SafetyReport(
                    ownerUid = uid,

                    name = reportName,

                    category = selectedCategory,

                    note = description,

                    latitude = latitude,

                    longitude = longitude,

                    status = "New"
                )

                FirestoreRepository.save(this, report, true) {
                    showMessage("Report saved successfully")
                    finish()
                }
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Toast Message

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
