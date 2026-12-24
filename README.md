# Health Tracker

A **local-first Android health, nutrition, medication, and productivity companion** built with **Kotlin, Jetpack Compose, Material 3, Room, Health Connect, Glance Widgets, and optional Gemini AI**.

Designed for real daily use with a clean bento UI, frosted glass navigation, Health Connect / Google Fit / Omron BP & Pulse syncing, customizable nutrition limits, multi-dose medication tracking, a Google Calendar-style Day Timeline, and a sleek AMOLED StandBy Dock clock.

![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-API%2026%E2%80%9336-3DDC84?logo=android&logoColor=white)
![Room](https://img.shields.io/badge/Room-SQLite%20v11-003B57?logo=sqlite&logoColor=white)
![Health Connect](https://img.shields.io/badge/Health%20Connect-1.1.0-00897B)
![Glance](https://img.shields.io/badge/Glance%20Widgets-1.2.0-5C6BC0)

---

## Screenshots

### AMOLED StandBy Dock Mode
<p align="center">
  <img src="docs/screenshots/dock-mode.png" alt="AMOLED StandBy Dock Mode — modern Poppins analog watch face with continuous sweeping second hand and monthly calendar" width="88%" />
</p>

### App Screens
<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/home-today.png" alt="Home Today Dashboard with AI Coach Remediations" width="240" /><br/>
      <sub><b>Home (Today)</b> · Coach Remediations &amp; glass nav</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/trends.png" alt="Vitals and Trends with Blood Pressure and Pulse" width="240" /><br/>
      <sub><b>Vitals &amp; Trends</b> · Omron BP, Pulse &amp; charts</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/health-food.png" alt="Food tracker with macro limits and search-only catalog" width="240" /><br/>
      <sub><b>Food</b> · Macros, limits &amp; 230 presets</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/health-active.png" alt="Activity and Sleep tracking with Health Connect and Google Fit" width="240" /><br/>
      <sub><b>Activity &amp; Sleep</b> · Fit workouts &amp; Screen Time</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/health-meds.png" alt="Multi-dose medication tracker with stock alerts" width="240" /><br/>
      <sub><b>Meds</b> · Morning/Evening doses &amp; refill alerts</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/tasks-today.png" alt="Productivity tasks with donut chart and session timer" width="240" /><br/>
      <sub><b>Tasks</b> · Donut chart, priority tags &amp; stopwatch</sub>
    </td>
  </tr>
</table>

<sub>*All screenshots use synthetic demo data.*</sub>

---

## Key Features

### Health & Vitals
- **Health Connect Sync (Google Fit + Omron Connect)**: Pulls steps, active calories burned, distance, average heart rate, workouts (with per-session active calorie aggregation), sleep sessions, and Omron **Blood Pressure + paired Pulse (bpm)** (`HeartRateRecord` matched within ±90 s).
- **Vitals Analytics**: Dual-line Systolic/Diastolic trend chart with dashed Pulse overlay, AHA-style category badges, last-measured timestamp, and full manual log/history management.
- **Sleep Mode (Zero AccessibilityService)**: Starts/ends Sleep Mode locally and recovers exact unlock time via `UsageStatsManager` (`KEYGUARD_HIDDEN`) so banking/UPI/IRCTC apps remain unaffected. Includes manual **Add / Edit** sleep sessions, overnight handling, and automatic overlap deduplication against echoed Health Connect records.
- **In-App Activity Logging**: Log Badminton, Walking, Running, Cycling, Strength, Yoga, Cricket, Football, Swimming, and more with auto-estimated weight-based calories (adds directly to daily **Burnt** total).
- **Digital Wellbeing / Screen Time**: Reads daily screen time and top apps via `UsageStatsManager` with over-limit banners.

### Nutrition & Custom Limits
- **230 Indian Food Presets (Veg + Non-Veg)**: Covers breads, parathas, dals, paneer curries, home sabzis, rolls, pizza, burgers, momos, chowmein, street food/chaats, South Indian, vrat items, sweets, fruits, dry fruits, eggs, chicken, fish, prawns, and mutton — with realistic calories, protein, carbs, fat, fiber, and sodium.
- **Search-Only Catalog & Flexible Quantities**: Catalog stays clean until searched; log or edit any item with quick chips (`½×`, `1×`, `1.5×`, `2×`, `3×`, `4×`), `−/+` steppers, or custom decimal servings.
- **"Can I Have This?" Food Fit Checker**: Live `OK` / `Caution` / `Skip` verdict against your remaining daily **Sodium**, **Fat**, **Calories**, and **Protein** limits, automatically suggesting smaller `½×` portions when needed.
- **BMI & Flexible Protein Target**: Optional Height/Weight BMI calculator with sex-neutral adjusted reference weight and configurable modes (`Manual`, `Low-protein cap`, `High-protein`, `Standard`, `Custom g/kg`). When **"Treat protein as upper limit"** is enabled, coach reminders warn near/over the cap instead of asking for more protein.

### Medications, Tasks & Dock Mode
- **Multi-Dose Meds & Stock Forecasting**: Independent `Morning / Afternoon / Evening / Night` dose chips per medication, automatic `-1` stock deduction per dose, days-remaining forecast, `REORDER` alerts, and `+30 refill` button.
- **Productivity Tracker & Day Timeline**: Task CRUD with `Low / Medium / High` effort & `★ Important` tags, live stopwatch timer, `+15m` quick-add, daily donut chart, **Google Calendar-style Month Grid**, and vertical hourly **Day Timeline** with overlapping lane layout and current-time indicator.
- **AMOLED StandBy Dock Mode**: Pure `#000000` landscape display with bold static **Poppins** analog dial, frame-synced continuous sweeping second hand, Sunday-first monthly calendar, anti-burn-in sinusoidal drift, camera-cutout padding, and an auto-fading Exit pill (hides after 5 s, reappears on touch).
- **Glance Home Screen Widgets**: Soft-dark **Summary** widget (today's stats, vitals, top reminder, yesterday recap) and **Quick Actions** widget (`Sleep`, `+100ml`, `Meds` popup, `Dock`).

### AI Habit Coach (Quota-Safe & Privacy-First)
- **3-Tier Coaching Pipeline**: On-demand **Gemini API** (`gemini-3.5-flash-lite` via zero-dependency `HttpURLConnection`, manual **Refresh with AI** button to protect free-tier limits) → optional offline on-device **MediaPipe Gemma `.task`** model (loaded only in foreground) → deterministic local rules engine.
- **Background Reminders**: Periodic 2-hour `WorkManager` notifications with quiet hours (`23:00–07:00`) and cooldown deduplication.
- **Strict Non-Medical Scope**: Habit reminders and tracking math only — no medical diagnosis or advice.

---

## Tech Stack & Architecture

| Layer | Technologies |
| --- | --- |
| **Language & UI** | Kotlin 2.2, Jetpack Compose (BOM `2026.12.00`), Material 3, Haze `1.6.10` glassmorphism, custom Canvas charts |
| **Architecture** | Single-Activity MVVM, unidirectional `StateFlow` UI state, Repository pattern, Coroutines & Flow |
| **Persistence** | Room `2.8.5` (SQLite schema **v11**, 10 non-destructive migrations `1 → 11`, UUID + `updatedAt`/`synced`/`isDeleted` for future Supabase Postgres sync) |
| **Platform Integrations** | Health Connect `1.1.0`, `UsageStatsManager`, Jetpack Glance `1.2.0`, WorkManager `2.12.0`, `TimePickerDialog` |
| **AI** | Optional Gemini REST API (`x-goog-api-key` stored locally in `SharedPreferences`), MediaPipe `tasks-genai:0.10.35`, deterministic rules engine |
| **Testing & Build** | JUnit 4 unit tests, Gradle Wrapper `9.9.4`, AGP `9.5.3`, KSP `2.3.16` |

### Security & Privacy
- **No hardcoded credentials**: API keys are never committed or compiled into the APK; users paste their own optional key in **Settings → AI Coach** (stored locally on-device in `SharedPreferences`).
- **Local-first storage**: All health, medication, food, and task logs live on-device in SQLite with JSON backup export.
- **No AccessibilityService**: Deliberately avoided so banking, UPI, and transit apps continue functioning normally.

---

## Building Locally

### Prerequisites
- JDK 21+ (or Android Studio JBR)
- Android SDK (`compileSdk 37.2`, `targetSdk 36`, `minSdk 26`)

### Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Install to a connected Android device
./gradlew installDebug
```

### Optional: Enabling Gemini AI Coach
1. Create a free API key in [Google AI Studio](https://aistudio.google.com/apikey).
2. Open the app → **Settings → AI Coach**, paste the key, and tap **Save Key**.
3. Tap **Refresh with AI** inside **Home → Coach Remediations** whenever you want fresh reminders.

---

## License

Personal portfolio & showcase project.
