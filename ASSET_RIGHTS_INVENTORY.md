# Spendly asset rights inventory

**Owner approval recorded 2026-12-14.** The project owner states that all relevant team members approved public distribution of the original Spendly Figma designs, original Spendly branding/artwork, and approved application screenshots, in the existing GitHub repository and in the signed GitHub-release APK. This inventory records that owner-provided approval; it does not independently verify authorship or extend the approval to third-party fonts, libraries, trademarks not owned by the team, participant information, or confidential research.

## Figma-derived and project artwork

The Android assets below were checked into the initial milestone checkpoint `302d853` or added by the listed feature commits. The commit history establishes when a file entered this repository, not who created it or whether public redistribution is permitted. `DESIGN_SYSTEM.md`, `FIGMA_REFERENCE.md`, and `VISUAL_AUDIT.md` map the source design and Figma node IDs. The original Figma design was not changed.

| In-app asset group | Tracked paths | First commit in current history | Current use / source context | Public rights |
|---|---|---|---|---|
| Spendly lockup and launch mark | `app/src/main/res/drawable-nodpi/spendly_lockup.png`; `app/src/main/res/drawable/spendly_launch_mark.xml`; `app/src/main/res/drawable/ic_launcher_background.xml`; `app/src/main/res/drawable/ic_launcher_foreground.xml`; `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`; `ic_launcher_round.xml`; `app/src/main/res/mipmap-*/ic_launcher*.webp` | `302d853` | Splash/onboarding branding and launcher. The Figma lockup instances are documented at `92:2739` and `92:9845`. | **Team-approved for public source and signed APK distribution.** |
| Penny companion illustrations | `app/src/main/res/drawable-nodpi/penny_intro.png`, `penny_localized.png`, `penny_reminder.png`, `penny_welcome.png` | `302d853` | Onboarding, Home, reminders, and Penny screens; Figma artwork references are in `VISUAL_AUDIT.md`. | **Team-approved for public source and signed APK distribution.** |
| Budget Garden and streak illustrations | `app/src/main/res/drawable-nodpi/progress_seed.png`, `progress_half.png`, `progress_grown.png`, `progress_bloom.png`, `progress_fire.png`, `progress_rest.png` | `b9ef59e` | Garden/streak progress states. | **Team-approved for public source and signed APK distribution.** |
| Receipt and voice illustrations | `app/src/main/res/drawable-nodpi/receipt_camera.png`, `receipt_guide.png`, `voice_entry_mic.png` | `29bdc1d` (`receipt_*`); `5574f8a` (`voice_entry_mic`) | Receipt capture and voice-entry screens. | **Team-approved for public source and signed APK distribution.** |
| Security illustration | `app/src/main/res/drawable-nodpi/security_fingerprint.png` | `8cfa0ec` | App-lock/biometric screens. | **Team-approved for public source and signed APK distribution.** |
| Custom vector icons and report-folder artwork | `app/src/main/res/drawable/allowance_flower_neutral.xml`, `ic_activity.xml`, `ic_activity_search.xml`, `ic_add.xml`, `ic_back.xml`, `ic_bell.xml`, `ic_chevron.xml`, `ic_delete.xml`, `ic_goals.xml`, `ic_home.xml`, `ic_keypad.xml`, `ic_ledger_coin.xml`, `ic_ledger_eye.xml`, `ic_ledger_food.xml`, `ic_ledger_success.xml`, `ic_ledger_transport.xml`, `ic_profile.xml`, `ic_report_folder.xml`, `ic_scan.xml`, `ic_type.xml`, `ic_voice.xml`, `report_folder_back.xml`, `report_folder_papers.xml` | `302d853` | Native vector resources used in app navigation and feature screens; design references are catalogued in `DESIGN_SYSTEM.md`. | **Team-approved for public source and signed APK distribution where original Spendly assets.** |

The code also uses framework/Material components. Those are dependency-provided resources rather than separately inventoried app-owned artwork; their notices must be included in the full dependency license review.

## Third-party fonts

The following font binaries and their source notices are tracked. The notice files state the listed licenses; retain them in any redistribution and verify the exact upstream versions and reserved-name requirements before release.

| Font files | Embedded version and upstream/license evidence | Redistribution conditions |
|---|---|---|
| `app/src/main/res/font/abhaya_regular.ttf`, `abhaya_bold.ttf` | Embedded v1.050; [`abhaya_libre.txt`](app/src/main/assets/licenses/abhaya_libre.txt); [Google Fonts upstream metadata](https://github.com/google/fonts/tree/main/ofl/abhayalibre) | SIL OFL 1.1; retain notice and license. |
| `app/src/main/res/font/inter_regular.otf`, `inter_semibold.otf` | Embedded v4.001, `git-9221beed3`; [`inter.txt`](app/src/main/assets/licenses/inter.txt); [upstream revision](https://github.com/rsms/inter/tree/9221beed3) | Preserve both OFL 1.1 and Apache 2.0 texts included in the Debian copyright-format notice. |
| `app/src/main/res/font/noto_sans_tamil.ttf`, `noto_serif_tamil.ttf` | Embedded v2.004; [`noto_sans_tamil.txt`](app/src/main/assets/licenses/noto_sans_tamil.txt), [`noto_serif_tamil.txt`](app/src/main/assets/licenses/noto_serif_tamil.txt); [Noto Tamil upstream](https://github.com/notofonts/tamil) | SIL OFL 1.1; retain both notices and licenses. |
| `app/src/main/res/font/playfair_display.ttf` | Embedded v1.203; [`playfair_display.txt`](app/src/main/assets/licenses/playfair_display.txt); [Google Fonts upstream metadata](https://github.com/google/fonts/tree/main/ofl/playfairdisplay) | SIL OFL 1.1 with Reserved Font Name “Playfair Display”; retain notice and license, and observe reserved-name condition for modified fonts. |

The versions above were read from each font binary's OpenType name table; the files were not modified. This local metadata matches the cited upstream version records where available. The audit did not byte-compare all binaries against upstream archives. Keep the supplied files and notices intact; re-verify provenance if replacing a font.

## Scope and exclusions

The team approval covers original Spendly design, branding, illustrations, and the approved synthetic-data app screenshots listed here for public source and signed GitHub-release distribution. It does not clear third-party material or confidential research. No participant records, consent forms, interview notes, private HCI report, or raw research documents are included under this approval. No such research documents are intentionally staged in this release-preparation branch.

Do not extend the team approval to font files, third-party libraries, Material/Android assets, or a third-party trademark. Their separate upstream licenses and terms govern. See [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## Existing screenshot evidence

The tracked `docs/visual-audit/*.png` captures were produced by the isolated Compose harness described in `VISUAL_AUDIT.md`, with test-only in-memory Room and synthetic records. They do not contain the user's ledger. The owner has approved publication of the approved application screenshots; this does not extend to screenshots containing private research, real transactions, device identifiers, or unrelated personal data. The README gallery uses `final-home-balance.png`, `final-daily-reports.png`, and `populated-locales.png`.
