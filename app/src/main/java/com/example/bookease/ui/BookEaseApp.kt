package com.example.bookease.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.collectAsState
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
import com.example.bookease.ui.assistant.AssistantScreen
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
    data object Assistant : Screen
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
        SignInScreen(onSignIn = { email ->
            repo.signIn(email)
            signedIn = true
        })
        return
    }

    val backStack = remember { mutableStateListOf<Screen>(Screen.Home) }
    val current = backStack.last()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isRoot = current is Screen.Home || current is Screen.Bookings || current is Screen.Assistant || current is Screen.Profile
    val chatState by ServiceLocator.assistant.state.collectAsState()
    val showMessage: (String) -> Unit = { message -> scope.launch { snackbar.showSnackbar(message) } }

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

                is Screen.Assistant -> TopAppBar(
                    title = {
                        Column {
                            Text("Assistant", fontWeight = FontWeight.Bold)
                            Text(
                                "Ask me what to book",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        if (chatState.messages.isNotEmpty()) {
                            IconButton(onClick = { ServiceLocator.assistant.clear() }) {
                                Icon(Icons.Default.Refresh, contentDescription = "New conversation")
                            }
                        }
                    },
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
                        selected = current is Screen.Assistant,
                        onClick = { goRoot(Screen.Assistant) },
                        icon = { Icon(Icons.Default.Face, contentDescription = "Assistant") },
                        label = { Text("Assistant") }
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
        // consumeWindowInsets lets the chat's imePadding() lift only the keyboard height that the bottom bar doesn't cover.
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            when (val s = current) {
                is Screen.Home -> HomeScreen(onServiceClick = { backStack.add(Screen.Detail(it)) })
                is Screen.Detail -> ServiceDetailScreen(
                    serviceId = s.serviceId,
                    onBook = { backStack.add(Screen.Booking(it)) }
                )
                is Screen.Booking -> BookingScreen(
                    serviceId = s.serviceId,
                    onBooked = { message ->
                        showMessage(message)
                        goRoot(Screen.Bookings)
                    }
                )
                is Screen.Bookings -> MyBookingsScreen(onBrowse = { goRoot(Screen.Home) }, onMessage = showMessage)
                is Screen.Assistant -> AssistantScreen(onServiceClick = { backStack.add(Screen.Detail(it)) })
                is Screen.Profile -> ProfileScreen(onSignOut = {
                    repo.signOut()
                    ServiceLocator.assistant.clear()
                    signedIn = false
                })
            }
        }
    }
}
