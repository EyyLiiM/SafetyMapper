package com.example.safetymapper

import android.os.Bundle
import android.graphics.Color
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatButton

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var txtTotalReports: TextView
    private lateinit var txtNewReports: TextView
    private lateinit var txtVerifiedReports: TextView
    private lateinit var txtResolvedReports: TextView
    private lateinit var txtEmptyReports: TextView
    private lateinit var adminReportsContainer: LinearLayout
    private lateinit var btnFilterStatus: TextView

    private var adminReports = emptyList<SafetyReport>()
    private var stopLive: (() -> Unit)? = null
    private var active = false
    private var selectedFilter = "All"

    private val filters = arrayOf(
        "All",
        "New",
        "Verified",
        "Resolved"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        txtTotalReports =
            findViewById(R.id.txtTotalReports)

        txtNewReports =
            findViewById(R.id.txtNewReports)

        txtVerifiedReports =
            findViewById(R.id.txtVerifiedReports)

        txtResolvedReports =
            findViewById(R.id.txtResolvedReports)

        txtEmptyReports =
            findViewById(R.id.txtEmptyReports)

        adminReportsContainer =
            findViewById(R.id.adminReportsContainer)

        btnFilterStatus =
            findViewById(R.id.btnFilterStatus)

        // Back Button

        findViewById<TextView>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        // Refresh Button

        findViewById<Button>(R.id.btnRefresh)
            .setOnClickListener {

                loadReports()

                showMessage("Reports refreshed")
            }

        // Filter Button

        btnFilterStatus.setOnClickListener {
            showFilterDialog()
        }
    }

    override fun onResume() {
        super.onResume()
        active = true
        FirestoreRepository.isAdmin(this) { allowed ->
            if (!active || isFinishing) return@isAdmin
            if (!allowed) { finish(); return@isAdmin }
            stopLive?.invoke()
            stopLive = FirestoreRepository.observe(this, admin = true) { reports ->
                adminReports = reports
                loadReports()
            }
        }
    }

    override fun onStop() {
        active = false
        stopLive?.invoke()
        stopLive = null
        adminReports = emptyList()
        loadReports()
        super.onStop()
    }

    // Load All Reports

    private fun loadReports() {

        val allReports =
            adminReports
                .sortedByDescending { it.createdAt }

        // Dashboard Statistics

        txtTotalReports.text =
            allReports.size.toString()

        txtNewReports.text =
            allReports.count {
                it.status == "New"
            }.toString()

        txtVerifiedReports.text =
            allReports.count {
                it.status == "Verified"
            }.toString()

        txtResolvedReports.text =
            allReports.count {
                it.status == "Resolved"
            }.toString()

        // Filter Reports

        val filteredReports =
            if (selectedFilter == "All") {

                allReports

            } else {

                allReports.filter {
                    it.status == selectedFilter
                }
            }

        adminReportsContainer.removeAllViews()

        if (filteredReports.isEmpty()) {

            txtEmptyReports.visibility = View.VISIBLE

        } else {

            txtEmptyReports.visibility = View.GONE

            filteredReports.forEach { report ->

                adminReportsContainer.addView(
                    createReportCard(report)
                )
            }
        }
    }

    // Filter Dialog

    private fun showFilterDialog() {

        AlertDialog.Builder(this)

            .setTitle("Filter Reports")

            .setItems(filters) { _, which ->

                selectedFilter = filters[which]

                btnFilterStatus.text =
                    "$selectedFilter ▼"

                loadReports()
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Create Report Card

    private fun createReportCard(
        report: SafetyReport
    ): LinearLayout {

        val card = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setBackgroundResource(R.drawable.bg_glass)

            setPadding(
                dp(18),
                dp(18),
                dp(18),
                dp(18)
            )

            layoutParams =
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {

                    bottomMargin = dp(16)
                }
        }

        // Report Name

        val txtName = TextView(this).apply {

            text = report.name

            textSize = 20f

            setTextColor(Color.WHITE)

            setTypeface(
                null,
                android.graphics.Typeface.BOLD
            )
        }

        // Report Category

        val txtCategory = TextView(this).apply {

            text = report.category

            textSize = 14f

            setTextColor(
                Color.parseColor("#A7C4B8")
            )

            setPadding(0, dp(6), 0, 0)
        }

        // Report Status

        val txtStatus = TextView(this).apply {

            text = "● ${report.status}"

            textSize = 15f

            setTextColor(
                getStatusColor(report.status)
            )

            setPadding(0, dp(10), 0, 0)
        }

        // Report Description

        val txtDescription = TextView(this).apply {

            text = report.note

            textSize = 15f

            setTextColor(Color.WHITE)

            setPadding(0, dp(12), 0, 0)
        }

        // Report Owner

        val txtOwner = TextView(this).apply {

            text = "Reported by: ${report.ownerUid}"

            textSize = 12f

            setTextColor(
                Color.parseColor("#A7C4B8")
            )

            setPadding(0, dp(10), 0, dp(16))
        }

        card.addView(txtName)
        card.addView(txtCategory)
        card.addView(txtStatus)
        card.addView(txtDescription)
        card.addView(txtOwner)

        // Update Status Button

        val btnUpdateStatus =
            AppCompatButton(this).apply {

                text = "Update Status"

                isAllCaps = false

                textSize = 14f

                setTextColor(
                    Color.parseColor("#08271D")
                )

                backgroundTintList = null

                setBackgroundResource(
                    R.drawable.bg_button
                )

                layoutParams =
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                    )

                setOnClickListener {

                    showStatusDialog(report)
                }
            }

        card.addView(btnUpdateStatus)

        return card
    }

    // Select New Status

    private fun showStatusDialog(
        report: SafetyReport
    ) {

        val statuses = arrayOf(
            "New",
            "Verified",
            "Resolved"
        )

        var selectedIndex =
            statuses.indexOf(report.status)
                .coerceAtLeast(0)

        AlertDialog.Builder(this)

            .setTitle("Update Report Status")

            .setSingleChoiceItems(
                statuses,
                selectedIndex
            ) { _, which ->

                selectedIndex = which
            }

            .setPositiveButton("Save") { _, _ ->

                updateReportStatus(
                    report.pointId,
                    statuses[selectedIndex]
                )
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Update Report Status

    private fun updateReportStatus(
        pointId: String,
        newStatus: String
    ) {

        FirestoreRepository.updateStatus(this, pointId, newStatus) {
            showMessage("Status updated to $newStatus")
        }
    }

    // Status Colour

    private fun getStatusColor(
        status: String
    ): Int {

        return Color.parseColor(

            when (status) {

                "New" -> "#FBBF24"

                "Verified" -> "#60A5FA"

                "Resolved" -> "#6EE7B7"

                else -> "#FFFFFF"
            }
        )
    }

    // Convert DP

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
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
