# Implementation milestones

0. Baseline: inspect existing app; debug build already reported successful; verify Git ignore rules and initialize local repo if absent. No remote push.
1. Foundation: theme tokens, typography, reusable components, navigation shell and Home scaffold matching revised reference. Preview-only sample data in Compose previews/tests, production empty state. Run debug build. Stop and request UI feedback.
2. Onboarding: skippable language/allowance/categories/reminders setup; DataStore persistence. No fake authentication. Test restart and navigation.
3. Core ledger: Room, transactions and categories, income/expense methods/keypad/review/save, edit/delete, real Home balance and Activity history. Test persistence and arithmetic.
4. Reports and automatic categorisation: daily/weekly/monthly/category totals, search/filter, editable local suggestions. This completes Must scope; verify real totals.
5. Budget and savings: category limits, non-blocking warnings, goals, contributions, period progress. Implement and test the accounting policy before contributions.
6. Localization/reminders/accessibility: English/Sinhala, optional Tamil; notifications with opt-in, accessibility font/contrast, device tests. Finish Should scope.
7. Later: charts, dark mode, rewards, garden/streaks, text/voice/scan; opt-in assistant and authentication/cloud only with separate consent and feasibility review.
8. Release: manual UI review against final Figma, tests and privacy review, signed release preparation (user controls keys), APK/AAB distribution only if requested.

At each milestone: implement narrowly, run build/tests, summarize screenshots or visual differences, changed files, limitations, and next suggested task. Never attempt the entire app in one unreviewed pass.

## Milestone 1 refinement progress

The approved final Figma frames now drive the native Compose Home, navigation shell, and entry layouts. The implementation uses the verified light gradients and ink, Inter Regular and Semi Bold, the Playfair Display Activity heading, original Figma glyphs converted to Android vectors, and the original neutral allowance flower (component `251:2841`). Font license notices are bundled in `app/src/main/assets/licenses/`.

Home Add Expense and center Add open the dedicated method chooser. Keypad opens a read-only expense layout. Add Income opens a separate read-only income layout. Back returns to the previous destination and retains the originating tab. Home also links to the Notifications shell and to Activity through See all.

Intentional differences from the populated prototype

- Home uses a generic greeting, honest empty states, and the original neutral flower as decoration. The balance card grows with its contents. Spending totals, progress, privacy, suggestions, streaks, savings insights, and the companion depend on later milestones.
- The bottom bar uses a minimum 48 dp touch target and preserves system insets. It retains selected accessibility semantics with the default Figma appearance.
- Entry layouts show an explicit availability message and disable transaction submission. Text, Scan and Voice are visibly unavailable. Last used, sample suggestions, selected categories and demo amounts are omitted.
- Activity, Goals, Profile and Notifications retain shell states. Locale-specific typography and preference behavior follow their feature milestones.

Verification completed with the existing Gradle and SDK configuration. Debug assembly passed, the JVM suite passed 1 test, and the connected suite passed all 4 tests on Android 16 in a standalone offline Gradle rerun. The first connected attempt was inconclusive when a direct ADB fallback overlapped it. The final run covered the empty Home, tab selection, both Add routes, back navigation, and disabled entry submission. Manual screenshot comparison, TalkBack, and multi-device font scaling were outside this verification pass.

## Milestone 2 onboarding and preferences

- Implemented the final Figma Splash and locale selection, English/Sinhala/Tamil Welcome variants, the allowance overview and keypad, the category picker and custom category form, reminder setup and its permission sheet, and the Penny introduction. The key English frames are `92:2723`, `92:2742`, `92:2773`, `92:4733`, `92:4769`, `92:4828`, `92:4866`, `92:4918`, `92:4963`, `92:5001`, and `92:2927`. The app uses original logo and Penny artwork exported from individual Figma layers.
- Persisted completed setup steps, language, allowance minor units and period, selected built-in and custom categories, reminder opt-in/time, and text size with Android Preferences DataStore. Onboarding returns to the last saved step after relaunch and opens Home once complete. Profile (Figma `92:6646`) edits these preferences and links to the daily reminder settings based on `92:3736` and `92:3785`.
- Reminder delivery is opt-in through the Android notification permission flow. It uses a local inexact daily alarm, reschedules on reboot and time changes, and opens Add Expense from the notification. Actual delivery can be delayed by Android. Preferences remain local and the preferences file is excluded from Android cloud backup.
- Intentional differences include a custom 1–365 day allowance period beyond Figma’s weekly and monthly choices, blank allowance values before input, Android-native keyboard and permission handoff, and an opt-in reminder default. Welcome leads directly into local setup. Authentication, PIN/biometrics, active AI/voice companion, special-case reminder types, and the prototype-only appearance and mixed-language switches remain deferred. Home acknowledges a saved allowance while the ledger balance remains empty. Allowance preferences create no income or expense records.

Verification on Android 16 used `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest --console=plain --offline`. Debug assembly passed, all 3 JVM tests and all 6 connected tests passed. Tests covered monetary validation and overflow, persisted custom allowance and preferences, reopening from disk into Home, live Tamil selection in Profile, and Milestone 1 navigation. The final rerun passed after retaining the Activity result registry when applying the app locale. Actual timed notification delivery, device-wide large-text and TalkBack review, and pixel comparison across devices were outside the test pass.

## Milestone 3 functional ledger

- Implemented Room transactions and categories, exported schema version 1, and reactive Home and Activity data. Added Room, KSP and Java date desugaring through the existing version catalog with the existing Android SDK, AGP and Gradle versions.
- Implemented keypad and manual text entry, built-in and custom category choices, local suggestions, date, note, payment selection, editable expense review, income entry, and save confirmation. Activity supports grouped history, basic search and category filters, details, correction and confirmed deletion. Quick add opens review using real expense templates.
- The live Figma Home, Add method, Keypad, Review, Income, Activity, Detail and confirmation frames guide the native layouts. Intentional differences include separate actual-balance and remaining-allowance labels, Android date selection, a decimal key, local-storage status, and live empty states. Text supports direct manual entry. Voice and receipt scanning are visibly unavailable. Reports, savings, garden and assistant features stay outside this milestone.
- The localized ledger uses the existing English, Sinhala and Tamil preferences. Allowance stays separate from financial records. See [ARCHITECTURE.md](ARCHITECTURE.md) for period, rounding, identity and duplicate-handling decisions.

Verification used `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest --console=plain --offline`. Debug assembly passed, all 8 JVM tests passed, and all 9 connected tests passed on Android 16. That includes the production Activity launch, Room close/reopen, concurrent draft retry, review and quick-add discard, income, suggestion override, editing/deletion, and onboarding regressions. The existing NDK metadata and native debug-symbol warnings remain non-blocking. Manual pixel comparison and cross-device accessibility checks were outside this pass.

## Milestone 4 Activity and reporting

- Refined Activity against the final frame `92:5039` with original search and folder icons, grouped transaction cards, income and expense labels, combined category/type/date filters, and separate empty states. Report folders follow `92:5267` with grid and list modes, real report counts, and a period chooser. Budget and Savings remain Milestone 5 entry points without results.
- Added daily, weekly, monthly, yearly and category reports with period navigation and links to contributing ledger records. Summaries include total income, expenses, net, average daily spending, and comparison against the preceding equivalent period.
- The native doughnut chart, category legend and table use the observed colors and layouts from frame `92:5318`. The requested trend is a labeled bar chart and table using the same palette because the inspected report frame has no separate trend layout. Android date and filter controls, extra requested totals, and omission of the prototype Export preview are intentional differences.
- All calculations use Room data and update with ledger changes. English, Sinhala, and Tamil use the existing preference, locale date formatting and LKR labels. No chart library, database migration, runtime network service, or build configuration change was required.

Verification used `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:connectedDebugAndroidTest --console=plain --offline`. The debug build passed, all 15 JVM tests passed, and all 11 connected tests passed on Android 16. An initial Activity test timed out before scrolling the keyboard-constrained list. The successful rerun explicitly scrolled to the search result. Manual pixel comparison across devices and TalkBack review were outside this verification pass.

## Milestone 5 budgets and savings

- Goals, Home and Reports open live budget and savings views. Weekly and monthly overall and category budgets support create, edit and delete, configurable warning percentages, and exact remaining and exceeded amounts. Expense entry posts first and then shows applicable warnings.
- Savings goals support names, targets, optional custom dates and date presets, contributions, withdrawals, active and completed views, and movement history. Recorded balance, spending allowance and available unallocated funds have separate labels. Savings movements are local allocations.
- Room exports schema version 2 and migrates version 1 additively. The screens use final Figma frames for Budget, Goals and goal details, with the requested overall progress ring, native date selection, and controls for limits, warnings and withdrawals. Only weekly and monthly budget periods are offered. Goal illustrations and prototype opening-balance controls are omitted. English, Sinhala and Tamil use existing locale preferences and LKR formatting.

Recovered from checkpoint `302d853` and verified the existing Milestone 5 work. The final debug build, 19 JVM tests and 16 connected Android tests passed on the Pixel 5 AVD. Manual TalkBack and visual comparisons across device sizes remain outside this test run.

## Milestone 6 notifications and accessibility

- Daily reminders use the saved opt-in and customizable local hour and minute. Android can delay delivery. Localized daily and budget notification channels honor system permissions and Spendly preferences. The Home bell opens the local inbox, with Mark all read and links to expense entry and budgets.
- Profile follows the FINAL PROTOTYPE look and comfort layout with working Dark, Simple, Reduce motion, and High contrast switches. Privacy supports hiding amounts on Home and viewing Android notification permissions. Text size, appearance, privacy and notifications persist in DataStore in English, Sinhala and Tamil.
- The Simple Home design uses the implemented manual amount, text and income flows. Voice, Scan, biometric and PIN controls, and the prototype goal and streak notification types remain future work. Budget thresholds continue to be edited on each budget.

Milestone 6 verification passed debug assembly, 22 JVM tests and 20 connected Android tests on the Android 16 Pixel 5 AVD. Real timed delivery through reboot and battery restrictions, TalkBack walkthroughs, and visual comparisons across devices remain manual checks.

## Milestone 7 Budget Garden, Streaks & Badges, and Penny

- Goals includes the prototype’s Budget, Goals and Streak navigation. The Streaks screen shows current and longest runs, a Monday-start week and the badge grid. Home can show the optional streak, Garden and Penny surfaces. Simple Home keeps its focused entry layout.
- Garden uses 12 selectable monthly tiles and actual tracked days within overall budget limits. Growth thresholds and award rules outside the prototype are recorded in [ARCHITECTURE.md](ARCHITECTURE.md). The original stage glyphs, a still of the supplied fire artwork, and the existing Penny illustration render offline. The default English Garden is hidden in Figma, so its layout was confirmed from the matching Sinhala and Tamil frames.
- Penny offers optional, rule-based budget, savings and tracking summaries in English, Sinhala and Tamil. The artwork stays static in all appearance modes. The prototype’s free-form assistant, voice activation, and separate streak reminders remain outside this implementation.

Milestone 7 verification passed debug assembly, 27 JVM tests and 22 connected Android tests on Android 16. The Room schema, Gradle configuration and permissions carried forward from Milestone 6.

## Milestone 8.1 text expense entry and categorisation

- Add Expense → Text and Simple Home’s Write shortcut open the FINAL PROTOTYPE sentence-entry layout. English, Sinhala, Tamil and supported mixed-language phrases populate an editable review. Sample chips demonstrate the format. Clarification messages and the manual form handle uncertain input.
- Offline category suggestions use shared multilingual rules. Privacy’s What Spendly remembers section controls opt-in learning and deletion of individual or all approved description mappings. Transaction history is preserved independently.

Milestone 8.1 passed debug assembly, 31 JVM tests and 25 connected Android tests. Room remains on version 2. Written-out amounts, unsupported currencies and complex or unclear phrases use clarification or manual entry.

## Milestone 8.2 receipt scanning and OCR

Implemented receipt capture and gallery selection, local text recognition, total clarification and editable expense review. The scan screen follows the final English, Sinhala and Tamil Figma receipt frames. Bundled OCR reads Latin-script text offline. Sinhala and Tamil interfaces disclose the script limitation and provide manual entry. Product scanning remains outside this milestone.

## Milestone 8.3 voice expense recording

Voice entry follows the final English, Sinhala and Tamil expense frames. It offers push-to-talk, a recording timer, stop, cancel, retry, and an editable transcript. The selected language defaults to the app language and can be changed for the recording. Android recognition support depends on the installed service and language models. On-device recognition takes precedence. Using the default service requires consent for each recording because the provider may process audio remotely.

Voice and text share the same local LKR parser, category suggestions and explicit expense review. The app asks users to choose between recognition alternatives and clarify ambiguous amounts. A transcript with an amount written entirely in words needs a numeric edit or manual entry. Wake-word activation remains outside this milestone.

## Milestone 8.4 Penny financial assistant

An optional Penny conversation follows the final Assistant frames in English, Sinhala and Tamil. It answers questions about recorded spending, category breakdowns, current budgets, savings goals and month-to-date versus the equivalent elapsed days last month. Suggested questions use live data in place of the prototype’s sample amounts and hypothetical purchase. Users can clear the conversation, disable the assistant, and still use the existing Penny summaries. The existing Home visibility preference is independent.

Penny pauses and clears the conversation when Hide amounts is enabled. Unsupported and ambiguous requests receive clarification. Explicit requests starting with “Record” can open the existing editable text expense flow. The ledger only changes after the user confirms that flow.

## Milestone 8.5 application security and privacy

Optional app lock adds PIN setup, confirmation, change, authenticated disable, progressive retry delays, configurable inactivity, and Android biometric unlock with PIN fallback. Privacy and security shows live permission information, explains receipt and speech processing, and offers Penny controls and authenticated data deletion. Daily notification entry waits for unlock. The PIN verifier is Keystore-protected. Room and DataStore remain app-private without additional encryption. See [SECURITY.md](SECURITY.md) for recovery and threat assumptions.

## Milestone 8.6 financial report export

Report, Budget and Savings entry points open the final prototype’s Export sheet pattern. The sheet previews recorded data and supports PDF and CSV for daily, weekly, monthly, yearly, category, budget, savings and custom date selections. Android provides the destination picker and Sharesheet. PNG from the prototype is outside this milestone. Export is unavailable while amounts are hidden.

## Milestone 9.1 functional audit

[FUNCTIONAL_AUDIT.md](FUNCTIONAL_AUDIT.md) tracks M1–M8.6 coverage, defects and manual checks. This milestone records Garden budget policy from the upgrade date, protects transaction replay from conflicting input, and restores the Voice shortcut on Simple Home. Reminder taps now wait for authentication and draft completion. The audit also resolves actionable localization, state and resource lint findings. Subsequent milestones remain outside this audit.

## Milestone 9.2 Figma visual consistency

Audited all 96 documented frame and state entries against the final Figma prototype and mapped them to the native app. Polished the Simple Home action stack, text-entry field, Profile choices, shared theming and loading feedback. [VISUAL_AUDIT.md](VISUAL_AUDIT.md) records representative comparisons, retained production adaptations and remaining visual checks.

The final verification adds populated and large-text locale checks, a keyboard submission regression, and a static loading/error probe. It also gives Activity search a persistent accessible name and brings its Reports target to 48 dp. Prototype-only destinations remain documented in the audit.

Populated verification also corrected the layout of unusually wide financial values on Home, Activity and the report summary. Calculations and the locale formatter stay unchanged.

The final two corrections preserve digit groups in the Home balance and adapt the Daily-report average to available width and translated label length. The existing finance logic remains unchanged.

## Milestone 9.3 multilingual and accessibility verification

The 9.3 scope follows the requested acceptance criteria and the outstanding [visual audit](VISUAL_AUDIT.md) items. Verify resource completeness and representative financial screens in English, Sinhala and Tamil, including constrained layouts at larger text sizes, keyboard focus, accessible action labels, dialog semantics and existing chart descriptions. Preserve design assets and financial logic. Physical TalkBack and alternate input configurations remain part of device qualification.

Report date controls now adapt to narrow widths, and wide Activity amounts, unallocated funds and report totals preserve their digit groups. The delete confirmation has a localized accessibility pane title and can scroll. See [TESTING.md](TESTING.md) for verification evidence.

## Milestone 9.4 security and privacy audit

Review authentication, Android components and backups, local data, receipt and speech entry, Penny, report exports, and data deletion. The [security audit](SECURITY_AUDIT.md) records corrections, verification and outstanding physical-device checks. Application-level Room encryption requires a separately qualified migration and key recovery design.

## Milestone 9.5 performance, memory and battery optimization

Scope budget-notification queries, move ledger summary work off the UI thread, cut unnecessary security timer callbacks and reduce repeated PDF work. See the [performance audit](PERFORMANCE_AUDIT.md) for measured results and open profiling work.

## Milestone 9.6 automated continuous integration

Verify pull requests and `main` using Android CI. Provide opt-in connected testing on a standard hosted emulator and keep build artifacts private and short-lived. See [CI_CD.md](CI_CD.md) for checks, billing constraints and branch-protection availability.

## Milestone 9.6 hosted verification

Hosted runs 48512429713 and 48516836502 passed wrapper validation, debug and unsigned release assembly, all 59 JVM tests, and lint (0 errors). The final hosted lint report had 20 warnings; the same-source local offline report had 10, with the difference limited to dependency/version availability metadata. The full hosted emulator suite remained opt-in and was skipped for PR #10. PR #10 merged as `02c281254121db869011e4c08edf0d0ef319d759`. See [CI_CD.md](CI_CD.md) and [TESTING.md](TESTING.md) for evidence and limitations.

## Milestone 9.7.1 — Physical device testing preparation

Prepared [PHYSICAL_DEVICE_TESTING.md](PHYSICAL_DEVICE_TESTING.md) and [USABILITY_TEST_PLAN.md](USABILITY_TEST_PLAN.md). On HONOR JDY-LX2 / Android 16, the complete connected suite passed **63/63** with no failures or skips (10m27s). The run includes the test synchronization, IME dismissal, and activity cleanup corrections. Instrumentation compilation and final-tree lint pass; the latest debug assembly and 59 JVM tests passed before final test-only edits. Spendly remained installed and cold-launched after testing. Milestone 9.7.1 is ready for final review; physical camera/OCR, live speech, biometric hardware prompts, real notification delivery, assistive technologies, battery behavior, and human usability remain unverified. See `TESTING.md` and `PHYSICAL_DEVICE_TESTING.md` for evidence.

## Milestone 9.7.2 — Codex-assisted physical hardware and functionality testing

On the HONOR JDY-LX2 / Android 16 API 36, camera capture, readable preview and cancellation/rotation behaviors were observed. Two receipt defects were corrected: same-row/right-column geometry now associates a two-column total; merchant extraction selects a plausible topmost header and excludes a priced item. Focused parser tests passed **13/13**, full JVM tests **66/66**, connected `ReceiptUiTest` **3/3**, lint **0 errors / 10 warnings**, and debug build/reinstall/launch passed. The owner retested physical OCR and editable review (TEST MART, LKR 340.00); the owner supplied today's date, explicitly saved the synthetic receipt entry and then deleted it. A stale-alarm reconciliation defect was fixed; focused `NotificationPreferencesTest` passed **2/2**, and ADB confirmed the original enabled 8:00 PM alarm was restored. A focused physical `ReportExportFilesTest` passed **5/5**, covering synthetic PDF/CSV content, formula neutralization, SAF deferred save and interrupted writes. A PDF was structurally verified and opened in WPS; an empty CSV was parsed and opened as a table. The owner reports a populated CSV save and a 110-byte file listing, but the file was inaccessible to ADB and its expected synthetic record was absent from a read-only ledger probe; this physical flow is inconclusive. Physical offline expense persistence/deletion, Reports/Budget/Savings access, Penny response, direct Add Income save/deletion, Sinhala/Tamil Home/Add Expense rendering, Large in-app text on Home/Add Expense, selected TalkBack traversal, PIN retry, biometric fallback and unlock, timeout/restart locking, and one scheduled reminder delivery were observed. Active-language offline speech is unavailable on the device; notification tap while locked is blocked/unverified. A single cold-start/memory/CPU/thermal sample is recorded without baseline or battery-duration claim. System font scaling, other accessibility routes, Switch Access, Sharesheet, hidden-amount export, broader locale coverage, large-data performance and human usability remain open. See [MANUAL_HARDWARE_TEST_REPORT.md](MANUAL_HARDWARE_TEST_REPORT.md) and [PHYSICAL_DEVICE_TESTING.md](PHYSICAL_DEVICE_TESTING.md).

## Milestone 9.7.3 — Accessibility and usability audit

The audit adds locale-specific semantic and target assertions for receipt and voice entry, corrects missing button roles on receipt manual-entry and voice text-fallback surfaces, and documents a source/Compose/physical-observation review against the 96-state Figma inventory. It evaluates Nielsen's heuristics, export/share security and locked reminder routing without treating prototype-only destinations as implemented features. `ACCESSIBILITY_USABILITY_AUDIT.md` records scope, findings, evidence, severity, current limitations and a consolidated human test checklist. Local debug and unsigned release builds passed; JVM tests passed **66/66**; local lint passed with **0 errors / 19 warnings**. Hosted run 48999528907 passed debug/release, **66 JVM tests**, and lint (**0 errors / 20 warnings**); its connected emulator job was skipped. Six new locale semantic/target tests passed, and three focused keyboard/review regression cases passed in isolation. An earlier full run reported missing Compose hierarchies in 12 tests, with no per-test logcat. The 13-test `OnboardingTest` class then passed 13/13 and the affected receipt test passed 1/1; the subsequent full physical suite passed **69/69, 0 failures, 0 skipped** in 9m21s. The earlier lifecycle trigger remains unconfirmed and was not reproducible; no production defect was established. Switch Access, broad physical TalkBack traversal, real system-font scaling, populated file-provider behavior, locked reminder tap, and moderated human usability remain device/person dependent and must not be represented as passed without observation.

## Milestone 9.7.4 — Final regression and release-readiness audit

The final HONOR JDY-LX2 / Android 16 API 36 run passed **70/70 connected tests**, including a new populated synthetic CSV file regression. It followed a first 67/69 run: one text-entry test lacked explicit IME dismissal/review-state synchronization and one visual test navigated reports without waiting for each destination. Both passed in isolation; test synchronization was corrected without weakening assertions, and the final suite passed. No financial calculation or Room schema changed. Debug and unsigned release builds passed; **66 JVM tests** passed; local lint reported **0 errors / 17 warnings** after replacing two manual PDF Canvas save/restore patterns with AndroidX scoped helpers. Hosted run 49071317973 passed wrapper validation, debug/unsigned-release builds, all 66 JVM tests and lint (0 errors / 18 warnings); uploaded artifacts are recorded in `CI_CD.md`. Hosted connected testing was skipped by policy; local physical connected testing was 70/70. `FINAL_REGRESSION_REPORT.md` records evidence, findings, metrics and manual checks. `RELEASE_READINESS.md` concludes internal QA may continue, but public stable 1.0 is not ready: signing, AAB verification, public asset rights, store-facing privacy/support disclosures, dependency-advisory review and remaining human/device tests are outstanding.

## Initial public beta preparation — target `v0.9.7.4 Beta`

The owner selected public-launch preparation and stopped extended manual testing. Adopted target metadata is `versionName 0.9.7.4-beta`, tag `v0.9.7.4-beta`, and `versionCode 90704`; the release-preparation branch applies the app version values. Team approval covers original Spendly designs, branding, approved screenshots, and MIT for eligible source paths. The owner supplied `spendly85@gmail.com` for support, privacy and security contact and approved group-level acknowledgement as Spendly Group 07. Shared publisher responsibility among consenting members remains a proposal pending explicit agreement and confirmation of legal identities and data-controller role; the group is not a company or separate legal entity. The unsigned CI `release` variant remains separate from the guarded `publicRelease` variant. No key, signed package, tag, or release was created. The 14 historical CI debug APK artifacts were deleted; the current artifact list contains short-lived build/test reports, not debug APKs. Metadata for the four flagged Drive locations showed owner-only access and no anonymous `anyone` permission on 2026-12-14; recheck before launch. The current 121-runtime-artifact license inventory has no unknown declarations and the required license/term references are prepared; verify notice packaging against the signed APK. Publication remains blocked on publisher-responsibility/legal-identity confirmation, Privacy Policy approval, the historical author-email visibility decision, production signing, and signed-artifact verification. See [PUBLIC_RELEASE_PLAN.md](PUBLIC_RELEASE_PLAN.md), [RELEASE_READINESS.md](RELEASE_READINESS.md), and the owner checklist linked from `README.md`.

Broader TalkBack/Switch Access, device-specific notification and speech coverage, additional receipt layouts, professional translation, and human usability sessions are candidate post-beta upgrades if launch-critical privacy, accessibility, and distribution requirements are satisfied. Their existing status remains pending; they are not represented as passed by this deferral.

### Post-beta upgrade roadmap

- **Accessibility and language quality:** full TalkBack/Switch Access and keyboard traversal, broader high-contrast and locale checks, professional Sinhala/Tamil wording review, and additional supported speech models.
- **Device reliability:** notification behavior across OEM battery policies, different-offset/DST timezone transitions, broader physical camera/provider behavior, and longer-duration memory/battery profiling.
- **Usability and capture quality:** consent-based moderated usability sessions and expanded synthetic receipt-layout/OCR review.
- **Release engineering:** revisit build-tool security updates, release shrinker configuration, and CI coverage as a separately tested toolchain update. Keep signing credentials owner-controlled.
