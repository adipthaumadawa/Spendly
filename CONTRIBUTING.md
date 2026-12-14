# Contributing to Spendly — draft

Spendly's existing GitHub repository is currently private. After the owner enables public visibility, contributions to the eligible source paths will be governed by [`LICENSE`](LICENSE) and [`SOURCE_LICENSE_SCOPE.md`](SOURCE_LICENSE_SCOPE.md). That license does not cover design assets, screenshots, fonts, dependencies, or research materials.

## Before proposing a change

- Read `AGENTS.md`, `REQUIREMENTS.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, and the relevant audit/testing documents.
- Open an issue first for product-scope changes once the issue tracker is available. Keep proposals within an approved milestone and preserve the final Figma design, financial accuracy, privacy, and security boundaries.
- Use synthetic data only. Never commit credentials, personal financial information, receipts, audio, signing material, generated build outputs, or private research/design files.

## Pull requests

- Use a focused branch and describe the behavior change, affected requirements, and remaining limitations.
- Add or update regression tests for behavior changes; do not weaken assertions to pass.
- Run relevant Gradle checks with at most two workers. Report exact commands and results, distinguishing local/device/hosted execution.
- Do not modify Figma artwork or add new third-party assets without documented rights and attribution.
- Do not include private signing keys or release passwords. Releases are owner-controlled.

Public contribution intake starts only after the existing repository is made public and its issue/moderation and security-reporting routes are reviewed. Do not submit private research, participant data, personal financial records, signing credentials, or third-party assets without documented rights.
