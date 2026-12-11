package com.example.bookease.di

import com.example.bookease.BuildConfig
import com.example.bookease.data.AssistantChat
import com.example.bookease.data.BookingBackend
import com.example.bookease.data.BookingRepository
import com.example.bookease.data.mock.MockBookingBackend
import com.example.bookease.data.remote.N8nBackend
import com.example.bookease.data.remote.N8nClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Minimal service locator so screens can share one data source without pulling
 * in a DI framework yet. Replace with Hilt later if the project grows.
 *
 * With `n8n.baseUrl` set in local.properties the app talks to the n8n webhooks;
 * with it empty, everything runs on [MockBookingBackend].
 */
object ServiceLocator {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val backend: BookingBackend by lazy {
        if (BuildConfig.N8N_BASE_URL.isNotBlank()) {
            N8nBackend(
                N8nClient.create(
                    baseUrl = BuildConfig.N8N_BASE_URL,
                    webhookKey = BuildConfig.N8N_WEBHOOK_KEY,
                    debugLogging = BuildConfig.DEBUG,
                ),
            )
        } else {
            MockBookingBackend(services = { repository.services.value })
        }
    }

    val repository: BookingRepository by lazy { BookingRepository(backend) }

    val assistant: AssistantChat by lazy { AssistantChat(backend, appScope) }
}
