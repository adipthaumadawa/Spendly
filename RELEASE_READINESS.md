# Spendly release readiness

Assessment date: 2026-12-13. This is an engineering readiness review, not a publication or legal approval.

## Decision

**Internal QA: ready to continue. Public stable 1.0: not ready.** Debug and unsigned release APKs build, the final local connected suite passed on the HONOR device, and CI verification for this feature branch is pending PR checks. Do not distribute this unsigned APK as a production release or publish the application yet.

## Release configuration review

| Item | Current state | Release action |
|---|---|---|
| Android build | compile SDK 37, target SDK 36, min SDK 24; Gradle wrapper and AGP retained | Recheck current Play target policy and supported device requirements at release time; no SDK configuration changed here |
| App identity | `com.spendly.app`, versionCode 1, versionName 1.0 | Confirm final product/version policy before tagging |
| Debug artifact | `app/build/outputs/apk/debug/app-debug.apk`, 61,805,588 bytes in this build | QA-only; debug-signed and ignored by Git |
| Release APK | `app/build/outputs/apk/release/app-release-unsigned.apk`, 55,718,809 bytes | Unsigned only; production signing is intentionally unconfigured |
| App Bundle | Not generated in this milestone | Build and validate an unsigned AAB before any store preparation; do not create or store production signing keys in the repo |
| Shrinking/obfuscation | Release `isMinifyEnabled = false` | Evaluate only with separate keep-rule, OCR, Room, Compose and release regression coverage |
| Network/permissions | Manifest removes INTERNET and network-state permissions; requests audio, biometric, notifications and boot rescheduling; no broad storage permission | Recheck generated release manifest and privacy disclosures before distribution; speech provider may perform its own processing subject to consent |
| Backup/local data | Android backup disabled; Room is sandboxed but not application-encrypted | Disclose actual protection; do not call the database encrypted |
| Data export | User-selected SAF destination or explicit Sharesheet; Hide Amounts and app authentication gate; no automatic upload | Test with real supported document providers and explicitly tell users exported copies leave Spendly's app-lock boundary |
| Branding | Spendly logo, launcher icon and Penny artwork are bundled; font notice files exist under `app/src/main/assets/licenses/` | Confirm public redistribution rights for original Figma artwork and all font/assets before public distribution. Private-repository authorization alone does not settle public licensing |
| Dependencies | Version catalog is pinned; lint reports available newer versions. Dependabot alerts are disabled and the current authenticated API could not retrieve alerts | Enable/review a private dependency advisory process through repository-owner settings and inspect advisories before release; do not treat version-availability warnings as vulnerability findings |
| Documentation | Developer README, architecture, security and audit documentation exist | Prepare end-user privacy policy, support contact, data/deletion explanation and store disclosures with owner/legal review |
| Human/device qualification | Several owner-observed hardware checks and selected TalkBack checks are documented; broad checks remain pending | Complete the checklist below on supported devices; do not convert pending items to pass without evidence |

## Build evidence

The two-worker offline verification command completed successfully:

```sh
./gradlew :app:assembleDebug :app:assembleRelease :app:testDebugUnitTest :app:lintDebug --no-daemon --max-workers=2 --no-parallel --console=plain --offline
```

Debug APK size was 61,805,588 bytes; unsigned release APK size was 55,718,809 bytes. Both are generated local build outputs and are excluded from Git. Full physical connected Android testing passed 70/70 on HONOR JDY-LX2 / Android 16 API 36. Hosted PR #14 run 49071317973 passed wrapper validation, debug/unsigned-release builds, 66 JVM tests and lint (0 errors / 18 warnings); its debug APK and test/lint report artifacts uploaded successfully with five-day retention. Hosted connected emulator tests remained skipped by policy. Details are in `CI_CD.md`.

## Release blockers before stable 1.0

1. Production signing ownership and secure key custody must be decided by the owner; no key or signing credential was generated or inspected.
2. Generate and verify the release AAB/APK, signature, versioning, mapping file policy, minification and install/upgrade behavior on supported Android versions.
3. Establish redistribution terms for original Figma illustrations and verify all third-party asset/font licenses for public distribution.
4. Complete public-facing privacy, data handling, support and deletion disclosures; accurately state that Room is not encrypted and no automatic cloud sync exists.
5. Recheck current Android distribution policies and run a qualified dependency vulnerability review. Dependabot alerts are currently unavailable because repository alerts are disabled.
6. Complete unresolved physical tests and obtain fluent Sinhala/Tamil wording review; moderated usability results are not available.
7. Review unresolved non-blocking lint warnings and accessibility findings; no warning should be hidden solely to make CI green.

## Human-only release checklist

- [ ] Capture and retrieve a populated synthetic CSV through SAF; inspect rows, LKR values, note exclusion and formula-like text in a spreadsheet.
- [ ] Verify explicit Sharesheet consent and cancellation using only a local test receiver; do not transmit financial data.
- [ ] Verify a locked notification tap with an active unsaved draft on-device.
- [ ] Verify notification rescheduling after reboot/time-zone change and observe OEM battery policy delays.
- [ ] Test camera denial/retry and supported live speech recognition; confirm offline language capability from the actual device provider.
- [ ] Complete TalkBack route/dialog traversal, Switch Access, physical keyboard/D-pad and Android system font-scale checks.
- [ ] Obtain fluent Sinhala and Tamil terminology/pronunciation review.
- [ ] Perform consent-based usability sessions with synthetic profiles and publish only anonymized, factual observations.

See `FINAL_REGRESSION_REPORT.md`, `SECURITY.md`, `SECURITY_AUDIT.md`, `PERFORMANCE_AUDIT.md`, `PHYSICAL_DEVICE_TESTING.md`, and `USABILITY_TEST_PLAN.md` for evidence and risks.
