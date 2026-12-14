# Android release signing preparation

**No production key has been generated or supplied.** The existing `release` build type remains unsigned for CI. A separate `publicRelease` build type reads four owner-managed environment variables and runs `verifyPublicReleaseSigning` before packaging. The Gradle Android Plugin provides APK and Android App Bundle tasks for that variant, but no signed APK/AAB has been built or verified.

## Distribution choice

- **Direct GitHub download:** distribute a signed APK. Users install that APK directly; upgrades require the same application ID and signing identity.
- **Google Play:** prepare a signed AAB and enroll in Play App Signing. The owner retains a protected upload key; Google manages the app-signing key for Play distribution. A bundle is not the ordinary direct-install artifact.

Do not reuse a debug key. Do not place a key, passwords, or `keystore.properties` in the project, Git history, CI artifacts, issue reports, or screenshots.

## Owner-controlled key creation and custody

The target package/version is `com.spendly.app`, `0.9.7.4-beta` / `90704`. No existing signing key was found in the repository or supplied for this release. Before creating one, the owner must confirm the key owner and choose direct APK distribution versus a future Play upload key. Do not create a second key if the owner already has a secure copy.

On the trusted owner machine, create the keystore outside the repository. `keytool` prompts for the passwords and certificate identity; do not add `-storepass`, `-keypass`, or private identity values to the command line:

```sh
umask 077
install -d -m 700 "$HOME/.local/share/spendly-signing"
keytool -genkeypair -v \
  -keystore "$HOME/.local/share/spendly-signing/spendly-release.jks" \
  -alias spendly-release \
  -keyalg RSA -keysize 2048 -validity 10000
```

First confirm who will hold the signing key and the responsible publisher's legal identity. The owner proposes shared responsibility among consenting Spendly Group 07 members, but agreement and legal identities are not yet confirmed. Do not present Spendly Group 07 as a registered company or separate legal entity, and do not invent a certificate identity. Enter only the confirmed key-holder identity in the interactive prompt. Keep the keystore outside the repository and restrict it to the owner. Supply the path and secret values to Gradle through an OS-protected secret provider or an interactive local environment setup. Never put secret values in shell history, command-line arguments, `gradle.properties` in the repository, logs, GitHub Actions, or chat. The publicRelease guard checks that the configured keystore exists and is outside the repository, and does not print secret values.

For backup, make at least two encrypted backups of the keystore on separate owner-controlled offline media/locations. Store the passwords separately in a reputable password manager with account recovery secured. Record the alias and certificate SHA-256 fingerprint, but never record the private key or password in the public repository. Verify a backup by restoring it to a separate secure location and checking the certificate fingerprint; do not test by publishing an artifact. Keep access restricted and include key rotation/recovery in the owner's release procedure. If the private key is lost, existing direct APK installations generally cannot be upgraded under a different signing identity; Play App Signing has its own upload-key reset process.

## Prepared Gradle configuration

`app/build.gradle.kts` keeps `release` unsigned and adds a separate `publicRelease` signing configuration. It reads these environment variables without printing their values:

- `SPENDLY_SIGNING_STORE_FILE`
- `SPENDLY_SIGNING_STORE_PASSWORD`
- `SPENDLY_SIGNING_KEY_ALIAS`
- `SPENDLY_SIGNING_KEY_PASSWORD`

The `prePublicReleaseBuild` lifecycle depends on a guard that fails if any value is absent or the keystore path is not a file. `assembleRelease` and existing CI continue to produce an unsigned verification artifact. `assemblePublicRelease` and `bundlePublicRelease` are the candidate signed APK/AAB entry points, but have **not** been run with a key. The release-preparation version is `90704` / `0.9.7.4-beta`; no tag or artifact exists. `publicRelease` inherits the current release shrinking setting (`isMinifyEnabled = false`).

## Owner-side build and verification commands

After the owner has created or located the approved keystore, set `SPENDLY_SIGNING_STORE_FILE` and `SPENDLY_SIGNING_KEY_ALIAS` to non-secret values. Read passwords silently into the environment in the current shell (the example commands themselves contain no secret values):

```sh
read -rsp 'Keystore password: ' SPENDLY_SIGNING_STORE_PASSWORD; echo
export SPENDLY_SIGNING_STORE_PASSWORD
read -rsp 'Key password: ' SPENDLY_SIGNING_KEY_PASSWORD; echo
export SPENDLY_SIGNING_KEY_PASSWORD
export SPENDLY_SIGNING_STORE_FILE="$HOME/.local/share/spendly-signing/spendly-release.jks"
export SPENDLY_SIGNING_KEY_ALIAS='spendly-release'

./gradlew :app:verifyPublicReleaseSigning --no-daemon --max-workers=2 --no-parallel
./gradlew :app:assemblePublicRelease --no-daemon --max-workers=2 --no-parallel
./gradlew :app:bundlePublicRelease --no-daemon --max-workers=2 --no-parallel
```

These commands are preparation instructions only; no signing credentials were supplied or used in this audit. Expected outputs are under `app/build/outputs/apk/publicRelease/` and `app/build/outputs/bundle/publicRelease/`. Verify before any distribution:

```sh
APK=app/build/outputs/apk/publicRelease/app-publicRelease.apk
AAB=app/build/outputs/bundle/publicRelease/app-publicRelease.aab
apkanalyzer manifest application-id "$APK"
apkanalyzer manifest version-name "$APK"
apkanalyzer manifest version-code "$APK"
apksigner verify --verbose --print-certs "$APK"
jarsigner -verify -verbose -certs "$AAB"
sha256sum "$APK" "$AAB"
```

For the selected direct-download channel, keep the generated output in the ignored build directory during verification. Once the owner has approved the exact file, copy it to a secure release-staging directory outside the repository under the required name `Spendly-v0.9.7.4-beta.apk`; then compute SHA-256 on that final named file and re-run `apksigner verify`/manifest inspection on that exact file. Do not add the binary to Git or upload it before final publication confirmation. The AAB command above is reserved for a future Play decision; Google Play is deferred for this beta.

Only upload the artifact selected for the confirmed channel. For a focused installation check, use a dedicated test device: if Spendly is absent, run `adb install "$APK"`; if an existing Spendly installation is already signed with this exact certificate, run `adb install -r "$APK"`. Then verify `adb shell dumpsys package com.spendly.app` and launch with `adb shell monkey -p com.spendly.app 1`. For an upgrade check, first install the signed 90704 build, create disposable synthetic data, then install a later incremented build with the same certificate using `adb install -r <next-signed.apk>` and verify launch/data continuity. Do not clear or uninstall a user's app to work around a signing mismatch. A production key must not enter CI.

## Remaining owner verification before using signing

1. The owner has selected direct GitHub Release APK distribution for version `0.9.7.4-beta` / `90704`; Google Play is deferred. Confirm the signing key owner and whether a key already exists in the owner's secure custody.
2. Owner supplies environment/secret-provider-backed inputs; no values are hard-coded or stored in repository-local files.
3. Review the `publicRelease` guard and the separate unsigned CI path before using production credentials.
4. Verify the signed APK manifest, certificate, checksum, package identity, output artifact, and install/upgrade path on a test device.
5. Add only the public certificate fingerprint and APK SHA-256 to release notes after verification. Never publish private key material.

The Gradle signing configuration was prepared without generating, reading, or storing credentials. The unsigned `release` output must not be distributed.
