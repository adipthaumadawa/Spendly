# Milestone 9.7.3 — Accessibility and usability audit

## Scope and evidence rules

This is a source, Compose-semantics, automated-test, and documented physical-device review. It is not a formal WCAG, MASVS, or usability certification. Synthetic Room records are used by automated UI fixtures. Existing phone ledger data was not read or changed. Figma was inspected read-only; the original file and artwork were not edited.

Design scope follows the `FINAL PROTOTYPE` and the 96-state inventory in [FIGMA_REFERENCE.md](FIGMA_REFERENCE.md). Representative frames reviewed include Home `92:2220`, Simple Home `92:2340`, expense methods `92:2398`, keypad `92:2449`, text `92:2509`, voice `92:2534`, receipt `92:2561`, review `92:2621`, activity `92:5039`, report `92:5318`, Profile `92:6646`, Privacy `92:6744`, and notification settings `92:6853`. Approved product requirements and the documented HCI research references are in [REQUIREMENTS.md](REQUIREMENTS.md) and [FIGMA_REFERENCE.md](FIGMA_REFERENCE.md); the source research report itself is not checked into this project, so this audit does not infer findings that are not present in those approved documents.

## Accessibility review

| Area | Inspection and current evidence | Result / remaining work |
|---|---|---|
| Semantics and names | Compose source uses headings, button/tab/radio roles, localized content descriptions, selected state, polite live regions for asynchronous status/errors, and chart descriptions. M9.3 narrow-layout tests check Home navigation and Add names, and report date action semantics. | Automated semantic contract is covered on representative routes. Spoken output and traversal over every route still require a screen-reader user/device check. |
| TalkBack | On 2026-12-12 the owner reported clear Home traversal and understandable Add Expense fields/buttons; on Reports they reported a meaningful chart/empty-state announcement. The owner disabled TalkBack afterward. | Those three routes are owner observations, not synthesized speech capture or independent audit. Other routes, modal focus entry/return, and spoken state changes remain to be checked. |
| Switch Access | ADB inventory on HONOR JDY-LX2 did not find a Switch Access service/package. Clickable Compose controls expose actions; static source cannot establish actual scan grouping. | Not available/verified on the connected device. Test with Switch Access on a supported device. |
| Touch targets | Existing connected tests assert Home navigation and center Add minimum 48 dp, report date 48 dp, and relevant entry actions. Entry method cards are at least 88 dp; receipt camera is 64 dp, voice microphone 96 dp, and primary/outlined actions use at least 48–52 dp in inspected flows. New locale tests assert camera, manual fallback, microphone, and text fallback semantics and bounds. | Automated checks cover representative high-use controls. A full application-wide bounds inventory and physical switch scanning remain open. |
| Text scaling and reflow | Existing synthetic UI tests cover three locales, Large in-app text, huge grouped LKR amounts, 320 dp width, simulated 1.15 system multiplier, date/report reflow, and no visual overflow for tested text layouts. A separate onboarding test models 1.7 font scale. HONOR physical system font scale was 1.0 during M9.7.2 observations. | Automated fixture coverage passes when final results are recorded below. Physical font-scale changes and OEM layouts remain outstanding. |
| Keyboard and focus | Existing connected tests submit ambiguous natural-language text with IME Done, verify polite clarification, verify keyboard dismissal, and use Tab/Enter on localized report date controls. Compose focus traversal in entry controls remains platform dependent. | Test hardware keyboard/D-pad traversal and Escape/back behavior on a physical device; current device observation not recorded. |
| Contrast, color, motion | Existing design audit records calculated contrast for selected tokens, uses textual budget states, and checks Reduce Motion loading/error presentation. | This is not a whole-screen contrast scan; disabled controls, chart series, illustrations, color filters, and device display conditions need manual review. |
| Dialogs and charts | Existing tests assert localized delete-dialog pane title and scrollability and locate the report chart via its content description. Prior owner TalkBack observation found chart/empty-state meaning understandable. | Verify actual accessibility focus placement/return on physical TalkBack for delete, PIN, export, and confirmation dialogs. |
| Locale support | Resource completeness checks and existing Compose tests cover English, Sinhala, and Tamil Home, Activity, Detail, report, goals, Profile, large amount layouts and empty/error states. New tests cover localized receipt/voice actions. | Coverage is broad but not every dialog, system picker, OCR result, and long user-provided string. Language correctness should be checked by fluent speakers. |

### Semantic inspection details

- Bottom navigation uses tab semantics and selected state; Add is a separately named central action.
- Receipt camera and voice microphone controls include localized names; the receipt preview has an accessible description; OCR processing and errors use polite live regions.
- Voice listening/processing/transcription states are textually announced; a manual text route remains visible. Service language/model support is device-dependent and must not be implied from locale availability in the UI.
- Report charts expose a textual summary, and financial status is not conveyed by color alone.
- Loading, error, empty, and confirmation content is represented as text. Reduce Motion removes the progress indicator animation while preserving a textual loading status.
- Android Sharesheet and document picker semantics belong to the system and differ by provider/OEM; their actual focus order requires device testing.

## Nielsen heuristic inspection

This is an inspection-based evaluation, not observed participant outcomes.

| Heuristic | Finding | Priority / action |
|---|---|---|
| 1. Visibility of system status | Loading, OCR, voice, save/export, budget state and inline errors have visible text/status surfaces; voice has listening/processing labels and reminder delivery is scheduled in Android. | Satisfactory in inspected paths; verify announcements and notification delivery on device. |
| 2. Match to real world | Uses LKR, local dates, expense/income categories and localized English/Sinhala/Tamil. | Satisfactory by requirements/source review; obtain fluent-speaker terminology review. |
| 3. User control and freedom | Back/cancel/retake/manual routes and explicit review exist; exports cancel through SAF; transactions have explicit delete confirmation. | Satisfactory in inspected flows; modal focus return and scanner cancellation are device-dependent. |
| 4. Consistency and standards | Shared Compose buttons, cards, typography, navigation, dialogs and Figma-mapped components are reused. Android permission, picker and Sharesheet surfaces follow the OS. | Satisfactory with documented production adaptations. Continue locale/OEM layout checks. |
| 5. Error prevention | Amount validation, date bounds, ambiguous parsing, duplicate-submit guards, explicit transaction confirmation, export auth, and no guessed OCR total. | Satisfactory in source and test coverage; no errors should silently result in persisted finance data. |
| 6. Recognition rather than recall | Add methods, localized labels, suggestions and Penny sample questions are visible; budgets/goals have direct navigation. | Partial: prototype-only Help/Tutorial/Support routes are not represented as working destinations; keep limitations explicit rather than fabricate features. |
| 7. Flexibility and efficiency | Keypad, text, receipt, voice, quick add, Simple mode, keyboard submission, filters and report periods support different paths. | Satisfactory with platform speech/model and keyboard limits. |
| 8. Aesthetic and minimalist design | Figma-derived hierarchy prioritizes recorded balance, recent activity, budget and direct actions; security avoids exposing values when hidden/locked. | Satisfactory in reference review. Avoid adding prototype demo amounts or decorative data. |
| 9. Help users recognize, diagnose and recover | Localized validation, explicit ambiguity, retry/manual entry, PIN fallback and error states support recovery. | Partial: first-line errors and remediation exist; full Help/Tutorial/Support prototype destinations are not implemented. |
| 10. Help and documentation | In-app guidance exists for parsing, export, privacy, permissions and entry. Project docs provide support and manual test procedures. | Partial: prototype Help/Tutorial/Support screens remain unavailable. Document this as intentional scope, not a completed screen. |

No participant sessions, completion rates, task times, satisfaction scores, or SUS scores were created by this audit.

## Export and locked-reminder review

Source and test review confirms CSV is UTF-8 with BOM, escapes values and neutralizes spreadsheet formulas; report generation uses actual export/report domain functions and integer minor units. `exportShareIntent` exposes a private FileProvider content URI with the format MIME type, ClipData, and temporary read-only grant. The UI has an explicit continue-to-sharing confirmation and rechecks authorization before generation and while copying to SAF. Hidden amounts or a locked session block export. Existing `ReportExportFilesTest` tests content, formula protection, provider boundaries, permissions, cache pruning, cancellation and interrupted copy. The physical owner reported opening a synthetic PDF in WPS and an empty CSV as a table. A populated physical CSV result was inconclusive (listed file could not be retrieved; expected marker was absent from a read-only app-ledger probe). Sharesheet recipient behavior and external sending remain untested; no external recipient should be used during testing.

Reminder navigation review found existing coverage in `OnboardingTest.pendingReminderCannotOpenExpenseEntryUntilPinUnlocks` and `reminderWaitsForUnlockAndKeepsTheActiveDraftUntilDismissed`. Together these assert a pending request remains behind PIN authentication and does not consume/replace an active expense draft. `MainActivity` validates the trusted reminder entry action; routing is deferred until the security gate allows navigation. Physical tap while locked was blocked in M9.7.2 because the notification disappeared before it could be tapped. It remains a device-level limitation rather than a claimed pass.

## Defect register

| ID | Severity | Finding | Correction / status |
|---|---|---|---|
| A11Y-01 | Medium | Receipt camera and voice/manual fallback controls did not have focused locale-by-locale connected assertions for accessible names, action roles and minimum bounds. | Added connected regression coverage for English, Sinhala and Tamil. Outcome recorded after targeted run below. |
| A11Y-02 | Medium | Physical Switch Access and full route TalkBack traversal cannot be verified because Switch Access is not installed and only selected TalkBack observations exist. | No application defect established. Add to human-device checklist; do not claim verified. |
| A11Y-03 | Low | Several prototype-only Help, Tutorial and Support destinations are documented but are not active product routes. | Intentional production scope; docs distinguish prototype nodes from supported behavior. |
| UX-01 | Medium | Physical notification tap while app is locked could not be observed because the daily reminder disappeared before interaction. | Existing authenticated-routing regression passes; physical test remains blocked. |
| UX-02 | Medium | Populated physical CSV save/open/share content could not be independently verified. | Existing synthetic connected export tests pass; physical content remains inconclusive. |
| TEST-01 | Low | Three entry-flow tests attempted to continue while the Android IME was still open; on the physical device the off-screen button action could be consumed or the hidden button remained outside the viewport. | Test helpers now dismiss the IME before clicking Continue. The affected category-learning, receipt amount-edit, and natural-language clarification tests passed in focused runs; assertions and expected financial values are unchanged. |
| TEST-02 | Medium | An initial full HONOR connected run reported `No compose hierarchies found in the app` in 12 tests (11 `OnboardingTest` methods and one `ReceiptUiTest` method). Gradle retrieved 0/69 logcat artifacts, so the activity/test lifecycle trigger could not be determined. A subsequent focused class/test pass and full 69/69 run did not reproduce the failures. | The 13-test onboarding class passed 13/13, the affected receipt case passed 1/1, and the subsequent full suite passed 69/69. Test-side IME dismissals remain in three entry helpers. No blanket retry, sleep, timeout increase, or assertion removal was added. Treat the initial hierarchy loss as transient and unreproduced; its exact cause remains unknown. |

No production defect was inferred solely from unavailable hardware or missing human observations. No financial calculations, database schema, original Figma file or app data were changed for this audit.

## Verification record

On HONOR JDY-LX2 / Android 16 API 36, the six focused localized receipt/voice semantic checks passed **6/6**. They assert action names, button roles and minimum 48 dp bounds in English, Sinhala and Tamil. The audit detected and fixed missing button roles on receipt manual-entry and voice text-fallback actions. Three focused connected cases also passed after keyboard-dismissal corrections: category learning **1/1**, receipt edit/review **1/1**, and natural-text clarification/confirmation **1/1**. Debug and unsigned release builds succeeded; JVM tests passed **66/66**; Android lint passed with **0 errors / 19 warnings**. An earlier complete physical run executed **69 tests, 57 passed, 12 failed, 0 skipped**. Every failure reported no Compose hierarchy during a UI wait: 11 `OnboardingTest` methods and `ReceiptUiTest.cancelledSourcesAndAccessDenialLeaveAnEmptyDraftAndNoTempFiles`; Gradle retrieved logcat for **0/69**. The onboarding class then passed 13/13, the receipt case passed 1/1, and a subsequent complete physical run passed **69/69, 0 failed, 0 skipped** in 9m21s. The initial lifecycle trigger remains unconfirmed but was not reproducible.

The final local lint result has 19 warnings: 2 `ExifInterface`, 1 `OldTargetApi`, 4 `PluralsCandidate`, 2 `UseKtx`, 1 `NewerVersionAvailable`, 1 `AndroidGradlePluginVersion`, and 8 `GradleDependency`. Compared with the prior 10-warning local report, the increase is the AGP/dependency availability checks that appeared with refreshed version metadata; no dependency or Gradle configuration changed in this audit. The hosted report contains one additional wrapper-version availability warning (20 total). No warnings were suppressed.

Android TalkBack was off and system font scale 1.0 at audit inspection. Connected UI fixtures use isolated in-memory Room data; generated screenshots/build reports are not committed.

## Human-only checklist

- [ ] TalkBack: traverse onboarding, Home, Simple Home, Activity, search, transaction detail/delete, keypad, text review, receipt OCR, voice states, reports/charts, export, budget, savings, garden, achievements, Penny, notifications, Profile, privacy, PIN setup/unlock, and every dialog. Check focus entry/return and announcements after state changes.
- [ ] Switch Access: scan/activate controls, verify grouping and no unreachable actions on a device with service installed.
- [ ] Physical keyboard/D-pad: Tab/Shift+Tab, arrows, Enter/Space, Escape/Back, text editing and focus after dialogs/keyboard dismissal.
- [ ] Android font scale: default, 1.3, 1.5 and largest available setting; inspect translated screens and 320 dp/narrow devices, no clipping/overlap or lost actions.
- [ ] Fluent Sinhala and Tamil review for labels, validation, OCR/voice fallback, reminders, dialog wrapping, date/currency reading and screen-reader pronunciation.
- [ ] Check display high contrast, color correction/grayscale and system dark/high-contrast preferences; verify state is never color-only.
- [ ] Open generated synthetic PDF/CSV with system document viewer, WPS or another local viewer; inspect populated records, localized text and amounts. Test Sharesheet with a local receiver only, verify cancellation, and do not transmit externally.
- [ ] With a disposable synthetic profile, enable PIN, queue reminder, lock app, tap notification and confirm lock appears before Add Expense; repeat with an active unsaved draft.
- [ ] Moderated participant usability sessions only after consent/materials are reviewed; record anonymized facts and no real financial data. Use `USABILITY_TEST_PLAN.md`.

Hosted PR #13 CI run 48999528907 passed debug and unsigned release builds, **66/66 JVM tests**, and lint (**0 errors / 20 warnings**); the connected emulator job was skipped by policy. The debug APK artifact was 61,521,121 bytes and build/test/lint reports were 68,258 bytes; both used five-day retention. The documentation follow-up commit was also verified by run 49001455793. Hosted lint adds one Gradle-wrapper version-availability warning relative to local lint (**19**). No warnings were suppressed. The later local physical rerun passed 69/69 as recorded above.

### Final regression follow-up — 2026-12-13

The Milestone 9.7.4 full physical suite passed **70/70**. The one additional test exercises generated populated CSV, so the accessibility-specific cases and their assertions remain unchanged. The earlier intermittent `VisualVerificationTest.amountLayoutsEnglish` no-hierarchy failure passed individually; its route now waits for each report destination before the next action. The physical TalkBack observations and absent Switch Access service status have not changed: full route traversal, system font scale changes, Switch Access, and participant usability remain pending. See `FINAL_REGRESSION_REPORT.md` for the current suite result and remaining checklist.
