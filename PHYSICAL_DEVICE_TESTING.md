# Physical Android device testing

## Status and scope

This document records Milestone 9.7.1 automated physical-device verification on the HONOR JDY-LX2 and remaining manual work. The latest full connected suite passed 63/63 tests on the phone, and the debug installation remained installed and launched successfully afterward. No human usability session or permission-sensitive physical feature test has been performed. The current test install is retained by the connected-test configuration.

Use synthetic financial entries only. The owner explicitly authorized a fresh installation for this test session because Spendly was already absent after the earlier instrumentation run. No `pm clear`, factory reset, or unrelated-data deletion was performed. For future participant testing, use an isolated test profile/device and do not replace a production installation. The app has no production signing credentials in this workflow; the available APK is debug signed.

## Project and APK verification

- Source branch at preparation: `feature/physical-device-testing`, based on merge commit `02c281254121db869011e4c08edf0d0ef319d759`.
- Local and `origin/main` were synchronized before the branch was created.
- Current APK: `app/build/outputs/apk/debug/app-debug.apk` (61,504,597 bytes at the fresh build).
- A fresh `:app:assembleDebug --rerun-tasks --offline --no-daemon --no-parallel --max-workers=2` completed successfully against the checked-out source.
- APK metadata: `com.spendly.app`, version 1.0 / versionCode 1, compile SDK 37, min SDK 24.
- `apksigner verify` succeeded; the signer is the standard Android Debug certificate. This is not a production-signed APK.
- Do not distribute this debug APK publicly. It may be installed only on a participant's consenting, authorized test device. Debug builds can expose development diagnostics and are not release candidates.

## Connect and authorize a device

On the device owner’s phone:

1. Open **Settings → About phone** and tap **Build number** seven times. Confirm the device's own screen lock if Android requests it.
2. Return to **Settings → System → Developer options** (names vary by manufacturer) and enable **USB debugging**.
3. Unlock the phone, connect it with a data-capable USB cable, and accept Android's RSA debugging prompt only if the computer fingerprint matches the developer computer being used. Select “Always allow” only on a personally controlled, trusted computer. Revoke USB debugging authorizations afterward if appropriate.

On the development computer, run:

```sh
adb devices -l
```

Proceed only when the device is listed as `device`, not `unauthorized` or `offline`. Then record only a participant code and non-identifying device details; do not put the serial number in notes. Read OS version and API level:

```sh
adb -s <AUTHORIZED_SERIAL> shell getprop ro.build.version.release
adb -s <AUTHORIZED_SERIAL> shell getprop ro.build.version.sdk
```

The first check in the earlier preparation found an unauthorized device. For this session the authorized device reported as a HONOR JDY-LX2 on Android 16/API 36 and remained connected throughout testing. Never use an authorization bypass.

## Install without erasing app data

After explicit device-owner authorization and recording the device/API compatibility, use Android's replacement install, which preserves app data when the installed package has a compatible signing certificate:

```sh
adb -s <AUTHORIZED_SERIAL> install -r app/build/outputs/apk/debug/app-debug.apk
```

Spendly package ID is `com.spendly.app`; minimum OS is Android 7.0 / API 24. At the start of the authorized session, the package was absent. A fresh `adb install` succeeded; package-manager path lookup, `MainActivity` resolution and `am start -W` all succeeded. The device returned `Status: ok`, `LaunchState: COLD` (2.7 seconds for the first launch). Never use an authorization bypass. If a future install reports `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, stop and use an isolated test device/profile rather than removing the installed app.

## Previous physical connected-test results — 2026-12-10

- Device: HONOR JDY-LX2; Android 16/API 36; 720×1612 physical pixels; 320 dpi; about 20 GB `/data` free at inspection time. System locale was `en-LK`.
- APK: package/version `com.spendly.app` 1.0 / versionCode 1, min API 24, compile SDK 37. The installed APK and project debug APK had the same SHA-256 signer certificate. `adb install -r` reported success before tests.
- Selected connected instrumentation subset: 33 tests, 32 passed, 1 failed, 0 skipped. The failure was `SpendlyShellTest.naturalTextRequiresClarificationAndOnlySavesTheConfirmedReview`; it was initially reported as missing the ambiguity text. See the latest resolution and rerun below.
- The test failure was an assertion failure, not a recorded test exception/crash. Gradle reported logcat retrieval failure for 0/33 tests; no per-test logcat files were present, so application crash/log behavior could not be assessed.
- After that task, the package manager returned no app path and launcher resolution failed. Gradle's verbose connected-test output later confirmed Android Gradle Plugin's default installer used `uninstall_after_test: true` for both the target and test APKs. This explains the package disappearance; it was test-task cleanup, not evidence of an application crash.
- A filename-only search of shared storage found no `Spendly-*` reports. No app backup set for `com.spendly.app` was reported by `bmgr list sets`. These checks do not cover user-renamed files, arbitrary document-provider locations, PC backups, or HONOR Device Clone/backup copies.
- No production activity launch/restart was done in that earlier session. This was superseded by the successful fresh install and launch described above.

## Latest physical verification — 2026-12-10

- Rebuilt the debug APK from current source, verified package/version and debug signer, installed it on the already-authorized HONOR JDY-LX2, resolved `.MainActivity`, and launched it successfully. There was no pre-existing app package to replace. No application data-clear command was run. Because the package had already disappeared in the previous test session, its old private data may already have been removed; the fresh install started a new app data area.
- Fixed test-runner cleanup by setting `android.injected.androidTest.leaveApksInstalledAfterRun=true` in root `gradle.properties`. Before this, Gradle `--info` showed `uninstall_after_test: true` for both `com.spendly.app` and `com.spendly.app.test`. With the setting present, its instrumentation install plan omitted that cleanup flag; after both a focused run and the full run, `pm path com.spendly.app` still returned an installed APK. No Orchestrator, `clearPackageData`, explicit uninstall task, or `pm clear` was configured/run.
- The original multiple-number assertion was racing the Compose state update. The test now waits up to 10 seconds for the exact localized English ambiguity message, then asserts it is displayed; the assertion and no-save check remain intact. A focused run passed 1/1. During the full suite the same test passed clarification but later timed out after editing the parsed amount; its captured semantics tree showed the app back on the text-entry screen. That downstream transition is unresolved and the complete test is not considered passed.
- Full connected suite on the phone: 63 tests, 57 passed, 6 failed, 0 skipped; 471.2 seconds reported by the result XML (8m 15s task duration). Failures: `AppSecurityTest.clockChecksRunOnlyWhenSecurityHasAnActiveDeadline` and `biometricsRequirePinEnrollmentAndKeepPinFallbackAfterFailure` (15-second coroutine timeouts); `OnboardingTest.reminderWaitsForUnlockAndKeepsTheActiveDraftUntilDismissed`, `pendingReminderCannotOpenExpenseEntryUntilPinUnlocks`, and `reportExportRequiresUnlockAndBlocksHiddenAmounts` (6-second Compose waits); and the downstream amount-edit transition in `SpendlyShellTest.naturalTextRequiresClarificationAndOnlySavesTheConfirmedReview`. Do not infer that these are only device slowness; investigate on-device before classifying further.
- The runner reported logcat retrieval for 0/63 tests. A direct post-run read of Android's crash buffer found no `AndroidRuntime` crash entries. This is limited evidence and not a general crash-free guarantee.
- After tests, `pm path` still found the app; package resolution found `com.spendly.app/.MainActivity`; cold launch returned `Status: ok` and `TotalTime: 2289 ms`. One post-launch `dumpsys meminfo` snapshot reported 108,460 KB PSS (not peak memory or a benchmark). No CPU, battery, camera, microphone capture, real biometric prompt, notification delivery, TalkBack/Switch Access, or participant usability verification was performed. Tests use synthetic/in-memory or temporary fixtures; no real financial records were entered.
- Local verification after test changes: debug build passed; JVM tests 59 passed, 0 failures; lint passed with 0 errors and 10 warnings. Full connected suite remains **failed** as reported above.

### Recovery findings

At the end of the previous test session, package absence indicated that prior app-private data could have been removed. The project manifest has `allowBackup=false`, and both backup-rule files exclude app-private database, files, preferences, and external storage. The device backup manager was enabled, but no Spendly backup set was found; no Spendly-prefixed shared-storage export was found. Recovery through the ordinary Android app-backup dataset appeared unlikely. The user authorized a fresh install for this current test session. The newly installed app is present; this does not establish recovery of prior data.

Do not install or restore over the phone as a recovery experiment. First have the owner inspect, without starting a restore, any pre-existing HONOR **Settings → System & updates → Backup & Restore → Data backup**, Device Clone, HONOR Cloud, or PC backup. Android documents an OEM-specific exception where some device-to-device transfers may still move app data when cloud backup is disabled, so `allowBackup=false` alone cannot rule out an existing HONOR transfer copy. Also check only user-selected document locations for prior `Spendly-*.pdf` or `Spendly-*.csv` exports. If any backup is found, preserve it and seek a safe copy/restore plan before changing the live phone. Exported reports are not a Room database backup and cannot automatically restore the ledger.

## Test setup and recording rules

- Obtain consent using [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md) before observing a participant.
- Use an isolated fresh test installation/device for tests needing first-run onboarding, destructive deletion, or test PIN setup. Do not reset a participant's normal installation.
- Enter only clearly synthetic examples, such as “Bus fare 80” or “Lunch 250”. Make it obvious they are test entries and remove them only from the isolated test installation after recording results.
- Never enter real account numbers, bank details, real budgets, or other people's financial information. Do not photograph real receipts.
- Receipt camera tests use a synthetic paper receipt with invented merchant and totals. Do not retain its image after the test; do not commit it.
- Voice tests use synthetic phrases. Explain that the installed Android speech service may use a remote service and could require internet. Only proceed after the participant explicitly accepts the app's consent prompt. Do not record or retain raw audio.
- Test biometric prompts using the consenting device owner's enrolled biometric; Spendly must not collect biometric data. Do not ask for or record a fingerprint, face image, PIN, or lock-screen credential.
- Do not record screen video, notifications, identifiers, or screenshots containing personal data. Capture only anonymized written observations unless separate, explicit consent and an approved secure storage plan exist.
- Stop immediately if the app exposes unrelated user data, appears to lose data, or could send/share information unexpectedly. Preserve the device state and file a defect; do not attempt destructive recovery.

## Physical-device checklist

For every test run record device model (or broad model family), Android version/API, screen dimensions/density if available, app build/commit, app language, app text-size preference, Android font scale, navigation mode, connectivity state, test case IDs, outcome, and anonymized defect IDs. Do not record the device serial, participant identity, PIN, or personal finance data.

### First run and language

- [ ] Fresh isolated test profile: launch, onboarding order, skip behavior, language choice and persisted preferences.
- [ ] English, Sinhala and Tamil: first launch, Home, Activity, Add Expense, Add Income, Goals, Profile, dialogs, errors, reminders, reports and export UI.
- [ ] Relaunch after force-stop and ordinary device restart; confirm language and preferences remain selected.
- [ ] Verify fonts, shaping, clipping, wrapping and mixed-script content on the device's installed fonts.

### Ledger and reports

- [ ] Add synthetic expense and income by keypad; edit and delete with the expected confirmation.
- [ ] Text entry and local category suggestion; edit the suggestion and review before save.
- [ ] Verify duplicate-submit protection by rapid repeated taps; confirm exactly one test transaction.
- [ ] Test a backdated item, long description, large LKR amount and category grouping.
- [ ] Daily, weekly, monthly, yearly, category, budget, savings and custom-period report screens; compare displayed totals against the same synthetic entries.
- [ ] Empty, loading and error states; report boundaries around local midnight and month/week changes.

### Camera, voice and assistant

- [ ] Camera permission requested only after camera action; take synthetic receipt, preview, retake/cancel, local OCR, manual correction and explicit save review.
- [ ] Photo Picker selection, replacement and cancellation; deny camera permission and verify manual entry remains available.
- [ ] Voice permission requested only on recording; listening, stop, cancel, retry, no-speech and unavailable-provider states.
- [ ] English/Sinhala/Tamil speech availability is determined from the actual installed recognition service; report unsupported language honestly. Test remote-processing consent only if a provider explicitly requires it and participant agrees.
- [ ] Penny questions use only the synthetic ledger; verify answer and empty-data distinction. Confirm hidden amounts, disabled Penny, history clearing, and that suggestions never silently write a transaction.

### Budgets, goals and garden

- [ ] Create/edit/delete overall and category budgets; weekly/monthly periods, thresholds, remaining and exceeded amounts.
- [ ] Record expenses that cross warning thresholds; verify warnings are non-blocking and avoid repeated notifications.
- [ ] Create/edit/delete a synthetic savings goal; add and withdraw contributions; review contribution history and completion behavior.
- [ ] Garden, streaks, achievements and no-spend check-ins derive from the isolated synthetic activity and do not invent awards.

### Security and notifications

- [ ] Set and confirm a test PIN in the isolated profile; incorrect PIN delays persist after process restart; change/disable only after authentication.
- [ ] Enrolled biometric success, cancellation, failure and PIN fallback on real hardware. Do not report biometric verification from emulator-only tests.
- [ ] Background/foreground, configured lock timeout, process recreation, notification deep link, active draft, and authentication gates.
- [ ] Daily reminder enabled/disabled and configured time; observe actual delivery, reboot/time-zone behavior, denied notification permission and battery restrictions. Record manufacturer-specific behavior and actual times; do not claim exact delivery.
- [ ] Budget warning notification preferences, duplicate suppression, tap behavior, and lock/deep-link protection.

### Export and external sharing

- [ ] Preview and export synthetic PDF and CSV to an Android document provider; cancel picker and handle provider failure.
- [ ] Open exported files in an installed external PDF viewer and spreadsheet app. Verify Sinhala/Tamil glyphs, pagination, CSV UTF-8 and formula-safe text.
- [ ] Exclude notes by default, respect hidden amounts, require explicit share confirmation, and confirm lock state prevents starting/continuing an export.
- [ ] Verify Share sheet recipients are user-selected and explain that any saved/shared copy is outside Spendly's app lock.
- [ ] Confirm temporary files are removed after cancel/failure/success where applicable. Never share the test reports externally.

### Accessibility and system integration

- [ ] Android Large text and largest supported system font scale; check Home large totals, Daily report two-column values, dialogs, long names and forms.
- [ ] TalkBack: headings, chart descriptions, labels, error announcements, action names, logical traversal, modal focus and focus return after dismissal.
- [ ] Switch Access scanning and activation; touch target sizes; hardware keyboard Tab/Enter/Escape and D-pad navigation where available.
- [ ] Android gesture and three-button navigation; status/navigation bar contrast and insets; keyboard open/dismiss, text-field visibility and scroll behavior.
- [ ] Light/dark/high-contrast/Simple/Reduce Motion preferences and Android font scaling; distinguish unavailable device capabilities.
- [ ] Rotate and background the app during a non-sensitive unsaved draft; verify expected state restoration and secure-screen behavior.

### Offline, startup, memory and battery

- [ ] With network disabled, launch and use ledger, reports, budgets, savings, local parsing, OCR with bundled Latin model, and Penny. Record only feature availability; do not infer speech provider offline support.
- [ ] Restart and force-stop; verify persistence of synthetic transactions and preferences.
- [ ] Record cold and warm launch conditions and elapsed times with a repeatable method; do not combine emulator and physical-device measurements.
- [ ] Observe long transaction lists, repeated navigation, OCR and large PDF/CSV export for visible stalls, crashes, thermal throttling or excessive memory use.
- [ ] Observe reminder and background battery behavior over a documented interval. A short session cannot establish battery savings; no wake-lock or battery-life claim without longer controlled measurement.

## Result recording

Use one anonymized run ID per device/session and [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md)'s task and defect forms. For this checklist mark each item Pass, Fail, Blocked, Not run, or Not applicable, and attach a defect ID when relevant. Record no success claim until the test is actually observed. Separate automated emulator results from physical-device and participant results.

## Outstanding physical checks before reconnect

Pending: determine whether any backup can recover data lost before this authorized fresh install; repeat testing on a dedicated isolated profile/device; resolve the three classes of connected-test failures before claiming a passing full suite; obtain usable per-test logs (Gradle still retrieved 0/63); actual notification delivery; physical camera/OCR; live speech-provider language support; real biometric fallback; TalkBack and Switch Access; OEM-specific permission/system UI; external document providers; comparative real-device memory/startup/battery measurements; and human usability sessions.

## Failure investigation continuation at reconnect — 2026-12-11

The saved report names the six failing methods: `AppSecurityTest.clockChecksRunOnlyWhenSecurityHasAnActiveDeadline`, `AppSecurityTest.biometricsRequirePinEnrollmentAndKeepPinFallbackAfterFailure`, `OnboardingTest.reminderWaitsForUnlockAndKeepsTheActiveDraftUntilDismissed`, `OnboardingTest.pendingReminderCannotOpenExpenseEntryUntilPinUnlocks`, `OnboardingTest.reportExportRequiresUnlockAndBlocksHiddenAmounts`, and `SpendlyShellTest.naturalTextRequiresClarificationAndOnlySavesTheConfirmedReview`.

- The two security waits expired at 15 seconds; the three onboarding UI waits expired at 6 seconds. These flows await state/text after using the production 600,000-iteration PBKDF2 PIN verifier. This makes insufficient physical-device wait budgets plausible, but does not prove a crypto or authentication defect. The corresponding checks now use bounded 45-second condition waits only after PIN work. No expected state or message was removed.
- The saved semantics tree proves the multiple-number clarification appeared. The later natural-text timeout occurred after editing the parsed amount and continuing: the tree showed the text-entry screen with the Tamil phrase focused, instead of review. The test now waits for the amount-edit form and explicitly closes the soft keyboard before Continue. Whether an IME/back dispatch or app navigation race caused the return remains unknown.
- After the Codex server restarted, ADB listed no connected device. The revised tests therefore have not been reproduced on the phone, and there is no current-session logcat capture. Previous Gradle logcat retrieval was 0/63; the previous direct crash-buffer check had no AndroidRuntime entry.
- `:app:compileDebugAndroidTestKotlin` passed after the revised test code. Debug/JVM/lint passed in the preceding local run (59 JVM tests; lint 0 errors/10 warnings) before the last narrow timeout edits. No connected test has run after these latest edits.

The device was subsequently reconnected and authorized; the following section supersedes the pending-verification statements above.

## HONOR test follow-up results — 2026-12-11

- Device authorization was `device`; model JDY-LX2, Android 16/API 36, system locale `en-LK`. The installed `com.spendly.app` resolved to `.MainActivity`. No uninstall or app-data clear was performed during this follow-up.
- All six previously failing tests passed in targeted runs. Security and reminder failures were bounded-wait synchronization issues: the production PIN verifier uses PBKDF2 with 600,000 iterations, and PIN flows on this device can exceed the old 6/15-second limits. Tests now await expected state transitions up to 45 seconds, only around PIN operations. No sleeps, expected states, or assertions were removed.
- The natural-text case now waits for the actual ViewModel `MultipleAmounts` issue and verifies the localized clarification, then edits the amount, closes the keyboard, reviews, confirms, and checks the persisted transaction. The exact assertion remains.
- The next full 63-test suite passed: **63 passed, 0 failed, 0 skipped**, on the same authorized phone. Gradle reported 10m27s and the XML suite duration was 589.234 seconds. It ran after both the IME dismissal correction and the explicit instrumentation activity cleanup. The earlier 62/63 full run and 1/1 isolated reruns remain historical evidence; this latest full run is the final result.
- The targeted biometric/PIN fallback test passed in 16.886 seconds end-to-end. This is test duration, not a direct PBKDF2 benchmark. The exact PIN computation latency was not isolated. Gradle logcat retrieval was 0/63; an active filtered logcat run during the natural-text test yielded no useful app-specific or crash diagnostic lines. No crash cause was established.
- The APK remained installed and a cold launch succeeded after testing (`Status: ok`; ActivityManager reported 2.375 seconds). No emulator was used.
- Latest instrumentation source compiled and final-tree Android lint passed with 0 errors and 10 warnings. Debug assembly and 59 JVM tests passed before the final test-only edits; production application source remained unchanged.

Outstanding: obtain a reliable per-test device log capture; isolate cryptographic PIN timing if needed; and perform camera/OCR, live speech, enrolled-biometric, actual notification, TalkBack/Switch Access and participant usability checks. Human-testing guidance remains in `USABILITY_TEST_PLAN.md`.
