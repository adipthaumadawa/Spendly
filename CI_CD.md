# Android continuous integration

[Android CI runs](https://github.com/adipthaumadawa/Spendly/actions/workflows/android-ci.yml) verify Spendly on standard GitHub-hosted Ubuntu 24.04 x64 runners. The build uses Temurin JDK 21, Gradle Wrapper 9.4.1, AGP 9.2.1, Kotlin 2.2.10, Android SDK Platform 37.0 and Build Tools 36.0.0. The SDK script installs missing packages using the runner SDK. [Runner image inventory](https://github.com/actions/runner-images/blob/main/images/ubuntu/Ubuntu2404-Readme.md) · [AGP compatibility](https://developer.android.com/build/releases/agp-9-2-0-release-notes).

## Triggers and jobs

| Trigger | Build, JVM tests and lint | Connected Android tests |
| --- | --- | --- |
| PR into `main` on open, synchronize or reopen | Yes | Same-repository PRs with the `android-connected` label |
| Apply `android-connected` to an open PR into `main` | Yes, superseding the earlier run | Yes for a same-repository PR |
| Push to `main` | Yes | Omitted |
| Run workflow manually | Yes | Enable the `connected` input |

The build checks the Gradle wrapper JAR, assembles a debug APK, runs the entire JVM suite and debug lint, and assembles an unsigned release. The separate connected job checks for KVM, starts one API 36 Google APIs x86_64 Pixel 5 emulator with two cores and 2 GiB of RAM, runs the entire connected suite, and shuts down the emulator on exit. It reports boot failure after four minutes. The hosted runner is also disposable. Manual dispatch is available once GitHub registers the workflow. [Workflow triggers](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows) · [Gradle setup and wrapper validation](https://github.com/gradle/actions/blob/main/docs/setup-gradle.md).

## Reports, security and storage

- The public-release preparation removes the debug APK upload step. New workflow runs do not publish or retain an installable debug APK artifact. The 14 active historical `spendly-debug-apk` artifacts were deleted on 2026-12-14; the GitHub artifacts API then reported zero active artifacts with that name. Recheck immediately before changing repository visibility. Short-lived test/lint reports remain and should be reviewed before publication.
- `android-build-reports` contains unit test HTML/XML and debug lint reports. `android-connected-reports` contains connected test HTML/XML and available emulator diagnostics. These are synthetic test outputs with five-day retention; inspect their contents before any repository visibility change. GitHub workflow artifacts are available to readers of the repository, so old artifacts must not be assumed private after public visibility is enabled.
- The workflow uses `contents: read`, leaves checkout credentials out of Git configuration, and pins upstream actions by full commit SHA. The PR workflow uses the ordinary unprivileged PR event. No repository secret, signing credential, private database, receipt image, or device filesystem dump is passed to a job or artifact. The connected suite uses synthetic fixtures.
- Gradle caches are writable on `main` for the build job and read-only on PRs and for the connected job. No paid runner label or external service is configured. Superseded runs are canceled per event and ref, with unrelated label events isolated. The build and emulator jobs stop after 20 and 25 minutes respectively. Neither uses more than two Gradle workers. [GitHub artifact action](https://github.com/actions/upload-artifact).

The release-preparation branch changes artifact policy so CI keeps short-lived test/lint reports but no longer uploads debug APKs. Previously completed run records in this document still reflect the artifact contents and sizes at their recorded execution dates; they were not rewritten. No production key or signed app package is provided to CI.

## Billing and branch protection

The repository API confirmed a private repository with Actions enabled. The authenticated CLI could not read account-level usage or budgets. GitHub's current published Free tier includes 500 MB of Actions artifact storage and $12 per month of included compute shared with eligible products. Actual usage and the hard-stop setting are account-wide billing details. Check Billing and licensing before dispatching extra emulator runs. CI introduces no billing-plan, budget, or access changes. [Included usage](https://docs.github.com/en/billing/reference/product-usage-included) · [Spending controls](https://docs.github.com/en/billing/how-tos/set-up-budgets).

The protection API returned HTTP 403 with an upgrade requirement for this private repository. Continue PR-based development and inspect successful runs before merging. When the plan supports protection, require the **Build, JVM tests and lint** check and prohibit force-pushes and branch deletion. Keep the connected check opt-in unless its trigger policy is revised. No branch protection or access rules were changed. [Private repository branch protection](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/managing-a-branch-protection-rule).

## Troubleshooting

1. Inspect the failing job before retrying. For SDK failures, confirm that the runner can install `platforms;android-37.0` and that the runner SDK's licenses are available.
2. For connected boot failures, inspect the emulator log for KVM or image errors. Ensure the runner presents a writable `/dev/kvm` and the API 36 Google APIs x86_64 image. A boot failure leaves the job failed.
3. For a test or lint failure, use the uploaded reports and job logs. Reproduce locally against the same commit and run the full connected suite after fixing a regression.
4. Run `actionlint` from the repository root when editing the workflow. Use `bash -n` on each helper. Review upstream release notes before updating pinned SHAs.

## Verification

Local validation passed with actionlint 1.7.12, Bash syntax checks for both scripts, the installed SDK check and the two-worker debug assembly. The application code and dependencies did not change. Hosted verification is recorded below. The emulator suite remains skipped. Milestone 9.5's local results remain documented separately in [TESTING.md](TESTING.md).

## Hosted verification for PR #10

Run [48512429713](https://github.com/adipthaumadawa/Spendly/actions/runs/48512429713) completed successfully for commit `53688fa1df0bdd537832cbac3ebacdb8f9e55a92` on a standard Ubuntu 24.04 hosted runner. The build job ran about 10 minutes 21 seconds. Gradle reported the requested task group successful in 10 minutes 7 seconds.

- Gradle Wrapper validation passed and checked the repository wrapper JAR against the configured validation.
- Debug APK and unsigned release APK assembly passed.
- All 59 JVM unit tests completed successfully. The uploaded unit test XML is retained in the build reports artifact.
- Android lint completed with 0 errors and 18 warnings.
- The debug APK artifact and build reports artifact both uploaded successfully. GitHub reported archive sizes of 61,504,737 bytes and 67,708 bytes. They expire after five days.
- The hosted emulator job was skipped by configuration. Connected Android tests have not been verified on GitHub Actions.

The documentation-only follow-up commit `0a62e1036d1240db3b6e1bb10f01985bb40bf152` was also verified by [run 48516836502](https://github.com/adipthaumadawa/Spendly/actions/runs/48516836502), and PR #10 merged at `02c281254121db869011e4c08edf0d0ef319d759`.

- The same Ubuntu 24.04 build job passed Gradle Wrapper validation, debug and unsigned release assembly, all 59 JVM tests (0 failures, errors, or skips), and Android lint. The job ran 9 minutes 51 seconds; the workflow ran about 9 minutes 56 seconds.
- The uploaded reports artifact confirms 59 JVM tests and 0 errors. Hosted lint reported 0 errors and 20 warnings.
- `spendly-debug-apk` (61,504,737 bytes) and `android-build-reports` (67,740 bytes) uploaded successfully with five-day retention. The reports artifact includes unit test XML/HTML and lint text/XML/HTML.
- The connected Android tests job was skipped by configuration. No hosted emulator suite was dispatched; hosted connected coverage remains unverified.

### Lint warning count comparison

Local lint on the same application source snapshot was run offline with two workers. It completed with 0 errors and 10 warnings: four `PluralsCandidate`, two `UseKtx`, two `ExifInterface`, one `OldTargetApi`, and one `NewerVersionAvailable`. The hosted lint artifact reports those same 10 findings plus two `AndroidGradlePluginVersion` and eight `GradleDependency` findings. These additional findings are dependency/version availability checks, consistent with hosted lint having fresh online version metadata while the local comparison ran offline against cached metadata. They are reported rather than suppressed; dependency upgrades were not part of this CI milestone. This accounts for the different counts without indicating ten additional source-code defects.

The later M9.7.3 local lint run reported 19 warnings on the unchanged build/dependency configuration: nine source/API/plural/KT extension findings and ten version-availability findings (AGP, dependencies, Kotlin plugin). The earlier offline count of 10 comprised those same nine source findings plus one Kotlin plugin version finding; refreshed metadata exposed nine additional AGP/dependency versions. This is not evidence of nine new application defects. The hosted M9.7.3 report had 20 warnings, adding one wrapper-version availability check. No warnings were suppressed.

## Milestone 9.7.1 physical-device verification

The hosted emulator job remains opt-in and was skipped for PR #10; CI has not verified connected Android tests. Separately, local instrumentation on the authorized HONOR JDY-LX2 / Android 16 API 36 passed 63/63 tests with zero failures or skips in the Milestone 9.7.1 run. This physical-device result is documented in [PHYSICAL_DEVICE_TESTING.md](PHYSICAL_DEVICE_TESTING.md) and [TESTING.md](TESTING.md); it is not a hosted Actions result. Manual camera/OCR, live speech, biometric hardware prompts, actual notifications, assistive-technology checks, and human usability sessions remain unperformed.

## Hosted verification for PR #13 — Milestone 9.7.3

Run [48999528907](https://github.com/adipthaumadawa/Spendly/actions/runs/48999528907) completed successfully for commit `66456f1c3e0a4e1001e38f601097d749794d9cc1` on the standard Ubuntu 24.04 runner. The build/JVM/lint job took about **6 minutes 30 seconds**.

- Wrapper/build setup, debug APK, unsigned release APK, JVM tests and Android lint all passed.
- The uploaded XML reports confirm **66 JVM tests, 0 failures, 0 errors, 0 skipped**.
- Hosted lint reported **0 errors and 20 warnings**. Local lint on this machine reported **0 errors and 19 warnings**; the hosted report adds the wrapper's Gradle-version-availability warning (`AndroidGradlePluginVersion`) because its version metadata is online/current. The other findings correspond to the same source/resource/dependency warnings. No warnings were suppressed.
- `spendly-debug-apk` uploaded at **61,521,121 bytes**; `android-build-reports` uploaded at **68,258 bytes**. Both use the workflow's five-day retention. I inspected the report artifact from a temporary directory outside the repository.
- The connected Android job was skipped by the opt-in workflow policy. The subsequent local physical connected rerun passed **69/69**; see [TESTING.md](TESTING.md) and [ACCESSIBILITY_USABILITY_AUDIT.md](ACCESSIBILITY_USABILITY_AUDIT.md).

## Milestone 9.7.4 verification — PR #14

Hosted run [49071317973](https://github.com/adipthaumadawa/Spendly/actions/runs/49071317973) completed successfully for commit `5b8016a7df107e2fc02b511ba217f03d365d038f` on Ubuntu 24.04. The workflow took about **8 minutes 6 seconds**; the build/JVM/lint job took **8 minutes 3 seconds**.

- Gradle wrapper validation, debug APK, unsigned release APK, JVM tests and Android lint all passed.
- The uploaded XML test reports contain **66 JVM tests, 0 failures, 0 errors and 0 skipped**.
- Hosted lint reported **0 errors / 18 warnings**. The inspected lint report lists platform Exif API suggestions, the target SDK suggestion, available newer Gradle/AGP/dependency/plugin versions and four plural-resource candidates. The corresponding local offline run reported **0 errors / 17 warnings**. The one-count difference is in version-availability diagnostics produced with runner metadata; neither run reported an error, and no warning was suppressed or dependency upgraded.
- `spendly-debug-apk` uploaded at **61,521,121 bytes** and `android-build-reports` at **66,081 bytes**. Both expire after five days. The reports archive contains 16 XML files: 15 JVM test suites plus lint XML; their JVM totals were independently parsed as 66/0/0/0.
- The connected Android job was **skipped by the opt-in policy**. The separate local HONOR JDY-LX2 / Android 16 API 36 connected run passed **70/70**; this is not hosted emulator verification.

Local two-worker offline verification passed debug and unsigned release APK builds, 66/66 JVM tests and lint (0 errors / 17 warnings). The PDF Canvas `UseKtx` findings were addressed with scoped AndroidX helpers. No emulator was launched and no CI billing configuration was changed.

## Public beta preparation — PR #15

Hosted run [49221540929](https://github.com/adipthaumadawa/Spendly/actions/runs/49221540929) completed successfully on commit `1c1c53c4625cf693f17c261cca24325abb69bf8e`. The build/JVM/lint job took **4 minutes 59 seconds**; the workflow completed in about **5 minutes 1 second**.

- Wrapper validation, debug APK assembly, unsigned release APK assembly, JVM tests and lint passed.
- Uploaded XML confirms **66 JVM tests, 0 failures, 0 errors, 0 skipped**.
- Lint reported **0 errors and 18 warnings**. No warning suppression or application dependency/toolchain change was made for this documentation-only release preparation.
- The connected Android job was skipped by its opt-in policy.
- The only artifact was `android-build-reports` (**66,057 bytes**, five-day retention). No installable APK was uploaded.
- On 2026-12-14, the 14 active historical `spendly-debug-apk` artifacts were deleted with owner authorization; a subsequent API query returned zero active matching artifacts. Source, run records, reports, branches and commits were not deleted.
