# Android release signing preparation

**The signed beta artifact has been built and verified.** The owner-controlled keystore is at `$HOME/.local/share/spendly-signing/spendly-release.jks`, mode `600`, owned by the current user; the owner reports alias `spendly-release`, RSA 2048-bit, validity 10000 days, and subject `CN=Spendly, OU=Development, O=Spendly Group 07, C=LK`. The supplied artifact independently verifies with APK Signature Scheme v2 and certificate SHA-256 `0e94d3e9066c92fc85c4acecfe6d8f6d70314e8aa6209367d96b9b6ecd66043a`. Its SHA-256 is `58db8b546c74269ebd8c9c99fe08fd7c6a685842370e84f94d05dde86224d22a`; package/version is `com.spendly.app`, `0.9.7.4-beta` / `90704`. The keystore password was not read or recorded in this review. The certificate's `O` field is metadata and does not represent Spendly Group 07 as a registered company or separate legal entity. The existing `release` build type remains unsigned for CI. A separate `publicRelease` build type reads four owner-managed environment variables and runs `verifyPublicReleaseSigning` before packaging.

## Distribution choice

- **Direct GitHub download:** distribute a signed APK. Users install that APK directly; upgrades require the same application ID and signing identity.
- **Google Play:** prepare a signed AAB and enroll in Play App Signing. The owner retains a protected upload key; Google manages the app-signing key for Play distribution. A bundle is not the ordinary direct-install artifact.

Do not reuse a debug key. Do not place a key, passwords, or `keystore.properties` in the project, Git history, CI artifacts, issue reports, or screenshots.

## Owner-controlled key verification and custody

The target package/version is `com.spendly.app`, `0.9.7.4-beta` / `90704`. **Do not generate another key.** On the trusted owner machine, verify the reported keystore, alias, certificate validity and SHA-256 fingerprint. `keytool` prompts for the password; do not add `-storepass` or `-keypass` to the command line:

```sh
stat -c 'mode=%a owner=%U:%G' "$HOME/.local/share/spendly-signing/spendly-release.jks"
keytool -list -v \
  -keystore "$HOME/.local/share/spendly-signing/spendly-release.jks" \
  -alias spendly-release
```

Keep the keystore outside the repository and restrict it to the owner. The observed mode is `600`; retain restrictive file and parent-directory permissions. Never put the key or secret values in the repository, shell history, command-line arguments, repository `gradle.properties`, logs, GitHub Actions, issue reports, screenshots, or chat. The `publicRelease` guard checks that the configured keystore exists and is outside the repository, and does not print secret values.

### Owner-approved backup arrangement

The owner replaced the former two-offline-media requirement. Publication custody requires: (1) the owner-controlled original key; (2) an encrypted local backup; (3) a verified encrypted off-device backup in restricted personal storage; (4) an additional encrypted copy on a separate owner-controlled device; and (5) a successful restore verification. Do not describe online/restricted personal storage as offline storage. Keep each encrypted copy outside Git, with mode `600`; store its password separately in a password manager. Verify ciphertext and restored-key hashes locally, and confirm the alias and certificate fingerprint using the hidden `keytool` prompt. Do not publish local paths, ciphertext hashes, key material, or passwords.

The owner reports a successful restore test for Backup 1. Current local evidence identifies an encrypted local copy, but both local backup paths are on the laptop's same NVMe partition and hash identically. No restricted off-device copy or separate owner-controlled-device copy was found in the paths/devices checked. A targeted Google Drive filename search returned no result; this does not establish that no copy exists in other services or locations. Therefore the revised custody requirements are not yet independently evidenced.

Keep the key and backup passwords separate, document the custodian, and include key loss/rotation response in the release procedure. A different signing identity generally cannot upgrade existing direct APK installations.

### Current owner backup evidence (2026-12-14)

The owner reports that Backup 1 was decrypted locally, matched the original keystore byte-for-byte, and passed `keytool` verification for alias `spendly-release` and certificate SHA-256 `0e94d3e9066c92fc85c4acecfe6d8f6d70314e8aa6209367d96b9b6ecd66043a`. Local checks found both encrypted files have identical SHA-256 hashes; packet metadata identifies AES-256 in CFB mode. The two files are in different folders on the same laptop NVMe filesystem. Their modes are `600`. The restore result is owner-reported, not independently repeated in this session.

## Prepared Gradle configuration

`app/build.gradle.kts` keeps `release` unsigned and adds a separate `publicRelease` signing configuration. It reads these environment variables without printing their values:

- `SPENDLY_SIGNING_STORE_FILE`
- `SPENDLY_SIGNING_STORE_PASSWORD`
- `SPENDLY_SIGNING_KEY_ALIAS`
- `SPENDLY_SIGNING_KEY_PASSWORD`

The `prePublicReleaseBuild` lifecycle depends on a guard that fails if any value is absent or the keystore path is not a file. `assembleRelease` and existing CI continue to produce an unsigned verification artifact. `assemblePublicRelease` and `bundlePublicRelease` are the signed APK/AAB entry points. The owner supplied a signed APK produced with the configured key; the exact APK was independently verified as described above. The release-preparation version is `90704` / `0.9.7.4-beta`; the artifact is built, but no tag or GitHub release exists. `publicRelease` inherits the current release shrinking setting (`isMinifyEnabled = false`). Google Play is deferred; do not build an AAB for this beta.

## Owner-side build and verification commands

After the owner verifies and backs up the existing keystore, set `SPENDLY_SIGNING_STORE_FILE` and `SPENDLY_SIGNING_KEY_ALIAS` to non-secret values. Read passwords silently into the environment in the current shell (the example commands themselves contain no secret values). Do not use a shell that records entered values or terminal output:

```sh
read -rsp 'Keystore password: ' SPENDLY_SIGNING_STORE_PASSWORD; echo
export SPENDLY_SIGNING_STORE_PASSWORD
read -rsp 'Key password: ' SPENDLY_SIGNING_KEY_PASSWORD; echo
export SPENDLY_SIGNING_KEY_PASSWORD
export SPENDLY_SIGNING_STORE_FILE="$HOME/.local/share/spendly-signing/spendly-release.jks"
export SPENDLY_SIGNING_KEY_ALIAS='spendly-release'

./gradlew :app:verifyPublicReleaseSigning --no-daemon --max-workers=2 --no-parallel
./gradlew :app:assemblePublicRelease --no-daemon --max-workers=2 --no-parallel
unset SPENDLY_SIGNING_STORE_PASSWORD SPENDLY_SIGNING_KEY_PASSWORD SPENDLY_SIGNING_STORE_FILE SPENDLY_SIGNING_KEY_ALIAS
```

The supplied artifact is outside the repository in the owner-controlled release-staging directory as `Spendly-v0.9.7.4-beta.apk` and was re-verified on 2026-12-14. Its staged file mode is `600`; it is excluded from the repository. The following are reproduction and verification commands for a future rebuild; no rebuild was performed in this review:

```sh
APK=app/build/outputs/apk/publicRelease/app-publicRelease.apk
apkanalyzer manifest application-id "$APK"
apkanalyzer manifest version-name "$APK"
apkanalyzer manifest version-code "$APK"
apksigner verify --verbose --print-certs "$APK"
sha256sum "$APK"
```

For direct download, keep the generated output in the ignored build directory during verification. After the owner approves the exact file, copy it to secure release staging outside the repository under `Spendly-v0.9.7.4-beta.apk`; compute SHA-256 on that final named file and rerun signature/manifest inspection on it. Do not add the binary to Git or upload it before publication confirmation.

Only upload the artifact selected for the confirmed channel. For a focused installation check, use a dedicated test device: if Spendly is absent, run `adb install "$APK"`; if an existing Spendly installation is already signed with this exact certificate, run `adb install -r "$APK"`. Then verify `adb shell dumpsys package com.spendly.app` and launch with `adb shell monkey -p com.spendly.app 1`. For an upgrade check, first install the signed 90704 build, create disposable synthetic data, then install a later incremented build with the same certificate using `adb install -r <next-signed.apk>` and verify launch/data continuity. Do not clear or uninstall a user's app to work around a signing mismatch. A production key must not enter CI.

## Remaining key-custody confirmation for publication

1. The owner selected direct GitHub Release APK distribution for `0.9.7.4-beta` / `90704`; Google Play is deferred. The existing key must be retained; do not generate another.
2. Apply the owner's revised custody arrangement: keep the encrypted local copy, verify an encrypted off-device copy in restricted personal storage, and keep an additional encrypted copy on a separate owner-controlled device. The owner reports one successful restore check. Current evidence only confirms two byte-identical encrypted files on the laptop's same NVMe partition; those do not satisfy the off-device or separate-device parts. Do not describe online storage as offline. Keep passwords separate from the encrypted media and never transmit them through chat.
3. The signed APK manifest, certificate, checksum, package identity and focused HONOR install/launch have been verified. No full suite was repeated.
4. Only the public certificate fingerprint and APK SHA-256 may appear in release materials. Never publish private key material.

The signed APK was installed on the owner's HONOR JDY-LX2 / Android 16 (API 36) device. The owner reports successful manual launch and normal use; ADB confirmed package version and MainActivity resolution. This focused check does not replace the earlier documented regression results or constitute a full release suite. The unsigned `release` output must not be distributed.
