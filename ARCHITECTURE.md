# Proposed Android architecture

Engineering plan, not a claim about implementation in Figma. Retain the existing Gradle/SDK setup and one app module initially. Add compatible libraries through the version catalog as needed and verify builds.

Package organization under com.spendly.app:
- `ui/theme`, `ui/components`, `ui/navigation`, `ui/screens/{onboarding,home,expense,activity,goals,profile}`
- `data/local` (Room entities, DAOs, database), `data/repository`, `data/preferences` (DataStore)
- `domain/model`, `domain/usecase` for pure calculation/validation
- screen ViewModels close to feature code, with StateFlow and immutable UI state, lifecycle-aware collection.

Compose Navigation: welcome/setup -> main shell with Home, Activity, Goals, Profile; global Add routes to method selection, keypad, review, detail; maintain back stack and restore tab state. Use explicit navigation args (IDs, not large objects).

Proposed schema: Transaction(id, type EXPENSE/INCOME, amountMinor Long positive, categoryId nullable as needed, transactionDate local date, createdAt/updatedAt timestamps, note, paymentLabel optional); Category(id, localized label key or user label, icon key); Budget(id, categoryId nullable for overall, limitMinor, period start/end); Goal(id, name, targetMinor, deadline nullable, status); GoalContribution(id, goalId, amountMinor, date); preferences in DataStore (setup complete, locale, reminder enabled/time, text size). Add constraints/indexes and migration strategy; no destructive migration for real data. Use stable IDs and Room transactions for multi-step operations.

Calculate totals from transaction data, not mutable hardcoded balances. Distinguish allowance/budget plan from actual income (avoid double counting), and distinguish savings earmarking vs spending. Use explicit date ranges, local timezone, and test month boundaries. If no allowance/income, show clear no-data state rather than inventing funds. Display LKR using locale-aware formatting. No bank integration or cloud sync in first version.

Use repository interfaces, simple manual dependency injection initially, pure domain unit tests and Room tests. Add WorkManager/notification scheduling only after permission and timing behavior are designed. Do not send private transaction data externally by default.

## Milestone 3 ledger implementation

Room `LedgerDatabase` starts at version 1. The generated schema lives under `app/schemas/`. The production builder has no destructive fallback. Future schema changes must increment the version, archive the exported schema, and add a migration path with tests.

`ledger_transactions` stores a UUID, transaction kind, positive signed-64-bit minor-unit amount, local transaction date as an epoch day, optional category and payment method, income source, input source, note, and separately tracked creation and update times. Room indexes transaction dates and category references. Preset category IDs use stable `preset:` keys. A custom category ID derives from its trimmed case-insensitive name. Existing category rows remain available to historical records if a preference is removed. Built-in selections from onboarding prioritize entry chips. All eight presets stay available.

`RoomLedgerRepository` validates drafts and writes category and transaction together. Retrying a new transaction uses its original draft UUID and returns success without inserting a second row. Edits and deletes check the original update timestamp. Different drafts with identical values are separate legitimate transactions. The ViewModel saves draft fields and the UUID with `SavedStateHandle`, collects Room flows, and blocks concurrent submission. Quick add templates come from recent distinct saved expenses and open review with a new draft UUID.

Actual balance is total recorded income less total recorded expenses through the current local date. Allowance is a DataStore spending plan with a separate remaining amount. Its spend window is the current calendar month, the current Monday-start week, or the configured number of rolling days including today. Explicitly recorded allowance income is a ledger transaction and does not change the plan. Each stored amount is `Long` minor units. Aggregation uses exact `BigInteger` arithmetic and formatting uses `BigDecimal`, so a sum of valid entries can safely exceed a single transaction’s range.

Local suggestions look for matching past notes first, then match English, Sinhala and Tamil keywords. The user must apply the suggestion or select a category before confirming an expense. Ledger files are excluded from Android cloud backup, and tracking has no service or internet dependency.

## Milestone 4 reports and Activity

Activity reads the same live Room flow as Home. Search covers the displayed description, notes, localized category or income source, and transaction type. Category, type, and local-date filters combine. Ranges include both chosen dates. The current filter and report selection live in `LedgerViewModel` and survive configuration changes through `SavedStateHandle`.

The reporting engine derives all figures from ledger rows and never changes the Room version 1 schema. Dates are local epoch-day values. Periods start on the selected day, Monday, the first of the month, or January 1. An ongoing period ends today for reporting, and its comparison uses the same number of elapsed days in the preceding calendar period, capped by that period's length. Completed periods compare with the complete preceding calendar period. A period with no qualifying previous records is distinct from a period with records and zero spending.

Income, expenses and net amounts are exact integer minor-unit totals. Category shares use basis points with half-up rounding, so displayed shares can differ slightly from 100% in total. Average daily spending includes zero-spend days and rounds to the nearest minor unit. Percentage changes are omitted when previous spending is zero. Only chart geometry converts normalized ratios to floating point, after the monetary calculations are complete.

The doughnut and table both expose named categories, exact LKR amounts and shares. The trend uses seven ending dates for a daily report, calendar days for a weekly report, seven-day groups from the first for a monthly report, and calendar months for a yearly report. Category drill-down applies the category filter to the comparison and trend, with no income included. The total and category screens can open the contributing records and return from transaction details to the same report. Milestone 5 activates the Budget and Savings folders as live views of the current budgets and goals.

## Milestone 5 budgets and savings

Room schema version 2 adds `budgets`, `savings_goals`, and `savings_transfers`. The exported v1 and v2 schemas generate the additive 1→2 migration. The existing tables and DataStore keys carry forward. A unique index on budget period and scope allows one overall limit and one limit per category for each period. Savings transfers reference their goal and cascade when a confirmed goal deletion removes its history.

Weekly plans start on Monday and monthly plans start on the first day of the calendar month. Spending uses recorded expenses through today. The overall limit includes every category, while each category limit uses only its own expenses. Comparing exact minor-unit totals against the configured percentage determines the warning state. Reaching the limit is a near-limit state with zero remaining. Exceeding it shows the exact excess. Home shows current warnings, and expense confirmation shows relevant current warnings after the ledger write succeeds.

Recorded balance is total recorded income minus expenses. The allowance and budgets are independent spending plans. Unallocated funds equal recorded balance minus the net savings reserved across all goals. A contribution uses available unallocated funds, a withdrawal releases previously reserved funds, and both leave ledger balance, spending, and income intact. Later expense entry or income correction can create a shortfall. The app shows the signed unallocated amount, permits ledger writes, and rejects new contributions while funds are insufficient.

The planning repository checks funds, goal balance, and transfer identity inside the same Room transaction as the insert. Retrying the same transfer ID and payload returns success without duplicating the movement. Goal completion derives from current savings reaching the target, so a withdrawal or higher target can return a goal to Active. Deadlines are optional local dates. Amounts are stored as integer LKR minor units, with exact big-integer calculations for totals and thresholds. Graphical progress clamps at 100%, while the accompanying label shows the calculated percentage.

## Milestone 6 notifications and accessibility

DataStore retains the existing reminder opt-in and hour keys. An absent minute is zero. New preferences store the notification master setting, budget opt-in, appearance and Home privacy. Budget notifications default off. Existing daily reminder opt-ins still work when Android permits delivery.

A single immutable, one-shot AlarmManager PendingIntent schedules the next local wall-clock occurrence. A time or time-zone broadcast and reboot recalculate that occurrence. Foreground reconciliation preserves an already pending reminder, including one Android has delayed. Permission, app settings and the daily channel can suppress scheduling. The receiver reads the current preferences again before posting and schedules the next occurrence after handling delivery. The inexact alarm does not require exact-alarm permission. [Android alarm scheduling](https://developer.android.com/develop/background-work/services/alarms)

The daily and budget channels use generic, localized messages. The expense notification carries the existing Add Expense action. The local inbox retains up to 40 visible entries. DataStore accepts daily notices once per local date and accepts increasing budget severity per budget and calendar window. The budget publisher posts at most one system notification per expense save, using the highest newly reached severity. The budget check runs after the ledger write. Notification preferences do not change the Milestone 5 dashboard alerts.

Appearance derives from the saved look and comfort options and the active language. Text sizing multiplies the Android font scale, with a two-row navigation layout for large text. Reduced motion removes decorative ripples, animated loading indicators and timed save overlays in favor of static feedback. Simple Home provides shortcuts to existing manual amount and text entry. The Home privacy control hides financial figures and previews on that screen. Room remains at version 2.

## Milestone 7 tracking and Garden rules

- An expense day is a distinct saved expense date through today. The current streak is the consecutive run ending today or yesterday. The longest is the greatest run in the remaining ledger. Income and no-spend check-ins are excluded from both. Backdated entries, edits, and deletions change the result. Transaction dates are stored civil dates. The phone’s current local date determines eligibility and the Monday-start week.
- A Garden day requires a saved expense or an optional no-spend check-in, plus at least one overall weekly or monthly budget. The cumulative expenses from the start of every configured overall budget period through that day must be at or below each limit. A saved expense supersedes a check-in on the same date. Untracked days do not factor into the year’s percentage. The M7 release used current budget limits for previous dates. Milestone 9.1 replaces that behavior with effective-dated overall budget policy.
- The prototype supplies the monthly layout and stage names. This implementation proposes Half grown for 1–6 on-plan days, Fully grown for 7–13, and Blooming for 14 or more. A tracked month with a budget and zero on-plan days is Resting, using the prototype’s lowest growth tier with gentler wording. An empty month or a month without an overall budget is Not started. A gap in tracking alone leaves existing growth intact.
- Badge IDs form a set derived from present evidence. The four prototype badges map to a first expense and longest runs of 3, 7, and 30 days. The added rules award recognition for an existing budget, net savings of at least half a goal, and net savings at the full target. Corrections, withdrawal, budget deletion, or goal deletion can change eligibility. No award history or counters are incremented.
- The existing Room v2 flow supplies expenses, budgets, and goal contributions. DataStore persists opt-in Home visibility and one optional no-spend check-in per local date. Users can undo today’s check-in. Derived streaks, monthly Garden states and badges rebuild from that data on reopen. Penny selects messages locally from rules, with separate budget, savings and tracking choices.

## Milestone 8.1 offline text expense entry

The Text route keeps the raw sentence in the in-progress saved state. Its parser converts decimal digits locally and accepts one positive LKR amount with an optional currency marker, valid comma grouping and up to two decimal places. It uses the ledger’s exact signed-64-bit minor-unit validation. The parser strips recognized framing around the amount and preserves the remaining description. Unsupported currencies, multiple numbers, missing fields, common uncertainty and date cues, and malformed amounts prompt for clarification. The native manual form is available for choosing a date and resolving unsupported expressions.

A parsed result fills only the amount and description in the editable review. Preset rules match Unicode words and known Sinhala and Tamil inflections or common mixed-language cues. Conflicting category matches leave the choice open. Category suggestions require a tap or an explicit selection. Only Save Expense writes to the existing Room ledger. The app keeps the same draft ID and validation and duplicate-save safeguards.

Past transaction notes no longer train suggestions implicitly. Category learning defaults off. The user can enable it under Privacy and explicitly approve a description-to-category preference on a review. Only a successful save can update that exact normalized description mapping, and DataStore rechecks consent in its write. Turning learning off pauses lookups and writes. The Privacy screen lists individual mappings and supports deleting one or all independently of ledger data. The Room schema and existing preference keys carry forward.

## Milestone 8.2 offline receipt scanning

The receipt screen delegates full-resolution capture to the system camera through a scoped FileProvider. AndroidX Photo Picker falls back to the system document picker when needed. A camera capture uses an app-cache file that is removed after decoding or cancellation. Abandoned camera cache entries are pruned when the scanner starts. Gallery originals stay with their source. The scanner keeps a bounded in-memory preview, handles EXIF orientation and allows manual rotation. A preview lost to process death can be recreated by selecting or capturing the image again.

Bundled Google ML Kit Text Recognition 16.0.1 reads Latin-script text on device. The merged app excludes the network permissions contributed by the dependency. The receipt parser uses labelled LKR totals, excludes tax and payment lines, and requires a choice when plausible totals conflict. Missing or unusable amounts and detected unsupported currency use manual entry. A date is suggested only when the text yields one unambiguous date. Merchant and category suggestions remain editable, and an explicit confirmation saves through the existing ledger flow. Amounts are integer minor units. Receipt provenance uses the existing transaction source column. Room remains at schema version 2.

## Milestone 8.3 voice expense entry

The voice screen owns a foreground Android SpeechRecognizer session. It asks for microphone access when recording is requested. Android 12 and later can expose a separate on-device recognizer. On Android 13 and later, the app checks reported support and distinguishes installed models, missing downloads, and unsupported languages. It can use an installed regional variant of the selected language. Older recognizers or recognizers that decline the capability check report errors through recognition callbacks.

The default device speech service is available only after a one-recording confirmation. It may require internet and process audio according to the provider's privacy terms. A failed offline attempt does not switch services automatically. Spendly does not write captured audio to disk or grant itself internet access. It cancels the recognition session when the screen leaves the foreground or is disposed, and rejects callbacks from closed sessions.

The transcript is editable in the temporary text draft. The existing multilingual parser, category suggestion, review and guarded ledger save handle the expense. Voice provenance uses the existing transaction source column. The database schema and Gradle configuration remain at the existing versions.

## Milestone 8.4 Penny financial assistant

PennyIntentProvider is a replaceable interpretation boundary with a deterministic local implementation. It receives a question string. PennyEngine receives a typed intent through that boundary and computes typed answers using the existing repository-backed ledger and plans. The Compose layer renders those answers with localized resources and the existing LKR formatter. There is no network provider, key, added permission, or new database schema.

Spending uses the report calendar and local date. Weekly totals start Monday. Undated spending and category questions default to month-to-date. A month comparison uses the same elapsed days in each month, capped at the prior month’s last day. A period with income only has zero recorded expenses. A period without transactions is labelled missing. Current budgets use the configured weekly or monthly period and threshold. Savings sum net allocations across goals, including withdrawals.

DataStore persists a separate, default-off assistant toggle. The current ViewModel keeps up to twelve question-and-answer pairs in memory. Clearing, disabling, or hiding amounts cancels pending answers and removes history. The assistant cannot write financial data or category-learning rules. An explicit draft action hands parsed expense text to the existing transaction flow with the existing category-learning consent.

## Milestone 8.5 application security

MainActivity gates the complete app shell before composing financial destinations and activates Android secure-window protection. An activity-scoped security ViewModel uses monotonic time for inactivity and verification delays, clears pending authorization on relock, and requires a fresh PIN for security changes. A non-exported activity alias accepts immutable reminder PendingIntents. The app shell consumes the pending request only after unlock.

The no-backup credential file contains an authenticated Keystore AES-GCM envelope with the salted PIN verifier, settings and retry metadata. The PIN and biometric prompt state are transient. Android biometric unlock uses a separate authentication-bound key. The PIN remains required for security changes and destructive actions. A failed credential-file read with a stored credential never falls back to the unprotected shell.

Android clears personal app data after authenticated confirmation. Room version 2, its migrations and Gradle dependencies remain unchanged. Android backup is disabled with explicit cloud and device-transfer exclusions. [Security model and recovery](SECURITY.md)

## Milestone 8.6 report export

The export snapshot uses the same exact report totals as the in-app report. Calendar windows are clipped to today, category windows contain expenses for the selected category, and custom start and end dates are inclusive. Budget exports use current weekly or monthly limits. Savings exports are as-of snapshots with goal targets, net allocations and signed transfer rows, independent of income and expenses.

Android PdfDocument builds a branded A4 PDF with wrapped, paginated tables, repeated headers, and a generated date and page number. StaticLayout shapes text with the bundled English, Sinhala and Tamil fonts. CSV uses UTF-8 with BOM, CRLF rows, ISO dates and exact decimal LKR values. It quotes and escapes text and neutralizes formula-like prefixes. Budget and savings CSVs identify summary rows by Type and put planning totals in a separate column so summing Amount does not count them twice. CSV opens in spreadsheet tools as data, while the PDF includes formatted summaries.

An Activity-level Storage Access Framework picker records a destination URI. The export sheet independently requires the user to save after reviewing the report. If app lock interrupts the picker flow, the user unlocks before any write. Sharing asks for a separate confirmation and uses a read-only content grant. No schema, Gradle or SDK changes are required.

PDF visual layout is verified for the bundled Sinhala and Tamil fonts. Search and copy behavior can vary by PDF reader for shaped text. CSV retains the original Unicode characters and line breaks in selected notes. Existing goal names and category labels remain visible in their respective exports.

## Milestone 9.1 Garden history and transaction replay

Room v3 adds `garden_budget_days`. Migration 2→3 preserves existing tables and records the current overall weekly and monthly limits on the upgrade date. The existing 1→2 migration remains in the upgrade chain. Overall budget creation, editing and removal record the current policy atomically with the change. Each civil date keeps its final saved policy, including an explicit absence of limits. Garden calculations carry the policy forward by date. Earlier tracked days with unknown policy are excluded from assessed percentages. Backdated ledger corrections can still change the period's spending under known policies.

Ledger create retries use the existing draft ID. Exact replays return the existing ID. A replay with different persisted fields returns a conflict before changing categories or entries.

A trusted reminder sets one pending navigation request. Activity saved state preserves the pending bit across recreation. The authenticated shell consumes it only after an active transaction draft, confirmation or other protected editor is clear. Multiple pending reminder taps coalesce into one Add Expense navigation.

## Milestone 9.4 security boundaries

PIN fallback cancels the concurrent system biometric prompt. Report export checks authorization at the provider boundary and immediately before each write chunk. It attempts partial-document cleanup if access changes. Receipt cache pruning revokes the same scoped grants as ordinary capture cleanup. Room remains at schema v3. See the [security audit](SECURITY_AUDIT.md) for threat assumptions and the encryption assessment.

## Milestone 9.5 performance boundaries

Budget notifications look up the affected expense and query only the qualifying weekly or monthly date window within a Room transaction. Ledger conversion and summarization run off the UI thread. Foreground security ticks run only while there is an active deadline. Full historical snapshots remain available to Activity, reports, Garden and Penny. See the [performance audit](PERFORMANCE_AUDIT.md) for measurements and trade-offs.

## Milestone 9.7.4 regression boundary

The final regression audit did not change transaction, budget, savings, reporting, Room schema, or security architecture. PDF Canvas state is now scoped through AndroidX `withTranslation` and `withClip` extensions. A connected regression generates a private-cache CSV from synthetic report data and checks the actual generated bytes, exact minor-unit values, optional note behavior and formula neutralization. Database migration tests continue to use isolated databases and keep schema version 3. See `FINAL_REGRESSION_REPORT.md` for test conditions and `RELEASE_READINESS.md` for release configuration gaps.
