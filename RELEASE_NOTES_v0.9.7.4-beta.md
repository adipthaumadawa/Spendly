# Spendly v0.9.7.4 Beta

Spendly is an offline-first expense tracker for Sri Lankan young adults. This beta records expenses and income in Sri Lankan rupees, supports English, Sinhala and Tamil, and keeps core financial records on the device.

## Download

Download the production-signed `Spendly-v0.9.7.4-beta.apk` from the [GitHub release page](https://github.com/adipthaumadawa/Spendly/releases/tag/v0.9.7.4-beta). Verify the attached SHA-256 file before installation. Installation steps and the signing-certificate fingerprint are in [INSTALLATION.md](INSTALLATION.md). Review the [Privacy Policy](PRIVACY_POLICY.md).

## Highlights

- Record, review, edit, search, and delete income and expenses.
- Use budgets, savings goals, financial reports, and activity history.
- Enter expenses with the keypad, local natural-language parsing, receipt scanning, or voice recognition where supported by the device.
- Use the optional local, rule-based Penny assistant.
- Configure reminders, notifications, PIN protection, optional biometrics, and accessibility preferences.
- Export reports as PDF or CSV to a location selected by the user.

Spendly began with the HCI concept, research, and Figma prototype by Spendly Group 07. The Android application and tests were developed by project contributors with OpenAI Codex assistance under the project owner's direction. The app itself does not use generative AI. See [Contributors](CONTRIBUTORS.md) and [third-party notices](THIRD_PARTY_NOTICES.md).

## Compatibility

- Android 7.0 (API 24) or later; tested release installation on HONOR JDY-LX2 / Android 16 (API 36).
- Package `com.spendly.app`, version `0.9.7.4-beta`, version code `90704`.
- APK size: 55,731,109 bytes.
- APK SHA-256: `58db8b546c74269ebd8c9c99fe08fd7c6a685842370e84f94d05dde86224d22a`.
- Signing certificate SHA-256: `0e94d3e9066c92fc85c4acecfe6d8f6d70314e8aa6209367d96b9b6ecd66043a`.

## Verification context

The recorded regression baseline passed 66/66 JVM tests and 70/70 connected Android tests on the HONOR device; debug and unsigned release builds passed, and lint reported zero errors with 17 warnings. Hosted CI passed its configured build, JVM, and lint checks; hosted emulator testing was opt-in and skipped. Separately, the signed APK's signature, package identity, version, checksum, and focused installation/launch were verified. These results describe the recorded verification runs and are not a guarantee across all devices.

## Known limitations

- Room financial data and DataStore preferences use Android app-private storage but are not separately encrypted by Spendly. Device security controls still matter.
- There is no account, cloud sync, or remote recovery for local records. Android/device transfer behavior can vary despite the app's backup exclusions.
- Receipt OCR is bundled and on-device for supported Latin-script text; Sinhala and Tamil receipt OCR are not supported. OCR suggestions can be wrong and must be reviewed.
- Voice language availability depends on the installed recognition provider and language models. A provider may process audio remotely only after the app's consent prompt; use text entry if unavailable.
- Android or manufacturer battery policies may delay or suppress reminders.
- Exported reports can be read outside Spendly's app lock and may be retained by the selected provider or recipient.
- Full-app TalkBack and Switch Access traversal, physical keyboard/D-pad coverage, additional device/provider combinations, professional translation review, and participant usability studies remain future work. No unperformed checks are represented as passed.

For support, privacy, or security matters, email [spendly85@gmail.com](mailto:spendly85@gmail.com). General issues belong in [GitHub Issues](https://github.com/adipthaumadawa/Spendly/issues); do not post financial records, credentials, or identifiable receipts.
