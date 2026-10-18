package com.example.bookease.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.bookease.di.ServiceLocator
import com.example.bookease.ui.auth.SignInScreen
import com.example.bookease.ui.booking.BookingScreen
import com.example.bookease.ui.bookings.MyBookingsScreen
import com.example.bookease.ui.detail.ServiceDetailScreen
import com.example.bookease.ui.home.HomeScreen
import com.example.bookease.ui.profile.ProfileScreen
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data object Bookings : Screen
    data object Profile : Screen
    data class Detail(val serviceId: String) : Screen
    data class Booking(val serviceId: String) : Screen
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookEaseApp() {
    val repo = ServiceLocator.repository
    var signedIn by rememberSaveable { mutableStateOf(false) }

    if (!signedIn) {
        SignInScreen(onSignIn = { signedIn = true })
        return
    }

    val backStack = remember { mutableStateListOf<Screen>(Screen.Home) }
    val current = backStack.last()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isRoot = current is Screen.Home || current is Screen.Bookings || current is Screen.Profile

    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    val goRoot: (Screen) -> Unit = { backStack.clear(); backStack.add(it) }

    BackHandler(enabled = backStack.size > 1) { back() }

    Scaffold(
        topBar = {
            val colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            when (val s = current) {
                is Screen.Home -> TopAppBar(
                    title = {
                        Column {
                            Text("BookEase", fontWeight = FontWeight.Bold)
                            Text(
                                "Salon & Spa",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = colors
                )

                is Screen.Bookings -> TopAppBar(
                    title = { Text("My Bookings", fontWeight = FontWeight.Bold) },
                    colors = colors
                )

                is Screen.Profile -> TopAppBar(
                    title = { Text("Profile", fontWeight = FontWeight.Bold) },
                    colors = colors
                )

                is Screen.Detail -> TopAppBar(
                    title = {
                        Text(
                            repo.service(s.serviceId)?.name ?: "Service",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = back) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = colors
                )

                is Screen.Booking -> TopAppBar(
                    title = { Text("Book appointment", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = back) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = colors
                )
            }
        },
        bottomBar = {
            if (isRoot) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = current is Screen.Home,
                        onClick = { goRoot(Screen.Home) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = current is Screen.Bookings,
                        onClick = { goRoot(Screen.Bookings) },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = "Bookings") },
                        label = { Text("Bookings") }
                    )
                    NavigationBarItem(
                        selected = current is Screen.Profile,
                        onClick = { goRoot(Screen.Profile) },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile") }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (val s = current) {
                is Screen.Home -> HomeScreen(onServiceClick = { backStack.add(Screen.Detail(it)) })
                is Screen.Detail -> ServiceDetailScreen(
                    serviceId = s.serviceId,
                    onBook = { backStack.add(Screen.Booking(it)) }
                )
                is Screen.Booking -> BookingScreen(
                    serviceId = s.serviceId,
                    onBooked = { message ->
                        scope.launch { snackbar.showSnackbar(message) }
                        goRoot(Screen.Bookings)
                    }
                )
                is Screen.Bookings -> MyBookingsScreen(onBrowse = { goRoot(Screen.Home) })
                is Screen.Profile -> ProfileScreen(onSignOut = { signedIn = false })
            }
        }
    }
}
