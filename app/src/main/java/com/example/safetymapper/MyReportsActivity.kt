package com.example.safetymapper

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MyReportsActivity : AppCompatActivity() {

    private lateinit var txtTotalReports: TextView
    private lateinit var txtEmptyReports: TextView
    private lateinit var reportContainer: LinearLayout

    private lateinit var btnFilterAll: Button
    private lateinit var btnFilterNew: Button
    private lateinit var btnFilterVerified: Button
    private lateinit var btnFilterResolved: Button

    private var selectedStatus = "All"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_reports)

        txtTotalReports = findViewById(R.id.txtTotalReports)
        txtEmptyReports = findViewById(R.id.txtEmptyReports)
        reportContainer = findViewById(R.id.reportContainer)

        btnFilterAll = findViewById(R.id.btnFilterAll)
        btnFilterNew = findViewById(R.id.btnFilterNew)
        btnFilterVerified = findViewById(R.id.btnFilterVerified)
        btnFilterResolved = findViewById(R.id.btnFilterResolved)

        findViewById<TextView>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        btnFilterAll.setOnClickListener {
            selectFilter(btnFilterAll, "All")
        }

        btnFilterNew.setOnClickListener {
            selectFilter(btnFilterNew, "New")
        }

        btnFilterVerified.setOnClickListener {
            selectFilter(btnFilterVerified, "Verified")
        }

        btnFilterResolved.setOnClickListener {
            selectFilter(btnFilterResolved, "Resolved")
        }
    }

    private var stopLive: (() -> Unit)? = null

    override fun onStop() {
        stopLive?.invoke()
        stopLive = null
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        stopLive?.invoke()
            stopLive = FirestoreRepository.observe(this) { loadReports() }
    }

    // Load saved reports

    private fun loadReports() {

        reportContainer.removeAllViews()

        val allReports = FirestoreRepository.cached()
            .filter { it.ownerUid == FirestoreRepository.uid() }
            .sortedByDescending { it.createdAt }

        txtTotalReports.text = allReports.size.toString()

        val filteredReports = if (selectedStatus == "All") {

            allReports

        } else {

            allReports.filter {
                it.status == selectedStatus
            }
        }

        if (filteredReports.isEmpty()) {

            txtEmptyReports.visibility = View.VISIBLE

        } else {

            txtEmptyReports.visibility = View.GONE

            for (report in filteredReports) {
                createReportCard(report)
            }
        }
    }

    // Create report card

    private fun createReportCard(report: SafetyReport) {

        val card = LinearLayout(this)

        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.bg_glass)

        card.setPadding(
            dp(18),
            dp(18),
            dp(18),
            dp(18)
        )

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        cardParams.bottomMargin = dp(14)

        card.layoutParams = cardParams

        // Report Name

        val txtName = TextView(this)

        txtName.text = report.name
        txtName.textSize = 20f
        txtName.setTextColor(Color.WHITE)
        txtName.setTypeface(null, Typeface.BOLD)

        card.addView(txtName)

        // Category

        val txtCategory = TextView(this)

        txtCategory.text = report.category
        txtCategory.textSize = 13f

        txtCategory.setTextColor(
            Color.parseColor("#A7C4B8")
        )

        txtCategory.setPadding(0, dp(6), 0, 0)

        card.addView(txtCategory)

        // Report Status

        val txtStatus = TextView(this)

        txtStatus.text = "● ${report.status}"
        txtStatus.textSize = 14f

        txtStatus.setTypeface(null, Typeface.BOLD)

        val statusColor = when (report.status) {

            "New" -> "#FBBF24"

            "Verified" -> "#60A5FA"

            "Resolved" -> "#6EE7B7"

            else -> "#FFFFFF"
        }

        txtStatus.setTextColor(
            Color.parseColor(statusColor)
        )

        txtStatus.setPadding(0, dp(12), 0, 0)

        card.addView(txtStatus)

        // Description

        val txtNote = TextView(this)

        txtNote.text = report.note
        txtNote.textSize = 14f
        txtNote.setTextColor(Color.WHITE)

        txtNote.setPadding(0, dp(12), 0, 0)

        card.addView(txtNote)

        // Date

        val txtDate = TextView(this)

        val dateFormat = SimpleDateFormat(
            "dd MMM yyyy, hh:mm a",
            Locale.getDefault()
        )

        txtDate.text = dateFormat.format(
            Date(report.createdAt)
        )

        txtDate.textSize = 12f

        txtDate.setTextColor(
            Color.parseColor("#A7C4B8")
        )

        txtDate.setPadding(0, dp(12), 0, 0)

        card.addView(txtDate)

        // Action Buttons

        val buttonRow = LinearLayout(this)

        buttonRow.orientation = LinearLayout.HORIZONTAL

        buttonRow.setPadding(0, dp(16), 0, 0)

        val btnView = createActionButton(
            "View",
            "#FFFFFF"
        )

        val btnEdit = createActionButton(
            "Edit",
            "#6EE7B7"
        )

        val btnDelete = createActionButton(
            "Delete",
            "#FCA5A5"
        )

        // Open Report Details

        btnView.setOnClickListener {

            val intent = Intent(
                this,
                ReportDetailsActivity::class.java
            )

            intent.putExtra(
                "pointId",
                report.pointId
            )

            startActivity(intent)
        }

        // Open Edit Report

        btnEdit.setOnClickListener {

            val intent = Intent(
                this,
                EditReportActivity::class.java
            )

            intent.putExtra(
                "pointId",
                report.pointId
            )

            startActivity(intent)
        }

        // Delete Report

        btnDelete.setOnClickListener {
            confirmDelete(report)
        }

        buttonRow.addView(btnView)
        buttonRow.addView(btnEdit)
        buttonRow.addView(btnDelete)

        card.addView(buttonRow)

        reportContainer.addView(card)
    }

    // Create reusable action button

    private fun createActionButton(
        title: String,
        textColor: String
    ): Button {

        val button = AppCompatButton(this)

        button.text = title
        button.textSize = 13f
        button.isAllCaps = false
        button.minWidth = 0
        button.minimumWidth = 0

        button.setPadding(0, 0, 0, 0)

        button.setTextColor(
            Color.parseColor(textColor)
        )

        button.setBackgroundResource(
            R.drawable.bg_glass
        )

        button.backgroundTintList = null

        val params = LinearLayout.LayoutParams(
            0,
            dp(44),
            1f
        )

        params.setMargins(
            dp(3),
            0,
            dp(3),
            0
        )

        button.layoutParams = params

        return button
    }

    // Filter reports by status

    private fun selectFilter(
        selectedButton: Button,
        status: String
    ) {

        selectedStatus = status

        val buttons = listOf(
            btnFilterAll,
            btnFilterNew,
            btnFilterVerified,
            btnFilterResolved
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

        loadReports()
    }

    // Delete report

    private fun confirmDelete(report: SafetyReport) {

        AlertDialog.Builder(this)
            .setTitle("Delete Report")
            .setMessage(
                "Are you sure you want to delete " +
                        "\"${report.name}\"?"
            )
            .setPositiveButton("Delete") { _, _ ->

                FirestoreRepository.delete(this, report.pointId) {
                    loadReports()
                    showMessage("Report deleted successfully")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Convert dp to pixels

    private fun dp(value: Int): Int {

        return (
                value * resources.displayMetrics.density
                ).toInt()
    }

    // Display message

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}
