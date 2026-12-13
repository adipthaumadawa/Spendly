# Testing and acceptance

Baseline local build succeeded after compile SDK 37 fix. NDK/source.properties and debug-symbol packaging warnings were non-blocking. Record whether warnings change; don't modify SDK installations unnecessarily.

After each milestone run `./gradlew :app:assembleDebug --console=plain`; run `./gradlew :app:testDebugUnitTest --console=plain` when unit tests exist. Run instrumented tests only when emulator/device is available; report failures or skipped checks transparently.

Core tests: reject zero, negative, malformed or overflow amounts; review and confirm once; back/cancel does not save; valid income and expense recalculate correct balance; edit/delete recalculate history and reports; persist through restart; exact minor-unit arithmetic; date ranges, backdated entries and month boundaries; empty/error states; local suggestion override; category totals match ledger. Verify budget near-limit and over-limit warnings don't prevent a save; goal contributions don't double count. Test reminders opt-in/permission denied/deep link; offline behavior.

Manual visual checks: compare emulator screenshots with local references, navigation on small and large devices, font scale, keyboard/insets, large text wrapping, TalkBack and color contrast. Test English, Sinhala, and Tamil. Use the actual logo asset when provided. Test rotation and process recreation where appropriate.

Research context: four human participants, recalled qualitative feedback and photo evidence; no retained task times/satisfaction scores and no post-iteration human retest. The prior design feedback was feature discovery, expense entry clarity, readability. New real-app evaluation should use consent, task script, observed outcomes and post-iteration testing. Five-second quick-entry target is aspirational, not an established result. Never fabricate outcomes.

## Milestone 3 automated coverage

The ledger JVM tests cover both transaction types, category override, exact minor-unit totals including a sum above `Long.MAX_VALUE`, and weekly, monthly and custom boundaries. Room device tests cover concurrent retries, category references, stale edits and deletes, and reopening the database. Connected Compose tests exercise review before save, quick-add discard, income posting, local suggestions and override, edit and deletion, plus the onboarding and shell regressions.

## Milestone 4 reporting coverage

JVM reporting tests verify daily, Monday-start weekly, monthly, leap-year and yearly boundaries, elapsed-day comparisons, missing previous data versus zero previous spending, category aggregation, exact large totals, denominator and average behavior, daily trend buckets, and combined Activity filters. The connected test cases exercise an empty report, live Room inserts, edits and deletes, the chart/table and category routes, access to contributing records and return from Detail, and Activity search with type and date filters. Existing ledger and onboarding regression tests remain in the suite.

## Milestone 5 planning coverage

JVM cases cover current weekly and monthly windows, category scope, excluded income and future expenses, exact thresholds and excess amounts, totals beyond the single-record range, and allocation accounting. Room instrumented cases open a populated version 1 fixture through the production migration, verify retained ledger fields and new table writes after reopening, and exercise concurrent contributions, duplicate retry, overdraft prevention, withdrawals and goal deletion.

Connected Compose cases cover creating a weekly budget through Goals, confirming an expense over that limit, seeing the Home alert, opening and deleting the budget from Reports, and taking a goal from active to completed and back through savings movements. Prior shell, onboarding, ledger and reporting regressions remain in the connected suite.

Run `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest --console=plain --offline` with an Android device or emulator available. For manual verification, compare the English, Sinhala and Tamil screens with the final prototype and check the editors, warnings and progress labels at large font sizes and with TalkBack.

After the interrupted Milestone 5 session, the working tree was checked against checkpoint `302d853`. The version 1 schema matches the checkpoint. Version 2 retains the existing ledger table, category table, indexes and foreign key, and adds the three planning tables. Connected verification uses a read-only Pixel 5 AVD selected with `ANDROID_SERIAL=emulator-5554`.

The final recovery run passed debug assembly, all 19 JVM tests, and all 16 connected tests on Android 16. The first recovery run passed the migration and accounting tests and exposed two test actions that tried to scroll the fixed Goals tab. The successful rerun taps that tab directly.

## Milestone 6 reminder and accessibility coverage

The JVM cases cover local calendar scheduling, minute precision, moving time zones, daylight-saving gaps and overlaps, and denial by the app, Android or the notification channel. Connected cases cover notification channel creation, Android permission gating, localized posted notification content, reuse and cancellation of the daily alarm identity, DataStore persistence and notice deduplication. Compose exercises the reminder entry request and navigation at enlarged system and app text sizes with appearance and privacy switches enabled. The previous ledger, migration, budgeting, savings and onboarding tests remain in the suite.

Manual checks still include actual alarm delivery across device reboot, time-zone changes and battery restrictions, OS notification shade interaction, and TalkBack and appearance comparison across devices and languages.

The final offline run passed debug assembly, all 22 JVM tests and all 20 connected Android tests on the read-only Pixel 5 Android 16 AVD. The connected large-text case combines a simulated 170% system scale with the Large app preference and checks English, Tamil and Sinhala appearance controls.

## Milestone 7 Garden and tracking coverage

JVM cases cover unique expense dates, leap-day and year transitions, local-zone cutoffs, missed days, edited and deleted entries, non-expense records, weekly and monthly budget limits, Garden thresholds and unique badge qualification. Connected Compose cases exercise the Streaks route, live recomputation after Room edits and deletes, a no-spend check-in, and recalculated Garden progress after reopening the preference store. Previous milestone suites run as regressions.

Manual comparisons of the rendered artwork and TalkBack traversal across devices remain open.

The final offline run passed debug assembly, all 27 JVM tests and all 22 connected Android tests on the read-only Pixel 5 Android 16 AVD. The connected coverage also verifies Penny’s budget response against saved budget data. All six exported Garden and streak bitmaps were checked for dimensions and non-empty artwork.

## Milestone 8.1 text expense entry coverage

JVM coverage includes all three scripts, Tamil digits, the final prototype’s mixed-language examples, exact decimal and grouped amounts, missing and ambiguous input, unsupported currencies and overflow. Category cases cover rule conflicts, token boundaries and override by an approved available preference. Connected tests exercise clarification, the manual fallback, amount and category correction, explicit confirmation, the consent switch, discarded reviews, persistence and deletion of learned preferences. Prior milestone suites run alongside these cases.

The final offline report passed debug assembly, all 31 JVM tests and all 25 connected Android tests on the read-only Pixel 5 Android 16 AVD. The connected tests confirmed that ambiguity and discarded reviews leave the ledger untouched, and that deleting a learned rule preserves the corresponding expense.

## Milestone 8.2 receipt scanning coverage

JVM tests use synthetic receipt text for labelled totals, subtotal and payment exclusion, split lines, LKR amounts, conflicting or missing totals, invalid amounts, foreign currency and date ambiguity. Android UI tests generate synthetic receipt images on-device and run the bundled OCR engine. They exercise the camera and picker result contracts, rotation, replacement, cancellation, access denial, camera-cache cleanup, editable review, explicit confirmation and a single saved ledger record. No private receipt fixtures are stored. System camera and gallery apps are represented by test activity results.

Verified debug assembly, 37 JVM tests and 27 connected Android tests on a Pixel 5 Android 16 emulator. The two receipt UI tests passed with the bundled model and the app's network permissions absent.

## Milestone 8.3 voice expense coverage

JVM tests cover recognition alternatives, multilingual parsing, ambiguous spoken amounts, installed language matching and Android error mapping. Connected UI tests inject sample recognition events to exercise microphone permission denial and retry, cancelling, remote-processing consent, network failure, transcription correction, and explicit review before a single saved expense. The tests do not send audio to a provider.

Debug assembly passed without changes to Gradle or the SDK configuration. All 41 JVM tests and 31 connected Android tests passed on a Pixel 5 Android 16 emulator. A microphone-free capability probe found both a default speech service and an on-device recognizer. The on-device service reported installed English (en-US) and did not report installed or downloadable Sinhala or Tamil models. Live speech capture, provider-backed recognition and physical-device language coverage remain manual checks.

## Milestone 8.4 Penny assistant coverage

JVM coverage exercises multilingual and mixed-language intent matching, clarification, exact minor-unit arithmetic, missing versus zero results, elapsed-month boundaries, budget status, net savings, privacy gates, and bounded conversation history. Connected tests use synthetic Room records to verify opt-in, spending answers, cancellation of conversation data when amounts are hidden, disabling Penny, and opening an expense draft without writing a transaction.

The final offline run passed debug assembly, all 48 JVM tests, and all 33 connected Android tests on the Pixel 5 Android 16 emulator. Previous milestones ran in the same suites. Physical-device visual comparison and TalkBack walkthroughs remain manual checks.

## Milestone 8.5 security coverage

JVM tests exercise salted PIN verification, retry deadlines across restarts and reboot, and foreground/background locking policy. Connected checks cover Android Keystore persistence and key loss, PIN setup and changes, verification before disabling or deleting, failed and canceled biometric fallback, a private notification alias, and a reminder request held until successful unlock. Confirmed deletion uses an injected wipe action so the connected suite preserves its install and test data.

The final offline run passed debug assembly, all 51 JVM tests, and all 39 connected Android tests on a Pixel 5 Android 16 emulator. It verified Android’s actual private-alias launch and secure-window flag. The first connected run exposed a Back action that could scroll out of view on the expanded Privacy page. The final run passed that regression with the header pinned.

The security review added a regression check that accepting an authenticated erase request keeps the shell closed even if a stale Cancel action arrives before Android stops the process.

The review rerun also adjusted the existing voice transcript test to wait for the edited value and invoke Continue through its accessibility action, avoiding a touch timing issue while the layout changes after clarification.

## Milestone 8.6 report export coverage

JVM tests verify calendar totals against in-app reports, custom dates, empty data, budget and savings math, exact CSV decimals and formula neutralization. Connected checks generate synthetic PDF and CSV samples, paginate long reports, render and inspect Sinhala and Tamil text on Android, and verify read-only sharing grants, note exclusion and cleanup. Compose coverage exercises preview, explicit share confirmation, authentication and hidden-amount gating.

The Sinhala and Tamil synthetic samples each rendered as six A4 pages from 129 transactions. Android raster checks verified the final notes row and changing page numbers. Poppler independently rendered both samples and found the last transaction marker. Android’s PDF text API split or omitted some text runs, so the last-row assertion uses a rendered pixel comparison. No sample contains private financial data.

The final offline verification passed debug assembly, all 55 JVM tests, and all 44 connected Android tests on the Pixel 5 Android 16 emulator. The device tests cover the destination-picker contract and deferred write, the scoped provider and read-only intent, and re-locking while share confirmation is open. Full save and share flows across third-party document providers and recipient apps remain manual checks.

## Milestone 9.1 functional audit

Run Gradle tasks sequentially with `--no-parallel --max-workers=2`, with one emulator for connected tests. The debug build and JVM suite passed with `:app:assembleDebug :app:testDebugUnitTest` (56 tests, zero failed or skipped). Debug lint initially could not resolve the offline cache entry for `com.android.tools.lint:lint-gradle:32.2.1` and was retried with dependency access.

New or expanded regression coverage targets v1 and v2 migration to Room v3, Garden policy across limit changes, idempotent ledger replay and conflicting drafts, and the Simple Home Voice shortcut with large text. See [FUNCTIONAL_AUDIT.md](FUNCTIONAL_AUDIT.md) for traceability and device checks.

The final debug lint run passed with zero errors and 44 warnings. The first completed analysis reported 10 errors involving Compose resource access, shared string translations and a PDF layout constant. The remaining warnings include dependency and target API advisories, unused resources, plural candidates, and Compose conventions. The report is generated at `app/build/reports/lint-results-debug.html`.

The connected suite passed all 45 tests with zero skips on one Pixel 5 Android 16 emulator using `ANDROID_SERIAL=emulator-5554` and `:app:connectedDebugAndroidTest`. The emulator was shut down after the run. All final Gradle tasks ran offline. The reports are generated under `app/build/reports/tests` and `app/build/reports/androidTests`.

### Milestone 9.1 checkpoint review

Rebuilt debug and reran all 56 JVM tests with zero failures or skips. Debug lint passed with zero errors and 18 warnings after addressing 26 findings. The remaining findings are classified in [FUNCTIONAL_AUDIT.md](FUNCTIONAL_AUDIT.md). The reminder regression combines the real Compose authentication gate and a synthetic PIN with an injected pending request. The existing private-alias test separately verifies the notification intent trust boundary.

The final `:app:connectedDebugAndroidTest` run passed all 46 tests with zero skips on one Pixel 5 Android 16 emulator. It verified the reminder regression, migrations from Room v1 and v2 to v3, conflict-safe transaction replay, and previous milestone flows. In the first run the reminder and both migrations passed, two existing security tests timed out, and ADB disconnected before the full run finished. After ADB recovered, the full rerun passed on the same emulator without code changes. The emulator was shut down afterward.

## Milestone 9.2 visual verification

The debug build passed. All 56 JVM tests passed with zero skips. Standalone debug lint passed with zero errors and 18 warnings, matching Milestone 9.1. Gradle used two workers. [VISUAL_AUDIT.md](VISUAL_AUDIT.md) links the actual before-and-after screenshot panels and matching Figma nodes.

`VisualAuditTest` uses an in-memory Room database and a Compose test host. It checks Home, Add methods, Text, Simple Home, Profile and appearance changes. Screenshot capture is opt-in through the `spendlyVisualCapture=true` instrumentation argument. It writes only empty-fixture screenshots to the test app's cache. To reproduce the 390 × 844 dp viewport on a temporary emulator, use `wm size 780x1688` and `wm density 320`. Direct instrumentation of the two built debug APKs keeps the files available for `adb exec-out run-as com.spendly.app cat cache/visual-audit-<name>.png`. A Gradle connected run may uninstall the APKs before files can be copied. Leave the production secure-window flag enabled.

At the resized screenshot viewport the first full run passed 45 of 47 tests. The two failures involved Text submission with the emulator keyboard. The category-learning timeout also reproduced with the baseline APK at that viewport. The focused screenshot test passed for both revisions. The full regression rerun used the same emulator at its standard dimensions.

At the standard emulator dimensions the full suite passed all 47 connected tests with zero failures or skips, including the two text-entry cases and the new shell visual smoke test. The temporary emulator was shut down afterward. Follow-up manual checks include keyboard behavior across viewport and IME combinations, populated screens, locale variants, TalkBack and physical system bars.

### Final verification continuation

The combined debug, JVM, connected and debug lint command succeeded using `--no-daemon --max-workers=2 --no-parallel` on one Pixel 5 Android 16 emulator. Reports record 56 JVM and 52 connected tests with zero failures or skips. Lint has zero errors and 18 warnings. The five added tests verify the three locale flows, keyboard dismissal and non-saving clarification, and static Reduce Motion loading followed by injected failure. The locale flows also assert that an extreme transaction amount occupies one line in Activity at the tested text size.

The original category-learning and natural-language ambiguity tests keep their assertions and run through their original visible Continue button. In the focused resized run after adding the keyboard action, both passed alongside the five new visual cases. The app's Continue and IME Done actions clear focus and invoke the same review path. This confirms the two prior failures did not recur in the resized rerun. It does not identify their historical root cause or qualify other IME configurations.

The final APK passed the seven focused resized checks again after the wide-amount and focused-foreground fixes. The four new evidence sheets came from that run and use synthetic data only. The single emulator was shut down. The working tree contains only the uncommitted milestone sources, tests, documentation and screenshot evidence.

### Final Home balance and report average checks

The debug build passed. The JVM suite passed 59 tests, adding three cases for Western and Indian digit groups, a narrow no-break space grouping separator, signs, and decimal fractions. The focused connected suite passed all eight cases at standard emulator dimensions and debug lint reported zero errors and 18 warnings.

At 390 dp with Large app text, the three broad localized cases passed and produced the matched before-and-after evidence. At 320 dp with Large app text and 115% system font scale, all three focused Home and Daily-report layout cases passed. The initial broad run at that narrow width failed the older unrelated Activity one-line amount assertion in English and Tamil. That assertion still runs at the standard viewport. The focused checks read actual Compose line boundaries, verify the complete formatted amount, check for layout overflow, and keep the translated report heading visible. The single emulator was shut down.

## Milestone 9.3 multilingual and accessibility verification

The resource audit compared all 619 translatable string and plural entries in the default resources with the Sinhala and Tamil sets. Both sets include every key, use the same resource types, and supply the same numbered format arguments. This checks coverage and placeholders. Native-speaker evaluation of wording remains separate.

The new connected checks model a 320 dp shell and a 115% system font scale combined with the Large app setting. They use synthetic ledger entries and verify grouped Activity and Home unallocated-fund values, the delete dialog's localized pane title, the localized report date's one-line layout, Export placement, and keyboard focus and activation of the date control in all three languages. The suite retains prior chart descriptions, localized empty/error surfaces, keyboard submission and Reduce Motion checks. Physical-device TalkBack, Switch Access, external keyboards and OEM-specific rendering require manual testing.

The final debug build passed and all 59 JVM tests passed. The initial full connected run passed all 55 existing tests. Its three new tests first matched the chart's repeated date as well as the date button. The follow-up narrowed the selector, exposed date-label overflow, and verified the full-width date label. The final focused run passed all three new cases with zero failures or skips after switching the test harness out of Android touch mode and injecting real Tab and Enter key events. No full connected rerun followed the final date-label adjustment. The Pixel 5 Android 16 emulator was shut down.

## Milestone 9.4 security and privacy regression

- Debug build and release manifest processing succeeded. The JVM suite reported 59 tests passed with zero failures or skips.
- Debug lint reported 0 errors and 10 warnings. The categories were plural-resource candidates, ExifInterface suggestions, KTX suggestions, target API, and dependency version availability.
- The merged release manifest was inspected for effective permissions, exported components, debuggability, and both backup configurations. Spendly's launcher is public and the AndroidX profile installer receiver requires DUMP. The reminder alias, app providers and other merged components are private. INTERNET and ACCESS_NETWORK_STATE are absent.
- Added regressions for restored PIN retry restrictions, rejecting a canceled biometric prompt's late result during PIN fallback, stopping an export copy when access ends, and receipt cache cleanup that preserves a pending capture.
- The full connected suite passed all 61 tests on one isolated Pixel 5 emulator running Android 16, using two Gradle workers. The emulator was shut down afterward.
- The [security audit](SECURITY_AUDIT.md) lists the scope of synthetic test fixtures and the physical-device checks still outstanding.

## Milestone 9.5 performance regression

- Debug and unsigned release assembly passed with two Gradle workers. All 59 JVM tests passed. Debug lint reported 0 errors and 10 warnings.
- Synthetic Room fixtures compare scoped budget notifications with the previous full-history calculation. They exercise weekly/category and monthly/overall limits, historical and future transactions, and non-expense records. Timings are recorded for comparison and are independent of pass/fail assertions.
- The security timer regression covers idle foreground state without a PIN and return to idle after the lock. Existing PIN retry, biometric fallback, protected export and deletion coverage remains in the suite.
- See the [performance audit](PERFORMANCE_AUDIT.md) for APK sizes, emulator measurement conditions and remaining device checks.
- The full connected suite passed all 63 tests with zero failures or skips on a single isolated Pixel 5 Android 16 emulator. The emulator was shut down after verification. The initial connected invocation stopped during test compilation because the Room fixture did not implement Kotlin's required closeable type. The fixture was corrected to close in a `finally` block, and the complete suite then passed.

## Milestone 9.6 CI verification

Android CI runs debug and unsigned release assembly, JVM tests, and debug lint. The opt-in connected job runs the full Android suite on an isolated emulator. See [CI_CD.md](CI_CD.md) for hosted results and how to retrieve reports.

## Milestone 9.6 hosted verification

GitHub Actions run [48512429713](https://github.com/adipthaumadawa/Spendly/actions/runs/48512429713) passed for feature commit `53688fa1df0bdd537832cbac3ebacdb8f9e55a92`. Gradle wrapper validation, debug and unsigned release assembly, all 59 JVM unit tests, and Android lint (0 errors, 18 warnings) completed successfully. The hosted build task group reported success after 10 minutes 7 seconds. See [CI_CD.md](CI_CD.md) for the follow-up run that verified the final documentation commit and the warning-count comparison.

The `spendly-debug-apk` and `android-build-reports` artifacts uploaded successfully and expire after five days. The connected Android emulator job was skipped as configured. It was not dispatched for this verification.

The follow-up [run 48516836502](https://github.com/adipthaumadawa/Spendly/actions/runs/48516836502) verified final PR head `0a62e1036d1240db3b6e1bb10f01985bb40bf152`: wrapper validation, debug and unsigned release builds, 59 JVM tests (0 failures/errors/skips), and lint (0 errors, 20 warnings) passed. The reports artifact XML confirmed the JVM count. The connected Android job remained skipped. Local offline lint on the same app source reported 0 errors and 10 warnings; [CI_CD.md](CI_CD.md) explains the ten extra hosted dependency-version availability findings. Physical-device checks and hosted connected testing remain outstanding.

## Milestone 9.7.1 HONOR follow-up — 2026-12-11

On the authorized HONOR JDY-LX2 / Android 16 API 36, the six previously failing methods all passed in targeted runs after test synchronization changes: two `AppSecurityTest` transitions, three reminder/export `OnboardingTest` cases, and `SpendlyShellTest.naturalTextRequiresClarificationAndOnlySavesTheConfirmedReview`. Natural-text verification now waits on the ViewModel's `MultipleAmounts` state, asserts it and the visible clarification, then exercises amount editing, category selection, explicit review/save, and persistence without weakening assertions.

The latest full run completed **63 tests: 63 passed, 0 failed, 0 skipped** on the HONOR JDY-LX2 / Android 16 API 36. Gradle reported 10m27s; the XML test duration was 589.234 seconds. It verifies the ActivityScenario teardown correction and the natural-text IME correction together. Earlier semantics evidence showed the text-entry field remained focused after replacing the Tamil sentence; dismissing the keyboard before Continue fixed that observed interaction. The six originally failing tests also passed individually in earlier targeted runs.

The focused biometric/PIN fallback test passed in 16.886 seconds total on the device. This is whole-test duration, not isolated PBKDF2 time, but shows that the previous 15-second whole-flow bound was too tight. PIN-related waits now observe the expected state with a 45-second cap and no fixed sleeps. The exact cryptographic operation duration could not be extracted: Gradle retrieved 0/63 per-test logcats, and the live filtered logcat session yielded no app-specific timing or crash entries.

Latest instrumentation compilation is included in the successful connected run. Android lint passed on the final working tree with **0 errors and 10 warnings**. Debug assembly and 59 JVM tests passed before the final test-only edits; they were not rerun for this verification, and production application source was unchanged. After the full suite, `pm path` found `com.spendly.app` and a cold `.MainActivity` launch returned `Status: ok` (2.375 seconds reported by ActivityManager). Gradle still retrieved 0/63 per-test logcat files. Camera/OCR, live speech recognition, biometric hardware prompts, actual notification delivery, TalkBack/Switch Access, and human usability checks remain unverified.

## Physical device test investigation — 2026-12-10

The initial authorized connected subset ran on HONOR JDY-LX2 / Android 16/API 36: 33 tests, 32 passed, 1 failed. The package was absent afterward. Subsequent Gradle `--info` output established that the Android Gradle Plugin's default connected-test installer had `uninstall_after_test: true` for both app and test APKs. See the follow-up below for the cleanup fix and current install state. The earlier package disappearance may have removed app-private data; the user authorized a fresh test install, but this does not recover previous app data.

## Latest physical verification — 2026-12-10

### Failure investigation continuation — 2026-12-11

The saved failure report identifies two `AppSecurityTest` state-flow waits timing out at 15 seconds, three `OnboardingTest` Compose text waits timing out at 6 seconds after PIN entry, and a later natural-text amount-edit transition ending on the text-entry screen. Production PIN derivation uses 600,000 PBKDF2 iterations; longer bounded condition waits are now scoped to checks following PIN work, without sleeps or weakened assertions. The amount-edit test now waits for the edit form and closes the keyboard before continuing. These are hypotheses-driven synchronization corrections, not verified fixes: ADB currently lists no device, so no revised targeted or full connected tests could run. Instrumentation Kotlin compilation passed; the preceding debug/JVM/lint run passed 59 JVM tests and lint 0 errors/10 warnings before the last narrow test-only timeout edits.

- Fresh debug build/install and production `MainActivity` launch passed on HONOR JDY-LX2 / Android 16/API 36. The app remained installed after instrumentation using root `android.injected.androidTest.leaveApksInstalledAfterRun=true`.
- The focused natural-text test passed once (1/1) after adding a bounded wait before the unchanged exact “I found more than one number” assertion. In the full suite, that message was reached, but the same test later timed out after amount editing; the captured Compose tree showed the text-entry screen. This later flow is still unresolved.
- Full physical connected suite: **63 tests, 57 passed, 6 failed, 0 skipped** (471.2 seconds). Failures: 2 `AppSecurityTest` coroutine timeouts (15s), 3 `OnboardingTest` Compose waits (6s), and 1 downstream `SpendlyShellTest` amount-edit transition. No timeout or assertion was relaxed.
- Debug build passed. JVM tests: **59 passed**. Lint passed with **0 errors, 10 warnings**. Gradle's logcat collector retrieved 0/63 logs. A direct post-run AndroidRuntime crash-buffer check showed no crash entry, which does not rule out non-fatal errors.
- Post-suite package lookup and cold app launch succeeded. A single post-launch memory snapshot showed 108,460 KB PSS; no baseline/peak comparison, CPU profile, or battery measurement was made.
- Physical camera/OCR, microphone/speech, enrolled biometric prompts, actual notification delivery, TalkBack/Switch Access, and human usability sessions are still pending. See [PHYSICAL_DEVICE_TESTING.md](PHYSICAL_DEVICE_TESTING.md) and [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md).

## Milestone 9.7.2 receipt OCR follow-up — 2026-12-11

On the HONOR JDY-LX2 / Android 16 API 36, the owner observed successful camera capture and a readable synthetic receipt preview. The first OCR attempt recognized the merchant, items, labels and numbers but failed to extract the expected LKR 340.00 total from a two-column layout. This was recorded as a defect; no transaction was saved.

The parser now receives ML Kit line bounding boxes and associates a separated total value only when it is numeric, to the right of a total label, and on the same visual row. Competing aligned values remain ambiguous. After the correction, the owner observed TEST MART and LKR 340.00 with no ambiguity/error message; no transaction was saved. The temporary camera directory was empty after OCR.

Focused JVM verification passed **11/11 `ReceiptInterpretationTest` cases** (including single-column, two-column, subtotal/grand-total, distant and ambiguous values). The full JVM suite passed **64/64**; Android lint passed with **0 errors and 10 warnings**. `:app:assembleDebug`, `adb install -r` and app launch passed. The connected `ReceiptUiTest` integration has not been rerun after this production parser change, and the prior 63/63 connected suite predates it. Camera rotation/cancel, review correction/confirmation, speech, biometric hardware, notifications, export-provider behavior and accessibility-device checks remain open. See [MANUAL_HARDWARE_TEST_REPORT.md](MANUAL_HARDWARE_TEST_REPORT.md) for the observed procedure and status.

### Receipt merchant correction follow-up — 2026-12-11

The owner observed `Tea` (first item) in the receipt Review merchant/description field instead of `TEST MART`; the amount LKR 340.00 was correct and no transaction was saved. Figma frame 92:2621 contains `Note (optional)`, while Spendly intentionally labels the receipt variant `Merchant or note (optional)` and transfers a reliable OCR merchant into that editable note. Merchant extraction now uses the topmost plausible OCR header and excludes a candidate aligned with a numeric price row; without usable line bounds, it does not suggest a merchant.

After this correction: **13/13** focused `ReceiptInterpretationTest` tests passed; the full JVM suite passed **66/66**; connected `ReceiptUiTest` passed **3/3** on HONOR JDY-LX2 / Android 16 API 36; lint reported **0 errors / 10 warnings**. Debug assembly, `adb install -r`, and cold launch passed. The owner retested physical OCR on the corrected APK and observed TEST MART, LKR 340.00, with no warning, then confirmed those values appear in the editable Review form. Save was correctly blocked until the owner supplied today's date because OCR found no receipt date; the owner then explicitly saved a uniquely marked synthetic LKR 340.00 expense and confirmed its deletion. The owner cancelled an initial camera capture and returned without a preview; the app-owned receipt cache was empty. On the existing preview, rotation portrait/landscape remained usable. Retake reopened the camera; cancelling replacement preserved the previous preview, and the app-owned receipt cache was empty afterward. The 63/63 connected suite is pre-change and is not claimed as a regression result for this source change.

On the HONOR device, the microphone permission prompt appeared only after the owner tapped the voice control; the owner granted a one-time permission. The app then reported that the offline speech model or active language was not installed and offered text entry. No speech phrase was spoken; device speech recognition is therefore blocked/unverified for this language. Android recognition services were present, which does not confirm model or locale availability. The owner tapped Use text and confirmed manual text entry opened without saving an expense.

The owner also tested the physical app PIN: setup and correct-PIN unlock passed; one and two incorrect attempts were rejected without a delay; the third was rejected with an approximately five-second retry wait; the correct temporary PIN unlocked the app afterward. The owner reported successful biometric enrollment and unlock through Android's system prompt. Cancelling the biometric prompt left the app locked, and PIN fallback unlocked it. With the one-minute timeout selected, a return from Recents after about 70 seconds showed the lock screen before app content. An ADB force-stop/relaunch without clearing data also showed the lock screen before financial content. The owner restored the phone's original PIN-off/biometrics-off setting. No PIN or biometric information was recorded. Notification entry while locked remains unverified.

The daily reminder was temporarily scheduled at 9:35 AM Asia/Colombo. ADB observed one active `RTC_WAKEUP` alarm before that time and the active daily notification at 9:35:27. The owner found it in the notification shade and observed the app icon badge, but no heads-up banner. The owner then reported the notification disappeared before it could be tapped, so locked-route navigation is blocked/unverified. The original enabled 8:00 PM preference was restored; ADB confirmed an active 20:00 Asia/Colombo alarm.

Offline hardware check on HONOR JDY-LX2: mobile data disabled through ADB, Wi-Fi already disabled, and `Active default network: none` verified. The owner parsed an expense locally, saved a uniquely marked LKR 80 synthetic expense, observed it after a data-preserving process restart, then deleted it. Reports, Budget and Savings opened offline; Penny answered a spending question and the owner observed no transaction was created. A synthetic income was saved directly from its editable form and deleted. Mobile data was restored; ADB confirmed it was enabled and the active network returned. These are owner observations and ADB state checks, not a general network-failure test.

Locale smoke check on device: the owner switched from the original English setting to Sinhala and Tamil, inspected Home and Add Expense, reported correct glyph rendering without clipping, and restored English. Other routes, dialogs, large text, and long localized strings remain unverified by this physical check.

The owner also changed Spendly's in-app text-size preference from Small to Large and reported Home and Add Expense remained readable without clipping or overlap, then restored Small. This covers only those screens, not system font scaling (ADB reported `font_scale=1.0`) or other routes.

The owner enabled TalkBack; ADB confirmed the service registered. The owner reported Home focus order seemed clear, Add Expense fields/buttons were announced clearly, and Reports chart/empty-state meaning was announced clearly. TalkBack was restored off and confirmed by ADB. No Switch Access service was found in the device package inventory. Other routes remain unverified.

After correcting reminder reconciliation, focused `NotificationPreferencesTest` passed **2/2** on HONOR JDY-LX2 / Android 16, including the stale-PendingIntent/alarm-cancel scenario and active alarm count. The first correction attempt failed a stable token identity assertion; the final implementation reuses the PendingIntent and reschedules. Gradle could not retrieve logcat for either focused test. After test cleanup, cold launch restored the user's active 20:00 alarm without clearing app data.

#### Milestone 9.7.2 export checks — 2026-12-12

On the authorized HONOR JDY-LX2 / Android 16 API 36, `:app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.spendly.app.ReportExportFilesTest --offline --no-daemon --max-workers=2` completed with **5 tests passed, 0 failed, 0 skipped** (about 48 seconds). Cases cover goal-transfer column accuracy, private cache/read-only URI grants, PDF pagination and Sinhala/Tamil text, SAF's deferred write until explicit save, and stopping a copy when destination access ends. Fixtures are synthetic; Gradle could not retrieve logcat for 0/5 cases. This is a focused physical connected run, not a full-suite rerun.

Manual export evidence: a completed PDF was 91,979 bytes, PDF 1.4, one A4 page; `qpdf --check` and `pdfinfo` succeeded and the owner opened it in WPS. An empty calendar CSV was 69 bytes with UTF-8 BOM and CRLF and parsed as the five-column header; the owner opened it as a table. For a populated CSV, the owner observed the app's “Report saved” message and a 110-byte file listing, but ADB and the local Downloads picker could not locate the file. A read-only ledger probe did not find the expected unique synthetic LKR 1.23 test transaction. Therefore the physical populated export content and formula-like note handling are inconclusive; no failure or pass is claimed for that file. Automated formula-neutralization remains covered by synthetic instrumentation fixtures. Nothing was shared.

The 9.7.2 physical report also records successful owner observations for camera/OCR/review, app lock and biometric fallback, one reminder delivery, offline core paths, selected locale and TalkBack checks, and a single point-in-time device performance sample. Active-language speech, locked notification navigation, broader accessibility, several export interactions, large-data/performance profiles and participant usability remain unverified. See `MANUAL_HARDWARE_TEST_REPORT.md` for scope, evidence and statuses. These physical observations are distinct from the prior 63/63 complete connected-suite result and from hosted CI.

## Milestone 9.7.3 accessibility and usability audit

On the HONOR JDY-LX2 / Android 16 API 36, focused `VisualVerificationTest` coverage for localized receipt and voice control names, button roles, and minimum touch bounds passed **6/6** (English, Sinhala, Tamil; synthetic in-memory fixture). The first focused iterations exposed a real semantic gap: receipt manual entry and voice text fallback lacked explicit button roles; those controls now expose `Role.Button`, and the regression tests assert this. Debug and unsigned release builds passed; the JVM suite passed **66/66**; lint passed with **0 errors / 19 warnings**. An earlier full connected run executed **69 tests: 57 passed, 12 failed, 0 skipped**; all failures reported `No compose hierarchies found in the app` during UI waits in 11 `OnboardingTest` methods and `ReceiptUiTest.cancelledSourcesAndAccessDenialLeaveAnEmptyDraftAndNoTempFiles`. Logcat retrieval returned **0/69**, so the exact lifecycle trigger was unavailable. The affected onboarding class subsequently passed **13/13**, the receipt case passed **1/1**, and the next full connected run passed **69/69, 0 failed, 0 skipped** in 9m21s. The initial hierarchy loss was not reproducible; its exact trigger remains unconfirmed. Earlier focused cases also passed after the IME-dismissal corrections. No assertions were weakened. Existing coverage includes large in-app text and simulated Android font scale, narrow 320 dp layouts, keyboard/IME, localized report-date focus with Tab/Enter, chart descriptions, and authenticated reminder routing with an active draft. Human TalkBack traversal, Switch Access (no service installed on the test phone), real OS font scaling, populated external CSV viewing, locked reminder tap, and participant usability remain outstanding; owner TalkBack observations on selected routes are documented separately and are not generalized.

Hosted M9.7.3 PR #13 run 48999528907 passed the wrapper/build workflow, debug and unsigned release builds, **66/66 JVM tests**, and lint (**0 errors / 20 warnings**). The opt-in hosted connected suite was skipped. Artifacts `spendly-debug-apk` (61,521,121 bytes) and `android-build-reports` (68,258 bytes) uploaded with five-day retention; the report artifact's 15 JVM XML files total 66 tests with no failures, errors, or skips. Hosted lint's twentieth warning is the Gradle wrapper version availability finding, absent from this machine's offline/cached 19-warning report; see `CI_CD.md`.

## Milestone 9.7.4 final regression verification — 2026-12-13

On HONOR JDY-LX2 / Android 16 API 36, the final `:app:connectedDebugAndroidTest` run completed **70 tests: 70 passed, 0 failed, 0 skipped** (8m26s Gradle time). The added 70th test generates a populated CSV file in the private app cache from synthetic expense/income rows and checks exact minor-unit values, optional note exclusion, UTF-8 BOM, formula-neutralized note content and row count. Existing Room migration, financial report/export, PIN/security, receipt, reminder, and localized accessibility cases ran in the same full suite. The connected fixture databases are in-memory or uniquely named temporary Room databases; app financial data was not cleared.

The first final-audit full run had **67/69 pass, 2 fail**: `SpendlyShellTest.textSuggestionCanBeOverriddenAndSavedTransactionCanBeEditedAndDeleted` could not locate Save Expense, and `VisualVerificationTest.amountLayoutsEnglish` reported no Compose hierarchy while opening the daily report. Each test passed individually. The shell test now closes the IME and checks Review is visible while the synthetic repository is still empty before saving. The visual test waits for Activity, report folders, the period chooser and the selected report. Neither assertion was weakened; no fixed sleep or retry was added. The earlier M9.7.3 hierarchy failures' cause remains unconfirmed.

The 66 JVM tests passed with 0 failures/errors/skips. `:app:assembleDebug`, `:app:assembleRelease`, and `:app:lintDebug` passed under two workers, no parallel task execution, and offline mode. Debug APK: 61,805,588 bytes. Unsigned release APK: 55,718,809 bytes. Lint: **0 errors / 17 warnings**; two `UseKtx` Canvas findings were corrected. Remaining warnings cover Android platform Exif alternatives, target SDK policy, plural candidates, and newer dependency/plugin versions. No warning was suppressed or dependency upgraded. `PerformanceRegressionTest` passed after the full suite for 100, 2,000 and 12,000 synthetic-row datasets. Per-size timing diagnostics were not retrievable; performance conclusions are limited to the actual launch/memory samples in `PERFORMANCE_AUDIT.md`.

After instrumentation the app package remained installed, `.MainActivity` resolved, and `am start -W` returned `Status: ok`. This run is physical instrumentation, not hosted emulator verification. Per-test logcat collection returned 0/70. Hosted PR #14 run 49071317973 passed wrapper validation, debug/unsigned-release assembly, **66 JVM tests** and lint (**0 errors / 18 warnings**) in an 8m03s build job; artifact metadata and report inspection are recorded in `CI_CD.md`. Hosted connected tests were skipped by policy. See `FINAL_REGRESSION_REPORT.md` and `RELEASE_READINESS.md` for consolidated evidence and pending human checks.
