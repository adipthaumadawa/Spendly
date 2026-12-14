# Milestone 9.7.4 — Final regression report

Date: 2026-12-13. Device testing used the authorized HONOR JDY-LX2 running Android 16 / API 36. Instrumentation fixtures use synthetic records and in-memory Room databases. No actual ledger contents were inspected or changed.

## Summary

The final local debug and unsigned release builds passed, all **66 JVM tests** passed, Android lint reported **0 errors and 17 warnings**, and the final full physical connected run passed **70/70 tests, 0 failures, 0 skipped** in 8m26s Gradle time. The installed Spendly package remained present and `MainActivity` resolved and launched after instrumentation.

The first full connected run in this audit had 2 failures out of 69. Both failed tests passed individually. One transaction-flow test could reach its save action before its keyboard/review transition was settled. The visual amount-layout test navigated through several report destinations without waiting for each destination. The tests now dismiss the IME, assert the explicit Review state before saving, and wait for localized report destinations. Assertions and application security behavior were retained. A new populated-CSV file regression checks three synthetic rows and their exact amounts, optional note omission, and formula-neutralized notes. No production ledger, budget, savings, or report calculation changed.

The transient failures were test synchronization defects; they did not establish a production application defect. The earlier 12-test missing-Compose-hierarchy failure from Milestone 9.7.3 remains unreproduced with its exact trigger unknown.

## Findings and corrections

| Severity | Finding | Resolution / status |
|---|---|---|
| Low | `SpendlyShellTest.textSuggestionCanBeOverriddenAndSavedTransactionCanBeEditedAndDeleted` intermittently could not find Save Expense after text entry. | Dismiss IME, wait for Review, and assert the synthetic repository is still empty before explicit save. Individual rerun passed; final suite passed. No production defect established. |
| Low | `VisualVerificationTest.amountLayoutsEnglish` once lost its Compose hierarchy while moving through report routes. | Added state-based waits for Activity content, report folders, the period chooser, and the daily report. Individual rerun passed; final suite passed. No fixed sleeps or retry wrapper added. |
| Informational | The first physical populated CSV file reported by the owner was not retrievable for content inspection. | At that point no physical failure was claimed; the connected regression covered synthetic content. A separate owner-observed populated SAF export was subsequently opened in a spreadsheet on 2026-12-13; see the additional owner checks below. The earlier inaccessible file remains inconclusive. |
| Informational | In the initial manual run, the physical reminder disappeared before it could be tapped. | No failure was inferred from that run. A later 2026-12-13 owner-observed test tapped a scheduled reminder while locked with a synthetic draft; authentication appeared first, the draft survived unlock, and queued reminder navigation proceeded after draft dismissal. Reboot/time-zone behavior remains unverified. |
| Low | AndroidX canvas-extension lint suggestions in PDF drawing. | Replaced manual canvas save/restore and translate/clip pairs with scoped `withTranslation` and `withClip`; PDF visual and export tests pass. |

No Critical or High defect was found in the audited paths. The earlier physical populated-CSV observation, unsupported offline speech model, missing Switch Access service, and missing broad human usability observations are limitations, not reproduced product defects.

## Functional and financial consistency

| Area | Verification evidence | Result |
|---|---|---|
| Expense/income, edits, deletion, retry | JVM ledger arithmetic and connected ledger/Activity tests; synthetic records only | Passed; explicit review and duplicate protection retained |
| Reports and periods | Daily, Monday-start weekly, monthly, leap-year, yearly, category and boundary JVM cases | Passed; report/export totals compare against shared report calculations |
| Budgets, savings, Garden, Penny | Budget status, contributions/withdrawals, no double-counting, policy history and local assistant calculation tests | Passed; no calculation code changed |
| Database | Room migration tests cover supported v1→v3 and v2→v3 paths using isolated databases | Passed; schema remains v3 and no migration was introduced |
| CSV | New file-level connected test checks expense 125.25, income 300.00, a second expense 5.00, total expense 130.25, three records, optional notes and tab-prefixed formula neutralization | Passed; physical populated file still not independently opened |
| PDF | Connected tests cover pagination and Sinhala/Tamil font extraction/rendering; PDF canvas refactor preserves output behavior | Passed |
| OCR and natural-language input | Existing parser unit tests and connected review/confirmation tests; physical TEST MART / LKR 340 OCR retest is documented in the manual report | Passed in supported tested cases; explicit editable review remains required |
| Offline behavior | Earlier owner-observed synthetic entry, reporting, budgets, savings, and Penny checks with no active default network | Passed for those observed paths; voice provider support is device-dependent |

All monetary calculations remain integer minor-unit based. The added PDF change only scopes Canvas state restoration. No database schema, transaction, report calculation, security setting, or Figma asset changed.

## Security, privacy and accessibility

- Existing connected tests cover PIN/retry and biometric fallback state transitions, lock-gated reminder routing, hidden-amount/PIN-gated exports, and notification intent trust boundaries.
- Export tests verify BOM/UTF-8 CSV, formula neutralization, private cache paths, non-exported FileProvider boundaries, temporary read grants, no write grant, deferred SAF writes, cancellation and interruption cleanup.
- Manifest review confirms the app removes `INTERNET` and `ACCESS_NETWORK_STATE`, has no broad storage permission, disables Android backup, uses private receipt/report providers, and keeps the reminder receiver and alias non-exported. Camera capture is delegated to the system camera contract. Voice availability depends on Android's recognition provider; the connected HONOR lacked the required offline model for the tested language and Spendly offered manual text entry.
- English, Sinhala and Tamil Compose checks cover semantic labels, roles, target bounds, large in-app text, simulated system font scale, narrow layouts, report focus/navigation and chart descriptions. Earlier owner observations cover selected physical TalkBack routes only.
- Dependabot alerts are disabled for the private repository; the authenticated API returned 403. This audit does not claim a current vulnerability database scan or a clean vulnerability inventory. No dependency versions were changed.

The Room database is not application-level encrypted. App sandboxing, disabled backup and optional app lock reduce exposure but do not provide encryption at rest against a compromised/rooted device. See `SECURITY.md` and `SECURITY_AUDIT.md`.

## Performance observations

On HONOR JDY-LX2 / Android 16 API 36, the final post-test cold `am start -W` check reported **2,475 ms TotalTime**; an earlier sample in this audit was 2,413 ms. The subsequent already-running launch reported **19 ms WaitTime** but `LaunchState: UNKNOWN` and `TotalTime: 0`; this is not a valid warm first-frame measurement. A point-in-time snapshot reported **113,104 KiB PSS**, **192,336 KiB RSS**, and **606 KiB swap PSS**. A single immediate `top` sample reported 132% CPU after launch/test activity and is not representative of steady state. The phone was charging at 25% with battery temperature 41.0 °C. No battery-life or sustained thermal conclusion is drawn.

The 100-, 2,000-, and 12,000-row synthetic `PerformanceRegressionTest` passed, checking that scoped budget-warning queries match the full-history baseline. The test runner did not provide its diagnostic logcat, so per-size timing values could not be collected. No same-build before/after performance baseline exists. OCR/export duration under large workloads and long-term battery behavior remain unmeasured.

## Build, test and lint record

| Check | Result |
|---|---|
| `:app:assembleDebug` | Passed; APK 61,805,588 bytes |
| `:app:assembleRelease` | Passed unsigned; APK 55,718,809 bytes |
| `:app:testDebugUnitTest` | 66 passed, 0 failed, 0 errors, 0 skipped |
| `:app:lintDebug` | 0 errors, 17 warnings |
| `:app:connectedDebugAndroidTest` | 70 passed, 0 failed, 0 skipped on HONOR JDY-LX2 / Android 16 API 36 |
| Focused formerly failing `SpendlyShellTest` | 1/1 passed before synchronization correction; covered by final 70/70 after correction |
| Focused formerly failing `VisualVerificationTest` | 1/1 passed before destination-wait correction; covered by final 70/70 after correction |
| `PerformanceRegressionTest` | 1/1 passed after the full suite; synthetic workload assertions passed |

The standalone lint warnings are two Android platform-vs-AndroidX Exif suggestions, one target SDK suggestion, four plural-resource candidates, and dependency/plugin version-availability suggestions. The two `UseKtx` warnings were fixed. Target SDK 36 and current tested dependency versions were retained; dependency upgrades were not justified by this audit. No warning was suppressed. Hosted verification is recorded below and in `CI_CD.md`.

Hosted run [49071317973](https://github.com/adipthaumadawa/Spendly/actions/runs/49071317973) passed for commit `5b8016a7df107e2fc02b511ba217f03d365d038f`: wrapper validation, debug and unsigned release assembly, **66/66 JVM tests**, lint (**0 errors / 18 warnings**), and artifact uploads. The workflow took about 8m06s; the build job took 8m03s. The reports artifact was 66,081 bytes and its XML contains 66 JVM tests with zero failures/errors/skips; the debug APK artifact was 61,521,121 bytes. Hosted connected testing was skipped by the opt-in policy. Local offline lint reported 17 warnings; hosted metadata reported one additional version-availability warning. No warning suppression or dependency upgrade was made.

## Release readiness and remaining human checks

The project is **ready for continued internal QA, but not ready for a public stable 1.0 release**. Release assembly is unsigned; there is no production signing configuration, and no AAB was generated. Release minification is disabled. Public redistribution terms for the original Figma artwork are not established, repository Dependabot alerts are disabled, and store-facing privacy/legal/user-support materials require owner review. The local Room database is not encrypted.

Pending human/device checklist:

- Verify the reminder alarm after Spendly resumes with its restored 8:00 PM preference. The owner confirmed the setting screen shows enabled at 8:00 PM; before opening the app ADB still showed the next-day 12:47 alarm, and the phone disconnected before the post-open ADB check. Under Run in background Off (Auto-launch/Secondary launch On), ADB recorded a reminder posted by 12:54 for a 12:47 target, and the owner saw it in the shade around 12:57. This single inexact delivery is not a guarantee. Reboot and same-offset zone-change alarm persistence passed; different-offset/DST and OEM battery-policy behavior remain incomplete. The active alarm window is one hour.
- Test denial/retry inside the external camera provider and additional physical receipt ambiguity cases. Spendly delegates capture via Android `TakePicture` and declares no `CAMERA` permission, so app-level camera denial is not applicable.
- Test live speech only if a supported recognition model/provider is available and consent is appropriate. The owner previously saw an offline-model-unavailable message and successfully used manual text; live speech was not verified and no remote-recognition consent was granted. No offline Sinhala/Tamil capability is claimed.
- Perform full physical TalkBack traversal (representative export-dialog flow was owner-observed), Switch Access on a device where it is installed, keyboard/D-pad navigation, and broader screen-by-screen contrast/display checks. Largest system font scale was owner-checked on Home and daily Report without clipping; representative High contrast screens were also observed readable.
- Ask fluent Sinhala and Tamil speakers to review wording and screen-reader pronunciation; automated string parity does not establish translation quality.
- Run consent-based participant sessions with synthetic records and report observed results without inferring usability outcomes from developer testing.

## Additional owner-observed release checks — 2026-12-13

After this regression report, the owner completed a populated CSV export with a synthetic LKR 1.23 transaction and `=1+1` note. The CSV opened in a spreadsheet; the owner reported the formula-like note displayed literally. A second export with Include notes disabled retained the transaction row/value and omitted the note. The exact synthetic expense was deleted afterward. The exported file was not retrieved for independent byte-level inspection.

The owner also observed the export confirmation and Android Sharesheet for an empty report, then pressed Back without selecting a recipient; the flow returned to Spendly. On the HONOR, the owner set Android font size to its largest option and checked Home and the daily Report; labels and amounts remained readable without clipping/overlap. ADB confirmed the prior system font scale of 1.0 was restored. These are bounded owner observations, not a complete usability or accessibility certification.

The owner also completed a physical locked-reminder test with an active unsaved synthetic review draft: lock appeared before financial content, unlock restored the draft, and dismissing the draft allowed the queued reminder to navigate to Add Expense. This verifies that specific observed path; it does not cover reboot, timezone changes, or OEM battery restrictions.

The owner also used TalkBack for a representative Reports → Export → Share route. Confirmation text/actions were understandable, Cancel returned focus to a usable Spendly control, and ADB afterward showed TalkBack disabled. This does not establish full-app TalkBack or Switch Access coverage.

The owner compared the opposite Light/Dark theme on Home, Activity, and Reports, reported readable text and status cues in both, and restored the original theme. The owner also enabled Spendly High contrast, checked Home, Add Expense, and Reports for legibility and status cues, reported clear readable screens, and restored the prior preference. This is representative-screen observation rather than exhaustive contrast measurement.

The owner enabled Hide amounts and observed masked Home/report amounts plus the export hidden notice with no Save/Share controls. The prior preference was restored; no report was produced or shared. This is a physical check of the sensitive export gate, in addition to connected regression coverage.

The owner reviewed Sinhala and Tamil wording on Home, Add Expense, Reports, and Profile/Privacy and reported both natural and clear, then restored English. These are limited owner checks and do not replace professional translation or pronunciation review.

## Change list

- `app/src/main/java/com/spendly/app/data/export/ExportPdf.kt`
- `app/src/androidTest/java/com/spendly/app/SpendlyShellTest.kt`
- `app/src/androidTest/java/com/spendly/app/VisualVerificationTest.kt`
- `app/src/androidTest/java/com/spendly/app/ReportExportFilesTest.kt`
- This report, `RELEASE_READINESS.md`, and the cross-referenced project/audit documents listed in the milestone diff.
