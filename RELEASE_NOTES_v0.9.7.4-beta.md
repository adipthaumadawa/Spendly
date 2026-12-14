# Spendly v0.9.7.4 Beta — proposed release notes

**Draft only — not published.** Target: `Spendly v0.9.7.4 Beta`, `versionName 0.9.7.4-beta`, `versionCode 90704`, Git tag `v0.9.7.4-beta`. The production-signed APK has been built and verified, but no tag or GitHub Release has been published. The existing repository remains private while publication gates in `OWNER_RELEASE_CHECKLIST.md` are unresolved. The owner approved public distribution of original team designs/branding and approved app screenshots.

## Verified release artifact (2026-12-14; not yet distributed)

- File: `Spendly-v0.9.7.4-beta.apk` (55,731,109 bytes).
- SHA-256: `58db8b546c74269ebd8c9c99fe08fd7c6a685842370e84f94d05dde86224d22a`.
- APK signature: verified with APK Signature Scheme v2; RSA 2048-bit signing certificate SHA-256: `0e94d3e9066c92fc85c4acecfe6d8f6d70314e8aa6209367d96b9b6ecd66043a`.
- Package/version: `com.spendly.app`, `0.9.7.4-beta` / `90704`; minimum SDK 24, target SDK 36.
- Device: the owner reports installation and successful manual launch/use on HONOR JDY-LX2 / Android 16 (API 36). ADB confirmed installed package metadata and that `MainActivity` resolves. This is a focused signed-release install/launch check, not a repeat of the full test suite.

## Highlights

- Offline-first expense and income tracking in LKR with editable review before a transaction is saved.
- English, Sinhala, and Tamil interfaces.
- Budgets, savings goals, reports, activity history, and progress features.
- Local rule-based Penny assistant and optional category learning.
- Receipt capture with on-device Latin-script OCR and manual correction.
- Voice expense entry when supported by the device's speech-recognition service; remote processing requires per-recording consent.
- PIN and optional biometric app lock, reminders, and PDF/CSV exports.

Spendly began with the HCI work and original prototype by Spendly Group 07. The Android implementation and tests were produced by project contributors with OpenAI Codex assistance under the owner's direction; the app itself does not use generative AI. See [`CONTRIBUTORS.md`](CONTRIBUTORS.md) for attribution scope.

Direct support, privacy and security contact: [spendly85@gmail.com](mailto:spendly85@gmail.com). General issue reporting: the [Spendly GitHub Issues page](https://github.com/adipthaumadawa/Spendly/issues), once public. The owner designates Spendly Group 07, an unincorporated development team, as jointly responsible for publishing and operating Spendly; the repository owner coordinates privacy requests. This identifies the owner-designated responsible party and does not claim a legal determination of controller status or legal clearance. The group is not a registered company or separate legal entity. The owner approved the policy text, 90-day routine email-retention practice with stated exceptions, and public visibility of the existing commit-author email. The policy takes effect on its first publication date.

## Before publication

Attach only the verified production-signed APK named `Spendly-v0.9.7.4-beta.apk` and its SHA-256 checksum/certificate fingerprint. Before publication, verify the revised signing-key custody arrangement documented in `RELEASE_SIGNING.md`, set the policy effective date to the actual release date, and complete the final release preflight. The owner reports approval of public group-level credit and original team assets; participant research remains excluded.

## Known limitations

- Receipt OCR is intended for supported Latin-script text; Sinhala/Tamil receipt recognition is not supported by the bundled OCR path.
- Speech language availability depends on the device's installed recognition service/models; Sinhala and Tamil availability is not guaranteed. A provider may process speech remotely only after consent.
- Local Room financial data is in app-private storage but is not application-level encrypted. Exports leave Spendly's app-lock boundary once saved or shared.
- No cloud sync or account recovery is provided. Loss of device/app data can permanently remove local records; an app PIN recovery bypass is intentionally not provided.
- The owner has approved public distribution of original Spendly Figma designs, branding/artwork, and app screenshots. This does not include confidential research/participant material or third-party assets; separate upstream terms apply.
- Some physical-device, speech-model, full-app accessibility, and participant usability checks are deferred to future versions; see `RELEASE_READINESS.md`. They are not represented as passed.
- The runtime dependency license inventory is recorded in `DEPENDENCY_LICENSE_INVENTORY.csv`; build-tool findings remain scoped and are described in `THIRD_PARTY_NOTICES.md`.
