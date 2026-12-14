# Spendly Privacy Policy

**Owner-approved policy text. Effective on its first public release with Spendly v0.9.7.4-beta. No legal review or clearance is represented.**

## Publisher and contacts

- **Responsible publisher/privacy-responsible party designated by the owner:** Spendly Group 07, an unincorporated development team whose members share publisher responsibility. The group is not a registered company or separate legal entity. The owner designates the members as jointly responsible for publishing and operating Spendly, and personally coordinates privacy requests on the team's behalf. This records the owner's designated responsible party; it does not claim a legal determination of controller status or legal clearance.
- **Developer:** Spendly Team.
- **Privacy coordinator:** the repository owner, who handles privacy-related requests and coordinates the team’s response on its behalf.
- **Privacy, security and direct support contact:** [spendly85@gmail.com](mailto:spendly85@gmail.com).
- **General issue reporting:** the [Spendly GitHub Issues page](https://github.com/adipthaumadawa/Spendly/issues). Issues are public after repository publication; do not post personal or financial information there.
- **Country:** Sri Lanka.
- **Effective date:** the first public release date shown with this policy.

## Information handled by the Spendly app

Spendly is an offline-first expense tracker. It has no Spendly account or application backend. This release does not request Android's `INTERNET` permission. Transactions, budgets, savings goals and preferences are stored in app-private Room and DataStore storage on the device. The financial database and preferences are **not encrypted by Spendly at the application level**; Android's sandbox and device security apply. The PIN verifier and related authentication state use a Keystore-protected local store, as described in `SECURITY.md`.

Penny calculates answers on-device from the user's records. Conversation text is held in memory and cleared when the app locks or the user clears the conversation. Optional category-learning preferences are stored locally only with user consent and can be inspected and deleted. Spendly does not automatically send financial records to the publisher.

### Camera, receipts and OCR

When the user chooses receipt scanning, Android's camera or Photo Picker supplies the selected image. Spendly uses a bundled on-device ML Kit Latin text recognizer. A temporary camera image may be placed in the app cache for processing; the original receipt is not normally stored as a transaction attachment. OCR output is editable and an expense requires explicit confirmation before it is saved. Receipt images are not uploaded to a Spendly server.

### Microphone and speech recognition

Spendly requests microphone access when the user starts voice entry. It prefers an on-device recognition service where available and does not retain audio recordings by default. If the selected Android speech provider may process audio remotely, Spendly requests consent for that recording. The provider's processing, storage and retention are governed by its own terms and settings, not by Spendly. Manual text entry remains available if recognition is unavailable.

### Notifications and device permissions

Optional reminders and budget notifications are scheduled locally. Android and device-manufacturer battery restrictions can delay or prevent delivery. Spendly requests microphone and notification permissions when needed. It uses Android biometric APIs but does not receive or store biometric templates.

## Device backup and deletion

Spendly sets Android `allowBackup` to `false` and excludes app-private files, databases, preferences and external app storage from the declared cloud-backup and device-transfer rules. Android or manufacturer transfer behavior can vary; users should not treat this as a guaranteed backup or as a substitute for exporting records they choose to retain. Spendly provides no automatic cloud sync. Exports saved outside the app are separate copies and are not removed when Spendly data is cleared.

Users can inspect, edit and delete records in Spendly and can use the authenticated in-app delete-data action. Clearing Spendly storage through Android settings also deletes its local records and preferences. Neither action removes exported files in Downloads or a document provider, files already shared to another app, or original images in the user's gallery.

## PDF/CSV exports and sharing

An export is created only after an explicit save or share action. The Android document picker writes to the destination selected by the user; sharing requires a separate confirmation and uses Android's Sharesheet. Once saved or shared, a report can be read outside Spendly's application lock and may be retained by the selected provider or recipient. Spendly does not automatically upload reports. Users should check included notes and hidden-amount settings before exporting and should not share reports with unintended recipients.

## Contacting Spendly by email or GitHub Issues

If you email `spendly85@gmail.com`, the privacy coordinator and team members authorized to handle the request may receive your sender address, message text and any attachments you choose to send. The mailbox is provided by Gmail; Google processes and stores email content under its own [Privacy Policy](https://policies.google.com/privacy) and [Gmail privacy information](https://support.google.com/mail/answer/10434152). Google may use service providers and infrastructure under its own terms. Spendly does not control Google's retention or processing locations. The Spendly team uses the correspondence to answer the request, follow up where needed and address security reports. The Spendly team deletes team-controlled copies of request correspondence within 90 days after resolving the request. The team may retain correspondence longer while a matter remains unresolved or when retention is necessary for legitimate legal or security obligations. Gmail applies its own processing, retention and deletion practices to provider-controlled copies.

GitHub Issues are public after launch. Reports may include the issue author's account identity, issue text and attachments and are processed by GitHub under GitHub's own privacy terms. Do not use a public issue for a private privacy request or security vulnerability.

**Do not send or post** account passwords, Spendly PINs, keystore files or passwords, authentication tokens, financial ledgers, exported reports, identifiable receipts, audio recordings, or unredacted logs. Redact names, balances, transaction details, notifications, device IDs and other personal information from any diagnostic material. Spendly cannot remove copies already received or retained by Gmail, GitHub, a recipient, or another selected service.

## Privacy questions and rights

Use the contact above to ask questions or submit a privacy-related request. The privacy coordinator will route it to the responsible team members. Spendly's local-only design means the team cannot inspect or remotely correct/delete a user's on-device ledger; use the app's controls or Android's app-storage controls for those records. The team can address correspondence it holds, subject to applicable requirements and legitimate recordkeeping. Rights and procedures depend on the laws applicable to you and in force at the time. No response-time commitment is made.

## Third-party services, analytics and advertising

This release does not request Android's Internet permission and includes no analytics or advertising SDK. Email correspondence is handled by Gmail/Google as described above. An Android speech-recognition provider may process audio, including remotely only with the per-recording consent described above. Google ML Kit terms and relevant bundled-font/library notices are listed in `THIRD_PARTY_NOTICES.md`.

## Audience and jurisdiction

Project materials describe Spendly's intended audience as young adults. The app does not implement age verification. The project is based in Sri Lanka; public distribution may make other jurisdictions relevant.

## Policy updates

The policy may be updated when the app's data handling or applicable requirements change. Changes will be dated in the published version and may be summarized in release notes. The team does not promise individual email notice to app users.
