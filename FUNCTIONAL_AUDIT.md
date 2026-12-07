# Spendly functional audit · Milestone 9.1

The audit starts at `c69e08ea7bdced7cf49bc0d49cf6e827176ae5eb`, the merge of Milestone 8.6. Functional references are [REQUIREMENTS.md](REQUIREMENTS.md), [ROADMAP.md](ROADMAP.md), and the Figma FINAL PROTOTYPE page (node `92:2219`, accessed through Figma MCP). The matrix combines source inspection with the named automated coverage. A connected suite result applies only to the exercised flows. See [TESTING.md](TESTING.md) for device checks.

## Requirements traceability matrix

| Milestone | Requirement and implementation | Evidence and limits |
| --- | --- | --- |
| M1 | Home, navigation shell and add-entry layouts, extended by later milestones | `SpendlyShellTest` exercises principal destinations and back paths. Simple Home now also reaches Voice. Prototype Help, Tutorial and Support require separate product decisions and coverage. |
| M2 | Launch, optional onboarding, language selection and local preferences | `OnboardingTest` exercises setup, skips, persistence and large-text Simple Home. Physical restart, all locale layouts and assistive navigation need manual verification. Prototype sign-in has no offline account flow. |
| M3 | Expense and income, edit/delete, idempotent save, balance, allowance and monetary validation | `LedgerDatabaseTest`, `LedgerCalculationTest` and `AllowanceAmountTest`. Allowance is a preference outside the ledger. Draft replay now compares persisted content. Backdating uses the recorded civil date. |
| M4 | Period reports, comparisons, category aggregation, transaction filtering and empty results | `FinancialReportsTest` and `SpendlyShellTest`. Export shares the reporting calculations and uses the selected reporting window. |
| M5 | Weekly and monthly limits, thresholds, savings contributions and withdrawals | `FinancialPlansTest` and `PlanningDatabaseTest`. Goal completion follows the saved balance and withdrawals can reopen goals. Savings transfers are separate from ledger expenses. Budget reports use current plans. |
| M6 | Reminders, notification preferences, text size, appearance and accessibility | `NotificationPolicyTest`, `NotificationPreferencesTest` and `OnboardingTest`. Android controls delivery timing. Physical reboot, permissions and assistive technology need manual checks. |
| M7 | Garden history, streaks, achievements, no-spend check-ins and companion | `TrackingProgressTest`, `PlanningDatabaseTest` and shell coverage. History starts at the first stored policy date. User corrections can recalculate affected dates against recorded limits. |
| M8.1 | English, Sinhala and Tamil text entry, ambiguous input, consent-based correction learning and review | `ExpenseTextTest`, `LedgerDatabaseTest` and shell coverage. Unrecognized amounts need manual clarification. |
| M8.2 | Camera and picker, OCR, ambiguous totals, edit and explicit save | `ReceiptInterpretationTest` and `ReceiptUiTest` use synthetic data. Bundled recognition covers Latin script. Sinhala and Tamil OCR need manual entry. Physical camera capture and picker providers need manual checks. |
| M8.3 | Voice permission, result interpretation, cancel/retry and review | `VoiceResultsTest`, `VoiceCapabilityTest` and `VoiceUiTest`. Installed service determines language support. Remote recognition needs consent. Physical language availability remains device-dependent. |
| M8.4 | Penny calculations, missing data, unsupported requests, draft confirmation and history controls | `PennyEngineTest`, `PennyConversationTest` and shell coverage. Local rules handle supported intents. No forecasting, investments or external assistant provider. |
| M8.5 | PIN, retry delays, biometric fallback, app lock, reminder routing and privacy | `PinSecurityTest` and `AppSecurityTest`. Room is protected by Android app storage, without application-level database encryption. Check hardware biometric enrollment and PIN recovery guidance manually. |
| M8.6 | PDF/CSV totals, custom dates, escaping, redaction, pagination and sharing | `ReportExportTest` and `ReportExportFilesTest`. Android renders Sinhala and Tamil PDF labels. Inspect real viewer and spreadsheet interoperability manually. |
| Stability | Saved data, schema upgrades, navigation, appearance and entry error surfaces | `PlanningDatabaseTest` exercises both v1 and v2 upgrades to v3. Configuration recreation, operating-system process death and external activity recovery require device checks. |

## Defects and corrections

| Severity | Reproduction | Result |
| --- | --- | --- |
| High | Record expenses under an overall budget and then edit or delete the budget. Previously the Garden recalculated earlier days against the new policy. | Room v3 snapshots overall weekly and monthly limits from the upgrade date forward. Past policy is selected by the tracked civil date. Dates before the first snapshot are unscored and labelled as unavailable. |
| High | Replay a create request with an existing draft ID and changed transaction details. Previously the repository returned success for the different stored row. | Exact replay remains idempotent. Different normalized data yields a conflict and leaves the stored transaction unchanged. |
| Medium | Enable Simple mode and open Home. The prototype's Speak action was absent. | Home now opens the existing Voice route through the Speak shortcut. Connected large-text regression coverage exercises the route and return path. |
| Low | Run debug lint on the pre-audit code paths for localized headings, the export chooser and PDF layout. | Compose now observes locale-aware configuration and resources. The PDF builder uses its default simple breaking strategy. Language autonyms, their English helper labels, the app name and the empty amount marker are shared across locales. |
| Medium | Leave an expense draft open and tap a delivered reminder. The app previously consumed the request while the draft was active. | Fixed. A trusted reminder waits for the app to unlock and the draft or its result to close, then opens Add Expense once. The connected regression checks the unchanged draft and authentication gate. |
| Low | Compare the prototype account and support entry points against the local app. | Open scope differences. Offline use is supported without sign-in. No prototype-only account or support workflow was added. |

No Critical defect was identified in the inspected paths. Garden snapshots retain the last overall policy saved on each date. A same-day edit can therefore change that day's result. Multiple limits recorded before this upgrade cannot be recovered. The earlier transactions still contribute to period spending where the applicable limit is known.

## Verification

See the Milestone 9.1 entry in [TESTING.md](TESTING.md) for commands, results and lint findings. The audit adds coverage for the Garden cutover and removal/reinstatement of limits, v2 migration with preserved ledger and planning data, conflicting draft replay the large-text Voice shortcut, and a reminder delivered while a draft is active behind the PIN gate.

## Manual checks still required

- On a physical device, run English, Sinhala and Tamil setup from fresh data. Reopen after force-stop, rotate in an unsaved draft, and navigate onboarding, Home, Activity, Goals and Profile with TalkBack and increased text size.
- Exercise permissions, cancellation, offline speech-service availability, camera rotation and picker recovery. Use synthetic receipts and expense phrases.
- Observe one daily reminder across reboot and zone change. Tap with the app locked, then repeat with an active draft to verify the draft survives and Add Expense opens after it closes.
- Enroll and remove device biometrics, cancel the prompt, verify PIN fallback and retry delays, and exercise explicit data deletion on an isolated synthetic installation.
- Inspect long Sinhala and Tamil PDFs in an external viewer. Open CSV with formula-like descriptions, multiline notes and redaction enabled in an external spreadsheet. Use only synthetic data. Repeat the save and share flows with the app locking during the destination picker.

## Android lint review

| Severity | Original findings | Disposition |
| --- | --- | --- |
| Medium | 1 language split warning | App bundles now include all three interface languages so runtime language selection stays available offline. Release distribution through Google Play still needs manual verification. |
| Medium | 2 mutable collection state warnings | Onboarding category selections use read-only list state and an explicit saveable representation. |
| Low | 6 plural candidates | Converted savings duration and PIN retry countdown to localized quantity resources. The four remaining reports concern a date comparison, a count paired with invariant status labels, and two Garden strings that already select singular and plural explicitly. |
| Low | 16 unused resources, 3 Compose naming warnings, 1 redundant manifest label, 1 empty superclass call | Removed obsolete strings and colors across locales, used Compose naming conventions, and removed the redundant label and empty call. |
| Advisory | 2 platform EXIF warnings, 2 Canvas KTX suggestions, 1 target API advisory, 9 version advisories | Kept the current OCR metadata reader, drawing code, toolchain and pinned dependency versions. These findings do not establish a functional or security regression. Review the target and dependencies as part of release qualification. |

## Checkpoint financial review

Ledger saves validate the local date and normalize the amount to integer LKR minor units before entering the Room transaction. The retry path compares normalized persisted fields and exits before any write for a conflicting draft. Report and export regression cases exercise inclusive date boundaries, exact totals beyond a single Long, and separate savings allocations. Garden uses the policy effective on each assessed civil date and accumulates actual expense totals from the start of each applicable period. An unknown policy affects scoring eligibility, while real expenses from those dates still contribute to period spending.
