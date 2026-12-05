# Spendly — Android development instructions

## Goal and sources
Implement the actual Spendly expense tracker for Sri Lankan young adults, not a generic finance app. The final Figma prototype and `references/` screenshots are the visual authority; read REQUIREMENTS.md, DESIGN_SYSTEM.md, ARCHITECTURE.md, ROADMAP.md, FIGMA_REFERENCE.md and TESTING.md before making changes. These documents derive product scope from the final HCI report, with engineering proposals explicitly distinguished. Use the revised design rather than the initial export when they conflict. Never treat demo values or prototype toggles as actual functionality or research outcomes.

## Existing project
Kotlin, Jetpack Compose, Material 3, package `com.spendly.app`, single `:app` module. Verified initial debug build uses compile SDK 37, target SDK 36, minimum SDK 24; Gradle 9.4.1, AGP 9.2.1 and JDK 21 were reported by the local agent. Inspect current files before acting; retain working versions and use the existing version catalog. Do not force dependency upgrades or change package identity without a clear need. Use workspace-write permissions and ask for narrowly scoped approval for external operations. Do not expose tokens, secrets, real financial data or local configuration.

## Engineering workflow
- Inspect the current project and Git status first; if no repository exists, initialize local Git only after verifying the ignore rules. Never commit credentials, local.properties, build caches or real personal data. Do not push remotely without permission.
- Work one milestone at a time. Explain the planned changes briefly, then implement, build, test and report changed files and known limitations. Avoid broad unrelated refactors. Do not claim tests passed if not run.
- Keep UI state in ViewModels, domain calculations testable, data behind repositories. Store money as integer minor units, not floats. Use Room and DataStore when the relevant milestones arrive. Preserve real data across restarts. No real financial transactions, banking connections or external AI services by default.
- Make screenshots an appearance reference, not the UI itself. Use native accessible Compose components, scalable text, meaningful semantics, localized strings and real state-driven interactions.
- Do not silently auto-save recognized expenses. Validate amount and category and provide review before confirmation. No fake sign-in, fake receipt scanning, fake AI, fake security or fake success. Features not implemented must be clearly unavailable or omitted.
- Run `./gradlew :app:assembleDebug --console=plain` after each milestone, and relevant unit/instrumented tests. Request approval if Gradle needs external cache or network access. Stop after the requested milestone and summarize results.
