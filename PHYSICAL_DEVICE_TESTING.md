# Physical Android device testing

## Status and scope

This document records Milestone 9.7.1 automated physical-device verification and ongoing Milestone 9.7.2 hardware/functionality checks on the HONOR JDY-LX2. The full 63/63 connected suite passed during 9.7.1. Subsequent focused 9.7.2 connected classes passed 3/3 receipt UI tests, 2/2 reminder tests and 5/5 export tests. Physical camera/OCR, app authentication, reminder delivery, offline paths, locale smoke checks, selected TalkBack routes, PDF and empty CSV export have also been observed as described below. Some tests remain blocked or inconclusive; no human usability session has been run. The current test install is retained by the connected-test configuration.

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

## Milestone 9.7.2 progress — synthetic receipt OCR — 2026-12-11

### Device and install

- Reconnected HONOR JDY-LX2, Android 16/API 36, 720 × 1612. ADB authorization is `device`. The Ubuntu user is in `plugdev` and the active USB node has a user ACL. The device serial is intentionally omitted.
- Existing `com.spendly.app` version 1.0 (versionCode 1, min SDK 24, target SDK 36) was installed before the OCR fix. The rebuilt debug APK was verified as the Android debug-signed package and installed with `adb install -r`; installation succeeded without uninstalling or clearing app data. Spendly cold-launched successfully afterward (ActivityManager `TotalTime` 2,303 ms). This is a single launch observation, not a benchmark.

### Camera and receipt OCR

| Check | Result | Evidence |
| --- | --- | --- |
| Open camera from receipt entry | Pass, owner observation | Android camera preview opened; no Spendly camera permission prompt appeared. The implementation uses `TakePicture` with a temporary FileProvider URI grant and does not declare `CAMERA`; this is consistent with delegating camera access to the camera app. The app's CAMERA AppOp remained `ignore`. |
| Cancel camera capture | Pass, owner observation + app-cache check | Owner cancelled in the camera app and returned to Spendly without a preview; no save was attempted. A subsequent app-owned `cache/receipt-camera` listing was empty. |
| Capture synthetic receipt and display preview | Pass, owner observation | Capture returned to Spendly and the preview was readable. No real receipt or personal data was used. |
| Rotate receipt preview | Pass, owner observation | With the synthetic receipt preview open, the owner rotated between portrait and landscape; the preview remained visible and usable, with no reported clipping or crash. |
| Retake then cancel | Pass, owner observation + app-cache check | Retake reopened the camera. After Back, the previous receipt preview remained visible and the app-owned receipt cache was empty. Keeping the previous preview when replacement capture is cancelled avoids discarding the existing usable result. |
| OCR text recognition before correction | Pass, owner observation | Merchant, item names, labels and numeric amounts were visible in recognized text. |
| Automatic total before correction | **Fail** | The expected LKR 340.00 was not extracted; Spendly showed “No labelled total was found. Take a clearer photo or enter the total manually.” No amount was saved. |
| Automatic total after correction | Pass, owner observation | On the rebuilt app, OCR showed merchant `TEST MART` and total LKR 340.00 with no OCR error or ambiguity warning. No transaction was saved. |
| Temporary camera image cleanup | Pass, technical check | After recognition and again after camera cancellation, `run-as com.spendly.app ls -A cache/receipt-camera` returned no files. |

### Defect and correction

Finding **M9.7.2-R1 (Medium)**: ML Kit's flattened `result.text` was passed to a parser that associated a total label only with text on the same line or the next text line. This failed on the observed receipt because the label and right-hand amount column were separated in recognized output. The receipt was safely left unresolved rather than assigned a guessed amount.

OCR now passes ML Kit line text and bounding boxes to the pure receipt interpreter. For a separated total, it associates numeric-only lines only when the amount is to the right of a recognized total label and on the same visual row. Multiple aligned values remain ambiguous; distant values are not used. Existing same-line/adjacent-line handling remains for OCR results without usable geometry. Manual correction and explicit transaction confirmation are unchanged.

### Verification

- `:app:testDebugUnitTest --tests com.spendly.app.domain.ledger.ReceiptInterpretationTest --offline --no-daemon --no-parallel --max-workers=2`: **11 tests, 0 failures, 0 errors, 0 skipped**.
- `:app:assembleDebug --offline --no-daemon --no-parallel --max-workers=2`: **BUILD SUCCESSFUL**.
- Full JVM suite after the correction: **64 tests, 0 failures, 0 errors, 0 skipped**. Android lint completed successfully with **0 errors and 10 warnings**.
- Updated APK install and application launch succeeded on the HONOR device. The physical two-column receipt retest passed from the owner's observation. No screenshot, camera image, OCR transcript, or device log was retained in the repository.

Still not tested at this point in the receipt correction follow-up: denial behavior inside the system camera app, additional synthetic ambiguity/currency receipts on device, speech recognition, biometric hardware, notifications, external report viewers, accessibility hardware, performance sampling, and human usability. Later hardware results are recorded in the sections below.

### Voice permission and device model check

The owner observed the Android microphone permission prompt only after tapping the voice microphone and granted the one-time permission. ADB showed `RECORD_AUDIO` granted with foreground app-op. The app then displayed: “The offline speech model or this language is not installed. Check your device speech settings or use text.” Android recognition services are present, but this does not prove an offline model for the active language is installed. No speech phrase was spoken. Voice recognition remains blocked/unverified for the active language; the owner tapped Use text and confirmed manual text entry opened without saving an expense.

### PIN protection on hardware

The owner confirmed PIN protection was disabled before testing, then created a temporary Spendly-only PIN without disclosing it. Lock now followed by the correct PIN unlocked the app. One and two incorrect PIN attempts were rejected without delay; the third was rejected and an approximately five-second wait was enforced. The correct temporary PIN unlocked Spendly after the wait. The owner reported biometric setup and unlock succeeded through Android's system prompt. Cancelling the biometric prompt left the app locked; the PIN fallback then unlocked it. The selected inactivity timeout was one minute; after about 70 seconds in the background, returning from Recents showed the lock screen before app content. ADB force-stopped and relaunched Spendly without clearing data, and the owner reported the lock screen appeared before financial content. The owner then restored the original PIN-off/biometrics-off setting. No PIN or biometric information was recorded. Notification-tap entry while locked remains untested.

### Daily reminder delivery — 2026-12-12

The owner confirmed Android notification permission, the Spendly master switch, daily reminder preference, and the daily channel were enabled. The saved reminder time was originally 8:00 PM. For a controlled check, it was temporarily changed to 9:25 AM, toggled off/on, then saved at 9:35 AM. ADB showed one active `RTC_WAKEUP` alarm targeted at 9:35 Asia/Colombo. ADB observed the posted daily notification at 9:35:27. The owner found it in the notification shade and saw an app-icon badge, but no heads-up banner. Delivery and notification-shade presence passed; banner presentation was not observed. The owner attempted to tap it for the locked-route test, but reported it had disappeared before the tap. No navigation/authentication result was observed; that test is blocked. The owner restored the original enabled 8:00 PM preference, and ADB confirmed one active alarm for 2026-12-12 20:00 Asia/Colombo.

The connected notification regression now tests a stale PendingIntent after its AlarmManager entry is canceled. Final focused class result: **2/2 passed**. A first implementation attempt failed its stable PendingIntent identity assertion; the correction now reuses the existing token and reschedules it. After test cleanup, a cold app launch restored one active 20:00 alarm. The test runner reported it could not retrieve logcat for either test; test outcomes came from instrumentation reports.

### Offline core paths — 2026-12-12

With Wi-Fi off and ADB-confirmed `Active default network: none`, the owner tested text expense parsing offline. “Offline test bus fare 80” produced LKR 80.00 and recommended Transport without selecting it. The owner explicitly selected Transport, supplied the unique note `OFFLINE M9.7.2 TEST`, checked today's date, and saved once. After a data-preserving app process restart, the exact synthetic expense appeared in Activity and was then deleted. Reports, Budget, and Savings screens opened without a network error or crash. Penny answered “How much did I spend this month?” offline; the owner observed it created no transaction. Add Income saved directly from its editable form, without a separate second review screen; the owner found and deleted the unique `OFFLINE INCOME DRAFT TEST` income. Mobile data was restored to enabled, Wi-Fi remained off, airplane mode remained off, and ADB confirmed an active default network. The added income was not characterized as a defect: source flow routes income directly from the editable form to save.

### Locale rendering check — 2026-12-12

The original Spendly language was English. The owner temporarily switched to Sinhala and Tamil, checked Home and Add Expense, and reported labels rendered without missing glyphs or clipping. The owner restored English and confirmed it returned. This was an owner observation on these screens only; dialogs, long translations, reports, and every route were not verified visually in this pass.

### Large text smoke check — 2026-12-12

The owner reported Home and Add Expense remained readable without clipping or overlap after changing Spendly's in-app text-size preference from its original Small setting to Large, then restored Small. This checks only those two screens. ADB reported Android system `font_scale=1.0`; increased system font scaling and other routes remain unverified.

ADB first reported TalkBack disabled; after the owner enabled it, ADB confirmed the TalkBack service registered. The owner swiped through Home and reported focus order seemed clear, then checked Add Expense and reported its fields and buttons were announced clearly. On Reports, the owner reported the chart/empty-state meaning was announced clearly. Other routes remain unverified. TalkBack was restored to off, confirmed by ADB. ADB package inventory contained no Switch Access service; Switch Access remains untested/unavailable in the current device setup.

### PDF export — 2026-12-12

The first WPS format error was for a zero-byte picker placeholder; the owner had not yet tapped Spendly's separate **Save to selected file** action. On the completed save to top-level local Downloads, the owner observed **Report saved**. ADB retrieved `Spendly-calendar-2026-12-12.pdf` only to `/tmp` for structural inspection: 91,979 bytes, PDF 1.4, one A4 page; `qpdf --check` found no syntax or stream-encoding errors, and `pdfinfo` parsed it. The owner opened this verified file in WPS successfully. No report contents were displayed to the assistant or shared. CSV output, Sharesheet, cancellation, and hidden-amount restrictions remain unverified.

The owner then explicitly selected CSV and completed Spendly's **Save to selected file** action to top-level local Downloads. ADB retrieved the named file only to `/tmp`; it was 69 bytes, UTF-8 with BOM and CRLF, and parsed as one five-column header row for an empty calendar report. The owner opened it in WPS and reported it appeared as a table. A focused `ReportExportFilesTest` run later passed **5/5** on the HONOR, including synthetic CSV formula-neutralization, PDF pagination/multilingual text, SAF deferred-write and interruption coverage. Gradle could not retrieve logcat for 0/5 test cases.

For the populated CSV follow-up, the owner reported **Report saved** and that Files lists `Spendly-populated-2026-12-12.csv` at 110 bytes in the on-device Downloads root. ADB and the local Downloads document picker did not locate that exact file. A read-only database probe found no transaction matching the expected unique LKR 1.23 test marker, so it is not established that the intended synthetic row was included in the report. The file was not opened in WPS; physical row and formula-literal handling remain **inconclusive**. Do not treat this as a confirmed export defect. No report was shared. Automated formula-neutralization coverage passed in the focused connected export test class, but does not validate this inaccessible file.

### Merchant-to-review correction follow-up — 2026-12-11

The owner subsequently reported that the Review form contained `Tea` instead of the expected `TEST MART`, while LKR 340.00 remained correct. No transaction had yet been saved at that point. The Figma Review frame (92:2621) has `Note (optional)` rather than a distinct merchant field. Spendly's receipt-specific `Merchant or note (optional)` label and prefill of an extracted merchant into that editable note are intentional; the false `Tea` merchant was not.

The merchant parser previously selected the first plausible line in flattened OCR text. It now prefers the highest plausible positioned header line and rejects a candidate that shares a visual row with a numeric price. If line bounds are missing, it leaves the merchant suggestion empty. Regression cases prove `TEST MART` wins over a flattened leading `Tea` item and that a priced item alone is not promoted.

Post-fix verification: focused receipt parser tests **13/13 passed**; complete JVM suite **66/66 passed**; `ReceiptUiTest` **3/3 passed** on the HONOR, including merchant-to-review-note mapping; lint **0 errors / 10 warnings**; debug APK assembly, `adb install -r`, and cold launch passed. This focused integration run is not a full 63-test connected regression run. The owner retested physical OCR on the rebuilt APK and observed **TEST MART, LKR 340.00, no warning**, then confirmed the editable Review form shows **TEST MART** and **LKR 340.00**. The synthetic receipt had no date; Spendly required a date and the owner manually selected today. The owner explicitly saved the uniquely marked synthetic LKR 340.00 expense and confirmed its deletion afterward. The owner also cancelled a subsequent camera capture and returned without a preview; the app receipt cache was empty afterward.

## M9.7.3 accessibility and usability audit

On the connected HONOR JDY-LX2 / Android 16 API 36, ADB confirmed the device authorized, TalkBack disabled after the earlier owner walkthrough, no Switch Access service installed, and system font scale 1.0. The audit uses synthetic in-memory Compose tests for localized labels, semantic roles, target sizes, narrow layouts, system-font scaling simulation, keyboard actions and focus order. An earlier 69-test full run completed 57 passed / 12 failed / 0 skipped because UI waits reported no Compose hierarchy in 11 `OnboardingTest` methods and one `ReceiptUiTest` method; the runner retrieved logcat for 0/69. The 13-test onboarding class then passed 13/13, the affected receipt test passed 1/1, and the subsequent complete suite passed 69/69 with no failures or skips (9m21s). The exact trigger of the initial hierarchy loss remains unconfirmed; it did not reproduce in the targeted or final full runs. These automated checks do not substitute for physical spoken traversal, Switch Access, changed OS font scale, or participant observation. See [ACCESSIBILITY_USABILITY_AUDIT.md](ACCESSIBILITY_USABILITY_AUDIT.md) for current test results and the human checklist. Existing phone financial data was not read or altered.

## Milestone 9.7.4 final regression run — 2026-12-13

The HONOR JDY-LX2 remained authorized on Android 16 / API 36. Spendly was installed before and after instrumentation; package resolution returned `.MainActivity`, and a post-test launch returned `Status: ok`. The final full `connectedDebugAndroidTest` run passed **70/70, 0 failures, 0 skipped** in 8m26s Gradle time. The first attempt in this audit had two failures (67/69); both failed tests passed in isolation. The transaction test now dismisses the keyboard and verifies the Review screen and empty synthetic repository before saving. The English amount-layout test now waits for each report destination. The final complete run passed with those corrections. No app data clear, uninstall, unrelated phone data access or real financial record was used. Per-test logcat retrieval was 0/70.

After the suite, ADB measured one 2,413 ms cold process launch, one non-measurable warm foreground attempt (19 ms WaitTime but `TotalTime: 0` and unknown launch state), a point memory snapshot of 113,104 KiB PSS / 192,336 KiB RSS / 606 KiB swap PSS, and a transient immediate CPU sample. These are descriptive and are not evidence of sustained performance or battery gains. Exact conditions and limitations are in `PERFORMANCE_AUDIT.md` and `FINAL_REGRESSION_REPORT.md`.

The new synthetic populated CSV file regression passed within the suite, checking exact transaction values, note opt-out and formula neutralization. It did not retrieve the earlier owner-reported Downloads file. Subsequent owner checks documented below verified a separate populated SAF CSV, Sharesheet cancellation, locked reminder with active draft, largest Android font size on Home/Report, representative TalkBack export-dialog focus, and theme/hidden-amount behavior. Full TalkBack/Switch Access, physical keyboard, notification reboot/time-zone behavior, external camera-provider denial/recovery, provider-supported live speech and participant usability remain on the human checklist in `RELEASE_READINESS.md` and `USABILITY_TEST_PLAN.md`.

## Release-readiness owner checks — 2026-12-13

The owner completed these additional physical checks on the HONOR JDY-LX2 / Android 16 / API 36. No screenshots or personal financial contents were collected.

| Check | Actual observation | Result / limits |
|---|---|---|
| Android system font scaling | Starting `font_scale` was 1.0. At the largest Android font setting, Home and the daily Report remained readable with no clipping or overlap. ADB confirmed the original 1.0 setting was restored. | Passed for those two screens; this is not a full-screen scaling audit. |
| Populated CSV with formula-like note | A synthetic LKR 1.23 expense with note `=1+1` was saved, exported through SAF with notes enabled, and opened in a spreadsheet. The owner reported the row/value appeared and the note remained literal rather than evaluating. | Passed as owner-observed; file bytes were not retrieved for independent inspection. The exact synthetic entry was deleted afterward. |
| CSV note exclusion | A second export with Include notes disabled was opened in the spreadsheet. The owner reported the transaction row/value remained and the marker note was absent. | Passed as owner-observed; no file was shared or copied to the repository. |
| Sharesheet consent and cancellation | Starting from an empty report, the owner observed Spendly's confirmation and Android Sharesheet, pressed Back, and returned to Spendly without selecting a receiver. | Passed for chooser presentation/cancellation; no external delivery was attempted. |
| Locked reminder with active draft | With a temporary PIN enabled, the owner backgrounded an active synthetic expense review draft until the app locked. Tapping the scheduled reminder showed authentication first; after unlock the draft remained. Dismissing the draft then opened Add Expense from the queued reminder. | Passed as owner-observed on this device. Settings restoration was requested separately; see final state below. |
| Reminder after reboot | The owner rebooted and unlocked the phone without opening Spendly. ADB then showed exactly one `DAILY_REMINDER` RTC_WAKEUP for 20:00 local time with a one-hour delivery window. | Passed for one reboot/reschedule on this device. This verifies alarm restoration, not notification delivery after reboot or all OEM battery states. |
| Reminder after time-zone identifier change | The first attempt did not change Android's setting: ADB still showed auto time zone on and `Asia/Colombo`, so it was not counted as a pass. On retry, the owner visibly turned auto time zone off while leaving automatic clock time on, then selected `Asia/Kolkata` (same UTC+05:30 offset). ADB confirmed the property changed and showed one Spendly RTC_WAKEUP at 20:00. The owner restored automatic time zone; ADB then confirmed `Asia/Colombo`, auto time zone on, and exactly one active reminder alarm at 20:00. | Passed for same-offset zone change and restoration. No different-offset/DST transition or notification delivery under OEM battery restrictions was tested. |
| HONOR background-restriction reminder delivery | Baseline App launch controls were reported On. The owner temporarily set Run in background Off while keeping Auto-launch and Secondary launch On, then scheduled a synthetic reminder for 12:47. ADB at 12:39 showed the RTC_WAKEUP and a ~5m34s flex window; at 12:48 it was still pending. By 12:54 the alarm had advanced to the next day and notification stats recorded one Spendly notification posted. At about 12:57 the owner observed the Spendly notification in the shade. The owner then reported restoring app-launch controls to On and confirmed the reminder settings screen showed enabled at 20:00. | Delivery observed under this restriction within roughly seven minutes of the target; no exact-time claim. Manage automatically's temporary state was not reported. Before opening Spendly to inspect the restored preference, ADB showed the next-day 12:47 alarm. Opening Spendly should reconcile on resume, but the device disconnected before post-open ADB verification; final alarm schedule remains unverified. |
| TalkBack representative report/export route | The owner used TalkBack to open Reports → Export → Share, listened to Spendly's confirmation and actions, cancelled, and confirmed focus returned to a usable Spendly control. | Passed for this representative route/dialog. ADB later confirmed TalkBack was disabled. This is not a full-app traversal. |
| Dark/light appearance | The owner switched to the opposite Light/Dark appearance and inspected Home, Activity, and Reports; both were readable and status cues were understandable. The original theme was restored. | Passed on these representative screens; high-contrast mode and full-screen contrast remain separate. |
| High-contrast appearance | The owner enabled Spendly High contrast and inspected Home, Add Expense, and Reports; reported readable content and clearer boundaries/status cues, then restored the previous preference. | Passed on these representative screens. |
| Hidden-amount export restriction | With Hide amounts enabled, the owner reported Home/report amounts were masked and Export showed the hidden-amount notice with no Save/Share controls. The prior preference was restored. | Passed as owner-observed; no report was generated or shared. |
| Sinhala wording review | The owner reviewed Home, Add Expense, Reports, and Profile/Privacy in Sinhala, reported the wording natural and clear, and restored English. | Passed as owner-reported for these screens; not a professional translation or pronunciation review. Tamil review remains. |
| Tamil wording review | The owner reviewed Home, Add Expense, Reports, and Profile/Privacy in Tamil and reported it natural and clear. The owner then restored English. | Passed as owner-reported for these screens; not a professional translation or pronunciation review. |

The earlier populated-CSV attempt on 2026-12-12 remains historically inconclusive; the separate, repeated check above provides a successful owner-observed path and does not retroactively change that earlier attempt's result. Full-app TalkBack/Switch Access, physical keyboard navigation, external camera-provider denial, provider-supported live speech, different-offset/DST reminder behavior, OEM battery restriction behavior, professional language review and participant usability remain untested. One reboot and one same-offset zone change passed the limited checks recorded below.

After the locked-reminder test, the owner confirmed restoring the original app settings: Application Lock off, biometrics off, and the daily reminder enabled at 8:00 PM; the master Notifications setting remained enabled.

ADB `dumpsys alarm` after restoration showed one Spendly `DAILY_REMINDER` RTC_WAKEUP scheduled for 20:00 local device time with a one-hour delivery window. The owner had earlier observed the reminder in the notification shade, and the locked-reminder test also required tapping a delivered notification. The post-reboot and same-offset zone-change alarm checks are described above; they verify alarm restoration, not notification delivery immediately after reboot, exact-time delivery, DST/different-offset behavior, or OEM battery-policy behavior. No heads-up banner was observed in the earlier delivery run.

Read-only battery diagnostics found no explicit Doze whitelist entry for Spendly; AppOps reported `RUN_ANY_IN_BACKGROUND` as default/allow and the standby-bucket command returned numeric `20`. These point-in-time values are not a measurement of Honor's proprietary power policy or long-term notification delivery. No battery optimization setting was changed.

The application uses Android's `TakePicture` activity-result contract and does not declare the `CAMERA` permission; this is verified in the current manifest/source and matches the owner's observation that the system camera preview opened without a Spendly permission prompt. Spendly-side CAMERA denial is therefore not applicable. Denial/retry behavior inside the external camera provider has not been tested. The owner previously saw the offline speech-model-not-installed warning and successfully used the manual text fallback; live speech recognition was not verified, and no remote-recognition consent was granted in this audit. ADB input diagnostics found no external physical keyboard attached, and the device has no installed Switch Access service.
