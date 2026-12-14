# Spendly Privacy Policy — draft for owner/legal review

**Not approved for publication.** Draft prepared 2026-12-14 from the current source and security documentation. Confirm every statement against the exact release binary, identify the legal data controller, review applicable jurisdictions, and approve the final text before publication. Set the effective date to the actual publication date. This is not legal advice and has not received legal review.

The remaining publisher responsibility and legal-identity confirmation, final policy approval, release signing, and package review are consolidated in [`OWNER_RELEASE_CHECKLIST.md`](OWNER_RELEASE_CHECKLIST.md). The owner supplied `spendly85@gmail.com` for support, privacy and security inquiries, with GitHub Issues as the issue-reporting route after publication. The research Drive locations were rechecked on 2026-12-14 and showed no anonymous public access. This draft must remain unpublished until the remaining privacy items are completed and reviewed.

## Proposed publisher and contact — confirmation required

- Proposed publisher name: **Spendly Group 07**, pending explicit agreement by all responsible members. The group is not described as a registered company or separate legal entity.
- The owner proposes shared publisher responsibility among consenting Spendly Group 07 members. Each responsible person's legal identity and agreement must be confirmed before this policy is published. Do not infer that agreement from group membership.
- Support, privacy and security contact supplied by the owner: [spendly85@gmail.com](mailto:spendly85@gmail.com).
- General issue reporting: the [Spendly GitHub Issues page](https://github.com/adipthaumadawa/Spendly/issues), available to the public only after repository visibility is changed.
- Country: Sri Lanka. This does not establish a legal publisher identity or substitute for jurisdiction-specific review.
- Effective date: **set to the actual date this policy is published**; no publication date is claimed by this draft.

## Information Spendly stores

Spendly is designed for local financial tracking without a Spendly account or application backend. The reviewed app manifest removes the Android `INTERNET` permission. Transaction records, budgets, savings goals, and settings are stored in app-private Room and DataStore storage on the device. Financial records and preferences do not receive additional application-level database encryption; Android sandboxing and device protection apply. The PIN verifier and related authentication state use a Keystore-protected local store, as described in `SECURITY.md`.

Penny calculates answers on the device from recorded information. Its conversation is kept in memory and is cleared when the app locks or the user clears it. Optional category-learning preferences are stored locally and require consent; the user can inspect and delete them.

## Camera, receipt images, and OCR

When the user chooses receipt scanning, Android's camera or photo picker provides an image. Receipt text recognition uses the bundled on-device ML Kit Latin recognizer. A temporary app cache image may be created for camera capture and is intended to be removed after processing or cleanup. Spendly does not upload receipt images to a Spendly server and does not store the original image as a transaction attachment by default. The user can correct extracted fields and must confirm before saving an expense.

## Microphone and speech recognition

Spendly asks for microphone access when the user starts voice entry. It prefers an available on-device recognition service and does not retain audio recordings by default. If the configured Android speech provider may process audio remotely, Spendly asks for per-recording consent before using it. That provider's data handling and retention are controlled by the provider and device configuration, not Spendly; consult the provider's own disclosure. Text entry remains available when speech recognition is unavailable.

## Notifications and device permissions

Optional notifications and reminders are scheduled locally. Android may restrict or delay delivery. The app requests notification and microphone permissions as needed and uses biometric APIs without receiving or storing biometric data. Device permission state and operating-system services are controlled by Android and the device manufacturer.

## Sharing and deletion

PDF and CSV exports are created only after an explicit save or share action. A user-selected document provider or the selected Sharesheet app receives the file. Once copied or shared, a report may be accessible outside Spendly's app lock and is controlled by that provider or recipient. Spendly does not automatically upload reports.

The app offers an authenticated delete-data action and Android also provides app-storage clearing. Deleting Spendly's private app data does not delete files the user exported to Downloads, a document provider, or another app, nor does it delete original photos in the user's gallery.

## Analytics, advertising, and third-party services

The reviewed source manifest has no Internet permission and the declared app dependencies do not include an analytics or advertising SDK. Device speech recognition may be an external Android service as described above. Recheck the merged release manifest, resolved release dependencies, platform behavior, and the release binary before publishing these statements. Google ML Kit's current terms and processing information are linked in `THIRD_PARTY_NOTICES.md`.

## Children, jurisdiction, and rights

The intended audience is described in project materials as young adults, but no age-gating or jurisdiction-specific legal review is documented here. The responsible publisher(s) must determine applicable age, consumer, privacy, and data-subject requirements before release. Inquiries may be sent to the contact above; no response-time commitment is stated.

## Approval checklist

- [ ] Confirm the legal publisher/data controller and review the policy text.
- [ ] Confirm local data, backup, deletion, cache, OCR, speech-provider and export behavior in the final release binary.
- [ ] Review ML Kit, Android speech provider, Play Store, and applicable jurisdiction requirements.
- [ ] Set the effective date to the actual publication date and publish the approved policy at a stable public URL.
- [ ] Ensure Play listing and in-app disclosures match this policy.
