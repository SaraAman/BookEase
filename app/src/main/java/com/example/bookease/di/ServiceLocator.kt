package com.example.bookease.di

import com.example.bookease.data.BookingRepository

/**
 * Minimal service locator so screens can share one data source without pulling
 * in a DI framework yet. Replace with Hilt later if the project grows.
 */
object ServiceLocator {
    val repository: BookingRepository by lazy { BookingRepository() }
}
