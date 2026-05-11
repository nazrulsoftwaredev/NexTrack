# NexTrack

NexTrack is a modern, multi-module Android finance and productivity app built with **Jetpack Compose**, **Hilt**, **Room**, **WorkManager**, and a clean layered architecture. It helps track personal finances, wallets, transfers, dues, goals, work/project logs, contacts, analytics, and automated SMS-based transaction imports.

The project is designed for a smooth dashboard-first experience with fast navigation, reusable UI components, and background automation for financial updates and notifications.

---

## Highlights

- **Dashboard-first experience** with quick access to finance and productivity actions
- **Financial analytics** for income, expenses, trends, categories, and smart insights
- **Wallet and transfer management** for multiple accounts and money movement
- **Goals and dues tracking** with details and history screens
- **Work/project logging** with calendar integration
- **Network / contacts hub** for managing members and related financial activity
- **Backup screen** for data management workflows
- **SMS automation** for detecting and importing financial transaction messages
- **Smart notifications** powered by background scheduling
- **Reusable design system** in a shared UI module

---

## Tech Stack

### Android / UI
- Kotlin **2.1.10**
- Jetpack Compose
- Material 3
- Navigation Compose
- Activity Compose
- Compose animation APIs

### Architecture / Dependency Injection
- Hilt
- KSP
- Layered modular architecture
- Repository + use-case pattern

### Data & Background Work
- Room
- WorkManager
- DataStore Preferences
- SMS BroadcastReceiver + periodic import fallback

### Utilities
- Timber for logging
- Gson for serialization/parsing

---

## Project Modules

NexTrack is organized as a multi-module Gradle project:

- `app` – main Android application, navigation, entry point, and feature screens
- `core-domain` – business models, repositories, and use cases
- `core-data` – repository implementations, mappers, and data access coordination
- `core-database` – Room database, DAOs, and entities
- `core-ui` – shared Compose components, design system, and theme tokens
- `core-automation` – SMS import scheduling and automation helpers
- `core-notification` – smart notification scheduling and workers
- `core-analytics` – analytics models and engine logic

---

## Main Features

### Dashboard
- Overview of balances and activity
- Quick actions for common finance operations
- Shortcuts to goals, work, dues, wallets, and transfers

### Analytics
- Financial summary cards
- Trend and category breakdowns
- Client and work insights
- Growth and savings-related metrics

### Calendar & Work
- Weekly work calendar
- Add and review project/work logs
- Track activity by date

### Wallets & Transfers
- Add and manage wallets/accounts
- View balances and wallet types
- Transfer money between wallets/accounts

### Goals
- Create savings or target goals
- Inspect goal progress and goal details

### Dues
- Track due items and payments
- View due details and item history

### Network / Contacts
- Manage contacts and members
- Open member details
- Edit contact information
- Link dues and activity to members

### Backup
- Backup / restore related workflows
- Data management entry point

### SMS Automation
- Detects bank/payment SMS messages in real time
- Uses a broadcast receiver for immediate processing
- Falls back to periodic WorkManager imports when needed

---

## Supported Automation & Permissions

NexTrack requests the following Android permissions:

- `POST_NOTIFICATIONS` – for app notifications on Android 13+
- `READ_SMS` – to read finance-related SMS messages
- `RECEIVE_SMS` – to listen for incoming SMS messages in real time

The app initializes automation on startup and sets up WorkManager using Hilt-provided workers.

---

## Sample SMS Data

The repository includes sample SMS text files used for parser reference and testing:

- `bKash.txt`
- `DBBL.txt`
- `BRAC BANK.txt`

These files contain real-world SMS formats that help validate automation rules for transaction detection, OTP handling, deposits, withdrawals, and wallet-related messages.

---

## App Entry Flow

1. `NexTrackApp` initializes WorkManager and logging
2. `MainActivity` requests runtime permissions and starts background automation
3. `NexTrackAppShell` hosts the Compose navigation graph
4. Users move between dashboard, analytics, wallet, goals, dues, calendar, network, and backup flows

---

## Build Requirements

- Android Studio Hedgehog or newer recommended
- JDK 11
- Android SDK 35
- Minimum SDK: **24**

---

## Getting Started

### 1) Clone the repository

```bash
git clone <repository-url>
cd NexTrack
```

### 2) Open in Android Studio

- Open the project folder in Android Studio
- Allow Gradle sync to finish
- Make sure the required SDKs are installed

### 3) Build the app

```bash
./gradlew assembleDebug
```

### 4) Run the app on a device or emulator

```bash
./gradlew installDebug
```

Or run directly from Android Studio using the `app` run configuration.

---

## Run Tests

### Unit tests

```bash
./gradlew test
```

### Instrumented tests

```bash
./gradlew connectedAndroidTest
```

### Module-specific checks

```bash
./gradlew :app:assembleDebug
./gradlew :core-domain:test
./gradlew :core-automation:test
```

---

## Repository Structure

```text
NexTrack/
├── app/
│   ├── src/main/java/com/nazrul/nextrack/
│   ├── src/main/res/
│   └── build.gradle.kts
├── core-domain/
├── core-data/
├── core-database/
├── core-ui/
├── core-automation/
├── core-notification/
├── core-analytics/
├── gradle/
└── build.gradle.kts
```

---

## Current Notes

- The project is actively structured for extensibility and modular growth.
- Some UI destinations may still be evolving, such as settings-related flows.
- SMS import and notification logic are designed to work together for both real-time and fallback processing.

---

## Contributing

If you plan to extend the project:

1. Keep new logic inside the appropriate module
2. Add or update domain use cases before UI changes when possible
3. Prefer reusable components from `core-ui`
4. Update tests and sample SMS data when parser rules change

---

## License

No license file is currently included in the repository. Add one if you want to define usage and distribution terms.

---

## Short Description

**NexTrack** is a modular Android finance tracker for wallets, goals, dues, work logs, analytics, and automated SMS-based transaction monitoring.

