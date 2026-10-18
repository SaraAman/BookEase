package com.example.bookease.data.model

data class Service(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Double,
    val durationMin: Int,
    val rating: Double,
    val ratingCount: Int
)

enum class BookingStatus { UPCOMING, COMPLETED, CANCELLED }

data class Booking(
    val id: String,
    val serviceId: String,
    val serviceName: String,
    val price: Double,
    val staffName: String,
    val startMillis: Long,
    val durationMin: Int,
    val status: BookingStatus,
    val notes: String = ""
)

data class Slot(val startMillis: Long, val available: Boolean)

data class UserProfile(val name: String, val email: String)
