package com.vbus.app.data.model

import com.google.firebase.Timestamp

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "passenger",
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now()
)

data class Bus(
    val busId: String = "",
    val plateNumber: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val status: String = "inactive",
    val lastUpdated: Timestamp = Timestamp.now()
)
