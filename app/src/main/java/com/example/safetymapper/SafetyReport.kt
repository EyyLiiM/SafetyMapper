package com.example.safetymapper

import java.util.UUID

data class SafetyReport(

    val pointId: String = UUID.randomUUID().toString(),

    val ownerUid: String = "",

    val name: String = "",

    val category: String = "",

    val note: String = "",

    val latitude: Double? = null,

    val longitude: Double? = null,

    val status: String = "New",

    val createdAt: Long = System.currentTimeMillis(),

    val updatedAt: Long = System.currentTimeMillis()
)
