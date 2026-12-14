# Spendly visual audit · Milestone 9.2

Baseline `f033a3b4a529bb5e3ccf31d3ef198843b0f84b39` on `feature/ui-polishing`. The connected Figma MCP returned the FINAL PROTOTYPE canvas and resolved all 284 node references in the 96 documented screen and state rows. Of these, 281 nodes are 390 × 844. The English sign-in, account creation and expanded email frames are 875, 895 and 947 px tall. The audit checks the node inventory and native routes across all rows, with representative Figma renders and Android captures described below. [FINAL PROTOTYPE](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2219) · [Original inventory](FIGMA_REFERENCE.md)

## Screen and state mapping

Node IDs are ordered English, Sinhala, Tamil. A dash in the Android column identifies a prototype-only or still-missing destination. Repeated states can share one native screen with real state.

| Prototype entry | Figma node IDs | Android screen or state | Visual finding or adaptation |
| --- | --- | --- | --- |
| 01 · Splash | `92:2723` · — · — | SplashScreen | Original lockup and tagline. Android centers inside safe insets. |
| 02 · Language | `92:2742` · — · — | SetupFlow → Language | Native selectable language controls. Mixed-language parsing is automatic where supported. |
| 03 · Welcome | `92:2773` · `92:16264` · `92:9829` | SetupFlow → Welcome | Same local setup route in each language. |
| 04 · Sign in | `92:2798` · `92:16289` · `92:9854` | — | Account sign-in excluded from the offline setup. |
| 05 · Create account | `92:2847` · `92:16338` · `92:9903` | — | Account registration excluded. |
| 06 · Email expanded | `92:4071` · `92:16372` · `92:9937` | — | Account email form excluded. |
| 07 · Verify email | `92:4108` · `92:16409` · `92:9974` | — | Email verification excluded. |
| 08 · Code expired | `92:4178` · `92:16479` · `92:10044` | — | Email expiry state excluded. |
| 09 · Verified | `92:4250` · `92:16551` · `92:10116` | — | Email verified state excluded. |
| 10 · Create PIN | `92:4322` · `92:16623` · `92:10188` | SecurityGate → Create | PIN setup lives in Privacy and security. |
| 11 · Confirm PIN | `92:4380` · `92:16681` · `92:10246` | SecurityGate → Confirm | Live PIN re-entry with masked positions. |
| 12 · PIN mismatch | `92:4440` · `92:16741` · `92:10306` | SecurityGate → Create | Localized mismatch feedback within entry. |
| 13 · PIN created | `92:4499` · `92:16800` · `92:10365` | Privacy and security | In-place confirmation after the PIN is written. |
| 14 · Biometric setup | `92:4561` · `92:16862` · `92:10427` | SecurityGate → biometric setup | Original fingerprint art and platform capability checks. |
| 15 · Biometric scan | `92:4594` · `92:16895` · `92:10460` | Android biometric prompt | System-owned scan. |
| 16 · Biometric confirm | `92:4622` · `92:16923` · `92:10488` | Android biometric prompt | System-owned authorization. |
| 17 · Biometric done | `92:4650` · `92:16951` · `92:10516` | Privacy and security | Updated biometric setting after successful enrollment. |
| 18 · Returning unlock | `92:4672` · `92:16973` · `92:10538` | SecurityGate → Locked | Generic welcome and PIN fallback. No account name or recovery bypass. |
| 19 · Allowance | `92:4733` · `92:17034` · `92:10599` | AllowanceScreen | Real allowance preference separated from ledger balance. |
| 20 · Allowance keypad | `92:4769` · `92:17070` · `92:10635` | AllowanceScreen → amount | Native keypad and localized amount. |
| 21 · Categories | `92:4828` · `92:17129` · `92:10694` | CategoryScreen | Adaptive choices and custom labels. |
| 22 · Custom category | `92:4866` · `92:17167` · `92:10732` | CategoryScreen → custom editor | Native keyboard and validation. |
| 23 · Custom added | `92:4918` · `92:17219` · `92:10784` | CategoryScreen → selected custom category | Inline updated choice. |
| 24 · Set a reminder | `92:4963` · `92:17264` · `92:10829` | ReminderScreen | Real scheduling control and time selection. |
| 25 · Permission ask | `92:5001` · `92:17302` · `92:10867` | Reminder permission rationale / Android prompt | Actual permission state and denial recovery. |
| 26 · Edit companion | `92:2881` · `92:18302` · `92:13332` | Profile / Penny settings | Penny remains optional with fixed branding. |
| 27 · Meet companion | `92:2927` · `92:18348` · `92:13378` | SetupFlow → Companion | Original artwork and skippable introduction. |
| 28 · Name companion | `92:2945` · `92:18366` · `92:13396` | — | No custom Penny name. |
| 29 · Mic permission | `92:2969` · `92:18390` · `92:13420` | Voice entry / Android permission | Runtime microphone request. |
| 30 · Voice 1 | `92:2994` · `92:18415` · `92:13445` | VoiceExpenseScreen | Manual start for expense transcription. |
| 31 · Voice 1 listening | `92:3013` · `92:18434` · `92:13464` | VoiceExpenseScreen → listening | Live status and cancellation. |
| 32 · Voice 2 | `92:3033` · `92:18454` · `92:13484` | VoiceExpenseScreen → transcription | Editable result, no wake-word sequence. |
| 33 · Voice error | `92:3052` · `92:18473` · `92:13503` | VoiceExpenseScreen → error | Retry and manual alternatives. |
| 34 · Voice ready | `92:3071` · `92:18492` · `92:13522` | VoiceExpenseScreen → ready | Local recognition when available, consent before remote processing. |
| 35 · Listening | `92:3091` · `92:18881` · `92:13542` | VoiceExpenseScreen / PennyAssistantScreen | Expense transcription and text assistant are separate. No voice assistant. |
| 36 · Thinking | `92:3183` · `92:18973` · `92:13634` | PennyAssistantScreen → processing | Local response state. |
| 37 · Responding | `92:3274` · `92:19064` · `92:13725` | PennyAssistantScreen → response | Conversation cards on a full screen. Prototype shows an overlay. |
| 38 · Confirm task | `92:3379` · `92:19169` · `92:13830` | PennyAssistantScreen → expense draft | Opens editable entry and the shared review. |
| 39 · Task success | `92:3490` · `92:19608` · `92:13941` | LedgerConfirmation | Success follows explicit confirmed save. |
| 40 · Clarification | `92:3577` · `92:19695` · `92:14028` | PennyAssistantScreen → clarification | Supported questions and safe fallback. |
| 41 · Companion settings | `92:3673` · `92:19791` · `92:14124` | Profile / PennyAssistantScreen | Live visibility, enable and clear controls. No spoken replies. |
| 42 · Reminder settings | `92:3736` · `92:19854` · `92:14187` | NotificationSettings / ReminderScreen | Daily schedule, permission and notices. |
| 43 · Daily expense | `92:3785` · `92:19903` · `92:14236` | ReminderScreen | Inexact Android scheduling and editable time. |
| 44 · Allowance limit | `92:3841` · `92:20725` · `92:14292` | NotificationSettings / BudgetScreen | Actual budget threshold alerts. No separate allowance reminder screen. |
| 45 · Savings target | `92:3899` · `92:20783` · `92:14350` | NotificationSettings / SavingsScreen | Savings status comes from actual goal progress. No dedicated timer. |
| 46 · Encouragement | `92:3958` · `92:20842` · `92:14409` | PennyScreen / notification preferences | Local Penny guidance. No dedicated encouragement schedule. |
| 47 · Streaks | `92:4015` · `92:20899` · `92:14466` | Profile / StreaksScreen | Live visibility and tracking. No dedicated streak reminder schedule. |
| 48 · Home | `92:2220` · `92:17568` · `92:10905` | HomeScreen | Matching major hierarchy and original art. Generic greeting, honest empty cards and separately labelled recorded totals. |
| 49 · Home (Simple) | `92:2340` · `92:17688` · `92:11025` | HomeScreen → Simple | 52 dp shortcuts, localized Speak and Write, white Add Income. Amounts follow ledger and allowance settings. |
| 50 · Add method | `92:2398` · `92:17746` · `92:11083` | AddMethodScreen | Original glyphs, 88 dp minimum cards, live suggestions. Last-used marker omitted. |
| 51 · Keypad | `92:2449` · `92:17797` · `92:11134` | TransactionForm → expense keypad | Real date, category and amount. Decimal key and explicit review. |
| 52 · Text | `92:2509` · `92:17857` · `92:11194` | ExpenseTextScreen | White 150 dp entry field, visible focus/error outline, multilingual examples and manual fallback. |
| 53 · Voice | `92:2534` · `92:17882` · `92:11219` | VoiceExpenseScreen | Original mic art with real capability/permission states and text fallback. |
| 54 · Receipt | `92:2561` · `92:17909` · `92:11246` | ReceiptScanScreen | Original guide art, system camera and photo picker rather than an in-app live product scanner. |
| 55 · Product | `92:2591` · `92:17939` · `92:11276` | — | Product or barcode scan remains outside supported OCR. |
| 56 · Review | `92:2621` · `92:17969` · `92:11306` | TransactionForm → review | Editable fields, source and explicit save. Device-local copy. |
| 57 · Income | `92:2666` · `92:18014` · `92:11351` | TransactionForm → income | Native local keypad and real income labels. |
| 58 · Activity | `92:5039` · `92:17340` · `92:11408` | ActivityScreen | Searchable dated groups and report route. Actual rows and empty states. |
| 59 · Detail | `92:5137` · `92:17438` · `92:11506` | DetailScreen | Stored date, category, source and note with edit/delete actions. |
| 60 · Budget | `92:5174` · `92:17475` · `92:11543` | BudgetScreen | Native weekly/monthly chips and real measured limits. No daily budget. |
| 60a · Edit budget | `279:3742` · `279:3806` · `279:3774` | BudgetEditor | Responsive field form and threshold controls. |
| 61 · Folders | `92:5267` · `92:18071` · `92:11638` | ReportFoldersScreen / CategoryReportsScreen | Working report folders and native drill-down. |
| 62 · Report | `92:5318` · `92:18122` · `92:11689` | FinancialReportScreen | Live charts, tables, dates and Export. Screen-reader chart summaries. |
| 63 · Goals | `92:5382` · `92:18186` · `92:11753` | SavingsScreen | Budget/Goals/Streak tabs and active/completed saved goals. |
| 64 · Goal | `92:5459` · `92:18263` · `92:11830` | GoalDetailScreen | Live balance, add/withdraw and contribution history. |
| 64b · Completed goal | `278:3355` · `279:6783` · `279:6241` | GoalDetailScreen → completed | Completes from saved contributions and reopens on withdrawal. |
| 65 · New goal | `92:5498` · `92:18512` · `92:11869` | GoalEditor → new | Real name, target and date validation. |
| 65b · Edit goal | `278:3261` · `279:6689` · `279:6147` | GoalEditor → edit | Same native form with persisted inputs. |
| 65c · Goal added | `278:3372` · `279:6800` · `279:6258` | SavingsScreen / GoalDetailScreen | Data refresh instead of separate success frame. |
| 65d · Goal edited | `278:3378` · `279:6806` · `279:6264` | GoalDetailScreen | Updated persisted fields instead of separate success frame. |
| 66 · Streaks | `92:5543` · `92:18557` · `92:11914` | StreaksScreen | Original fire still and live weekly/badge surfaces. |
| 67 · Garden | `92:5622` · `92:18642` · `92:11999` | GardenScreen | Original stages and selectable month grid with recorded policy history. |
| 68 · Fire day 0 | `92:5710` · `92:18730` · `92:12087` | StreaksScreen → zero | Zero streak and resting art. |
| 69 · Fire day 1 | `92:5778` · `92:18804` · `92:12161` | StreaksScreen → dynamic day count | Shared still and progress structure. |
| 70 · Fire day 2 | `92:5849` · `92:19280` · `92:12238` | StreaksScreen → dynamic day count | Shared still and progress structure. |
| 71 · Fire day 3 | `92:5922` · `92:19359` · `92:12317` | StreaksScreen → dynamic day count | Shared still and progress structure. |
| 72 · Fire day 4 | `92:5997` · `92:19440` · `92:12398` | StreaksScreen → dynamic day count | Shared still and progress structure. |
| 73 · Fire day 5 | `92:6074` · `92:19523` · `92:12481` | StreaksScreen → dynamic day count | Shared still and progress structure. |
| 74 · Fire day 6 | `92:6153` · `92:19959` · `92:12566` | StreaksScreen → dynamic day count | Shared still and progress structure. |
| 75 · Fire day 7 | `92:6232` · `92:20046` · `92:12653` | StreaksScreen → dynamic day count | Shared still and progress structure. |
| 76 · Milestone | `92:6311` · `92:20135` · `92:12742` | StreaksScreen → earned badge | Badges reflect actual milestones without a separate celebration route. |
| 77 · Recovery | `92:6391` · `92:20225` · `92:12832` | StreaksScreen → broken streak | Shows current and longest streak. No recovery penalty or modal. |
| 78 · Streak settings | `92:6459` · `92:20299` · `92:12906` | Profile → Streaks & Badges | Visibility is persisted in Profile. |
| 79 · Assistant | `92:6511` · `92:20351` · `92:12958` | PennyAssistantScreen | Original Penny art and suggested questions. Full-screen conversation and privacy controls. |
| 80 · Help | `92:6538` · `92:20378` · `92:12985` | — | No general Help destination. |
| 81 · Tutorial | `92:6592` · `92:20432` · `92:13039` | — | No separate tutorial destination. |
| 82 · Support | `92:6619` · `92:20459` · `92:13066` | — | No support/contact destination. |
| 83 · Profile | `92:6646` · `92:20486` · `92:13093` | ProfileScreen | Adaptive equal-width chips and real comfort switches. No account name or prototype-only toggle. |
| 84 · Privacy | `92:6744` · `92:20584` · `92:13191` | PrivacyScreen | Real permission status, authentication and data controls. |
| 85 · Notifications | `92:6815` · `92:20655` · `92:13262` | NotificationInbox | Only actual local notices or an empty state. |
| 86 · Notification settings | `92:6853` · `92:20693` · `92:13300` | NotificationSettings | Opt-in reminder and budget controls connected to Android. |
| Overlay · Expense saved | `92:6885` · `92:20955` · `92:14522` | LedgerConfirmation | Real save confirmation and accessible dismiss action. |
| Overlay · Income saved | `92:6890` · `92:20960` · `92:14527` | LedgerConfirmation | Real save confirmation and accessible dismiss action. |
| Overlay · Savings added | `92:6895` · `92:20965` · `92:14532` | GoalDetailScreen | Updated saved balance and contribution history. No separate full-screen animation. |
| Dialog · Delete detail | `92:6900` · `92:20970` · `92:14537` | DetailScreen → confirmation | Native confirmation after a destructive action is requested. |
| Dialog · Delete goal | `92:6907` · `92:20977` · `92:14544` | GoalDetailScreen → confirmation | Native confirmation with goal context. |

Figma design context confirmed the 52 px Simple action height, 16 px action radius, and 150 px Text card with 20 px radius. Profile uses native switches, so its thumb geometry differs from the Figma illustration.

Additional export overlay nodes are `246:2884`, `246:3061`, and `246:3238`. Their hidden layer trees show a sheet, PDF/CSV/PNG choices, and export states. Android `ReportExportSheet` uses the same sheet concept with PDF and CSV, real period selection, a redacted preview and separate save/share confirmation. PNG remains a prototype option.

## Design system and applied corrections

- **Theme and navigation.** Default light retains the documented ice gradient, ink, yellow and cyan, the original tab glyphs and a 48 dp minimum target. The shared scaffold now supplies the active theme's foreground color explicitly, including for transparent scaffold surfaces in Dark and High contrast.
- **Simple Home.** Matched the prototype’s four 52 dp action rows, localized Speak and Write labels, white Add Income surface, and left-aligned Activity link. Buttons grow with text. Standard Home keeps its 60 dp paired expense and income actions. Empty plans and actual recorded totals remain distinct.
- **Text entry.** The inactive editor uses the flat white 150 dp card treatment. Focus, error and High contrast retain visible borders. The Android keyboard, editable examples, localized label and manual fallback remain available.
- **Profile and shared selection.** Language and text-size choices fill three balanced columns instead of clustering at the start. Existing selectable semantics and growth with text remain. High contrast gives shared chips a visible boundary and uses the appropriate foreground for selected chips in both themes.
- **Loading and reduced motion.** The shared loading component gives centered, localized status text in every mode. Reduce motion shows the static label. Error and empty copy remains specific to the screen, while the existing confirmations still follow the underlying operation.
- **Assets.** Verified the splash lockup layer `92:2739` at 300 × 225, the separate lockup instance `92:9845` at 180 × 135, and the Penny instance `92:9849` at 176 × 176 against the existing export references. The bundled Spendly lockup, Penny, Garden stage art, fire still, receipt guide and line icons remain in use. Font notices are bundled in `app/src/main/assets/licenses/`. The owner reports team approval for public redistribution of original Spendly design assets and approved screenshots; third-party font/component terms remain separate. See `ASSET_RIGHTS_INVENTORY.md` and `THIRD_PARTY_NOTICES.md`.

## Screenshot comparison method

The Compose instrumentation host used an empty, in-memory Room database and fixed preferences. Baseline and candidate used one Pixel 5 Android 16 emulator at 780 × 1688 physical pixels and density 320, yielding the same 390 × 844 dp viewport as the selected Figma frames. Images capture the actual Compose root, including its navigation, and exclude Android system-bar pixels and external system activities. The production secure-window configuration remains intact. Comparisons are visual, with no claim of pixel equivalence or exhaustive screenshot coverage.

Reference renders included Splash, Language, standard and Simple Home, Add method, keypad, Text, Scan, Voice, Review, Income, Activity, Detail, Reports, Budget, Savings, Streaks, Garden, Penny, Notifications, Profile, Privacy, PIN, biometrics, and an expense-save overlay. For the hidden English Garden, the Sinhala frame `92:18642` supplies the visible layout. The hidden export overlay renders blank in isolation, so the audit used its layer tree. The translated Receipt (`92:17909`), Review (`92:11306`) and Goals (`92:18186`) frames were also rendered.

## Android before and after

| Android screenshot panels | Figma comparison | Observed result |
| --- | --- | --- |
| [Home and Add methods](docs/visual-audit/home-and-methods.png) | [Home, 92:2220](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2220) · [Add method, 92:2398](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2398) | Retained the paired actions and card hierarchy. Android replaces the prototype name, sample limits and sample transaction suggestions with honest empty copy in this fixture. The method descriptions are longer where needed to reflect supported inputs. |
| [Simple Home and Text](docs/visual-audit/simple-and-text.png) | [Simple, 92:2340](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2340) · [Text, 92:2509](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2509) | The shorter yellow rows and white income button match the reference structure. The text field has the flatter card treatment. The localized inline hint appears on focus and example buttons remain visible before focus. |
| [Dark and High contrast](docs/visual-audit/appearance.png) | [Simple, 92:2340](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2340) used for layout | Dark captures also have Reduce motion enabled. High contrast preserves outlines and visibly distinct actions. Both retain the native navigation. |
| [Profile](docs/visual-audit/profile.png) | [Profile, 92:6646](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-6646) | Equal-width language and size controls now fill each row. The final light capture shows the ice gradient, white controls and current Android switch states. The High contrast pair uses the same preferences before and after. |

## Intentional differences and remaining checks

Real user amounts, access gates, data controls, editable entry, optional payments and platform permission/camera/biometric dialogs take precedence over illustrative states. PIN screens and financial data retain all existing security controls. Larger type and native system insets can shift layout from the Figma coordinates. The prototype’s account/email, product scan, voice companion, Help/Tutorial/Support, distinct reminder subtype screens and PNG export remain outside this visual-only milestone.

Screenshot evidence samples the shell and entry surfaces. The other screen mappings use Figma inspection, Compose source and regression tests. Further manual visual work remains for all translated variants, physical-device insets and system dialogs, keyboard interactions on physical devices, populated budget and goal content, TalkBack, and landscape or tablet layouts. Figma component properties beyond the recorded design tokens and representative renders require a separate layer-by-layer comparison.

## Final populated and accessibility verification

A second isolated fixture uses one synthetic income, one expense with a long description, an overall budget, and an active savings goal with a contribution. Amounts deliberately exercise wide grouped LKR numbers. The verification uses the real Spendly shell, an in-memory Room database, and a fresh test-only DataStore. The production app's records and secure-window behavior are outside the fixture.

- **Layout defects.** Large amounts split inside digit groups beside the Home flower and in Activity's amount column. The Home card now uses its full width when needed, and Activity gives wide values a full-width line below the details. Daily-report totals use a smaller theme headline only when the normal style does not fit. There is no amount rounding, truncation or change to locale formatting. At extreme text scales a value can still wrap when even the full row is too narrow.
- **Inputs and targets.** Activity search previously relied on placeholder text. It now keeps the localized label during editing, and Reports has a 48 dp minimum target. The focused text-entry label and cursor use theme foreground instead of yellow on white. The Android activity requests IME resizing. Keyboard Done and Continue share the same review action and dismiss focus.
- **Localization and semantics.** English, Sinhala and Tamil tests check populated Home, Activity and Detail, the translated delete confirmation, Daily report and chart description, Savings and Profile at the Large app text setting. The tests check the selected Home tab, visual tab order, labelled Add/Back actions, tab and Add target bounds, and the width-dependent transaction amount line. A static loading and injected ledger read error use the actual Detail UI. The ambiguity message exposes a polite live region. These are Compose semantics and emulator checks. TalkBack speech and focus traversal were not run on a physical device.
- **System UI.** The emulator's edge-to-edge test host captures the visible status bar, gesture navigation and keyboard. The keyboard regression verifies IME visibility, scrolling to Continue, Done dismissal and the unchanged ledger. Physical-device system bars, alternate keyboards, three-button navigation and OS dialogs remain open.
- **Figma.** The connected server again resolved all 284 references across the 96 entries. The Activity, Sinhala Daily report and Tamil Goal detail were rechecked. Android keeps live-ledger cards, wrapped translated controls and platform-owned system UI. Unimplemented destinations include account/email flows, product scan, Help/Tutorial/Support, voice assistant and standalone reminder subtype screens. PNG export and prototype-only celebration states remain absent.

### Final screenshot evidence

| Evidence | What was observed |
| --- | --- |
| [Populated Activity and Savings in all three locales](docs/visual-audit/populated-locales.png) | The long synthetic description wraps. The signed amount gets its own line where necessary. Savings retains its translated controls and exact recorded contributions. |
| [Large Profile and cropped transaction details in all three locales](docs/visual-audit/locale-controls.png) | The upper panels show Profile at Large text size. The lower panels show clipped portions of the underlying transaction detail screens. The connected tests opened and canceled the delete confirmations separately. This sheet contains no confirmation screenshots. |
| [Large amount comparisons](docs/visual-audit/large-amounts.png) | Activity and the report total now fit on one line in the illustrated fixture. The largest Home balance uses fewer lines and displays every digit. It can still break a digit group at the Large setting, and the report's average-spending detail can still wrap within its two-column row. |
| [Keyboard, system bars, loading and error](docs/visual-audit/keyboard-and-states.png) | The keyboard and gesture areas are visible in the two full emulator captures. Continue stays above the keyboard after scrolling. Done dismisses the keyboard and reveals the clarification. The last two panels show the reduced-motion loading label and the injected ledger read error. |

The final APK passed the five new checks and the two unchanged legacy text-entry tests at the resized viewport. The full standard-viewport suite also passed. Remaining manual checks include physical-device TalkBack, alternate keyboards and navigation modes, unusually long custom labels, and the complete screenshot grid across all translated states.

## Final amount layout corrections

The previous Large-text screenshots reproduced both problems. Home had already moved the flower out of the amount's row, but the fallback was still a normal text paragraph and could split the last digit from the fraction. The Daily report gave its average-spending label and value fixed proportions. In the Sinhala and Tamil captures the label wrapped while the amount split across digits, even though each could occupy a full line.

- Home now preserves the headline size and inserts line breaks only after the locale's grouping separators. The currency prefix, sign and decimal fraction remain intact. The original formatted amount stays available as one semantics value.
- The Daily report measures the translated label and amount before laying them out. When both fit, the label sits at the start and the value at the end on the same row. Otherwise the label sits above the end-aligned value, which can wrap at the same digit group boundaries. No formatter, ledger or reporting calculation changed.
- If the viewport cannot display even one intact group at the chosen system scale, the amount can scroll horizontally. Labels can still wrap at word boundaries at very large scales.

This retains the Home amount hierarchy, original flower and live finance data. The Daily-report average is an Android summary detail beyond the reference chart and total. Its typography, colors and alignment use the same report tokens. [Home frame](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2220) · [Daily report frame](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-5318)

The [Home comparison](docs/visual-audit/final-home-balance.png) uses the same large synthetic balance before and after with the Large app setting. It also shows Tamil at 320 dp. The [Daily report comparison](docs/visual-audit/final-daily-reports.png) shows English, Sinhala and Tamil before and after at 390 dp with Large text. The [narrow report panels](docs/visual-audit/final-narrow-reports.png) show all three localized averages at 320 dp with Large app text and 115% system text. The tested headline and average retain complete digit groups. Other narrow-layout issues are visible in separate UI elements, particularly the report date pill, other report totals and the Home unallocated-funds caption. Those elements are outside these two corrections.

The broad populated cases passed at the standard and 390 dp viewports. At 320 dp with increased system text, the initial broad run hit the existing Activity transaction one-line assertion in English and Tamil. All three amount-specific cases passed at that width without changing the existing assertion.

## Milestone 9.3 follow-up

The report date no longer shares a cramped row with Export at narrow widths and higher text scales. Activity amounts, Home unallocated funds and report headline, income and net readouts reuse digit-group wrapping. The scope preserves the final prototype's artwork, navigation hierarchy and recorded values. Long period ranges and translated content may still need more than one line. Extreme scales can require horizontal scrolling for a single amount group.

The transaction delete confirmation retains its existing cancel and confirm actions and adds a localized pane title and scrollable contents. Compose semantics and keyboard input can verify this contract. Spoken announcements, switch access, physical keyboard navigation and real-device TalkBack traversal remain manual checks.
