# Spendly

Spendly is an offline-first Android expense tracker for Sri Lankan young adults. It helps users record income and expenses in Sri Lankan rupees, understand spending patterns, and plan budgets and savings. The app supports English, Sinhala, and Tamil.

> **Release status:** `v0.9.7.4 Beta` is the prepared target, not a published or downloadable build. This existing GitHub repository remains private. Team approval covers the original Spendly designs, branding, and approved screenshots; the signed APK and public repository have not been released. See [Release readiness](RELEASE_READINESS.md) and [owner actions](OWNER_RELEASE_CHECKLIST.md).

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

## Screenshots

These captures come from isolated Compose screenshot fixtures using synthetic financial records and test-only in-memory storage; they contain no user ledger data. The owner reports team approval for publishing these app screenshots and original Spendly artwork. They contain no participant research materials.

| Screen | Preview |
| --- | --- |
| Home with a large synthetic LKR balance | ![Home balance screenshot using an isolated synthetic fixture](docs/visual-audit/final-home-balance.png) |
| Daily reports | ![Daily report screenshots using synthetic data](docs/visual-audit/final-daily-reports.png) |
| Populated screens in English, Sinhala, and Tamil | ![Populated locale screenshots using synthetic data](docs/visual-audit/populated-locales.png) |

## Technology and architecture

Spendly is a single-module Kotlin Android app built with Jetpack Compose and Material 3. Compose screens receive state from ViewModels. Repositories connect the UI to Room for the ledger and financial plans, and Preferences DataStore stores user settings. Domain code handles financial calculations, reports, and parsing. Monetary amounts use integer LKR minor units. Google ML Kit provides bundled on-device receipt OCR.

See [Architecture](ARCHITECTURE.md) for data flow, schema, and offline behavior.

## Download and install

There is currently no public release download. Do not install an unsigned release artifact or a debug APK as a public beta. Once a signed beta is approved, this section will link to its GitHub Release and document the package version, supported Android range, SHA-256 checksum, and Android's install flow. See [Installation](INSTALLATION.md) for the prepared draft.

## Build and run (developers)

1. Clone this private repository using an account with access. Public source access is not enabled.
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

The repository and its existing commit history are maintained under the `adipthaumadawa` GitHub account. [Contributor acknowledgements](CONTRIBUTORS.md) credit Spendly Group 07 for the original HCI concept, research, and Figma prototype without inventing individual names. Existing Git author records are preserved.

Contribution and issue-reporting steps are in [CONTRIBUTING.md](CONTRIBUTING.md) and [SUPPORT.md](SUPPORT.md). The repository is currently private. Contact [spendly85@gmail.com](mailto:spendly85@gmail.com) for privacy and security questions; support and general issue reporting will use GitHub Issues after publication. Existing Git author records are preserved; their public-email exposure decision remains pending. All relevant Spendly Group 07 members confirmed shared publisher responsibility. The group is not a registered company or separate legal entity. The repository owner coordinates privacy requests and data-protection responsibilities on the team's behalf. See [the release checklist](OWNER_RELEASE_CHECKLIST.md) for the remaining legal-identity disclosure review.

OpenAI Codex assisted with implementation, tests, and documentation under the project owner's direction. It is disclosed as an AI development tool, not as a human contributor or rights holder. The app uses local rules, bundled OCR, and Android speech recognition; it does not call a generative AI service.

## Privacy and licensing

The root [MIT license](LICENSE) applies only to the eligible source paths in [SOURCE_LICENSE_SCOPE.md](SOURCE_LICENSE_SCOPE.md), as approved by the project owner. It does not license design assets, screenshots, fonts, or dependencies. Team-owned Spendly artwork and the approved app screenshots have separate owner-approved public redistribution; participant information and confidential research are excluded. Third-party notices are in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), the [runtime metadata inventory](DEPENDENCY_LICENSE_INVENTORY.csv), and the app's [bundled font notices](app/src/main/assets/licenses/). The [Privacy Policy](PRIVACY_POLICY_DRAFT.md) remains a draft pending confirmation of the legal publisher/data controller and final owner review; its effective date must be the actual publication date. The repository is not yet public; see [release readiness](RELEASE_READINESS.md) and [the owner checklist](OWNER_RELEASE_CHECKLIST.md).

## Functional audit

[Milestone 9.1](FUNCTIONAL_AUDIT.md) documents requirement coverage, corrected defects and manual verification still needed. Garden scoring uses recorded overall budget limits from the upgrade date forward. Expense reminders wait for authentication and for active drafts to close.

## Visual verification

The [Milestone 9.2 visual audit](VISUAL_AUDIT.md) maps the final Figma screens to Android, shows comparisons captured from isolated emulator fixtures, and records remaining accessibility and device checks.

Milestone 9.3 verifies the English, Sinhala and Tamil resource sets and improves report date navigation, wide financial readouts and delete-dialog accessibility. The [testing notes](TESTING.md) describe emulator coverage and the physical-device checks still outstanding.

Milestone 9.4 reviews the authentication and privacy boundaries, strengthens export and receipt cleanup, and verifies the release component configuration. The [security audit](SECURITY_AUDIT.md) documents the protections and outstanding device checks.

Milestone 9.5 scopes budget-notification queries, moves ledger work off the UI thread, and reduces unnecessary security timer callbacks and PDF layout work. The [performance audit](PERFORMANCE_AUDIT.md) records the synthetic measurements and physical-device checks still outstanding.

## Continuous integration

GitHub Actions verifies debug and unsigned release builds, JVM tests and Android lint. Hosted run 49071317973 for Milestone 9.7.4 passed build, 66 JVM tests and lint (0 errors / 18 warnings); hosted connected testing was skipped by the opt-in policy. The local full connected suite passed 70/70 on the physical HONOR. Manual device and human usability checks remain outstanding. See [CI_CD.md](CI_CD.md), [PHYSICAL_DEVICE_TESTING.md](PHYSICAL_DEVICE_TESTING.md), and [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md).

### Physical-device verification status

On HONOR JDY-LX2 / Android 16, Milestone 9.7.4's complete connected suite passed **70/70 tests** with zero failures or skips (8m26s). This is a physical-device instrumentation result, not a hosted emulator run. The JVM suite passed **66/66**, debug and unsigned release builds passed, and local lint reported **0 errors / 17 warnings**. See [FINAL_REGRESSION_REPORT.md](FINAL_REGRESSION_REPORT.md) for exact conditions and [RELEASE_READINESS.md](RELEASE_READINESS.md) for release blockers.

Milestone 9.7.2 physical checks are recorded in [MANUAL_HARDWARE_TEST_REPORT.md](MANUAL_HARDWARE_TEST_REPORT.md). Milestone 9.7.3 added localized accessibility semantics and recorded the earlier missing-hierarchy failures and their unreproduced trigger. Milestone 9.7.4's complete HONOR run passed 70/70. On 2026-12-13, owner-observed physical checks verified a populated synthetic CSV and literal formula-like note, note exclusion, Sharesheet cancellation, a locked reminder tap preserving an active draft, reminder alarm restoration after reboot and a same-offset timezone change, largest Android text on Home/Report, representative TalkBack dialog focus, Light/Dark and High contrast, hidden-amount export blocking, and Sinhala/Tamil wording on representative screens. Full-app TalkBack, Switch Access (not installed on the HONOR), physical keyboard/D-pad, different-offset/DST and OEM battery effects, live speech support, professional translation/pronunciation review and participant usability remain outstanding. See [ACCESSIBILITY_USABILITY_AUDIT.md](ACCESSIBILITY_USABILITY_AUDIT.md), [FINAL_REGRESSION_REPORT.md](FINAL_REGRESSION_REPORT.md), [RELEASE_READINESS.md](RELEASE_READINESS.md), and [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md).
