package com.example.safetymapper

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    // User Profile

    private lateinit var txtWelcome: TextView

    // Category Buttons

    private lateinit var btnAll: Button
    private lateinit var btnRoad: Button
    private lateinit var btnStreetlight: Button
    private lateinit var btnHazard: Button
    private lateinit var btnAddReport: Button

    // Bottom Navigation

    private lateinit var navHome: TextView
    private lateinit var navReports: TextView
    private lateinit var navAdmin: TextView
    private lateinit var navLogout: TextView

    // Dashboard Statistics

    private lateinit var txtNewCount: TextView
    private lateinit var txtVerifiedCount: TextView
    private lateinit var txtResolvedCount: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        // Check Firebase Session

        if (!isUserAuthenticated()) {
            redirectToLogin()
            return
        }

        setContentView(R.layout.activity_main)

        // Initialize User Profile

        txtWelcome = findViewById(R.id.txtWelcome)

        // Initialize Dashboard Statistics

        txtNewCount = findViewById(R.id.txtNewCount)
        txtVerifiedCount = findViewById(R.id.txtVerifiedCount)
        txtResolvedCount = findViewById(R.id.txtResolvedCount)

        // Initialize Category Buttons

        btnAll = findViewById(R.id.btnAll)
        btnRoad = findViewById(R.id.btnRoad)
        btnStreetlight = findViewById(R.id.btnStreetlight)
        btnHazard = findViewById(R.id.btnHazard)
        btnAddReport = findViewById(R.id.btnAddReport)

        // Initialize Bottom Navigation

        navHome = findViewById(R.id.navHome)
        navReports = findViewById(R.id.navReports)
        navAdmin = findViewById(R.id.navAdmin)
        navLogout = findViewById(R.id.navLogout)

        // Display Firebase User Name

        updateUserProfile()

        // All Reports

        btnAll.setOnClickListener {
            selectCategory(btnAll, "All Reports")
        }

        // Pothole / Road

        btnRoad.setOnClickListener {
            selectCategory(btnRoad, "Pothole / Road")
        }

        // Streetlight

        btnStreetlight.setOnClickListener {
            selectCategory(btnStreetlight, "Streetlight")
        }

        // Safety Hazard

        btnHazard.setOnClickListener {
            selectCategory(btnHazard, "Safety Hazard")
        }

        // Open Add Report

        btnAddReport.setOnClickListener {

            val intent = Intent(
                this,
                AddReportActivity::class.java
            )

            startActivity(intent)
        }

        // Home Navigation

        navHome.setOnClickListener {

            updateUserProfile()

            FirestoreRepository.refresh(this) { updateStatistics() }

            showMessage("Dashboard refreshed")
        }

        // Open My Reports

        navReports.setOnClickListener {

            val intent = Intent(
                this,
                MyReportsActivity::class.java
            )

            startActivity(intent)
        }

        // Open Safety Map

        findViewById<View>(R.id.btnSafetyMap)
            .setOnClickListener {

                val intent = Intent(
                    this,
                    MapActivity::class.java
                )

                startActivity(intent)
            }

        // Admin Navigation
        // Restricted until admin authorization is configured

        navAdmin.setOnClickListener {
            FirestoreRepository.isAdmin(this) { allowed ->
                if (allowed) startActivity(Intent(this, AdminDashboardActivity::class.java))
                else showMessage("Admin access denied")
            }
        }

        // Firebase Logout

        navLogout.setOnClickListener {
            logoutUser()
        }

        FirestoreRepository.refresh(this) { updateStatistics() }
    }

    // Refresh Dashboard

    private var stopLive: (() -> Unit)? = null

    override fun onStop() {
        stopLive?.invoke()
        stopLive = null
        super.onStop()
    }

    override fun onResume() {
        super.onResume()

        if (isFinishing) {
            return
        }

        if (!isUserAuthenticated()) {

            redirectToLogin()

            return
        }

        if (::txtWelcome.isInitialized) {
            updateUserProfile()
        }

        if (::txtNewCount.isInitialized) {
            stopLive?.invoke()
            stopLive = FirestoreRepository.observe(this) { updateStatistics() }
        }
    }

    // Check Firebase Authentication

    private fun isUserAuthenticated(): Boolean {

        val user = auth.currentUser

        return user != null && user.isEmailVerified
    }

    // Display Firebase User Profile

    private fun updateUserProfile() {

        val user = auth.currentUser

        val userName = user?.displayName
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "User"

        txtWelcome.text = "Welcome back, $userName!"
    }

    // Update Dashboard Statistics

    private fun updateStatistics() {

        val newCount = FirestoreRepository.cached().count { it.status == "New" }

        val verifiedCount = FirestoreRepository.cached().count { it.status == "Verified" }

        val resolvedCount = FirestoreRepository.cached().count { it.status == "Resolved" }

        txtNewCount.text = newCount.toString()

        txtVerifiedCount.text = verifiedCount.toString()

        txtResolvedCount.text = resolvedCount.toString()
    }

    // Select Report Category

    private fun selectCategory(
        selectedButton: Button,
        category: String
    ) {

        val buttons = listOf(
            btnAll,
            btnRoad,
            btnStreetlight,
            btnHazard
        )

        for (button in buttons) {

            button.setBackgroundResource(
                R.drawable.bg_glass
            )

            button.setTextColor(Color.WHITE)
        }

        selectedButton.setBackgroundResource(
            R.drawable.bg_button
        )

        selectedButton.setTextColor(
            Color.parseColor("#08271D")
        )

        showMessage("Category: $category")
    }

    // Firebase Logout Confirmation

    private fun logoutUser() {

        AlertDialog.Builder(this)

            .setTitle("Sign Out")

            .setMessage(
                "Are you sure you want to sign out?"
            )

            .setPositiveButton("Yes") { _, _ ->

                showMessage("Signed out successfully")

                redirectToLogin()
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Redirect to Login Screen

    private fun redirectToLogin() {

        FirestoreRepository.clear()
        auth.signOut()

        val intent = Intent(
            this,
            LoginActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        finish()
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
