# Third-party notices

Spendly's original source code and team-owned visual assets have separate terms; see [`SOURCE_LICENSE_SCOPE.md`](SOURCE_LICENSE_SCOPE.md) and [`ASSET_RIGHTS_INVENTORY.md`](ASSET_RIGHTS_INVENTORY.md). This file records third-party software and fonts included with the Android application. It is an engineering inventory, not a legal opinion or binary-level SBOM.

## Bundled fonts

The font license texts are bundled in `app/src/main/assets/licenses/` and remain included as application assets. Retain those files in source and binary distributions.

| Font | App files | Included notice and terms |
|---|---|---|
| Abhaya Libre | `app/src/main/res/font/abhaya_*.ttf` | [`abhaya_libre.txt`](app/src/main/assets/licenses/abhaya_libre.txt), SIL Open Font License 1.1 |
| Inter | `app/src/main/res/font/inter_*.otf` | [`inter.txt`](app/src/main/assets/licenses/inter.txt), includes OFL 1.1 and Apache 2.0 text as supplied by the packaged Debian copyright notice. Preserve both; the exact upstream binary version was not recorded with the font import. |
| Noto Sans Tamil | `app/src/main/res/font/noto_sans_tamil.ttf` | [`noto_sans_tamil.txt`](app/src/main/assets/licenses/noto_sans_tamil.txt), SIL Open Font License 1.1 |
| Noto Serif Tamil | `app/src/main/res/font/noto_serif_tamil.ttf` | [`noto_serif_tamil.txt`](app/src/main/assets/licenses/noto_serif_tamil.txt), SIL Open Font License 1.1 |
| Playfair Display | `app/src/main/res/font/playfair_display.ttf` | [`playfair_display.txt`](app/src/main/assets/licenses/playfair_display.txt), SIL Open Font License 1.1; includes Reserved Font Name “Playfair Display”. |

The available notices allow bundled-font redistribution under their stated terms. The exact imported font revisions should be identified if a future source update replaces these binaries. Do not modify a font and retain a reserved name unless its license permits it.

## Resolved Android runtime components

The checked-in [`DEPENDENCY_LICENSE_INVENTORY.csv`](DEPENDENCY_LICENSE_INVENTORY.csv) records 121 distinct artifacts actually resolved from `releaseRuntimeClasspath` on 2026-12-14, each with the declared license/service terms and the authoritative artifact or parent POM URL. The metadata count is 109 Apache License 2.0 declarations (including spelling variants), 1 BSD-3-Clause declaration, 4 Android Software Development Kit License declarations, and 7 Google ML Kit Terms of Service declarations. `com.google.guava:listenablefuture:1.0` inherits its Apache declaration from its parent POM; the remaining rows declare terms directly.

The full Apache 2.0 and BSD-3-Clause license texts are included in [`THIRD_PARTY_LICENSES/`](THIRD_PARTY_LICENSES/). Android SDK and ML Kit terms are linked below; these are platform/service terms, not open-source licenses, and are not relicensed by Spendly:

- [Apache License 2.0](THIRD_PARTY_LICENSES/Apache-2.0.txt) — source of canonical text: <https://www.apache.org/licenses/LICENSE-2.0.txt>
- [BSD 3-Clause License](THIRD_PARTY_LICENSES/BSD-3-Clause.txt) — canonical SPDX text: <https://spdx.org/licenses/BSD-3-Clause.html>
- [Android Software Development Kit License](https://developer.android.com/studio/terms.html)
- [Google ML Kit Terms of Service](https://developers.google.com/ml-kit/terms)

POM declarations identify publisher-provided metadata; they do not replace review of binary notices. The 121-row inventory covers the resolved runtime classpath, not all transitive build plugins, native tooling or SDK packages. Preserve upstream `NOTICE`/copyright material from distributed dependencies where required. No report claims that POM parsing alone establishes legal compliance.

## Dependency security snapshot

On 2026-12-14, a scoped OSV batch query covered the 121 runtime coordinates plus direct AGP, Kotlin Gradle Plugin and KSP versions (124 Maven package/version pairs). It returned one advisory record: Kotlin Gradle Plugin 2.2.10 is affected by [GHSA-r937-wjx7-w2jp / CVE-2026-53914](https://github.com/advisories/GHSA-r937-wjx7-w2jp), fixed beginning at 2.4.20-Beta1. The affected component is build-time only and is not packaged in Spendly. The advisory describes unsafe deserialization of build-cache metadata. This project does not enable Gradle task-output/build-cache reuse, and CI keeps branch cache access read-only; the vulnerable cache path was therefore not enabled in the audited configuration. No plugin upgrade was applied because a compatible upgrade would change the compiler/KSP toolchain and require additional validation. Reassess before enabling a shared/untrusted build cache or before the next toolchain update.

No runtime coordinate matched an OSV advisory in that scoped snapshot. This does not certify the dependency graph or cover the complete build-time transitive graph, native components, Android SDK packages, future advisories, or license compatibility. Recheck the exact release dependency graph and current advisory sources before each public release. Gradle 9.4.1 and local Gradle-home permissions are discussed in [`SECURITY_AUDIT.md`](SECURITY_AUDIT.md); the earlier audit recommended owner-only permissions for the local Gradle cache and did not change machine settings.

## Team-owned design assets

Original Spendly branding, artwork, and approved screenshots are separately authorized by the owner for public distribution. This does not include third-party fonts/components or private research/participant material. See [`ASSET_RIGHTS_INVENTORY.md`](ASSET_RIGHTS_INVENTORY.md).
