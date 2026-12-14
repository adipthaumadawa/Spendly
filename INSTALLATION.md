# Spendly installation instructions — release draft

**No public installable release is available yet.** The existing repository is private, and no production-signed APK or AAB has been produced or approved for distribution. Do not install `app-debug.apk` or `app-release-unsigned.apk` as the public beta.

## Future direct APK installation

After the owner resolves the release gates, approves the final package, and publishes the signed `v0.9.7.4 Beta` release (`versionName 0.9.7.4-beta`, `versionCode 90704`, tag `v0.9.7.4-beta`) in the existing Spendly GitHub repository:

1. Download the APK from the official Spendly GitHub Release page linked by the project owner.
2. Verify its published SHA-256 checksum and signing-certificate fingerprint against the release page.
3. Open the downloaded APK on an Android device and follow Android's one-time prompt to allow installation from that source, if needed.
4. Review the package name (`com.spendly.app`) and version in Android's installer before confirming.
5. If Android reports a signature mismatch with an existing Spendly installation, stop. Do not uninstall or clear data to work around it; ask for help through the [Spendly issue tracker](https://github.com/adipthaumadawa/Spendly/issues) after it is public. Privacy or security questions can be sent to [adipthaumadawa@gmail.com](mailto:adipthaumadawa@gmail.com).

The final release must document its tested Android versions, file size, version code, signature fingerprint, and known limitations before these instructions are activated.

## Google Play installation

If the owner chooses Play distribution, users install from the official Play listing. The AAB is a store upload artifact and is not installed directly by ordinary users. The listing URL and supported-device details are pending the owner's distribution decision.

## Developer build

Developers with repository access can follow the source-build steps in `README.md`. A locally built debug APK is for development/testing only, has a different signature, and must not be presented as the public beta.
