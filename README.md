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
- **My Bookings** — Upcoming / History tabs, status pills, cancel a booking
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

No third-party DI or network libraries yet — kept lean on purpose.

## Architecture

Light, layered structure that is easy to grow:

```
app/src/main/java/com/example/bookease/
├── MainActivity.kt              # single activity, hosts Compose
├── data/
│   ├── BookingRepository.kt     # single source of truth (StateFlow)
│   └── model/Models.kt          # Service, Booking, Slot, UserProfile
├── di/ServiceLocator.kt         # shared repository instance
├── ui/
│   ├── BookEaseApp.kt           # Scaffold + navigation + back stack
│   ├── auth/SignInScreen.kt
│   ├── home/HomeScreen.kt
│   ├── detail/ServiceDetailScreen.kt
│   ├── booking/BookingScreen.kt
│   ├── bookings/MyBookingsScreen.kt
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

## Notes & roadmap

- Data is **seeded in memory** for an instant demo. The repository is shaped for a
  drop-in Firebase (Auth + Firestore) swap.
- Payments are **mocked** in this version.
- Possible next steps: Google Sign-In, push reminders, per-staff availability,
  real payment checkout, white-label theming.

## License

Free to use and adapt.
