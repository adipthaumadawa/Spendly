# Milestone 9.5 performance, memory and battery audit

## Method

Use one isolated Pixel 5 emulator and synthetic data. Compare the budget-warning hot path against the prior full Room snapshot and progress calculation using equivalent in-memory fixtures. Use the debug APK from the Milestone 9.4 verification as the package-size baseline. Host and emulator measurements describe this workload only.

## Findings and corrections

| Severity | Finding | Correction |
| --- | --- | --- |
| High | Each saved expense's budget-notification check hydrated and mapped the entire history, even for an irrelevant date or with no matching budget. | Look up the changed record by primary key, discard ineligible budgets, then load only expenses inside the widest matching current period. Keep the lookups and calculation in a single transaction. The existing date-leading index supports the bounded range and the exact integer calculations are unchanged. |
| Medium | Ledger row conversion and the initial ledger summary could run on the UI thread for an entire history emission. | Move full row conversion and ledger summary calculations to the default coroutine dispatcher. Room still owns database execution and the existing load/error state gates remain in place. |
| Low | The foreground activity checked its security clock twice a second even when there was no PIN, retry countdown or deletion confirmation. | Run ticks only while a lock, retry or deletion deadline can change state. Existing lifecycle and interaction checks still enforce expiry, and duplicate countdown values no longer allocate a new UI state. |
| Low | PDF generation compiled the same whitespace regex for every cell and rebuilt table title layouts on page changes. | Reuse the regex and the table title layout while preserving the PDF content, notes consent, cancellation and export access checks. |
| Medium, open | Activity, reporting, savings checks, Garden and Penny still use an in-memory ledger or goal history snapshot. | Activity uses a lazy list with stable keys. Large-history filtering, grouping, full-history snapshots and ViewModel subscriptions merit profiling before any pagination or indexing redesign. |

## Review and trade-offs

- Startup keeps the authentication gate and the first-run splash dwell. The previously completed onboarding path bypasses the intentional dwell. DataStore and Room use their asynchronous APIs. Moving ledger mapping and summarization protects the UI thread. The timing of a first drawn frame alone does not establish when the ledger is ready.
- Budget notification checks are now bounded by dates. Reports and tracking already derive figures on a background dispatcher. Garden needs full historical policy and tracking days, and Penny needs the requested periods. No new Room index or migration was required. The schema stays at v3.
- Receipt decoding checks source dimensions and caps the decoded image at a 2,048-pixel edge. Android versions below 28 may temporarily need an extra bitmap for EXIF orientation. The OCR client closes on task completion and the input must stay available while native recognition is in flight. Voice recognition cancels and destroys its platform service on exit. These lifecycles were reviewed without changing their capabilities.
- CSV emits rows through a buffered writer. Its ordered transaction sequence still requires sorting. PDF processes cells page by page but Android's PdfDocument retains native pages until writing and closing the file. Long documents can still increase memory pressure, and a platform write already underway may not interrupt immediately. Report staging cleanup and authorization remain in place.
- Reminders continue to use a single inexact Android alarm and reschedule around local time changes. The audit identified no reason to add background services, exact alarms or application wake locks. The security tick change reduces unnecessary scheduled foreground callbacks. Physical battery and thermal impact remain unmeasured.
- The universal APK includes four ABIs for the offline OCR pipeline. Keep native OCR, all language fonts, accessible layouts and required design artwork. Release minification and resource shrinking remain off pending release-specific qualification of language resources and SDK behavior.

## Room budget-notification benchmark

The instrumented test used the same in-memory Room database for each pair, with one untimed correctness pass and seven alternating timings per dataset. The earlier calculation read every transaction, while the scoped path loaded two qualifying expense rows for these fixtures. Both produced the same weekly category and monthly overall warnings. These timings include the query and warning calculations, but exclude fixture creation.

| Synthetic transaction rows | Full snapshot median | Scoped median |
| ---: | ---: | ---: |
| 104 | 5.71 ms | 3.95 ms |
| 2,004 | 15.25 ms | 1.09 ms |
| 12,004 | 45.41 ms | 1.13 ms |

SQLite query-plan inspection using the exported v3 schema showed an index scan for the previous full-load query and an indexed date-range search for the new query. Savings, Garden, Penny and interactive list scrolling were covered by existing functional checks. Their latency was not separately benchmarked.

## Package size

| Artifact | Prior | Milestone 9.5 |
| --- | ---: | ---: |
| Universal debug APK | 62,694,790 bytes | 62,694,790 bytes |
| Unsigned release APK | Unmeasured | 55,718,809 bytes |

The four APK-native OCR libraries occupy 41,033,660 archive bytes in each build. The four TFLite entries occupy 900,276 archive bytes. The debug APK carries seven fonts using 1,389,742 compressed bytes. Android build tools confirmed that all seven font resources are also present in the release APK under optimized resource paths. No AAB or installed-size measurement was taken.

## Startup and memory samples

The Pixel 5 Android 16 x86_64 emulator used hardware CPU acceleration, SwiftShader graphics, a read-only AVD and the standard 1080 × 2340 viewport. ADB measured first-draw `TotalTime` after force-stopping the app, with one discarded launch followed by five samples from each APK. The install started without Spendly data. Baseline ran first, optimized second. The fixture remained at onboarding with an empty ledger. This sequential run does not control host load, emulator cache effects or swap.

| Metric | Prior | Milestone 9.5 |
| --- | ---: | ---: |
| Cold first-draw median | 3,476 ms | 1,617 ms |
| Cold first-draw range | 2,957–3,917 ms | 1,575–2,404 ms |
| Process PSS after last resume, one sample | 92,668 KiB | 106,229 KiB |
| Process swap PSS, same sample | 5,854 KiB | 278 KiB |

Returning immediately from Home reported `UNKNOWN` with zero `TotalTime` for both APKs, so the experiment yielded no valid warm or hot timing. The cold sample was faster, but run order and emulator state prevent assigning the difference to code changes alone. The single PSS snapshot was higher and does not establish a memory reduction. The bounded query reduces the number of old Room rows materialized during notification checks.

## Physical-device checks outstanding

Use mixed-order measurements on representative devices for first draw and usable first frame with an existing populated database. Profile scrolling and search frame timing, historical financial calculations, peak memory and PDF/CSV duration with dense report windows. Repeat with on-device OCR, real camera and microphone providers and a large receipt, then check cancellation and background recovery. Use device traces and battery statistics to quantify any change in wakeups or energy. This milestone did not measure physical-device performance or battery consumption.

### M9.7.2 HONOR point-in-time sample

On HONOR JDY-LX2 / Android 16 API 36 (720 × 1612, 320 dpi), with app data preserved, ADB `am start -W` after force-stop measured 2,295 ms `TotalTime` for a cold process launch. Returning the backgrounded task reported 207 ms `WaitTime` and `LaunchState: UNKNOWN` without `TotalTime`; this is only a task foregrounding sample, not a warm-start metric. A single `dumpsys meminfo` snapshot reported 114,811 KiB PSS and 196,632 KiB RSS. A single `top` sample after launch reported 0.0% app CPU. The device showed 30% battery and charging, 37.0 °C battery temperature, thermal status 0, and 44.7 °C CPU temperature. No baseline comparison, large synthetic history, export/OCR timing, sustained thermal sample, or battery-use interval was collected. This sample is descriptive only and does not supersede the emulator measurements above.

### M9.7.4 final regression point sample — 2026-12-13

On the same HONOR JDY-LX2 / Android 16 API 36, the final post-test `am start -W` check reported **2,475 ms TotalTime**; an earlier cold sample in this audit was 2,413 ms. A second start delivered to the existing top instance and reported **19 ms WaitTime**, but `LaunchState: UNKNOWN` and `TotalTime: 0`; it is not a valid warm first-frame measurement. One immediate `dumpsys meminfo` sample showed **113,104 KiB PSS**, **192,336 KiB RSS**, **606 KiB swap PSS**. A single `top` snapshot immediately after tests reported 132% CPU; this is transient and not a steady-state measure. Battery state was 25%, charging, with a 41.0 °C battery temperature. No inference about app efficiency, sustained thermal behavior or battery life is made from these point samples.

The final physical connected suite passed `PerformanceRegressionTest` with 100, 2,000 and 12,000 synthetic-row datasets, verifying scoped warning results equal full-history calculations. The test's per-size diagnostic logcat was unavailable, so no query timing numbers were retained. It did not benchmark scrolling frame time, OCR, PDF/CSV duration or cold first usable frame. Do not compare these single samples to the earlier point samples as a before/after performance claim.

## Verification

Debug and unsigned release build passed. All 59 JVM tests and all 63 connected tests passed. Debug lint reported 0 errors and 10 warnings. Connected coverage includes v1/v2 to v3 migrations, finance and reporting accuracy, application security, multilingual layouts, receipt and voice entry, Penny, PDF and CSV, notifications and reminders. Tasks ran with at most two Gradle workers and one emulator, which was shut down afterward.
