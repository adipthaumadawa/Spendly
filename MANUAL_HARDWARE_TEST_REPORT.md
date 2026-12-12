# Manual hardware test report

**Status:** In progress — Milestone 9.7.2
**Date:** 2026-12-11 to 2026-12-12
**Device:** HONOR JDY-LX2, Android 16 / API 36, 720 × 1612
**Test app:** `com.spendly.app` 1.0, debug build
**Data policy:** Synthetic receipt only; no real financial information. One uniquely marked synthetic LKR 340.00 expense was explicitly saved to verify confirmation and then deleted by the owner. The owner confirmed the exact marked entry was removed. No receipt image, OCR transcript, screenshot, device serial or private log was retained.

## Session setup

- ADB initially found the USB device without a debugging interface. After reconnecting and enabling the phone's USB debugging/data mode, ADB listed the device as authorized. Ubuntu permissions were adequate: the account is in `plugdev` and the current USB node had an account ACL.
- Spendly was already installed. The updated debug APK was installed with `adb install -r`, not by uninstalling or clearing application data. The update succeeded and `MainActivity` cold-launched successfully. Version metadata remained 1.0 / versionCode 1.
- The APK is debug signed. Do not distribute it as a release build.

## Receipt scanning and OCR

| Test | Expected result | Actual observation / evidence | Status |
| --- | --- | --- | --- |
| Enter receipt scan and launch camera | Camera preview opens; no unnecessary Spendly camera permission | Owner observed the camera preview opened without a permission prompt. Source review confirms `TakePicture` delegates capture to Android's camera app using a temporary FileProvider URI grant; Spendly does not declare `CAMERA`. The app's CAMERA AppOp was `ignore`. | Pass |
| Cancel camera capture | Return to Spendly without a receipt preview | Owner cancelled in the camera app and observed Spendly return without a preview; no save was attempted. A subsequent app-owned `cache/receipt-camera` listing was empty, so no captured image remained. | Pass |
| Capture synthetic receipt | Return to Spendly with readable preview | Owner observed successful capture and readable preview. | Pass |
| Rotate receipt preview | Preview remains visible and usable in portrait and landscape | Owner rotated the phone between portrait and landscape while the synthetic receipt preview was open; it remained visible and usable without a reported crash or clipping. | Pass (owner observation) |
| Retake then cancel | Reopen camera; cancellation preserves the prior usable preview and cleans the replacement capture | Owner tapped the retake control, observed the camera reopen, then pressed Back. The prior receipt preview remained visible. The app-owned receipt cache was empty afterward. This preserves the previous result when a replacement is cancelled. | Pass (owner observation + app-cache check) |
| First automatic total extraction | Correctly extract LKR 340.00 | Failed safely. OCR recognized `TEST MART`, item text, labels and numbers, but Spendly displayed “No labelled total was found. Take a clearer photo or enter the total manually.” No transaction was saved. | Fail (corrected) |
| Two-column parser correction | Associate only an amount geometrically aligned with a total label | ML Kit line bounding boxes are now passed to the parser. A value is eligible only when numeric, to the right of the total label, and on the same visual row. Multiple candidates stay ambiguous; distant amounts are not selected. | Implemented |
| Rebuilt app OCR retest | Extract TEST MART and LKR 340.00 without ambiguity | Owner observed `TEST MART`, LKR 340.00 and no OCR error/ambiguity warning. No transaction was saved. | Pass |
| Receipt Review field mapping, before correction | Prefill the receipt merchant in the editable receipt note field | Owner observed amount LKR 340.00 but `Tea` in the merchant/description field instead of `TEST MART`. No transaction was saved. | Fail (corrected) |
| Merchant OCR retest after correction | Extract `TEST MART` and LKR 340.00 without warning | Owner observed `TEST MART`, LKR 340.00, and no warning on the rebuilt app. Stopped at OCR result; no transaction saved. | Pass |
| Receipt Review-note transfer after correction | Prefill the correct merchant and amount in the editable review | Owner observed amount LKR 340.00 and merchant/note `TEST MART`. No transaction was saved. | Pass |
| Unknown receipt date validation | Require a user-selected valid date when OCR has no date | Save was blocked with “Choose today or an earlier date”; the synthetic receipt has no date, and no date was inferred. Owner selected today explicitly. | Pass |
| Explicit save confirmation | Save only after user confirmation of the edited synthetic expense | Owner selected Food, changed note to `TEST MART 9.7.2 OCR TEST`, manually selected today, and confirmed Save Expense for LKR 340.00. Owner reported save succeeded. | Pass |
| Synthetic test-data cleanup | Remove only the exact synthetic entry created for the save test | Owner located and deleted the exact `TEST MART 9.7.2 OCR TEST` LKR 340.00 entry, then confirmed deletion. | Pass (owner observation) |
| Temporary camera image cleanup | Temporary camera image is removed after decode or cancellation | `run-as` listings of `cache/receipt-camera` after OCR and after camera cancellation returned no files. | Pass |

## Voice recognition — device availability check

| Test | Expected result | Actual observation / evidence | Status |
| --- | --- | --- | --- |
| Microphone permission timing | Ask only after the user taps the microphone | Owner observed the Android permission prompt after tapping the mic and granted it. ADB confirms `RECORD_AUDIO` is granted with a one-time grant and the app-op is foreground. | Pass |
| On-device recognition availability | Use an installed offline speech model or clearly offer text fallback | The app displayed: “The offline speech model or this language is not installed. Check your device speech settings or use text.” ADB found Android recognition services, but this does not establish that a Sinhala/English/Tamil model is installed. No phrase was spoken or sent for recognition. | Blocked (required model/language unavailable) |
| Manual text fallback | Open manual entry when voice recognition is unavailable | Owner tapped Use text and observed manual text expense entry open; no expense was saved. | Pass (owner observation) |

## Application lock baseline

| Test | Expected result | Actual observation / evidence | Status |
| --- | --- | --- | --- |
| Read current Spendly PIN setting | Report existing state without changing it | Owner opened Profile → Privacy & Security → Application Lock and observed PIN protection disabled. No security preference was changed during this baseline check. | Observed |
| Create and confirm temporary Spendly PIN | Enable app PIN without reusing or disclosing device PIN | Owner enabled PIN protection and reported that setup succeeded. The PIN was entered only on the device and was not shared. | Pass (owner observation) |
| Correct PIN unlock | Return from the lock screen only after correct verification | Owner tapped Lock now, entered the temporary Spendly test PIN, and reported Spendly unlocked. No PIN value was recorded. | Pass (owner observation) |
| Incorrect PIN rejection | Remain locked and reject a wrong value | Owner entered one deliberately incorrect value and reported Spendly rejected it and remained locked. Retry-delay timing was not yet exercised at this point. | Pass (owner observation) |
| Second incorrect PIN attempt | Reject the second wrong value without throttling | Owner reported the second wrong value was rejected, the app remained locked, and no delay appeared. | Pass (owner observation) |
| Third incorrect PIN retry delay | Reject the third wrong value and enforce the first delay | Owner reported the wrong value was rejected and Spendly enforced an approximately five-second wait. | Pass (owner observation) |
| Unlock after retry delay | Allow correct PIN after the delay expires | Owner reported Spendly unlocked after the retry timer expired and the correct temporary PIN was entered. | Pass (owner observation) |
| Biometric availability | Read app-reported hardware/enrollment readiness without enabling it | Owner observed the Use biometrics toggle was available and off. Availability alone does not verify fingerprint authentication. | Observed |
| Biometric enrollment | Enable biometric unlock through Android's system prompt after Spendly PIN verification | Owner reported biometric setup succeeded. No biometric information was collected or recorded. | Pass (owner observation) |
| Biometric unlock | Unlock through Android's biometric prompt | Owner tapped Lock now, completed the Android biometric prompt, and reported that Spendly unlocked. No biometric information was collected or recorded. | Pass (owner observation) |
| Biometric cancellation and PIN fallback | Remain locked after cancel and allow PIN fallback | Owner cancelled Android's biometric prompt, reported Spendly stayed locked, then used the temporary Spendly PIN to unlock. | Pass (owner observation) |
| Inactivity timeout setting | Read configured timeout without changing it | Owner observed the selected setting was 1 minute. | Observed |
| Restore original authentication settings | Return test phone to the PIN-off/biometrics-off baseline | Owner reported both Spendly App Lock and Use biometrics are disabled again after the temporary security tests. No PIN value was recorded. | Pass (owner observation) |
| Background and return after inactivity | Lock after the configured 1-minute timeout | Owner left Spendly in the background for about 70 seconds, reopened it from Recents, and reported the lock screen appeared before app content. | Pass (owner observation) |
| Process restart while PIN enabled | Require authentication before financial screens after process recreation | After the owner unlocked, ADB force-stopped only `com.spendly.app` and relaunched `MainActivity` (no data clear); owner reported the lock screen appeared before financial content. | Pass (technical restart + owner observation) |

## Notifications — reminder delivery

The owner confirmed Android notification permission, the app-level master switch, and the daily reminder were enabled. ADB showed the daily channel enabled. The original saved time was 8:00 PM; for a controlled delivery observation, the owner temporarily changed it to 9:25 AM, disabled and re-enabled it, then set it to 9:35 AM. At 9:33 AM Asia/Colombo, ADB showed one active `RTC_WAKEUP` alarm for 9:35 AM. ADB first showed the active daily notification at 9:35:27. The owner found it in the notification shade and saw a red “1” badge on the app icon, but did not see a heads-up banner. Thus notification posting and tray visibility passed by owner observation; heads-up presentation was not observed. The owner restored the original 8:00 PM preference, which was later verified as an active alarm.

The owner attempted the locked-notification tap check, but reported that the notification had disappeared before it could be tapped. No route, lock-gate, or Add Expense result was observed; this check is **blocked**, not passed. The owner restored 8:00 PM with reminders still enabled. After instrumentation cleanup, the app cold-launched without data clearing and ADB showed one active `RTC_WAKEUP` alarm for 2026-12-12 20:00 Asia/Colombo.

**M9.7.2-R3 — Medium, reminder scheduling reconciliation:** Source review found that a `PendingIntent` token could be treated as proof an alarm remained active. A canceled alarm can leave the token available, so a preserve-existing path may return without scheduling the alarm. Reconciliation now reuses the token but always calls `AlarmManager.setAndAllowWhileIdle`; disabled/unavailable states cancel it. The connected regression deliberately cancels only the alarm while keeping the token, verifies no active reminder, then verifies reconciliation restores exactly one active reminder. The first iteration canceled/recreated the token and failed the stable-identity assertion; the implementation was adjusted to reuse it. Final focused `NotificationPreferencesTest` passed 2/2. ADB after a cold app launch showed one active 20:00 reminder. This does not establish notification-tap navigation while locked.

## Offline core paths

Phone connectivity was recorded before the check: Wi-Fi off, airplane mode off, mobile data connected. ADB disabled mobile data; Wi-Fi remained off, airplane mode remained off, and the active default network became `none`. The owner entered “Offline test bus fare 80” and observed amount LKR 80.00 with Transport recommended but not selected. This confirms local parsing and recommendation without auto-selecting the category. The owner selected Transport, set note `OFFLINE M9.7.2 TEST`, confirmed today's date and LKR 80.00, then reported one explicit save succeeded offline. After an ADB force-stop/relaunch without data clearing, the owner found the exact entry in Activity, confirming persistence, then reported deleting that exact entry. The owner reported Reports, Budget and Savings screens opened offline; Penny answered the month-spending question offline and the owner observed no transaction was created. The owner also entered a synthetic income with note `OFFLINE INCOME DRAFT TEST`; the app saved directly from its editable Add Income form, then the owner found and deleted that exact income. Source behavior confirms Add Income uses direct save from the editable form, not a second confirmation screen. Mobile data was re-enabled; ADB shows the setting enabled and an active default network, while Wi-Fi and airplane mode returned to their original states.

## Locale rendering — owner observation

The original Spendly language was English. The owner switched to Sinhala and then Tamil, and reported Home and Add Expense labels rendered with correct glyphs and without clipping in both languages. The owner then restored English and confirmed it returned. This checks only the inspected screens; dialogs, long strings, reports, and other routes were not visually reviewed in this pass.

### Large text — owner observation

The original in-app text-size preference was Small. The owner changed it to Large and reported Home and Add Expense remained readable without clipping or overlap, then restored Small. Other routes remain unverified. Android system font scale was 1.0 when checked through ADB; this in-app preference check does not establish behavior at increased system font scaling.

### TalkBack — owner observation

ADB initially reported `accessibility_enabled=0`; after the owner enabled it, ADB confirmed `com.google.android.marvin.talkback.TalkBackService` registered. The owner swiped through Home and reported the focus order seemed clear, then opened Add Expense and reported its fields and buttons were announced clearly. On Reports, the owner reported the chart/empty-state meaning was announced clearly. Other routes remain unchecked. No spoken financial amount was reported. The owner restored TalkBack to off; ADB then reported `accessibility_enabled=0` and no enabled accessibility service. No Switch Access package was found in the package inventory, so that check is unavailable on this device as currently configured.

### Defect classification and correction

**PDF export — passed:** The first WPS error was for a zero-byte document-picker placeholder because the app-level save action had not yet been used. On the completed flow, the owner selected top-level local Downloads, returned to Spendly, tapped **Save to selected file**, and observed **Report saved**. ADB pulled `Spendly-calendar-2026-12-12.pdf` to `/tmp` for inspection; it was **91,979 bytes**, PDF 1.4, one A4 page. `qpdf --check` reported no syntax or stream-encoding errors, and `pdfinfo` parsed the page metadata. The owner then opened this verified PDF in WPS successfully. No report contents were displayed to the assistant or shared.

**CSV export — empty-report check passed:** The owner explicitly selected CSV, saved to top-level local Downloads, returned to Spendly, tapped **Save to selected file**, and observed **Report saved**. ADB pulled `Spendly-calendar-2026-12-12.csv` to `/tmp` without printing its contents. It was **69 bytes**, UTF-8 with BOM, CRLF line endings, and parsed as one five-column header row, consistent with an empty calendar report. The owner opened it in WPS and reported it appeared as a table. No report was shared.

**Populated CSV — save observed, contents unverified:** The owner reported **Report saved** and that Android Files listed `Spendly-populated-2026-12-12.csv` as **110 bytes** in the on-device Downloads root. ADB could not locate or read that exact file, and a read-only app-database check found no transaction matching the expected unique LKR 1.23 test marker. Therefore it is not established that the intended populated test row was present in the report, nor that this particular file contains the expected row or formula-safe note. The CSV was not opened in WPS and no report was shared. Treat this as **inconclusive**, not a confirmed export defect. Independently, the focused `ReportExportFilesTest` instrumentation class passed **5/5** on the physical device, covering synthetic CSV formula neutralization, UTF-8 and export permission/cancellation paths; the runner could not retrieve logcat for 0/5 cases. That automated fixture result does not validate the inaccessible on-device file.

**M9.7.2-R1 — Medium:** The prior interpreter consumed flattened OCR text and only checked the same text line or the immediately following line after a total label. The physical receipt's label and amount appeared in separate columns, so the amount was missed. The parser did not guess or save an amount, but required manual entry.

The OCR layer now provides ML Kit text lines with bounding boxes. A separated amount is associated only through same-row/right-side geometry. If multiple amounts align, the result remains ambiguous; if geometry cannot establish an association, the parser does not select a value. Existing manual correction and explicit confirmation behavior remain in place.

**M9.7.2-R2 — Medium:** Receipt merchant extraction selected the first plausible text line from the first five flattened OCR lines. A purchased item such as `Tea`, when recognized separately from its right-hand price, met that rule and was copied into the receipt note. Source review confirms `prepareReceiptReview` intentionally maps a verified merchant into the editable note; it does not have a dedicated merchant database field. The final Figma [Receipt frame 92:2561](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2561) and [Review frame 92:2621](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2621) show the receipt scan flow and a `Note (optional)` field, not a separate merchant field. Spendly's receipt-specific `Merchant or note (optional)` label and merchant-to-note prefill are intentional adaptations of that field semantics.

Merchant extraction now prefers the topmost plausible OCR header by bounding-box position and excludes text aligned with a numeric price on the same row. When production OCR provides no usable bounds, it leaves the merchant suggestion blank. Regression coverage asserts the header wins over a flattened first item line, a priced item is not suggested as merchant, and the verified merchant reaches the review note. The owner retested the corrected APK and observed `TEST MART`, LKR 340.00 without a warning, then confirmed both in the editable Review form.

## Automated verification for this correction

- After the merchant correction, the focused receipt parser suite passed **13/13**, and the full JVM suite passed **66/66** (0 failures/errors/skips). Android lint completed with **0 errors and 10 warnings**.
- The focused connected `ReceiptUiTest` class passed **3/3** on the HONOR (0 failures/skips), including a new assertion that the recognized header merchant is prefilled into the editable review note. The tests use synthetic receipt imagery and an in-memory Room database.
- `:app:assembleDebug` passed; the rebuilt APK installed via `adb install -r`; package installation and cold launch passed. Existing app data was not cleared.
- The physical OCR and Review-note retests passed by owner observation (`TEST MART`, LKR 340.00, no warning). The owner selected today's date, explicitly saved the uniquely marked synthetic expense, then confirmed its deletion. The earlier 63/63 physical suite predates these production changes and is not counted as post-change full-suite verification.

## Remaining device and human checks

- **Speech:** blocked for the device's active locale/model. No phrase was spoken. Other language models and remote-recognition consent behavior were not tested.
- **Notifications:** one daily reminder was observed in the shade; no heads-up banner was observed. It disappeared before the locked notification tap, so route/auth behavior remains blocked. Reboot rescheduling and budget notification presentation were not tested.
- **Export:** PDF save, structural validation (91,979 bytes, PDF 1.4, one A4 page, qpdf check clean), and WPS opening passed. CSV empty-report save, UTF-8/BOM/CRLF parsing, and WPS table opening passed. The owner reports a populated CSV is listed as 110 bytes, but ADB could not retrieve it and the expected marker was absent from a read-only app-database probe; that physical populated-file flow is inconclusive. The focused physical `ReportExportFilesTest` passed **5/5**, including formula-neutralization coverage with synthetic fixtures, though per-test logcat retrieval failed. The physical populated file was not opened. Sharesheet, cancellation, and hidden-amount enforcement remain untested. No report was shared.
- **Accessibility:** TalkBack checks passed by owner observation only on Home, Add Expense, and Reports; other routes, Switch Access (no service detected), and a physical keyboard were not tested. Android system font scale remained 1.0; Large in-app text was checked only on Home and Add Expense.
- **Performance:** one startup/memory/CPU/thermal snapshot is recorded above. No large-history workload, OCR/export timing, sustained thermal or battery-use measurement was collected.
- **Human usability:** no participant session, task timing, satisfaction survey or SUS responses were collected.

All owner-observed results remain limited to the described screens and actions; do not infer unobserved behavior.

## Physical interaction log

No participant or usability-session measurements have been collected. The observations above were supplied by the device owner during this assisted test. Do not infer task completion times, usability scores, battery behavior, or unsupported language availability.

## Device performance sample — 2026-12-12

ADB measured the HONOR JDY-LX2 (Android 16/API 36, 720 × 1612 at 320 dpi) without clearing app data. `am start -W` after an app force-stop reported a cold process launch `TotalTime` of 2,295 ms. Returning the backgrounded task from Home reported `LaunchState: UNKNOWN`, `WaitTime` 207 ms, and no `TotalTime`; treat this only as a task-foreground latency sample, not a comparable warm-start benchmark. A subsequent `dumpsys meminfo` snapshot reported 114,811 KiB TOTAL PSS and 196,632 KiB TOTAL RSS. One `top` sample shortly after launch reported the app at 0.0% CPU. These are single point-in-time samples on the current device/data state, not before-and-after comparisons or representative workload benchmarks.

At the same time, battery was at 30% and charging, battery temperature read 37.0 °C, the thermal service reported status 0, and its CPU temperature sample was 44.7 °C. This snapshot does not establish battery consumption, sustained thermals, or long-term performance. No synthetic large-history fixture was loaded and no receipt OCR or PDF/CSV timing was measured during this sample.
