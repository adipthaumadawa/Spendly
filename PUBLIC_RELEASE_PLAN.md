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

## Publication gates and clearance evidence

1. **Research-link access control — remediated, recheck before launch.** On 2026-12-14, metadata for all four previously identified Drive locations showed only owner access and no `anyone` permission. Historical URLs remain in preserved Git commits, but the linked materials are no longer anonymously shared according to current metadata. This does not establish the complete collaborator roster or rule out previous access. Do not remove or alter historical commits.
2. **Historical CI debug APK artifacts — cleared, recheck before visibility change.** The 14 active `spendly-debug-apk` artifacts were deleted on 2026-12-14 with owner authorization, and the artifacts API then reported zero active matches. Future workflow runs no longer upload debug APKs. Short-lived test/lint reports remain and should be reviewed again immediately before changing visibility.
3. **Production signing — APK verified; key backup pending.** The supplied APK was independently verified on 2026-12-14 for signature, certificate, hash, package, version and SDK range; the owner reports successful HONOR installation and launch/use, with ADB package confirmation. The keystore remains owner-only and outside Git. Confirm two separate encrypted backups and one restore check; never send passwords or key material through chat or Git.
4. **Privacy Policy — blocking for release.** The policy draft now identifies the confirmed publisher designation/shared responsibility, privacy coordinator, contact routes, Gmail handling, local storage, backup, export, and deletion behavior. The legally accurate controller identity and final policy approval remain open. The owner approved a 90-day routine retention period for team-controlled request-email copies after resolution, with exceptions for unresolved matters and legitimate legal/security obligations; the draft records this. No individual names are included without approval. Set the effective date to the actual publication date.
5. **Third-party notices — prepared for the reviewed graph.** All 121 resolved runtime artifacts have license/service-term declarations in artifact or parent POM metadata; no blank or unknown declaration was found in the checked inventory. Apache/BSD texts, all five bundled font notices, Android SDK terms and ML Kit terms are recorded. The supplied signed release APK contains all five bundled font-license assets. No mandatory redistribution omission was identified in this scoped review. This inventory is not legal advice or a complete binary SBOM. The separate build-tool advisory and mitigation are disclosed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
6. **HCI acknowledgement — resolved at group level.** The owner approved crediting Spendly Group 07; no individual names are inferred.
7. **Commit-author privacy — pending.** Existing preserved history contains a personal author email. One personal author email is present in preserved reachable history. The owner must explicitly decide whether that historical address may become public; it is intentionally not repeated in this document. No history rewrite is authorized; if exposure is not approved, the existing repository must remain private until a separate safe decision is made.

## Preparation state

- The release-preparation branch adopts `versionName = "0.9.7.4-beta"` and `versionCode = 90704`; no tag exists.
- The `publicRelease` Gradle variant uses owner-managed environment variables and rejects signing material inside the repository. The signed APK has been built and verified; no AAB is needed for direct APK distribution. `release` remains unsigned and is only for verification.
- The README points to approved existing synthetic-data screenshots. No user financial records, participant materials, or new screenshots were added.
- `FIGMA_REFERENCE.md` retains design node references but no longer links to the research report or folder. The original Figma artwork is team-approved for public distribution; this is distinct from the Figma file's sharing settings and does not clear research content.
- `.gitignore` excludes keystores, local configuration, databases, exports, build outputs, audio, `.fig` files and the local `references/` directory. No tracked files exist in `references/`.
- A high-confidence local history scan found no common API-key/private-key token patterns or participant identity/consent markers. `gitleaks` and `trufflehog` are not installed, so this is not a complete secret or personal-data scan.
- Historical commits and contributor attribution are preserved. No history rewrite, repository creation, public visibility change, tag, release, or APK upload has occurred.

## Publication sequence after blockers

1. Complete the remaining owner items in [`OWNER_RELEASE_CHECKLIST.md`](OWNER_RELEASE_CHECKLIST.md): controller identity/legal review, policy approval, historical author-email exposure decision, encrypted key backups and final package review. Recheck Drive access and historical artifacts immediately before launch.
2. Verify and back up the existing release key in owner-controlled encrypted storage.
3. Supply signing inputs securely; build `assemblePublicRelease` and verify package/version, signature certificate, install behavior, and SHA-256. Do not build a Play bundle for this release unless the distribution target changes.
4. Complete Privacy Policy and third-party notice review; release notes already credit Spendly Group 07 at the owner-approved group level.
5. Review the exact current `main` history and CI artifacts again. Do not rewrite history.
6. Present exact repository visibility change, tag, APK filename/size/hash/certificate fingerprint, release text, notices, policy/support links, and known limitations for final publication confirmation.
7. Only after that final confirmation, change the existing repository's visibility and publish a GitHub Release. Do not create another repository or a separate snapshot.
