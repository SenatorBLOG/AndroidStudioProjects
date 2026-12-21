<p align="center">
  <img src="docs/screenshots/banner.png" alt="Breathe — guided breathing & meditation" width="700"/>
</p>

<h1 align="center">Breathe</h1>

<p align="center">
  Guided breathing & meditation app with AI coaching, health-data sync, and progress tracking.
</p>

<p align="center">
  <a href="https://github.com/SenatorBLOG/AndroidStudioProjects/actions/workflows/breathe-android.yml"><img src="https://github.com/SenatorBLOG/AndroidStudioProjects/actions/workflows/breathe-android.yml/badge.svg?branch=main" alt="Android CI"/></a>
  <img src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin"/>
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose"/>
  <img src="https://img.shields.io/badge/Min%20SDK-26-3DDC84?logo=android&logoColor=white" alt="Min SDK 26"/>
  <img src="https://img.shields.io/badge/Target%20SDK-36-3DDC84?logo=android&logoColor=white" alt="Target SDK 36"/>
  <img src="https://img.shields.io/badge/Unit%20Tests-151%20passing-success" alt="Tests"/>
</p>

---

## Screenshots

| Home | Statistics | AI Journal | Achievements | Profile |
|:---:|:---:|:---:|:---:|:---:|
| ![Home](docs/screenshots/home.png) | ![Statistics](docs/screenshots/statistics.png) | ![Journal](docs/screenshots/journal.png) | ![Achievements](docs/screenshots/achievements.png) | ![Profile](docs/screenshots/profile.png) |

## Features

- **7 breathing techniques** — 4-7-8, Box, Coherent, Wim Hof, Belly, Alternate Nostril, Morning — plus fully custom rhythms, driven by an animated breathing circle with haptic phase transitions and optional voice guidance
- **Guest mode** — breathing sessions, music and FAQ work without an account; guest sessions stay on the device until you sign in
- **Session tracking** — history with mood & focus ratings, streak counter, weekly / annual progress charts
- **Sleep analytics** — hypnogram, sleep-stage donut, sleep score trends, and locally computed insights from Health Connect data
- **AI coach & emotional journal** — NLP-analyzed journal entries and personalized technique recommendations
- **Health Connect integration** — read-only heart rate, resting HR, sleep, and steps from wearables (Amazfit, Xiaomi, Samsung)
- **Achievements & challenges** — level-based milestones computed from your synced sessions and health data
- **Community** — posts and comments, shared meditation spots, reporting and blocking
- **Meditation music** — ambient track library with a global mini-player
- **Localization** — English, Russian, Spanish (650+ strings per locale); light & dark themes
- **Offline-first, two-way sync** — sessions are saved to Room immediately and kept identical with the website; retries never create duplicates
- **Your data** — export everything or delete the account from the app

## Architecture

MVVM with a unidirectional data flow, structured into three layers:

```
ui/          Jetpack Compose screens + Navigation Compose (50 screens/components)
viewmodel/   18 ViewModels exposing StateFlow<UiState>
data/
  api/       Retrofit2 + OkHttp3 (JWT auth interceptor, 401 auto-logout)
  local/     Room database + DAOs, DataStore preferences
  repository/ Single source of truth, offline-first sync
worker/      WorkManager background sync (Hilt-injected workers)
```

**Key technical decisions**

- **DI:** Hilt everywhere — ViewModels, Workers (`HiltWorkerFactory`), OkHttp/Retrofit singletons
- **Auth:** Google Sign-In via Credential Manager + email/password; JWT stored in `EncryptedSharedPreferences` (AES-256-GCM) with graceful recovery after backup/restore
- **Networking:** cleartext HTTP blocked by Network Security Config; request/response logging in debug builds only
- **Release hardening:** R8 minify + resource shrinking, `Log.d/v` stripped via ProGuard `assumenosideeffects`, backup rules exclude auth tokens
- **Resilience:** nullable API models with computed fallbacks (Gson bypasses Kotlin null-safety — every remote field is treated as untrusted)

## Tech Stack

| Layer | Libraries |
|---|---|
| UI | Jetpack Compose (BOM 2025.05), Material 3, Navigation Compose, Coil, Lucide icons |
| State | ViewModel + StateFlow, Lifecycle KTX |
| DI | Hilt (+ hilt-work, hilt-navigation-compose) |
| Data | Room, DataStore Preferences, EncryptedSharedPreferences |
| Network | Retrofit 2, OkHttp 3 (BOM), Gson |
| Background | WorkManager, AlarmManager (daily reminders, boot-persistent) |
| Health | Health Connect Client |
| Auth | AndroidX Credentials + Google Identity |
| Testing | JUnit 4, kotlinx-coroutines-test |

## Getting Started

1. Clone the repo and open in Android Studio (Ladybug or newer, JDK 17+)
2. Create `local.properties` entries (optional — app runs without them):
   ```properties
   GOOGLE_WEB_CLIENT_ID=<your-oauth-web-client-id>
   ```
3. Build and run:
   ```bash
   ./gradlew assembleDebug
   ```

The app talks to a companion REST API at `https://breatheonline.app/api`, the same production backend (hosted on Fly.io) that serves the Breathe website.

> **Windows note:** if Gradle fails with "Unable to establish loopback connection" on JDK 21, prefix builds with `JAVA_TOOL_OPTIONS="-Djdk.net.unixdomain.tmpdir=C:/Temp"` (JDK bug with 8.3 short paths in the socket directory).

## Testing

```bash
./gradlew testDebugUnitTest
```

151 unit tests cover two-way session sync, guest mode, breathing-phase timing, breathing-preset integrity, streak/BMI/session calculations, sleep aggregation and insights, health-data merging, API model parsing, the sign-in error flow, music cache, and integration-repository logic.

Two emulator runs in CI use a real Android 16 image: `walkthrough.sh` opens the guest screens and checks the minified release build, and `signed_in.sh` goes from sign-up to account deletion against the website's real backend with a throwaway database.

## Release

Signed AAB (Play App Signing) — see [RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md). Signing config is read from `local.properties`; the keystore is never committed.
