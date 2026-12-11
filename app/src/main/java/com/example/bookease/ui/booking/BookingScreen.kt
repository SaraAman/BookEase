package com.example.bookease.ui.booking

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.bookease.data.BackendException
import com.example.bookease.data.Customer
import com.example.bookease.data.model.Slot
import com.example.bookease.di.ServiceLocator
import com.example.bookease.util.DateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

@Composable
fun BookingScreen(serviceId: String, onBooked: (String) -> Unit) {
    val repo = ServiceLocator.repository
    val service = repo.service(serviceId)
    val bookingsState by repo.bookings.collectAsState()

    val days = remember { DateTime.nextDays(14) }
    var selectedDay by remember { mutableStateOf(days.first()) }
    var selectedSlot by remember { mutableStateOf<Long?>(null) }
    var notes by remember { mutableStateOf("") }

    val profile = remember { repo.profile.value }
    var name by rememberSaveable { mutableStateOf(profile?.name.orEmpty()) }
    var email by rememberSaveable { mutableStateOf(profile?.email.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(profile?.phone.orEmpty()) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    // Same id for every retry of this slot, so n8n can recognise a repeat instead of booking twice.
    val bookingId = remember(selectedSlot) { repo.newBookingId() }
    val emailValid = EMAIL.matches(email.trim())
    val canConfirm = selectedSlot != null && name.isNotBlank() && emailValid && !submitting

    val slots = remember(selectedDay, bookingsState) { repo.slotsFor(selectedDay) }

    if (service == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Service not found") }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Choose a date", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(days) { day ->
                    DayChip(
                        dayMillis = day,
                        selected = DateTime.isSameDay(day, selectedDay),
                        onClick = {
                            selectedDay = day
                            selectedSlot = null
                            error = null
                        }
                    )
                }
            }

            Text("Choose a time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (slots.none { it.available }) {
                Text(
                    "No available slots on this day. Try another date.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            slots.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { slot ->
                        SlotChip(
                            slot = slot,
                            selected = selectedSlot == slot.startMillis,
                            onClick = { selectedSlot = slot.startMillis; error = null },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Text("Notes (optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Anything we should know?") },
                minLines = 3,
                shape = RoundedCornerShape(14.dp)
            )

            Text("Your details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                if (repo.isLive) "We'll email your confirmation and a reminder before your visit."
                else "Demo mode: no emails are sent until n8n is connected.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                label = { Text("Full name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.take(254) },
                label = { Text("Email") },
                singleLine = true,
                isError = email.isNotBlank() && !emailValid,
                supportingText = if (email.isNotBlank() && !emailValid) {
                    { Text("Enter a valid email address") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(30) },
                label = { Text("Phone (optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        Surface(shadowElevation = 8.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Service", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(service.name, fontWeight = FontWeight.Medium)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("When", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val slot = selectedSlot
                    Text(
                        if (slot != null) "${DateTime.formatDate(slot)} · ${DateTime.formatTime(slot)}" else "Select a time",
                        fontWeight = FontWeight.Medium
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$${service.price.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = {
                        val slot = selectedSlot ?: return@Button
                        submitting = true
                        error = null
                        scope.launch {
                            try {
                                repo.book(serviceId, slot, notes, Customer(name, email, phone), bookingId)
                                val base = "Booked ${service.name} for ${DateTime.formatDate(slot)} at ${DateTime.formatTime(slot)}"
                                onBooked(if (repo.isLive) "$base. Confirmation sent to ${email.trim()}" else base)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: BackendException) {
                                error = e.message
                            } finally {
                                submitting = false
                            }
                        }
                    },
                    enabled = canConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (submitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(22.dp).width(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Confirming…")
                    } else {
                        Text("Confirm booking")
                    }
                }
            }
        }
    }
}

@Composable
private fun DayChip(dayMillis: Long, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(DateTime.dayName(dayMillis), style = MaterialTheme.typography.labelMedium, color = fg)
        Spacer(Modifier.height(4.dp))
        Text(DateTime.dayNumber(dayMillis), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = fg)
        Text(DateTime.monthName(dayMillis), style = MaterialTheme.typography.labelSmall, color = fg)
    }
}

@Composable
private fun SlotChip(slot: Slot, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bg = when {
        !slot.available -> MaterialTheme.colorScheme.surfaceVariant
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surface
    }
    val fg = when {
        !slot.available -> MaterialTheme.colorScheme.onSurfaceVariant
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .then(if (slot.available) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            DateTime.formatTime(slot.startMillis),
            color = fg,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
