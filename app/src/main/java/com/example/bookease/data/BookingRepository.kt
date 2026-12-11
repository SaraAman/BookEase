package com.example.bookease.data

import com.example.bookease.data.model.Booking
import com.example.bookease.data.model.BookingStatus
import com.example.bookease.data.model.Service
import com.example.bookease.data.model.Slot
import com.example.bookease.data.model.UserProfile
import com.example.bookease.util.DateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import kotlin.math.abs

/**
 * Single-business booking data source.
 *
 * Services and the booking list live in memory so the app runs instantly for demos. Creating and
 * cancelling a booking goes through [backend] first (n8n, or the offline mock), so the local list only
 * changes once the salon side has accepted it.
 */
class BookingRepository(private val backend: BookingBackend) {

    private val staff = listOf("Ayesha K.", "Daniel R.", "Meera P.", "Sofia L.", "James T.")

    private val _services = MutableStateFlow(seedServices())
    val services: StateFlow<List<Service>> = _services.asStateFlow()

    private val _bookings = MutableStateFlow(seedBookings())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    /** Contact details used to pre-fill the booking form. Null for guests until they book once. */
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    /** True when bookings really reach n8n (and emails are sent). */
    val isLive: Boolean get() = backend.isLive

    fun signIn(email: String?) {
        val clean = email?.trim().orEmpty()
        _profile.value = if (clean.isEmpty()) null else UserProfile(nameFromEmail(clean), clean)
    }

    fun signOut() {
        _profile.value = null
    }

    fun newBookingId(): String = UUID.randomUUID().toString()

    fun service(id: String): Service? = _services.value.firstOrNull { it.id == id }

    fun slotsFor(dayMillis: Long): List<Slot> {
        val taken = _bookings.value
            .filter { it.status != BookingStatus.CANCELLED && DateTime.isSameDay(it.startMillis, dayMillis) }
            .map { it.startMillis }
        val now = System.currentTimeMillis()
        val result = mutableListOf<Slot>()
        for (hour in 9..17) {
            for (minute in listOf(0, 30)) {
                if (hour == 17 && minute == 30) continue
                val t = DateTime.atTime(dayMillis, hour, minute)
                val past = t <= now
                val busy = taken.any { abs(it - t) < DateTime.SLOT_MS }
                result.add(Slot(t, available = !past && !busy))
            }
        }
        return result
    }

    /**
     * Confirms the booking with the backend, then adds it to the list. Throws [BackendException]
     * (with a message for the user) when the backend refuses or can't be reached; nothing is added then.
     *
     * Pass the same [bookingId] when retrying the same booking: if the first attempt reached n8n but the
     * answer was lost, n8n recognises the id instead of reporting the slot as taken.
     */
    suspend fun book(
        serviceId: String,
        startMillis: Long,
        notes: String,
        customer: Customer,
        bookingId: String = newBookingId()
    ): Booking {
        val svc = service(serviceId) ?: error("Unknown service: $serviceId")
        _bookings.value.firstOrNull { it.id == bookingId }?.let { return it }
        val booking = Booking(
            id = bookingId,
            serviceId = svc.id,
            serviceName = svc.name,
            price = svc.price,
            staffName = staff.random(),
            startMillis = startMillis,
            durationMin = svc.durationMin,
            status = BookingStatus.UPCOMING,
            notes = notes.trim(),
            customerEmail = customer.email.trim()
        )
        backend.confirmBooking(booking, customer)
        val confirmed = booking.copy(synced = true)
        _bookings.update { it + confirmed }
        _profile.value = UserProfile(customer.name.trim(), customer.email.trim(), customer.phone.trim())
        return confirmed
    }

    /** Cancels with the backend first (for bookings it knows about), then locally. Throws [BackendException]. */
    suspend fun cancel(id: String) {
        val booking = _bookings.value.firstOrNull { it.id == id && it.status == BookingStatus.UPCOMING } ?: return
        if (booking.synced) backend.cancelBooking(booking.id, booking.customerEmail)
        _bookings.update { list ->
            list.map { if (it.id == id && it.status == BookingStatus.UPCOMING) it.copy(status = BookingStatus.CANCELLED) else it }
        }
    }

    private fun seedServices() = listOf(
        Service("s1", "Signature Haircut & Style", "Consultation, precision cut, wash and blow-dry finish.", "Hair", 45.0, 60, 4.9, 212),
        Service("s2", "Hair Color & Gloss", "Full colour or gloss treatment with a nourishing mask.", "Hair", 85.0, 90, 4.8, 143),
        Service("s3", "Gel Manicure", "Shape, cuticle care and long-lasting gel polish.", "Nails", 35.0, 45, 4.7, 320),
        Service("s4", "Luxury Pedicure", "Soak, scrub, massage and polish for tired feet.", "Nails", 40.0, 50, 4.8, 198),
        Service("s5", "Glow Facial", "Deep cleanse, exfoliation and hydrating facial massage.", "Skin", 60.0, 60, 4.9, 176),
        Service("s6", "Relaxing Massage", "Full-body relaxation massage with aromatic oils.", "Massage", 70.0, 60, 5.0, 95),
        Service("s7", "Brow Shape & Tint", "Threading or waxing with a custom tint.", "Brows", 25.0, 30, 4.6, 231),
        Service("s8", "Bridal Package", "Trial plus hair, makeup and styling on the big day.", "Packages", 220.0, 180, 5.0, 41)
    ).also { _ -> /* ids stable for Firebase doc mapping */ }

    private fun seedBookings(): List<Booking> {
        val tomorrow = DateTime.nextDays(2).last()
        val lastWeek = DateTime.daysFromNow(-7)
        return listOf(
            Booking(
                id = "b1",
                serviceId = "s5",
                serviceName = "Glow Facial",
                price = 60.0,
                staffName = "Meera P.",
                startMillis = DateTime.atTime(tomorrow, 10, 0),
                durationMin = 60,
                status = BookingStatus.UPCOMING
            ),
            Booking(
                id = "b2",
                serviceId = "s1",
                serviceName = "Signature Haircut & Style",
                price = 45.0,
                staffName = "Daniel R.",
                startMillis = DateTime.atTime(lastWeek, 14, 30),
                durationMin = 60,
                status = BookingStatus.COMPLETED
            )
        )
    }

    private fun nameFromEmail(email: String): String =
        email.substringBefore('@')
            .split('.', '_', '-', '+')
            .filter { it.isNotBlank() && it.none(Char::isDigit) }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
}
