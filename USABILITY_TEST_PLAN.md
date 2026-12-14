# Spendly human usability test plan

## Purpose and status

This is a preparation guide for moderated usability sessions with Spendly. No participants have been recruited or observed and no usability outcomes, task times, satisfaction results, or SUS scores exist yet. Use [PHYSICAL_DEVICE_TESTING.md](PHYSICAL_DEVICE_TESTING.md) for the device checklist and [TESTING.md](TESTING.md) for automated verification. This plan is not a substitute for any institutional review or applicable research approval that may be required.

Automated physical-device instrumentation is not a participant usability study. The HONOR JDY-LX2 / Android 16 API 36 later completed the full connected suite at 63/63 with no failures or skips (M9.7.1); focused M9.7.2 classes also passed as recorded in `MANUAL_HARDWARE_TEST_REPORT.md`. These are software/instrumentation results, not participant outcomes.

On 2026-12-12, the owner reported selected TalkBack observations: Home focus order seemed clear; Add Expense fields and buttons were announced clearly; Reports chart and empty-state meaning were understandable. TalkBack was disabled afterward. These limited owner observations do not establish application-wide TalkBack conformance. ADB did not find Switch Access installed. Other tests, including participant task completion, satisfaction, SUS, and moderated usability sessions, have no results yet.

M9.7.3 automated verification on the same HONOR device passed six localized receipt/voice semantic checks, the 13-test onboarding class (13/13), and the previously affected receipt case (1/1). An initial full run had 12 absent-hierarchy failures and no per-test logcat; the subsequent full suite passed **69/69, 0 failures, 0 skipped**. The original trigger remains unconfirmed. These are instrumentation results, not participant usability evidence. See `ACCESSIBILITY_USABILITY_AUDIT.md` and `TESTING.md`.

## Session setup

- Test on a physical Android device with the participant's informed permission. Ask for language preference (English, Sinhala, or Tamil), familiarity with expense tracking, preferred navigation/input mode, and any accessibility preferences. Do not collect names or demographic details unless separately justified and consented.
- Use only synthetic financial examples. Tell the participant not to enter actual income, balances, account details, expenses, or other sensitive information. Use a disposable test install/profile for first-run and deletion tasks.
- Prepare synthetic prompts and a synthetic paper receipt. Do not use a real receipt, capture screen video, or retain audio. Voice recognition may use the device's speech provider, which may process remotely; explain this and proceed only after the app's explicit consent and participant agreement.
- Do not ask participants for device unlock credentials, PINs, fingerprints, or face images. For biometric demonstration, the device owner operates their own enrolled biometric without the facilitator observing or recording it.
- Ask before taking notes. Use anonymous participant codes such as `P01`. Record no contact information, device serial, private data, raw audio, or screenshots with notifications or personal content. Store approved, de-identified notes in an access-controlled project location and apply the project's retention policy; delete notes on request where feasible.
- The participant may skip any task or stop at any time without explanation or penalty. Do not provide financial advice or treat a simulated ledger result as a recommendation.

## Consent guidance

Read and explain before starting:

> We are evaluating how understandable and usable the Spendly app is. This is not a test of you. Please use only the fictional examples we provide; do not enter real financial or account information. Some optional features may open Android camera, microphone, notification, biometric, or file-sharing interfaces. Speech recognition can depend on your device provider and may use an online service; we will only try it if you agree to the app's prompt. The app will listen while voice entry is active, but we will not make a separate screen or voice recording or retain raw audio. We will not record your PIN, biometric data, or personal financial information. We will take anonymous notes about task progress and problems. You can skip a task or stop at any time. Do you have questions, and do you agree to participate?

Record only the anonymous participant code, consent yes/no, consent date, and facilitator code. If consent is no, stop and retain no session notes. Obtain separate explicit permission before any additional recording or identifiable data collection; this plan otherwise does not authorize recording.

## Moderator approach

1. Explain that the app is being tested, not the participant; invite them to think aloud if comfortable.
2. Present one neutral task at a time. Do not demonstrate the route before the first attempt. If they are stuck, ask what they expect to happen before offering a neutral hint.
3. Record observed actions, hesitations, errors, recovery, and task outcome. Do not coach silently or interpret a pause as failure.
4. Do not ask the participant to share a real financial situation. Do not praise a specific choice or lead them toward a desired result.
5. After tasks, ask open feedback, then the optional satisfaction questions and SUS. Identify whether assistance was given.

## Representative tasks

All amounts and descriptions below are fictional test values. Adjust the language of the prompt with a competent translator before running Sinhala or Tamil sessions; do not assume an unreviewed translation is equivalent.

| ID | Participant prompt | Observe |
| --- | --- | --- |
| T01 | “Choose the language you want to use and finish the setup using the example settings on this card. Skip any step you do not want.” | Language discovery, skip clarity, preference persistence. |
| T02 | “Record a fictional bus fare of LKR 80 for today. Review it before saving.” | Add route discovery, entry effort, category suggestion, review and explicit confirmation. |
| T03 | “Change that example transaction to LKR 90 and a different category, then find it in your activity.” | Edit affordance, history/search, save clarity. |
| T04 | “Add fictional income of LKR 1,000, then find the monthly summary.” | Income/expense distinction and report navigation. |
| T05 | “Set a weekly overall spending limit of LKR 2,000. Then find how much remains after the example expense.” | Budget terminology, period, progress and remaining amount. |
| T06 | “Create a goal called ‘Test bicycle’ with a target of LKR 5,000. Add LKR 500 to it, then find the contribution history.” | Goal setup, allocation/expense distinction, progress and history. |
| T07 | “Find where you can ask Penny about the fictional spending shown in this app.” | Optional assistant discovery, question examples, response clarity, privacy expectations. Do not require unsupported questions. |
| T08 | “Find a way to scan this fictional paper receipt. You may stop before granting camera access.” | Feature discovery, permission rationale, preview/retry/manual fallback. Only continue scanning with consent. |
| T09 | “Find voice expense entry. You may stop before granting microphone access.” | Permission timing, remote-processing disclosure, cancellation and manual fallback. Only record with consent. |
| T10 | “Find the place to export this test report as a PDF and choose where it would go. Cancel before saving or sharing.” | Export understanding, preview, external-file disclosure, cancellation. |
| T11 | “Find the setting that hides money amounts, and turn it on.” | Privacy setting discovery, amount visibility response, reversible control. |
| T12 | “Find the accessibility setting that makes text easier to read, and choose a larger size.” | Setting discovery, text readability and layout behavior. |
| T13 | “Find the reminder settings and tell me what you expect a reminder to do.” | Preference clarity, notification permission expectations. Do not wait for a scheduled notification within the session unless separately planned. |
| T14 | “Return to Home, leave the app, and reopen it. Tell me what you expect to still be there.” | Navigation, background restoration, expectation vs actual persistence. |
| T15 | “Using only your screen reader, find and review a fictional expense, then explain the report chart and return to Home.” | Names/roles, traversal, chart summary, modal focus and focus return. Do not read or record actual financial information. |
| T16 | “Use a keyboard or switch scanning to open Add Expense and reach the manual entry fallback.” | Focus order, activation affordance, scan grouping and target reachability. Run only with the participant’s preferred input method. |
| T17 | “Choose a synthetic daily report, save a local PDF and CSV, and cancel the Android Sharesheet.” | Picker understanding, file success feedback, chooser cancellation, privacy expectations. Use only an isolated synthetic profile and local destinations. |
| T18 | “With a disposable test profile locked and a fictional unsaved expense draft open, tap a scheduled Spendly reminder.” | Lock-before-content, request queuing, preservation of draft, return path after authentication. Never use the participant’s real financial account. |

The facilitator may omit any permission-, biometric-, notification-, deletion-, or export-related task if the device/profile is not isolated or the participant does not agree. Never delete the participant's own data. A no-spend check-in or streak is optional; avoid wording that shames a missed day.

## Task log form

Copy one row per task. Use `Pass`, `Partial`, `Not completed`, `Skipped`, or `Not run`; a task pass means the participant reached the stated goal without facilitator action, not that the software is bug-free.

| Session code | Task ID | Outcome | Time (optional, seconds) | Assistance | Participant quote (anonymous, optional) | Observed friction / defect ID |
| --- | --- | --- | --- | --- | --- | --- |
|  |  |  |  | None / hint / direct help |  |  |

Record times only with a consistent start/stop rule and label them as observations from that session. Do not average a tiny or self-selected sample into a general product claim.

## Error observation form

| Field | Observation |
| --- | --- |
| Anonymous session code / task ID |  |
| Device family, Android version/API, app build |  |
| App language, Android font scale, accessibility/input mode |  |
| Expected participant outcome |  |
| Observed actions and actual outcome (facts only) |  |
| Error message/state and reproducible steps |  |
| Recovery possible? Did facilitator assist? |  |
| Severity / frequency in observed sessions |  |
| Synthetic data used? | Yes / No (if no, stop and escalate; do not copy the data into notes) |
| Defect ID and follow-up owner |  |

Never paste a real transaction, screenshot, notification, PIN, receipt, audio transcript, account identifier, or device serial into this form.

## Post-task satisfaction questionnaire

Ask after tasks, using a 1–5 response scale (1 = strongly disagree, 5 = strongly agree), with “Prefer not to answer” available:

1. I could tell what to do next in the app.
2. The financial information was easy to understand.
3. I felt in control when reviewing or changing an entry.
4. The language and labels were understandable to me.
5. I could recover when I made a mistake.
6. The text and controls were comfortable to use on this device.
7. I understood when the app would use camera, microphone, notifications, or external sharing.
8. What was the most confusing part?
9. What worked particularly well?
10. What would you change first?

Record responses only against an anonymous session code. This short questionnaire is project feedback, not a validated standardized scale.

## System Usability Scale (SUS)

If using SUS, present the standard ten-item SUS questionnaire after the participant has used the app. Use the original English wording only when appropriate; obtain a reviewed translation for Sinhala or Tamil instead of improvising. Each item is rated from 1 (strongly disagree) to 5 (strongly agree):

1. I think that I would like to use this system frequently.
2. I found the system unnecessarily complex.
3. I thought the system was easy to use.
4. I think that I would need the support of a technical person to be able to use this system.
5. I found the various functions in this system were well integrated.
6. I thought there was too much inconsistency in this system.
7. I would imagine that most people would learn to use this system very quickly.
8. I found the system very cumbersome to use.
9. I felt very confident using the system.
10. I needed to learn a lot of things before I could get going with this system.

For scoring, subtract 1 from each odd-numbered response and subtract each even-numbered response from 5; sum the adjusted values and multiply by 2.5 (range 0–100). This is a SUS score, not a percentage of users satisfied. Report sample size, language, recruitment context, device context, missing answers, and individual/aggregate method. Do not call one participant's score representative or infer statistical significance from a small convenience sample.

## Participant feedback and session close

- [ ] Which task felt easiest, and why?
- [ ] Where did you hesitate or feel unsure?
- [ ] Did any wording or amount format feel unclear in your chosen language?
- [ ] Did any permission or privacy explanation surprise you?
- [ ] Was anything missing from the flow you tried?
- [ ] Is there any feedback you want removed from the notes?
- [ ] Confirm the participant has no test data they expect to keep on the isolated test profile; remove synthetic test data only from that profile after consent.

Close by explaining that prototype/design decisions may change and that Spendly does not connect to a bank or provide financial advice. Thank them without making claims about results or product readiness.

## Defect reporting and results integrity

Use the observation form in this document or file a project issue with anonymized reproduction steps, build, device/API, locale, font scale, navigation/input mode, expected/actual behavior, severity, and evidence stripped of private data. Attach only synthetic screenshots/receipts from an isolated test profile, after checking that they contain no notifications, account details, serials, or other identifiers.

Report actual participant count and sessions, task outcomes, SUS response count and scoring method, accessibility accommodations, missing/skipped tasks, and limitations. Keep unrun tasks marked “not run.” Do not invent participants, task times, quotes, SUS scores, completion rates, or observations. No recruited-participant usability data is available; the limited owner TalkBack observations above must remain separate.

## Milestone 9.7.4 status

No participant session was conducted for the final regression audit. The physical HONOR connected suite passed 70/70, but those instrumentation outcomes are not usability results. Separate owner observations on 2026-12-13 verified populated synthetic CSV opening and note inclusion/exclusion, literal display of a formula-like note, Sharesheet cancellation, largest system font size on Home and daily Report, a locked reminder tap that preserved an active draft until dismissal, a representative TalkBack export-confirmation flow with focus return, readable Light/Dark modes on Home, Activity, and Reports, High contrast on Home/Add Expense/Reports, Hide amounts blocking report export, and limited Sinhala/Tamil wording reviews of key screens. These are not participant findings. Continue to use synthetic profiles and the task/error/SUS forms above; record unrun human tasks as pending, including full TalkBack traversal, Switch Access, physical keyboard/D-pad, professional translation/pronunciation review and moderated participant sessions. See `FINAL_REGRESSION_REPORT.md` for the consolidated checklist.
