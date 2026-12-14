# Spendly v0.9.7.4 Beta — proposed release notes

**Draft only — not published.** Adopted target: `Spendly v0.9.7.4 Beta`, `versionName 0.9.7.4-beta`, `versionCode 90704`, proposed Git tag `v0.9.7.4-beta`. No tag, production-signed APK, or GitHub Release exists. The owner has authorized public distribution of the original team designs/branding and approved app screenshots; publication still awaits the release gates in `OWNER_RELEASE_CHECKLIST.md`.

## Highlights

- Offline-first expense and income tracking in LKR with editable review before a transaction is saved.
- English, Sinhala, and Tamil interfaces.
- Budgets, savings goals, reports, activity history, and progress features.
- Local rule-based Penny assistant and optional category learning.
- Receipt capture with on-device Latin-script OCR and manual correction.
- Voice expense entry when supported by the device's speech-recognition service; remote processing requires per-recording consent.
- PIN and optional biometric app lock, reminders, and PDF/CSV exports.

Spendly began with the HCI work and original prototype by Spendly Group 07. The Android implementation and tests were produced by project contributors with OpenAI Codex assistance under the owner's direction; the app itself does not use generative AI. See [`CONTRIBUTORS.md`](CONTRIBUTORS.md) for attribution scope.

Support, privacy and security contact: [spendly85@gmail.com](mailto:spendly85@gmail.com). General issue reporting: the [Spendly GitHub Issues page](https://github.com/adipthaumadawa/Spendly/issues), once public. The proposed publisher is Spendly Group 07, with shared responsibility among consenting members subject to confirmation of their agreement and responsible legal identities. The group is not a registered company or separate legal entity. Final Privacy Policy approval remains pending; no effective date or policy URL is claimed in this draft.

## Before publication

Attach only the verified production-signed APK named `Spendly-v0.9.7.4-beta.apk` and its SHA-256 checksum/certificate fingerprint. Add final supported-Android/device notes, the approved Privacy Policy URL, and applicable third-party notices. Do not publish this draft until publisher identity, policy approval, signing, historical author-email exposure decision, and final package review are complete. The owner reports approval of public group-level credit and original team assets; participant research remains excluded.

## Known limitations

- Receipt OCR is intended for supported Latin-script text; Sinhala/Tamil receipt recognition is not supported by the bundled OCR path.
- Speech language availability depends on the device's installed recognition service/models; Sinhala and Tamil availability is not guaranteed. A provider may process speech remotely only after consent.
- Local Room financial data is in app-private storage but is not application-level encrypted. Exports leave Spendly's app-lock boundary once saved or shared.
- No cloud sync or account recovery is provided. Loss of device/app data can permanently remove local records; an app PIN recovery bypass is intentionally not provided.
- The owner has approved public distribution of original Spendly Figma designs, branding/artwork, and app screenshots. This does not include confidential research/participant material or third-party assets; separate upstream terms apply.
- Some physical-device, speech-model, full-app accessibility, and participant usability checks are deferred to future versions; see `RELEASE_READINESS.md`. They are not represented as passed.
- The runtime dependency license inventory is recorded in `DEPENDENCY_LICENSE_INVENTORY.csv`; build-tool findings remain scoped and are described in `THIRD_PARTY_NOTICES.md`.
