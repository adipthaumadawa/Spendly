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
