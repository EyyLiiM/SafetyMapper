package com.example.safetymapper

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ReportStorage {

    private const val PREF_NAME = "SafetyMapperPrefs"
    private const val KEY_REPORTS = "safety_reports"

    // Get all saved reports

    fun getReports(context: Context): MutableList<SafetyReport> {

        val prefs = context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

        val jsonString = prefs.getString(
            KEY_REPORTS,
            "[]"
        ) ?: "[]"

        val jsonArray = JSONArray(jsonString)

        val reports = mutableListOf<SafetyReport>()

        for (i in 0 until jsonArray.length()) {

            val item = jsonArray.getJSONObject(i)

            val report = SafetyReport(

                pointId = item.getString("pointId"),

                ownerUid = item.getString("ownerUid"),

                name = item.getString("name"),

                category = item.getString("category"),

                note = item.getString("note"),

                latitude = if (item.isNull("latitude"))
                    null else item.getDouble("latitude"),

                longitude = if (item.isNull("longitude"))
                    null else item.getDouble("longitude"),

                status = item.getString("status"),

                createdAt = item.getLong("createdAt"),

                updatedAt = item.getLong("updatedAt")
            )

            reports.add(report)
        }

        return reports
    }

    // Save all reports

    private fun saveReports(
        context: Context,
        reports: List<SafetyReport>
    ) {

        val jsonArray = JSONArray()

        for (report in reports) {

            val item = JSONObject()

            item.put("pointId", report.pointId)
            item.put("ownerUid", report.ownerUid)
            item.put("name", report.name)
            item.put("category", report.category)
            item.put("note", report.note)

            item.put(
                "latitude",
                report.latitude ?: JSONObject.NULL
            )

            item.put(
                "longitude",
                report.longitude ?: JSONObject.NULL
            )

            item.put("status", report.status)
            item.put("createdAt", report.createdAt)
            item.put("updatedAt", report.updatedAt)

            jsonArray.put(item)
        }

        val prefs = context.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )

        prefs.edit()
            .putString(KEY_REPORTS, jsonArray.toString())
            .apply()
    }

    // Add new report

    fun addReport(
        context: Context,
        report: SafetyReport
    ) {

        val reports = getReports(context)

        reports.add(report)

        saveReports(context, reports)
    }

    // Find report by ID

    fun getReportById(
        context: Context,
        pointId: String
    ): SafetyReport? {

        return getReports(context).find {
            it.pointId == pointId
        }
    }

    // Update existing report

    fun updateReport(
        context: Context,
        updatedReport: SafetyReport
    ) {

        val reports = getReports(context)

        val index = reports.indexOfFirst {
            it.pointId == updatedReport.pointId
        }

        if (index != -1) {

            reports[index] = updatedReport.copy(
                updatedAt = System.currentTimeMillis()
            )

            saveReports(context, reports)
        }
    }

    // Delete report

    fun deleteReport(
        context: Context,
        pointId: String
    ) {

        val reports = getReports(context)

        reports.removeAll {
            it.pointId == pointId
        }

        saveReports(context, reports)
    }

    // Filter reports by category

    fun getReportsByCategory(
        context: Context,
        category: String
    ): List<SafetyReport> {

        val reports = getReports(context)

        return if (category == "All") {

            reports

        } else {

            reports.filter {
                it.category == category
            }
        }
    }

    // Count reports by status

    fun getStatusCount(
        context: Context,
        status: String
    ): Int {

        return getReports(context).count {
            it.status == status
        }
    }
}
