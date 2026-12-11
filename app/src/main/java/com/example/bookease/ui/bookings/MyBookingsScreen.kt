package com.example.bookease.ui.bookings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bookease.data.BackendException
import com.example.bookease.data.model.Booking
import com.example.bookease.data.model.BookingStatus
import com.example.bookease.di.ServiceLocator
import com.example.bookease.ui.components.EmptyState
import com.example.bookease.ui.components.ServiceAvatar
import com.example.bookease.ui.components.StatusPill
import com.example.bookease.util.DateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(onBrowse: () -> Unit, onMessage: (String) -> Unit) {
    val repo = ServiceLocator.repository
    val bookings by repo.bookings.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var confirming by remember { mutableStateOf<Booking?>(null) }
    var cancellingId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    confirming?.let { booking ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            title = { Text("Cancel booking?") },
            text = {
                Text(
                    "${booking.serviceName} on ${DateTime.formatDate(booking.startMillis)} at " +
                        "${DateTime.formatTime(booking.startMillis)}. This frees the slot for someone else."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirming = null
                    cancellingId = booking.id
                    scope.launch {
                        try {
                            repo.cancel(booking.id)
                            onMessage(
                                if (repo.isLive && booking.synced) "Booking cancelled. We've emailed you a confirmation."
                                else "Booking cancelled."
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: BackendException) {
                            onMessage(e.message ?: "Couldn't cancel. Please try again.")
                        } finally {
                            cancellingId = null
                        }
                    }
                }) { Text("Cancel booking") }
            },
            dismissButton = { TextButton(onClick = { confirming = null }) { Text("Keep it") } }
        )
    }

    val upcoming = bookings.filter { it.status == BookingStatus.UPCOMING }.sortedBy { it.startMillis }
    val past = bookings.filter { it.status != BookingStatus.UPCOMING }.sortedByDescending { it.startMillis }
    val list = if (tab == 0) upcoming else past

    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Upcoming") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("History") })
        }
        if (list.isEmpty()) {
            EmptyState(
                message = if (tab == 0) "You have no upcoming bookings." else "No past bookings yet.",
                actionLabel = if (tab == 0) "Browse services" else null,
                onAction = if (tab == 0) onBrowse else null
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list, key = { it.id }) { booking ->
                    BookingCard(
                        booking = booking,
                        cancelling = cancellingId == booking.id,
                        onCancel = { if (cancellingId == null) confirming = booking }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookingCard(booking: Booking, cancelling: Boolean, onCancel: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ServiceAvatar(booking.serviceName, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(booking.serviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "with ${booking.staffName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(booking.status)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(DateTime.formatFull(booking.startMillis), style = MaterialTheme.typography.bodyMedium)
                Text(
                    DateTime.formatTime(booking.startMillis),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${booking.durationMin} min · $${booking.price.toInt()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (booking.status == BookingStatus.UPCOMING) {
                    OutlinedButton(onClick = onCancel, enabled = !cancelling) {
                        Text(if (cancelling) "Cancelling…" else "Cancel")
                    }
                }
            }
        }
    }
}
