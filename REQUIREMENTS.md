# Spendly product requirements

Source: final HCI report §§4.1–4.8, 5, 6; revised prototype. Priority follows Table 12 (the report's §5.3 calls auto-categorisation Should, but Table 12 makes it Must; adopt Table 12 for planning). Engineering delivery sequence is separate from product priority.

| Priority | Requirement |
|---|---|
| Must | Quick expense entry; daily, weekly and monthly reports; automatic expense categorisation with user override |
| Should | Budget planning, remaining balance, savings goals, reminders, English and Sinhala |
| Later / optional | Visual charts, dark mode, rewards / Budget Garden |
| Design extensions | Tamil and mixed-language input; text/voice/receipt input, assistant, optional PIN/security features, simple/high-contrast/reduced-motion modes |

## Core flows
- First launch: welcome/language, allowance (monthly/weekly/custom), categories, optional reminder. Allow skipping setup steps and changing settings later. Default app state must be local and usable without sign-in; prototype authentication is a future integration, not a fake sign-in.
- Home: actual period balance and spending progress, two side-by-side Add Expense/Add Income actions, quick-add suggestions, recent transactions. Four bottom tabs Home, Activity, Goals, Profile and prominent center Add. Do not hardcode demo amounts.
- Expense: dedicated method chooser; implement keypad first. Eight categories: Food, Transport, Shopping, Bills, Education, Health, Fun, Other. Amount, date (today default), note, payment label (optional). Review entered details before explicit save; edit/delete from details with confirmation. Income has its own type and category/label as appropriate. No duplicate saves on double taps.
- Activity: chronological grouped history, search and filters; daily/weekly/monthly totals, category breakdown; yearly/category/budget/savings folders later as appropriate. Handle no data and month boundaries.
- Budget/Goals: overall and category limits, near-limit and over-limit labels; warnings do not block saving. Goals have name, target, optional deadline, actual contributions. Define contribution accounting explicitly before implementation to avoid subtracting money twice. Streaks and garden later, opt-in and based on actual recorded activity.
- Preferences: language, reminders, text scaling, accessibility. English and Sinhala required for feature-complete MVP, Tamil optional extension. Notifications opt-in; permission handling and deep link to Add Expense.
- Automatic categorisation: start with deterministic local suggestions (e.g. user-entered description/category history), disclose suggestion and allow editing. No external AI until separately approved. Voice/scan/text parsing must respect consent and review; don't simulate results.

## Non-functional acceptance
Offline-first, no unnecessary permissions, LKR formatting, clear errors and empty states, responsive layouts and accessibility. Save and recalculate reliably across process death. Quick logging target around 5 seconds is a design goal, not a measured result. No fabricated usability metrics or claims of retesting. User feedback priorities: clearer feature discovery, simpler entry and readability. Implement latest visual changes described in FIGMA_REFERENCE.md.
