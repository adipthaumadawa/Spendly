# Spendly

Spendly is an offline-first Android expense tracker for Sri Lankan young adults. It helps users record income and expenses in Sri Lankan rupees, understand spending patterns, and plan budgets and savings. The app supports English, Sinhala, and Tamil.

## Features

- Record income and expenses, review details before saving, and search, filter, edit, or delete transactions.
- Track balances, allowances, spending by period and category, budgets, and savings goals.
- Configure expense reminders, budget notifications, and appearance and accessibility preferences.
- Follow tracking streaks, badges, and Budget Garden progress derived from real activity.
- Enter expenses in natural language with local parsing and editable category suggestions. Category learning is opt-in.
- Capture or select a receipt and review the detected details. Bundled OCR reads Latin-script text offline. The app offers manual entry for Sinhala and Tamil receipt text.

## Technology and architecture

Spendly is a single-module Kotlin Android app built with Jetpack Compose and Material 3. Compose screens receive state from ViewModels. Repositories connect the UI to Room for the ledger and financial plans, and Preferences DataStore stores user settings. Domain code handles financial calculations, reports, and parsing. Monetary amounts use integer LKR minor units. Google ML Kit provides bundled on-device receipt OCR.

See [Architecture](ARCHITECTURE.md) for data flow, schema, and offline behavior.

## Build and run

1. Clone this private repository using an account with access.
2. Open the repository root in Android Studio. Use JDK 21 and install Android SDK 37. The Gradle wrapper supplies Gradle 9.4.1.
3. Sync Gradle, then run the `app` configuration on an emulator or device running Android 7.0 (API 24) or later.

From the repository root, you can also build and test with the wrapper.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
./gradlew :app:installDebug
./gradlew :app:connectedDebugAndroidTest
```

Installation and connected tests require a running emulator or an authorized device. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The first build may need network access to resolve dependencies. The app needs no account or API key to run.

## Development progress

| Checkpoint | Scope |
| --- | --- |
| Milestones 1–4 | Compose foundation, onboarding, local ledger, and reporting |
| Milestone 5 | Budgets and savings goals |
| Milestone 6 | Notifications, reminders, and accessibility |
| Milestone 7 | Budget Garden, streaks, badges, and Penny |
| Milestone 8.1 | Multilingual natural-language expense entry |
| Milestone 8.2 | Offline receipt scanning and OCR in the existing local history |

See [Roadmap](ROADMAP.md) for milestone details and [Testing](TESTING.md) for verification and known gaps.

## Contributions and AI use

The repository is maintained under the `adipthaumadawa` GitHub account. Git history records commit attribution. The Android implementation follows the Spendly Figma prototype. Prototype and artwork credits depend on their original authorship and permissions.

OpenAI Codex assisted with implementation, tests, and documentation. The running app uses local rules and bundled OCR. It does not call a generative AI service.

Bundled font notices are in [app/src/main/assets/licenses](app/src/main/assets/licenses). The Figma-derived artwork has no documented redistribution license in this repository.
