package com.vbus.app.data.model

data class Route(
    var id: String = "",
    val number: String = "",
    val destination: String = "",
    var estimatedTime: String = "",
    val latitude: Double = 12.8715,
    val longitude: Double = 74.9691,
    val collegeName: String = "Srinivas Institute of Technology"
)
