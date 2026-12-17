package com.example.safetymapper

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog

class EditReportActivity : AppCompatActivity() {

    private lateinit var pointId: String

    private lateinit var etEditName: EditText
    private lateinit var etEditDescription: EditText
    private lateinit var btnEditCategory: TextView
    private lateinit var txtEditCharacterCount: TextView

    private var selectedCategory = ""

    private val categories = arrayOf(
        "Pothole / Road",
        "Streetlight",
        "Safety Hazard"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_report)

        pointId = intent.getStringExtra("pointId") ?: ""

        etEditName = findViewById(R.id.etEditName)

        etEditDescription =
            findViewById(R.id.etEditDescription)

        btnEditCategory =
            findViewById(R.id.btnEditCategory)

        txtEditCharacterCount =
            findViewById(R.id.txtEditCharacterCount)

        // Back Button

        findViewById<TextView>(R.id.btnBack)
            .setOnClickListener {
                finish()
            }

        // Cancel Button

        findViewById<Button>(R.id.btnCancelEdit)
            .setOnClickListener {
                finish()
            }

        // Save Changes Button

        findViewById<Button>(R.id.btnSaveChanges)
            .setOnClickListener {
                saveChanges()
            }

        // Select Category

        btnEditCategory.setOnClickListener {
            showCategoryDialog()
        }

        // Description Character Counter

        etEditDescription.addTextChangedListener(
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

                    txtEditCharacterCount.text =
                        "${s?.length ?: 0} / 160"
                }

                override fun afterTextChanged(
                    s: Editable?
                ) {}
            }
        )

        FirestoreRepository.refresh(this) { loadOriginalReport() }
    }

    // Load Original Report

    private fun loadOriginalReport() {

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

        etEditName.setText(report.name)

        etEditDescription.setText(report.note)

        selectedCategory = report.category

        btnEditCategory.text = selectedCategory

        txtEditCharacterCount.text =
            "${report.note.length} / 160"
    }

    // Category Selection Dialog

    private fun showCategoryDialog() {

        AlertDialog.Builder(this)

            .setTitle("Select Category")

            .setItems(categories) { _, which ->

                selectedCategory = categories[which]

                btnEditCategory.text = selectedCategory
            }

            .setNegativeButton("Cancel", null)

            .show()
    }

    // Save Updated Report

    private fun saveChanges() {

        val name =
            etEditName.text.toString().trim()

        val description =
            etEditDescription.text.toString().trim()

        // Input Validation

        if (name.isEmpty()) {

            etEditName.error = "Enter report name"

            return
        }

        if (selectedCategory.isEmpty()) {

            showMessage("Please select a category")

            return
        }

        if (description.isEmpty()) {

            etEditDescription.error =
                "Enter description"

            return
        }

        if (name.length > 60) {

            etEditName.error =
                "Maximum 60 characters"

            return
        }

        if (description.length > 160) {

            etEditDescription.error =
                "Maximum 160 characters"

            return
        }

        val originalReport =
            FirestoreRepository.cached()
                .find {
                    it.pointId == pointId &&
                            it.ownerUid == FirestoreRepository.uid()
                }

        if (originalReport == null || originalReport.status != "New") {

            showMessage("Report not found")

            finish()

            return
        }

        // Confirmation Dialog

        AlertDialog.Builder(this)

            .setTitle("Save Changes")

            .setMessage(
                "Do you want to update this report?"
            )

            .setPositiveButton("Save") { _, _ ->

                val updatedReport =
                    originalReport.copy(

                        name = name,

                        category = selectedCategory,

                        note = description,

                        status = "New",

                        updatedAt =
                            System.currentTimeMillis()
                    )

                FirestoreRepository.save(this, updatedReport, false) {
                    showMessage("Report updated successfully")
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
