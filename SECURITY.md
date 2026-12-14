# Spendly security

## Reporting a security concern

Contact **spendly85@gmail.com** with a concise description and steps to reproduce. The repository owner coordinates privacy requests and security reports on behalf of Spendly Group 07. Email correspondence, including the sender address, message and attachments, is handled by authorized team members and stored/processed through Gmail under [Google's Privacy Policy](https://policies.google.com/privacy). Do not include financial records, credentials, signing files, PINs, or unredacted logs. Please avoid posting unpatched vulnerability details in a public issue. No response-time commitment is made; this contact does not imply a staffed security response service.

## Application access

App lock is optional and off by default. After app lock is enabled, cold launches require authentication with the four-digit PIN or configured biometrics. The app can lock as soon as it leaves the foreground or after 30 seconds, one minute, or five minutes of inactivity. Settings that change the PIN, timeout, biometric enrollment, or disable app lock require a fresh PIN. Successful biometric unlock opens the app but does not authorize those changes. Locking clears Penny’s in-memory conversation.

The PIN is never stored as plaintext. Spendly derives a salted PBKDF2 verifier, using HMAC-SHA-256 on Android 8 and later and the platform HMAC-SHA-1 variant on Android 7. An Android Keystore AES-GCM key encrypts and authenticates the verifier, lock preferences and attempt state in the app’s no-backup directory. The app uses an atomic file and checks the stored result before treating a write as successful. It compares verifier bytes in constant time. Failed PIN attempts introduce a delay after the third failure, increasing to five minutes. Delays are recorded in durable storage, measured with monotonic time and conservatively reapplied after a detected reboot. Missing or unreadable keys with a credential file present leave the app locked.

Android 10 and later can use eligible biometrics through the system prompt and an authentication-bound Keystore operation. Android 11 and later explicitly request strong biometrics. Android 10 uses its legacy capability check and a per-operation Keystore key to enforce biometric authorization. Availability depends on Android, hardware and enrollment. A canceled, unavailable, or invalidated biometric unlock leaves access gated and allows PIN fallback. Changing the PIN requires setting up biometric unlock again. Spendly does not receive or store biometric templates.

## Data and recovery

Room stores financial records, budgets and net savings. DataStore stores app preferences, reminders, and approved category rules. Both use app-private Android storage. The PIN gate controls access through the app, and **Room and DataStore are not separately encrypted by Spendly**. Android device encryption and sandboxing remain platform controls. Spendly adds no cloud synchronization and excludes app data from its cloud backup and device-transfer rules. Some device manufacturers manage transfers differently. An organization deploying the app should verify its device backup policy.

PIN recovery has no reset code or bypass. A valid enrolled biometric can still open the app if its key remains usable. The current PIN is required to change or remove it without losing data. If no unlock method remains, the user can start over by clearing Spendly storage in Android Settings. This permanently removes local records, PIN, and preferences.

The in-app Delete Spendly data action requires fresh PIN verification or the Android screen credential when no app PIN exists, followed by explicit confirmation. Confirmation expires after one minute or when dismissed or backgrounded. Android’s clear-app-data operation removes the app’s private state and stops its process. It leaves original gallery photos outside Spendly alone. If verification is unavailable, use Android Settings under the device’s normal access controls.

## Entry points and data processing

- The launcher is exported. Daily reminders use an immutable PendingIntent targeting a non-exported alias. Notification requests can queue while locked and only reach financial screens after authentication. Notification text contains no ledger figures.
- Spendly sets the Android secure-window flag to block normal screenshots and recent-app thumbnails. The application lock is designed for casual access on a device whose Android OS and app sandbox are trusted. It cannot protect data from a rooted or compromised device, privileged debugging or accessibility tools, hardware cameras, or someone who knows the PIN. A four-digit PIN has limited entropy.
- The receipt FileProvider is non-exported and refers only to the temporary receipt-cache subdirectory. Camera grants are scoped to the selected output file and revoked after processing. Photo Picker and the system camera handle image access. OCR runs locally, and Spendly retains no original receipt image by default.
- Speech recognition prefers Android’s on-device engine. The default speech provider may process audio remotely only after per-recording consent. Spendly stores no audio and has no application internet permission. Penny uses local rules and keeps conversations in memory.
- PINs, speech audio, receipt text and financial records are not intentionally written to application logs. Milestone 8.5 adds no external dependency, credential or API key. The debug APK includes exported Compose tooling and test activities. Use a release build for deployment. The AndroidX profile installer receiver requires Android’s DUMP permission.

## Verification limits

Automated checks cover PIN setup and verification, timing policy, Keystore storage, cancellation and fallback, notification routing, and confirmed deletion through an injected erase action. Physical biometric authentication, OEM-specific device transfer, end-to-end OS data erasure, and TalkBack on physical devices remain manual checks.

## Financial report export

Export checks app access and the Hide amounts preference. Spendly keeps descriptions and notes out of the file unless explicitly included. Android’s document picker creates a destination. Returning from it does not write any report until the unlocked user taps Save. Sharing uses the Android Sharesheet after a separate confirmation. The report cache has a non-exported provider limited to that directory and uses temporary read grants. Unshared staging files are deleted on completion or cancellation. Shared files age out on subsequent launches or exports after 24 hours.

Saved and shared copies can be read outside Spendly’s app lock. A user-selected document provider or recipient may store them elsewhere. Spendly sends no report to a network service automatically. An interrupted save attempts to remove the incomplete file through the destination provider. A provider may decline deletion or leave an empty placeholder, including after Android stops the process.

## Milestone 9.4 audit

PIN verification cancels any outstanding biometric prompt before fallback continues. Restored retry state still gates PIN entry. Stale receipt cleanup revokes the temporary camera URI grant before removing its file. Export saves recheck active access and the amount-visibility preference throughout the copy. A provider can retain bytes it already received.

The [security audit](SECURITY_AUDIT.md) records the reviewed controls, storage-encryption assessment and device checks still outstanding. Privacy and security inquiries use the owner-supplied address above; general support is through [GitHub Issues](https://github.com/adipthaumadawa/Spendly/issues) once the repository is public.

## Milestone 9.7.4 final regression review

The final audit rechecked the exported manifest and existing tests for lock-gated reminder routing, amount-hidden export denial, private provider scope, read-only URI grants, explicit SAF save, CSV formula neutralization, and data deletion. No new security bypass was reproduced; this audit changed no authentication, permission, manifest, Room or data-retention behavior. `Dependabot` alerts are disabled for the repository, and the authenticated API did not permit an alert listing, so this audit does not claim a current automated vulnerability scan. Room remains unencrypted at the application level. Before public launch, review the storage and export disclosures, verify the signed package, and decide the public visibility of preserved author metadata; the Drive access review and team asset approval are documented in the release records.

## GitHub Actions

The CI workflows use read-only repository permissions, pinned action commits and checkout without persisted credentials. Artifacts are limited to debug builds, test and lint reports, and emulator process diagnostics from synthetic runs. CI uses unsigned release builds and receives no production signing keys. See [CI_CD.md](CI_CD.md).
