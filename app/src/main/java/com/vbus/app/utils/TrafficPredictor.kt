package com.vbus.app.utils

import java.util.Calendar

object TrafficPredictor {

    private const val BASE_SPEED = 30.0 // km/h
    private const val PEAK_SPEED = 15.0 // km/h
    private const val NIGHT_SPEED = 45.0 // km/h

    /**
     * Predicts the average speed for a bus at the current time.
     * Uses a simple time-of-day heuristic.
     */
    fun predictCurrentSpeed(): Double {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)

        var predictedSpeed = BASE_SPEED

        // Time-based adjustment
        predictedSpeed = when (hour) {
            in 8..10 -> PEAK_SPEED // Morning rush
            in 16..19 -> PEAK_SPEED // Evening rush
            in 22..23, in 0..5 -> NIGHT_SPEED // Late night/Early morning
            else -> BASE_SPEED
        }

        // Weekend adjustment (Slightly slower due to leisure traffic or fewer buses)
        if (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
            predictedSpeed *= 0.9
        }

        return predictedSpeed
    }

    /**
     * Calculates ETA in minutes based on distance and predicted speed.
     */
    fun calculateETA(distanceKm: Double): Int {
        val speed = predictCurrentSpeed()
        val hours = distanceKm / speed
        return (hours * 60).toInt()
    }
}
