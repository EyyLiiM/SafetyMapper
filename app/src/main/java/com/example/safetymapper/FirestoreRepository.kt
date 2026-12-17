package com.example.safetymapper

import android.app.Activity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

object FirestoreRepository {
    private val auth get() = FirebaseAuth.getInstance()
    private val reports get() = FirebaseFirestore.getInstance().collection("reports")
    fun uid(): String = auth.currentUser?.takeIf { it.isEmailVerified }?.uid ?: ""
    private var cacheUid = ""
    private var cache = emptyList<SafetyReport>()
    fun cached(): MutableList<SafetyReport> = if (uid().isNotEmpty() && uid() == cacheUid) cache.toMutableList() else mutableListOf()
    fun clear() { cacheUid = ""; cache = emptyList() }
    fun refresh(activity: Activity, done: () -> Unit) {
        val user = uid()
        if (user.isEmpty()) { clear(); return }
        reports.whereEqualTo("ownerUid", user).get(Source.SERVER)
            .addOnSuccessListener(activity) { own ->
                reports.whereIn("status", listOf("Verified", "Resolved")).get(Source.SERVER)
                    .addOnSuccessListener(activity) { published ->
                        if (uid() == user) {
                            cacheUid = user
                            cache = (own.documents + published.documents).distinctBy { it.id }.mapNotNull { it.toObject(SafetyReport::class.java) }
                            done()
                        }
                    }.addOnFailureListener(activity) { error(activity, it) }
            }.addOnFailureListener(activity) { error(activity, it) }
    }
    fun isAdmin(activity: Activity, done: (Boolean) -> Unit) {
        val user = auth.currentUser
        if (user == null || !user.isEmailVerified) { done(false); return }
        user.getIdToken(true).addOnCompleteListener(activity) { task ->
            done(task.isSuccessful && uid() == user.uid && task.result?.claims?.get("admin") == true)
        }
    }
    fun observe(activity: Activity, admin: Boolean = false, done: (List<SafetyReport>) -> Unit): () -> Unit {
        val user = uid()
        if (user.isEmpty()) return {}
        var active = true
        val queries = if (admin) listOf(reports) else listOf(
            reports.whereEqualTo("ownerUid", user),
            reports.whereIn("status", listOf("Verified", "Resolved")))
        val parts = mutableMapOf<Int, List<SafetyReport>>()
        val registrations = queries.mapIndexed { index, query ->
            query.addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snapshot, failure ->
                if (!active || uid() != user) return@addSnapshotListener
                if (failure != null) {
                    parts.clear()
                    if (!admin) clear()
                    done(emptyList())
                    error(activity, failure)
                    return@addSnapshotListener
                }
                if (snapshot == null || snapshot.metadata.isFromCache) return@addSnapshotListener
                parts[index] = snapshot.documents.mapNotNull { it.toObject(SafetyReport::class.java) }
                if (parts.size == queries.size) {
                    val result = parts.values.flatten().distinctBy { it.pointId }
                    if (!admin) { cacheUid = user; cache = result }
                    done(result)
                }
            }
        }
        return { active = false; registrations.forEach { it.remove() } }
    }
    fun updateStatus(activity: Activity, id: String, status: String, done: () -> Unit) {
        isAdmin(activity) { allowed ->
            if (!allowed) return@isAdmin
            reports.document(id).update(mapOf("status" to status, "updatedAt" to System.currentTimeMillis()))
                .addOnSuccessListener(activity) { done() }
                .addOnFailureListener(activity) { error(activity, it) }
        }
    }
    private fun error(activity: Activity, e: Exception) {
        android.widget.Toast.makeText(activity, "Firestore: ${e.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
    }
    fun save(activity: Activity, report: SafetyReport, create: Boolean, done: () -> Unit) {
        val user = uid()
        if (user.isEmpty() || report.ownerUid != user) return
        val ref = reports.document(report.pointId)
        val task = if (create) ref.set(report) else ref.update(mapOf(
            "name" to report.name, "category" to report.category, "note" to report.note,
            "updatedAt" to report.updatedAt))
        task.addOnSuccessListener(activity) { if (uid() == user) done() }
            .addOnFailureListener(activity) { error(activity, it) }
    }
    fun delete(activity: Activity, id: String, done: () -> Unit) {
        val user = uid()
        if (user.isEmpty()) return
        reports.document(id).delete().addOnSuccessListener(activity) {
            if (uid() == user) { cache = cache.filterNot { it.pointId == id }; done() }
        }.addOnFailureListener(activity) { error(activity, it) }
    }
}
