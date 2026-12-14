# Public beta release plan

**Preparation only.** The existing GitHub repository remains private. This plan does not change visibility, create a release tag, upload an APK, or publish a release.

## Approved release target

- Existing repository only: <https://github.com/adipthaumadawa/Spendly>
- Application: Spendly, package `com.spendly.app`
- Version: `0.9.7.4-beta`, version code `90704`
- Proposed release tag: `v0.9.7.4-beta`
- Distribution: GitHub Releases with a verified production-signed APK and SHA-256 checksum
- Google Play: deferred
- Eligible source code: MIT under [`LICENSE`](LICENSE) and [`SOURCE_LICENSE_SCOPE.md`](SOURCE_LICENSE_SCOPE.md)
- Original Spendly designs, branding, and approved application screenshots: team public-distribution approval recorded in [`ASSET_RIGHTS_INVENTORY.md`](ASSET_RIGHTS_INVENTORY.md)

## Prepared GitHub presentation

- Proposed repository description: **Offline-first, multilingual Android expense tracker for Sri Lankan young adults. Track LKR spending, budgets, savings, and reports privately on device.**
- Proposed topics: `android`, `kotlin`, `jetpack-compose`, `expense-tracker`, `personal-finance`, `offline-first`, `sinhala`, `tamil`, `sri-lanka`.
- Keep the existing repository's commit graph, branches, pull requests, and contributor attribution. No second repository or history snapshot is part of this plan.
- Include `THIRD_PARTY_NOTICES.md`, `DEPENDENCY_LICENSE_INVENTORY.csv`, `THIRD_PARTY_LICENSES/`, and the bundled font notices in the source and release documentation. Attach the required notice package to the GitHub Release alongside the signed APK; do not claim the font/dependency materials are MIT-licensed.

## Publication blockers

1. **Research-link access control — blocking.** The historical final HCI report and its containing Google Drive folder currently show an `anyone: writer` permission in Drive metadata. Their URLs remain in existing Git commits. The current `FIGMA_REFERENCE.md` no longer links them, but publication of this repository's full history would retain those URLs. Before repository visibility changes, the owner must revoke broad Drive access, review intended collaborators, and confirm the report/folder are no longer accessible to anyone. Do not remove or alter historical commits under current instructions. This permission does not prove that anyone accessed or changed the material; it is an excessive-access risk requiring remediation.
2. **Existing CI debug APK artifacts — blocking until cleared.** Historical GitHub Actions runs retain `spendly-debug-apk` artifacts, with five-day retention. Anyone with repository read access can download workflow artifacts; after a visibility change that includes the public. The workflow has been updated so future runs no longer upload debug APKs, but the owner must let the existing artifacts expire or delete them before the repository becomes public. Reports remain short-lived and should be reviewed for diagnostic content.
3. **Production signing — blocking for binary distribution.** No production key is recorded in the repository or provided through the configured owner-controlled signing inputs. Create or locate and safely back up the owner's key using [`RELEASE_SIGNING.md`](RELEASE_SIGNING.md). Do not send credentials in chat.
4. **Privacy/support publication details — blocking for release.** Publisher/data-controller identity, monitored privacy/support/security contact, policy effective date, and owner/legal review are still missing. See [`OWNER_RELEASE_CHECKLIST.md`](OWNER_RELEASE_CHECKLIST.md). The current privacy text is a draft and must not be represented as final.
5. **Third-party notice review — blocking for signed distribution.** The 121-artifact resolved runtime inventory and applicable license texts are prepared. Preserve the bundled font licenses and third-party notices; review the exact release dependency graph and required notices/Google terms before distributing the binary. The scoped vulnerability snapshot and Kotlin build-plugin finding are disclosed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
6. **Named HCI acknowledgements.** The project currently credits Spendly Group 07 at group level. Individual preferred names/order are not present in the repository; supply them or approve group-only credit before final release notes.
7. **Commit-author privacy.** Existing preserved history includes an apparent personal author email. The owner must confirm public exposure is acceptable. Redacting it would require history rewriting and separate approval, so this branch preserves the existing records.

## Preparation state

- The release-preparation branch adopts `versionName = "0.9.7.4-beta"` and `versionCode = 90704`; no tag exists.
- The `publicRelease` Gradle variant uses owner-managed environment variables and rejects signing material inside the repository. No signed APK/AAB has been built. `release` remains unsigned and is only for verification.
- The README points to approved existing synthetic-data screenshots. No user financial records, participant materials, or new screenshots were added.
- `FIGMA_REFERENCE.md` retains design node references but no longer links to the research report or folder. The original Figma artwork is team-approved for public distribution; this is distinct from the Figma file's sharing settings and does not clear research content.
- `.gitignore` excludes keystores, local configuration, databases, exports, build outputs, audio, `.fig` files and the local `references/` directory. No tracked files exist in `references/`.
- A high-confidence local history scan found no common API-key/private-key token patterns or participant identity/consent markers. `gitleaks` and `trufflehog` are not installed, so this is not a complete secret or personal-data scan.
- Historical commits and contributor attribution are preserved. No history rewrite, repository creation, public visibility change, tag, release, or APK upload has occurred.

## Publication sequence after blockers

1. Complete the owner items in [`OWNER_RELEASE_CHECKLIST.md`](OWNER_RELEASE_CHECKLIST.md), especially Drive permission revocation and CI artifact expiry/deletion.
2. Create/locate and back up the release key in owner-controlled storage.
3. Supply signing inputs securely; build `assemblePublicRelease` and verify package/version, signature certificate, install behavior, and SHA-256. Do not build a Play bundle for this release unless the distribution target changes.
4. Complete privacy/support and third-party notice review; finalize release notes and group acknowledgements.
5. Review the exact current `main` history and CI artifacts again. Do not rewrite history.
6. Present exact repository visibility change, tag, APK filename/size/hash/certificate fingerprint, release text, notices, policy/support links, and known limitations for final publication confirmation.
7. Only after that final confirmation, change the existing repository's visibility and publish a GitHub Release. Do not create another repository or a separate snapshot.
