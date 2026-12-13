# Spendly

Spendly is an offline-first Android expense tracker for Sri Lankan young adults. It helps users record income and expenses in Sri Lankan rupees, understand spending patterns, and plan budgets and savings. The app supports English, Sinhala, and Tamil.

## Features

- Record income and expenses, review details before saving, and search, filter, edit, or delete transactions.
- Track balances, allowances, spending by period and category, budgets, and savings goals.
- Configure expense reminders, budget notifications, and appearance and accessibility preferences.
- Follow tracking streaks, badges, and Budget Garden progress derived from real activity.
- Enter expenses in natural language with local parsing and editable category suggestions. Category learning is opt-in.
- Ask the optional Penny assistant about recorded spending, category breakdowns, budgets, and savings.
- Dictate an expense, choose or edit the transcript, and confirm the expense in the usual review screen.
- Capture or select a receipt and review the detected details. Bundled OCR reads Latin-script text offline. The app offers manual entry for Sinhala and Tamil receipt text.

## Penny assistant

Enable Penny assistant in Profile, then open Penny to ask a question. It supports English, Sinhala, Tamil, and some mixed-language phrases. Try asking about spending today or this month, food spending, remaining budget, budget limits, savings progress, or a comparison with last month. Penny uses local rules and recorded data. It pauses and clears the conversation when amounts are hidden. Chat history is kept in memory and can be cleared at any time.

A request such as “Record: Bus fare 80” can open the usual editable expense flow. The user confirms any save. Unsupported questions, including affordability forecasts and investment suggestions, receive clarification.

## Report export

Open a report, budget, or savings screen and choose **Export**. Preview the selected data, then save a PDF or CSV to an Android document provider or share it through the Android Sharesheet. Descriptions and notes are optional and excluded by default. Export pauses while amounts are hidden. Saved and shared copies can be read outside the app lock.

PDFs use localized labels, dates and LKR formatting. CSV uses UTF-8 with BOM, ISO dates and ungrouped decimal LKR amounts for spreadsheet import.

## Application security

Open **Profile → Privacy and security** to enable app lock, choose a timeout, review permissions, manage Penny or delete Spendly data. Spendly uses a Keystore-protected PIN verifier with retry delays and optional Android biometric unlock. Room and DataStore use app-private storage without additional app-level encryption. See [Security and recovery](SECURITY.md).

## Voice input

Use **Add Expense → Voice** to start, stop, or retry a recording. The microphone permission is requested when you choose to record. Spendly prefers on-device recognition when a compatible service and model are installed. The device's default speech provider may require internet access and process audio remotely, so Spendly asks for consent for each recording that uses that provider. Spendly does not save audio.

The interface supports English, Sinhala, and Tamil. Speech recognition depends on the device and its installed models. The Pixel 5 Android 16 test emulator reported installed English (en-US) and no installed or downloadable Sinhala or Tamil models. Live microphone capture, remote recognition, and physical-device language coverage remain unverified. Use text entry if recognition is unavailable. If a transcript spells out an amount, enter it with digits before continuing or use manual entry.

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
| Milestone 8.2 | Offline receipt scanning and OCR |
| Milestone 8.3 | Voice expense entry with editable transcription and explicit review |
| Milestone 8.4 | Optional local Penny financial assistant |
| Milestone 8.5 | App lock, biometrics, and privacy controls |
| Milestone 8.6 | Offline PDF and CSV report export and sharing |

See [Roadmap](ROADMAP.md) for milestone details and [Testing](TESTING.md) for verification and known gaps.

## Contributions and AI use

The repository is maintained under the `adipthaumadawa` GitHub account. Git history records commit attribution. The Android implementation follows the Spendly Figma prototype. Prototype and artwork credits depend on their original authorship and permissions.

OpenAI Codex assisted with implementation, tests, and documentation. The app uses local rules, bundled OCR, and Android speech recognition. It does not call a generative AI service.

Bundled font notices are in [app/src/main/assets/licenses](app/src/main/assets/licenses). The Figma-derived artwork has no documented redistribution license in this repository.

## Functional audit

[Milestone 9.1](FUNCTIONAL_AUDIT.md) documents requirement coverage, corrected defects and manual verification still needed. Garden scoring uses recorded overall budget limits from the upgrade date forward. Expense reminders wait for authentication and for active drafts to close.

## Visual verification

The [Milestone 9.2 visual audit](VISUAL_AUDIT.md) maps the final Figma screens to Android, shows comparisons captured from isolated emulator fixtures, and records remaining accessibility and device checks.

Milestone 9.3 verifies the English, Sinhala and Tamil resource sets and improves report date navigation, wide financial readouts and delete-dialog accessibility. The [testing notes](TESTING.md) describe emulator coverage and the physical-device checks still outstanding.

Milestone 9.4 reviews the authentication and privacy boundaries, strengthens export and receipt cleanup, and verifies the release component configuration. The [security audit](SECURITY_AUDIT.md) documents the protections and outstanding device checks.

Milestone 9.5 scopes budget-notification queries, moves ledger work off the UI thread, and reduces unnecessary security timer callbacks and PDF layout work. The [performance audit](PERFORMANCE_AUDIT.md) records the synthetic measurements and physical-device checks still outstanding.

## Continuous integration

GitHub Actions verifies debug and unsigned release builds, JVM tests and Android lint. Hosted CI for M9.7.3 passed debug/release, 66 JVM tests, and lint; the opt-in connected emulator job was skipped. The M9.7.1 full connected suite passed on the physical HONOR; the latest M9.7.3 full connected run is recorded below and was not clean. Manual hardware checks and human usability sessions remain outstanding. See [CI_CD.md](CI_CD.md), [PHYSICAL_DEVICE_TESTING.md](PHYSICAL_DEVICE_TESTING.md), and [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md).

### Physical-device verification status

On HONOR JDY-LX2 / Android 16, the 9.7.1 full connected suite passed **63/63 tests** with zero failures or skips (10m27s). Focused 9.7.2 connected classes subsequently passed: receipt UI **3/3**, reminder preferences **2/2**, and report export **5/5**. These are focused runs and do not replace a full post-change suite. Debug build, JVM and lint results for the OCR/reminder corrections are recorded in the device report; the latest focused export run passed on-device, with logcat unavailable for its five test cases.

Milestone 9.7.2 physical checks are recorded in [MANUAL_HARDWARE_TEST_REPORT.md](MANUAL_HARDWARE_TEST_REPORT.md). The M9.7.3 accessibility/usability review adds localized role/target regression checks and corrects missing button roles on manual receipt entry and voice text fallback. Local debug and unsigned release builds passed, 66 JVM tests passed, and lint reported 0 errors / 19 warnings. Hosted run 48999528907 also passed debug/release, 66 JVM tests, and lint (0 errors / 20 warnings). Six localized accessibility checks and three focused IME/review cases passed. After the earlier transient hierarchy-loss run, the full connected suite passed 69/69 with no failures or skips. The 13-test OnboardingTest class and the affected ReceiptUiTest case also passed in focused runs. Gradle could not retrieve per-test logcat, so the trigger of the earlier missing-hierarchy failures remains unconfirmed. Switch Access is unavailable on the connected phone; locked-notification tap and populated CSV contents remain unverified. Human usability sessions have not been run. See [ACCESSIBILITY_USABILITY_AUDIT.md](ACCESSIBILITY_USABILITY_AUDIT.md) and [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md).
