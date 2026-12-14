# Owner actions before public beta publication

The technical preparation is not a publication authorization. Complete these remaining owner decisions together:

- **Publisher identity:** provide the public publisher/rights-holder name to display in the release and privacy policy.
- **Privacy/support contact:** provide one monitored public contact route (email or support URL) for privacy inquiries, defects, and security reports; set the privacy policy effective date and obtain any required jurisdictional review.
- **HCI acknowledgements:** provide Spendly Group 07 member preferred names/order, or explicitly approve group-level credit only.
- **Commit author privacy:** existing preserved Git history includes an author email that appears to be a personal mailbox. Confirm it may become public, or keep the repository private until an approved privacy-preserving approach is chosen. Removing/changing it requires history rewriting, which is not authorized and conflicts with the current preservation requirement; no email address is repeated in public-facing project docs.
- **Drive research access:** revoke the public “anyone” writer permissions on both the linked final report and its containing reference folder, review intended collaborator access, and confirm they are not publicly accessible before changing repository visibility. The old URLs remain in prior Git commits; they are no longer present in the current `FIGMA_REFERENCE.md`. No Git history rewrite was performed.
- [x] **Existing CI APK artifacts:** deleted the 14 active historical `spendly-debug-apk` artifacts on 2026-12-14; the GitHub API returned zero active matches afterward. New CI runs do not upload debug APKs. Recheck immediately before repository visibility changes and review remaining short-lived reports.
- **Production signing:** confirm the owner-controlled distribution signing key exists or create/back it up using [`RELEASE_SIGNING.md`](RELEASE_SIGNING.md). Do not send credentials in chat.
- **Privacy/legal review:** approve the exact privacy policy against the signed release binary and applicable law. The current policy remains a draft until the publisher/contact details and review are complete.
- **Publication package:** after signing and verification, review and approve the exact APK, SHA-256, signing certificate fingerprint, tag `v0.9.7.4-beta`, release notes, repository visibility, and GitHub Release before publication.

No service contact, publisher identity, individual HCI names, signing credential, or policy effective date has been invented.
