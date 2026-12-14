# Android release signing preparation

**The owner reports a production key has been created; no signed artifact has yet been built or verified.** The local keystore was observed at `$HOME/.local/share/spendly-signing/spendly-release.jks`, mode `600`, owned by the current user. Owner-reported alias is `spendly-release`, RSA 2048-bit, validity 10000 days, certificate subject `CN=Spendly, OU=Development, O=Spendly Group 07, C=LK`. The password-protected keystore and certificate have not been inspected because the owner must enter its password locally. The certificate's `O` field is metadata and does not represent Spendly Group 07 as a registered company or separate legal entity. The existing `release` build type remains unsigned for CI. A separate `publicRelease` build type reads four owner-managed environment variables and runs `verifyPublicReleaseSigning` before packaging.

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

### Encrypted backup procedure

1. Prepare two separate owner-controlled offline media locations encrypted at rest. Do not use the repository or an unencrypted/shared folder.
2. Copy the keystore to each location with owner-only file permissions. Keep the keystore password in a password manager separate from the backup media.
3. Compare SHA-256 hashes of the original and copies locally. Keep hashes only in private owner records if desired; never copy the keystore itself into public records.
4. Restore one copy to a temporary secure directory, check its mode, and run the `keytool -list -v` command above. Confirm the alias and certificate SHA-256 fingerprint match the original. Remove the temporary restored copy securely after verification.
5. Keep the key and backup passwords separate, document the custodian, and include key loss/rotation response in the release procedure. A different signing identity generally cannot upgrade existing direct APK installations.

## Prepared Gradle configuration

`app/build.gradle.kts` keeps `release` unsigned and adds a separate `publicRelease` signing configuration. It reads these environment variables without printing their values:

- `SPENDLY_SIGNING_STORE_FILE`
- `SPENDLY_SIGNING_STORE_PASSWORD`
- `SPENDLY_SIGNING_KEY_ALIAS`
- `SPENDLY_SIGNING_KEY_PASSWORD`

The `prePublicReleaseBuild` lifecycle depends on a guard that fails if any value is absent or the keystore path is not a file. `assembleRelease` and existing CI continue to produce an unsigned verification artifact. `assemblePublicRelease` and `bundlePublicRelease` are the signed APK/AAB entry points. Neither has yet been run with the supplied key. The release-preparation version is `90704` / `0.9.7.4-beta`; no tag or artifact exists. `publicRelease` inherits the current release shrinking setting (`isMinifyEnabled = false`). Google Play is deferred; do not build an AAB for this beta.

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

The commands have not yet been run with the key. Expected APK output is under `app/build/outputs/apk/publicRelease/`. Verify before distribution:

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

## Remaining owner verification before using signing

1. The owner selected direct GitHub Release APK distribution for `0.9.7.4-beta` / `90704`; Google Play is deferred. Verify and back up the existing key; do not generate another.
2. Owner supplies environment-backed inputs locally through hidden prompts. No password is requested through chat, hard-coded, or stored in repository files.
3. Review the `publicRelease` guard and the separate unsigned CI path before using production credentials.
4. Verify the signed APK manifest, certificate, checksum, package identity, output artifact, and install/upgrade path on a test device.
5. Add only the public certificate fingerprint and APK SHA-256 to release notes after verification. Never publish private key material.

The Gradle signing configuration was prepared without reading, storing or transmitting credentials. The owner reports a key exists; it has not been used to produce a release artifact. The unsigned `release` output must not be distributed.
