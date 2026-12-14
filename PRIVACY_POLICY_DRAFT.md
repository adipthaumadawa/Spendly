# Spendly Privacy Policy — draft for owner/legal review

**Draft for final owner review; not yet approved for publication.** Prepared 2026-12-14 from the current source and security documentation. Confirm every statement against the exact release binary, determine whether applicable requirements call for publishing the responsible members' legal names or another legal controller identity, review applicable jurisdictions, and approve the final text before publication. Set the effective date to the actual publication date. This is not legal advice and has not received legal review.

The confirmed shared-responsibility arrangement, any legal-identity disclosure determination, final policy approval, release signing, and package review are consolidated in [`OWNER_RELEASE_CHECKLIST.md`](OWNER_RELEASE_CHECKLIST.md). The owner supplied `spendly85@gmail.com` for privacy and security inquiries and GitHub Issues for support and issue reporting after publication. The research Drive locations were rechecked on 2026-12-14 and showed no anonymous public access. This draft must remain unpublished until the remaining privacy items are completed and reviewed.

## Publisher and contact

- Publisher designation: **Spendly Group 07**. All relevant members have explicitly agreed to shared publisher responsibility. The group is not a registered company or separate legal entity.
- Developer: **Spendly Team**.
- Privacy coordinator: **Repository owner**, who handles privacy-related requests and coordinates data-protection responsibilities on behalf of the team. The coordinator's legal name is not stated here.
- Privacy and security contact: [spendly85@gmail.com](mailto:spendly85@gmail.com).
- Support and general issue reporting: the [Spendly GitHub Issues page](https://github.com/adipthaumadawa/Spendly/issues), available to the public only after repository visibility is changed.
- Legal controller identity: this draft does not assert that the group name identifies a legal person or determine which members qualify as controllers under applicable law. Before publication, establish whether the law applicable to the release requires one or more responsible members' legal names or another legal identity in the notice. Do not publish personal names without the responsible person's approval.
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

- [ ] Determine with appropriate legal review whether the applicable law requires publication of responsible members' legal names or another controller identity; obtain approval before publishing any personal name.
- [ ] Review and approve the policy text and confirm the privacy-coordinator description.
- [ ] Confirm local data, backup, deletion, cache, OCR, speech-provider and export behavior in the final release binary.
- [ ] Review ML Kit, Android speech provider, Play Store, and applicable jurisdiction requirements.
- [ ] Set the effective date to the actual publication date and publish the approved policy at a stable public URL.
- [ ] Ensure Play listing and in-app disclosures match this policy.
