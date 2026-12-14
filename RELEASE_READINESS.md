# Spendly release readiness

Assessment date: 2026-12-14. This is an engineering readiness review, not a publication or legal approval.

## Decision

**Internal QA: ready on the documented baseline. Signed beta package: verified. Public beta: not yet publishable.** PR #17 is merged. On 2026-12-14, the supplied signed APK was verified for signature, certificate, package/version, SDK range, file size and SHA-256. The owner reports successful installation and launch/use on HONOR JDY-LX2 / Android 16 (API 36); ADB confirmed installed package metadata and MainActivity resolution. These focused release checks do not repeat the full suites. Hosted connected tests remain opt-in and were skipped. The repository remains private, with no public tag or release. Signing-key backup evidence and the final publication preflight remain outstanding.

## Release configuration review

| Item | Current state | Release action |
|---|---|---|
| Android build | compile SDK 37, target SDK 36, min SDK 24; Gradle wrapper and AGP retained | Recheck current Play target policy and supported device requirements at release time; no SDK configuration changed here |
| App identity | `com.spendly.app`, versionCode 90704, versionName `0.9.7.4-beta` | Verified in the supplied signed APK |
| Debug artifact | `app/build/outputs/apk/debug/app-debug.apk`, 61,520,993 bytes after beta version metadata was applied | QA-only; debug-signed and ignored by Git |
| Release APK | `app/build/outputs/apk/release/app-release-unsigned.apk`, 55,718,821 bytes after beta version metadata was applied | Unsigned CI artifact only; do not distribute |
| Public release APK | Owner-staged outside Git as `Spendly-v0.9.7.4-beta.apk`, 55,731,109 bytes | Signed artifact verified; checksum and signing certificate are recorded in release notes; do not publish until gates clear |
| App Bundle | No AAB generated | `bundlePublicRelease` task is available but was verified to stop at the missing-signing guard; no AAB output exists |
| Shrinking/obfuscation | Release `isMinifyEnabled = false` | Evaluate only with separate keep-rule, OCR, Room, Compose and release regression coverage |
| Network/permissions | Manifest removes INTERNET and network-state permissions; requests audio, biometric, notifications and boot rescheduling; no broad storage permission | Recheck generated release manifest and privacy disclosures before distribution; speech provider may perform its own processing subject to consent |
| Backup/local data | Android backup disabled; Room is sandboxed but not application-encrypted | Disclose actual protection; do not call the database encrypted |
| Data export | User-selected SAF destination or explicit Sharesheet; Hide Amounts and app authentication gate; no automatic upload | Test with real supported document providers and explicitly tell users exported copies leave Spendly's app-lock boundary |
| Branding | Original Spendly/Figma team artwork and approved screenshots are covered by owner-reported team public-distribution approval; font notice files are bundled under `app/src/main/assets/licenses/` | Third-party font and library licenses remain separate. See `ASSET_RIGHTS_INVENTORY.md` and `THIRD_PARTY_NOTICES.md` |
| Dependencies | 121 resolved runtime artifacts inventoried; each has a license/service-term declaration in an artifact or parent POM. Apache 2.0 and BSD-3-Clause texts, font notices, Android SDK terms and ML Kit terms are recorded. All five bundled font notices were found in the supplied signed APK | Inventory scope limits and the scoped build-plugin advisory/mitigation are documented in `THIRD_PARTY_NOTICES.md`; recheck before later toolchain/cache changes |
| Documentation | Owner-approved public policy text, publisher designation, support/security contact, data/deletion disclosures and known limitations are prepared | Set the effective date to the actual publication date; this engineering review is not legal clearance |
| Human/device qualification | Several owner-observed hardware checks and selected TalkBack checks are documented; broad checks remain pending | Complete the checklist below on supported devices; do not convert pending items to pass without evidence |

## Build evidence

The two-worker offline verification command completed successfully:

```sh
./gradlew :app:assembleDebug :app:assembleRelease :app:testDebugUnitTest :app:lintDebug --no-daemon --max-workers=2 --no-parallel --console=plain --offline
```

The baseline debug APK measured 61,805,588 bytes and the unsigned release APK 55,718,809 bytes. After applying beta version metadata, the local outputs measured 61,520,993 bytes and 55,718,821 bytes respectively; both are ignored build outputs. The version-only verification ran `:app:assembleDebug :app:assembleRelease` and passed in 27 seconds. `aapt dump badging` reported `com.spendly.app`, versionName `0.9.7.4-beta`, versionCode `90704`. This was a metadata/build check only; JVM, connected and lint suites were not rerun because no source behavior or dependencies changed. Full physical connected Android testing previously passed 70/70 on HONOR JDY-LX2 / Android 16 API 36. Hosted PR #14 run 49071317973 passed wrapper validation, debug/unsigned-release builds, 66 JVM tests and lint (0 errors / 18 warnings); its debug APK and test/lint report artifacts uploaded successfully with five-day retention. Hosted connected emulator tests remained skipped by policy. Details are in `CI_CD.md`.

## Publication blockers for the beta

1. **Signing-key custody under revised owner requirement:** the owner replaced the earlier two-offline-media rule with an encrypted local copy, an encrypted off-device copy in restricted personal storage, an additional encrypted copy on a separate owner-controlled device, and successful restore verification. The owner reports one restore test. Local checks confirm two byte-identical AES-256/CFB encrypted files, mode `600`, both on the laptop's same NVMe partition. No restricted off-device copy or separate-device copy was found in the checked locations; this remains a publication blocker. No password or key material was accessed.
2. **Responsible-party identification — owner designation recorded:** the owner identifies Spendly Group 07, an unincorporated development team, as jointly responsible for publishing and operating Spendly. The repository owner coordinates privacy requests, and `spendly85@gmail.com` is the privacy contact. The owner-approved policy identifies this team and contact. This records the responsible party the owner designated; it is not a legal determination that the team has a separate legal personality or that the notice satisfies every applicable law.
3. **History privacy — cleared by owner:** public visibility of the preserved author email was explicitly approved. History remains unchanged.
4. **Final preflight:** review release notices and active GitHub artifacts again immediately before publication. The runtime-license inventory and scoped OSV query have documented coverage limits; see `THIRD_PARTY_NOTICES.md`. Original team designs, branding, artwork and approved screenshots have team approval for public redistribution; third-party assets retain their separate terms.
5. Non-critical hardware, speech, broad accessibility and moderated usability work has been deferred by the owner and is listed in the release notes. Earlier test results remain tied to their recorded commits; the signed package received only focused install/launch verification.

## Human-only release checklist

- [x] Capture, save and open a populated synthetic CSV in a spreadsheet. The physical HONOR check showed the synthetic row and LKR amount, rendered `=1+1` literally, and omitted the note when Include notes was off. Only synthetic data was used; the synthetic entry was then deleted.
- [x] Verify export consent and Sharesheet cancellation with an empty report. The owner observed the confirmation and Android Sharesheet, pressed Back, and returned to Spendly without selecting a recipient or sending a file.
- [x] Verify a locked notification tap with an active unsaved draft on-device. The owner observed authentication before content, draft restoration after unlock, and queued reminder navigation after dismissing the draft.
- [ ] Close reminder reliability checks. Reboot and same-offset time-zone alarm persistence passed. With HONOR Run in background temporarily Off (Auto-launch and Secondary launch On), ADB recorded one posted reminder by 12:54 for a 12:47 target, and the owner saw it in the notification shade around 12:57. This is a single inexact delivery observation, not a guarantee. The owner reports app-launch controls restored and confirmed the reminder setting is enabled at 8:00 PM. ADB, before Spendly was reopened, still showed the next-day 12:47 alarm; the device disconnected before post-open verification of lifecycle reconciliation, so the final alarm schedule remains unverified. Different-offset/DST behavior remains untested; the active alarm window is one hour.
- [ ] Exercise denial/retry inside the external camera provider and additional receipt ambiguity cases. Spendly itself delegates capture through Android `TakePicture` and has no `CAMERA` permission, so an app-level camera permission denial is not applicable. The owner previously saw the offline speech-model-not-installed notice and successfully used manual text; live speech remains unverified, and no remote-recognition consent was granted.
- [ ] Complete full-app TalkBack traversal, Switch Access (the HONOR device has no Switch Access service installed), and physical keyboard/D-pad checks. A representative Reports → Export → Share confirmation/Cancel flow passed with understandable labels and focus return.
- [x] Test Android system font scaling at the largest setting on Home and the daily Report. The owner observed readable labels and amounts with no clipping or overlap; the original 1.0 scale was restored and verified.
- [x] Compare Light and Dark appearance on Home, Activity, and Reports. The owner reported readable content/status cues and restored the original theme.
- [x] Check High contrast on Home, Add Expense, and Reports. The owner reported readable content and clearer boundaries/status cues, then restored the prior preference. This is representative-screen coverage, not an exhaustive contrast audit.
- [ ] Complete a broader screen-by-screen contrast review beyond the representative High contrast check above.
- [x] Verify Hide amounts on Home/Reports and in Export. The owner observed masked amounts and an export hidden notice with no Save/Share controls; the prior preference was restored and no report was created/shared.
- [x] Owner wording reviews for Sinhala and Tamil on Home, Add Expense, Reports, and Profile/Privacy: both reported natural and clear; English restored. These are owner checks, not professional translation or pronunciation review.
- [ ] Perform consent-based usability sessions with synthetic profiles and publish only anonymized, factual observations.

Owner-observed manual check outcomes added 2026-12-13. These checks are limited to the listed paths and do not establish general usability or replace the remaining pending tests.

## Initial public beta preparation — 2026-12-14

The owner approved publishing the existing repository and approved Spendly team designs, branding, artwork, screenshots, and eligible application source under MIT. This authorization is recorded in [`ASSET_RIGHTS_INVENTORY.md`](ASSET_RIGHTS_INVENTORY.md), [`LICENSE`](LICENSE), and [`SOURCE_LICENSE_SCOPE.md`](SOURCE_LICENSE_SCOPE.md). The owner supplied `spendly85@gmail.com` for direct support, privacy and security, with GitHub Issues for general issue reporting. All relevant Spendly Group 07 members confirmed shared publisher responsibility; the repository owner coordinates privacy requests. The group is not a separate legal entity. On 2026-12-14, the production-signed APK was verified and installed on HONOR JDY-LX2 / Android 16 API 36; the owner reports successful manual launch/use and ADB confirmed installed package metadata and MainActivity resolution. The repository is still private, no tag or GitHub Release exists, and earlier full regression results remain tied to their documented commits.

### Adopted target (not tagged or released)

- Application: Spendly, `com.spendly.app`
- `versionName`: `0.9.7.4-beta`
- `versionCode`: `90704`; increment monotonically for every later package. Current scheme examples: `0.9.7.5` → `90705`, `0.9.8.0` → `90800`, `1.0.0.0` → `1000000`.
- GitHub tag target: `v0.9.7.4-beta`
- Direct distribution: signed APK through a GitHub Release. Google Play is deferred.

### Current publication blockers

1. **Research access — current anonymous access cleared:** metadata for the four reported Drive locations showed owner-only access and no `anyone` permission on 2026-12-14. Historical URLs remain in preserved Git history. This check does not establish past access or the complete collaborator roster; recheck before launch.
2. **Historical CI debug APKs — cleared:** 14 active `spendly-debug-apk` artifacts were deleted on 2026-12-14 with owner authorization; the GitHub API then returned zero active matching artifacts. New workflow runs do not upload debug APKs. Recheck this state and review any remaining short-lived reports immediately before a visibility change.
3. **Production key custody:** the signed APK is verified and the owner reports successful installation/launch. One restore test is owner-reported and both local encrypted files hash identically, but they reside on the same laptop disk. Verify the required restricted off-device and separate-device copies before publication. `release` remains unsigned and must not be distributed.
4. **Policy publication date:** the owner approved the policy text and the 90-day retention practice with stated exceptions. The owner-designated responsible publisher, privacy coordinator and contact are identified in the policy. The policy makes no claim of legal review or clearance. Set its effective date to the actual public release date.
5. **Notices:** the 121-artifact runtime metadata inventory and license texts are prepared. Preserve the font notices, provide applicable licenses/terms, and review the exact release dependency graph before the signed distribution.
6. **Contributor acknowledgement — resolved at group level:** the owner approved “Spendly Group 07”; no individual names are inferred.
7. **Commit-author privacy — cleared by owner:** public visibility of the preserved author email was explicitly approved. History remains unchanged.

The one-place owner action list is [`OWNER_RELEASE_CHECKLIST.md`](OWNER_RELEASE_CHECKLIST.md). The detailed publication sequence is [`PUBLIC_RELEASE_PLAN.md`](PUBLIC_RELEASE_PLAN.md). Do not change repository visibility, create the tag, or upload a package until key backup evidence and the final publication preflight are complete. The owner has already confirmed the publisher designation, policy, historical author-email exposure and release channel; do not ask for those decisions again.

### Non-critical work deferred beyond the beta

The owner has chosen to stop the extended testing cycle. Full-app TalkBack and Switch Access traversal, physical keyboard/D-pad coverage, additional device/OEM reminder conditions and timezone boundaries, more receipt layouts and provider denial/retry, speech language/model coverage and remote-provider checks, broader contrast review, professional translation review, moderated usability sessions, and longer-duration physical memory/battery observation are future-version work. Release notes must state material limitations; no deferred check is claimed as passed.

### Remaining checks by dependency

- **Available on the HONOR now:** delivery under OEM battery restrictions and after reboot; timezone behavior with a different UTC offset/DST (the same-offset `Asia/Colombo` → `Asia/Kolkata` rescheduling check passed); external camera-provider denial/retry and additional synthetic receipt cases; full-app TalkBack traversal and broader contrast review.
- **Requires additional hardware/service:** physical keyboard/D-pad input; Switch Access (no service is installed on the current phone; it may require a compatible installed accessibility service/device).
- **Requires additional software/model:** live speech recognition. The current provider reported the offline speech model unavailable for the tested language; capability must be confirmed after a compatible model/provider is available.
- **Requires separate consent:** any remote speech processing; any actual file delivery to a Sharesheet receiver; moderated usability sessions. No remote recognition or external report delivery was authorized/performed in these checks.
- **Requires another qualified person:** professional Sinhala/Tamil terminology and pronunciation review; moderated usability sessions require consenting participants. Owner wording checks are recorded separately and are not substitutes.

See `FINAL_REGRESSION_REPORT.md`, `SECURITY.md`, `SECURITY_AUDIT.md`, `PERFORMANCE_AUDIT.md`, `PHYSICAL_DEVICE_TESTING.md`, and `USABILITY_TEST_PLAN.md` for evidence and risks.
