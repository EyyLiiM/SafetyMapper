package com.example.safetymapper

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportDetailsActivity : AppCompatActivity() {

    private lateinit var pointId: String

    private lateinit var txtReportName: TextView
    private lateinit var txtReportStatus: TextView
    private lateinit var txtReportCategory: TextView
    private lateinit var txtReportDescription: TextView
    private lateinit var txtCreatedDate: TextView
    private lateinit var txtUpdatedDate: TextView
    private lateinit var txtReportLocation: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_details)

        pointId = intent.getStringExtra("pointId") ?: ""

        txtReportName = findViewById(R.id.txtReportName)
        txtReportStatus = findViewById(R.id.txtReportStatus)
        txtReportCategory = findViewById(R.id.txtReportCategory)
        txtReportDescription = findViewById(R.id.txtReportDescription)
        txtCreatedDate = findViewById(R.id.txtCreatedDate)
        txtUpdatedDate = findViewById(R.id.txtUpdatedDate)
        txtReportLocation = findViewById(R.id.txtReportLocation)

        // Back Button

        findViewById<TextView>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        // Edit Report Button

        findViewById<Button>(R.id.btnEditReport)
            .setOnClickListener {

                val intent = Intent(
                    this,
                    EditReportActivity::class.java
                )

                intent.putExtra("pointId", pointId)

                startActivity(intent)
            }

        // Delete Report Button

        findViewById<Button>(R.id.btnDeleteReport)
            .setOnClickListener {
                deleteReport()
            }
    }

    override fun onResume() {
        super.onResume()
        FirestoreRepository.refresh(this) { loadReport() }
    }

    // Load Report Information

    private fun loadReport() {

        val report = FirestoreRepository.cached()
            .find {
                it.pointId == pointId &&
                        it.ownerUid == FirestoreRepository.uid()
            }

        if (report == null) {

            showMessage("Report not found")

            finish()

            return
        }

        txtReportName.text = report.name

        txtReportCategory.text = report.category

        txtReportDescription.text = report.note

        txtReportStatus.text = "● ${report.status}"

        // Status Colour

        val statusColor = when (report.status) {

            "New" -> "#FBBF24"

            "Verified" -> "#60A5FA"

            "Resolved" -> "#6EE7B7"

            else -> "#FFFFFF"
        }

        txtReportStatus.setTextColor(
            Color.parseColor(statusColor)
        )

        // Date Format

        val dateFormat = SimpleDateFormat(
            "dd MMM yyyy, hh:mm a",
            Locale.getDefault()
        )

        txtCreatedDate.text = dateFormat.format(
            Date(report.createdAt)
        )

        txtUpdatedDate.text = dateFormat.format(
            Date(report.updatedAt)
        )

        // Report Location

        txtReportLocation.text = if (
            report.latitude != null &&
            report.longitude != null
        ) {

            "Latitude: ${report.latitude}\n" +
                    "Longitude: ${report.longitude}"

        } else {

            "No location selected"
        }
    }

    // Delete Report

    private fun deleteReport() {

        val report = FirestoreRepository.cached()
            .find {
                it.pointId == pointId &&
                        it.ownerUid == FirestoreRepository.uid()
            } ?: return

        AlertDialog.Builder(this)

            .setTitle("Delete Report")

            .setMessage(
                "Are you sure you want to delete " +
                        "\"${report.name}\"?"
            )

            .setPositiveButton("Delete") { _, _ ->

                FirestoreRepository.delete(this, pointId) {
                    showMessage("Report deleted successfully")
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
