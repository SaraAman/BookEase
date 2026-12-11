# BookEase — Salon & Spa Booking App

A modern Android booking app for a single salon/spa business. Customers browse
services, pick a date and time slot, confirm a booking, and manage their
appointments — all in a clean Jetpack Compose UI.

Built as a portfolio piece for freelance/business app work.

---

## Screenshots

| Sign in | Home | Service detail |
| --- | --- | --- |
| ![Sign in](screenshots/01_signin.png) | ![Home](screenshots/02_home.png) | ![Detail](screenshots/03_detail.png) |

| Booking | My bookings | Profile |
| --- | --- | --- |
| ![Booking](screenshots/04_booking.png) | ![Bookings](screenshots/05_bookings.png) | ![Profile](screenshots/06_profile.png) |

> Screenshots are also provided in the `screenshots/` folder at the archive root.

---

## Features

- **Sign in** — email/password screen (demo: any credentials work) with guest access
- **Home** — promo banner, live search, category filters, service list
- **Service detail** — description, rating, duration, inclusions, price
- **Booking flow** — 14-day date picker, 30-minute slot grid (past/booked slots disabled), notes, confirmation
- **My Bookings** — Upcoming / History tabs, status pills, cancel a booking (with confirmation)
- **AI Assistant** — chat tab that recommends services and answers salon questions; tap a suggested service to book it
- **n8n automation** — booking confirmations, cancellations, reminder emails and the AI assistant run as n8n workflows (see below)
- **Profile** — user card, quick links, sign out
- Bottom-navigation shell, system back handling, edge-to-edge, light & dark theme

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2026.02.01) + Material 3 |
| Build | Android Gradle Plugin 9.4.1, Gradle 9.6.0 |
| SDK | minSdk 24, target/compileSdk 37 |
| Async | Kotlin Coroutines / StateFlow |
| Data | In-memory repository (Firestore-shaped interface) |
| Network | Retrofit 2.11 + OkHttp 4.12 + kotlinx.serialization (n8n webhooks only) |

## Architecture

Light, layered structure that is easy to grow:

```
app/src/main/java/com/example/bookease/
├── MainActivity.kt              # single activity, hosts Compose
├── data/
│   ├── BookingRepository.kt     # single source of truth (StateFlow); book/cancel go through the backend
│   ├── BookingBackend.kt        # interface for everything that leaves the device + BackendException
│   ├── AssistantChat.kt         # assistant conversation state
│   ├── remote/                  # n8n: N8nApi (Retrofit), DTOs, N8nClient, N8nErrors, N8nBackend
│   ├── mock/MockBookingBackend.kt  # offline stand-in when no n8n URL is set
│   └── model/Models.kt          # Service, Booking, Slot, UserProfile
├── di/ServiceLocator.kt         # picks n8n or the mock, shares one repository
├── ui/
│   ├── BookEaseApp.kt           # Scaffold + navigation + back stack
│   ├── auth/SignInScreen.kt
│   ├── home/HomeScreen.kt
│   ├── detail/ServiceDetailScreen.kt
│   ├── booking/BookingScreen.kt
│   ├── bookings/MyBookingsScreen.kt
│   ├── assistant/AssistantScreen.kt
│   ├── profile/ProfileScreen.kt
│   ├── components/Components.kt # ServiceAvatar, StatusPill, InfoPill, EmptyState
│   └── theme/                   # Color, Theme, Type
└── util/DateTime.kt             # date/time helpers
```

State is exposed as `StateFlow` and collected in Compose — so swapping the
in-memory repository for Firestore later touches only `BookingRepository`.

## Getting started

**Requirements:** Android Studio (latest), JDK 17+, Android SDK Platform 37.

1. Open the `BookEase` folder in Android Studio (`File → Open`).
2. Let Gradle sync (Android Studio creates `local.properties` for your SDK).
3. Select an emulator or connected device and press **Run** (▶).

Command line:

```bash
./gradlew assembleDebug        # build the debug APK
./gradlew installDebug         # install on a running emulator/device
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## n8n integration

The workflows, setup steps and API contracts live next to this project in
[`../bookease-n8n`](../bookease-n8n/README.md).

| Workflow | What the app does |
| --- | --- |
| A. Booking confirmation | **Confirm booking** posts the booking; it only appears in My Bookings once n8n accepts it. "Slot taken" and other errors show above the button. |
| B. Cancellation | **Cancel** (after a confirm dialog) posts the booking id and email. Demo seed bookings are cancelled locally only. |
| C. Reminders | Nothing: it runs on a schedule inside n8n. |
| D. AI assistant | The **Assistant** tab sends the message plus the last 10 turns and shows the reply and service cards. |

**Connect it:**

1. Import and activate the four workflows (see the n8n README for the sheet, credentials and env vars).
2. Copy the lines from `local.properties.example` into `local.properties` and set `n8n.baseUrl`
   (emulator to your Mac: `http://10.0.2.2:5678/`) and `n8n.webhookKey`.
3. Run a debug build. Plain HTTP is allowed in debug builds only (`src/debug`); release builds need HTTPS.
   OkHttp logs request and response bodies in debug, with the webhook key redacted.

With `n8n.baseUrl` empty the app uses `MockBookingBackend`: bookings succeed with no emails and the assistant
answers with keyword rules. Send `/fail` in the chat to see the error state. The booking form asks for name and
email (pre-filled from sign-in) because the confirmation email needs them.

## Notes & roadmap

- Data is **seeded in memory** for an instant demo. With n8n connected, the Google Sheet is the shared record of bookings,
  but the app doesn't read it back yet. The repository is shaped for a
  drop-in Firebase (Auth + Firestore) swap.
- Payments are **mocked** in this version.
- Possible next steps: Google Sign-In, push reminders, per-staff availability,
  real payment checkout, white-label theming.

## License

Free to use and adapt.
