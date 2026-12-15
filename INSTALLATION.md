# Install Spendly v0.9.7.4 Beta

Once published, Spendly will be available as a signed APK through the [official GitHub prerelease](https://github.com/adipthaumadawa/Spendly/releases/tag/v0.9.7.4-beta). If the release page is not available, publication is still pending; do not download a debug or unsigned APK from CI.

## Package details

- Package: `com.spendly.app`
- Version: `0.9.7.4-beta` (version code `90704`)
- Minimum Android version: Android 7.0 (API 24)
- APK: `Spendly-v0.9.7.4-beta.apk` (55,731,109 bytes)
- SHA-256: `58db8b546c74269ebd8c9c99fe08fd7c6a685842370e84f94d05dde86224d22a`
- Signing certificate SHA-256: `0e94d3e9066c92fc85c4acecfe6d8f6d70314e8aa6209367d96b9b6ecd66043a`

The matching checksum file is attached to the release. Verify the APK checksum and signing certificate fingerprint against these values before installation.

## Install on Android

1. Download the APK from the official release page above.
2. Verify its SHA-256 checksum before opening it. On a computer, for example, run `sha256sum Spendly-v0.9.7.4-beta.apk` and compare the output with the value above.
3. Open the downloaded APK on your Android device. Android may ask you to allow installation from the browser or file manager you used; grant that one-time permission only if you trust the source.
4. Review the app name and package in Android's installer, then confirm installation.

Spendly's production signing key differs from development/debug keys. If Android reports a signature conflict with an existing development build, stop and contact [Spendly support](mailto:spendly85@gmail.com). Do not uninstall or clear existing app data just to bypass a signature mismatch. Back up any records you need before removing an existing installation; the app does not provide cloud synchronization.

## Privacy and support

Review the [Privacy Policy](PRIVACY_POLICY.md) before installation. Direct privacy, security, and support contact: [spendly85@gmail.com](mailto:spendly85@gmail.com). General issues can be reported through [GitHub Issues](https://github.com/adipthaumadawa/Spendly/issues). Do not include financial records, PINs, credentials, identifiable receipts, or unredacted logs in an issue.

## Google Play

Google Play distribution is deferred. The APK is for direct installation; there is no Play Store listing or AAB download for this beta.

## Developer build

Developers can build from source by following the instructions in `README.md`. Debug and unsigned release outputs are for development or verification only and are not the public beta.
