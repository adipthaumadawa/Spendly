# Testing and acceptance

Baseline local build succeeded after compile SDK 37 fix. NDK/source.properties and debug-symbol packaging warnings were non-blocking. Record whether warnings change; don't modify SDK installations unnecessarily.

After each milestone run `./gradlew :app:assembleDebug --console=plain`; run `./gradlew :app:testDebugUnitTest --console=plain` when unit tests exist. Run instrumented tests only when emulator/device is available; report failures or skipped checks transparently.

Core tests: reject zero, negative, malformed or overflow amounts; review and confirm once; back/cancel does not save; valid income and expense recalculate correct balance; edit/delete recalculate history and reports; persist through restart; exact minor-unit arithmetic; date ranges, backdated entries and month boundaries; empty/error states; local suggestion override; category totals match ledger. Verify budget near-limit and over-limit warnings don't prevent a save; goal contributions don't double count. Test reminders opt-in/permission denied/deep link; offline behavior.

Manual visual checks: compare emulator screenshots with local references, navigation on small and large devices, font scale, keyboard/insets, large text wrapping, TalkBack and color contrast. Test English/Sinhala strings and Tamil when added. Use the actual logo asset when provided. Test rotation and process recreation where appropriate.

Research context: four human participants, recalled qualitative feedback and photo evidence; no retained task times/satisfaction scores and no post-iteration human retest. The prior design feedback was feature discovery, expense entry clarity, readability. New real-app evaluation should use consent, task script, observed outcomes and post-iteration testing. Five-second quick-entry target is aspirational, not an established result. Never fabricate outcomes.

## Milestone 3 automated coverage

The ledger JVM tests cover both transaction types, category override, exact minor-unit totals including a sum above `Long.MAX_VALUE`, and weekly, monthly and custom boundaries. Room device tests cover concurrent retries, category references, stale edits and deletes, and reopening the database. Connected Compose tests exercise review before save, quick-add discard, income posting, local suggestions and override, edit and deletion, plus the onboarding and shell regressions.

## Milestone 4 reporting coverage

JVM reporting tests verify daily, Monday-start weekly, monthly, leap-year and yearly boundaries, elapsed-day comparisons, missing previous data versus zero previous spending, category aggregation, exact large totals, denominator and average behavior, daily trend buckets, and combined Activity filters. The connected test cases exercise an empty report, live Room inserts, edits and deletes, the chart/table and category routes, access to contributing records and return from Detail, and Activity search with type and date filters. Existing ledger and onboarding regression tests remain in the suite.
