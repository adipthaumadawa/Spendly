# Spendly visual system

Values below were read through the Figma MCP from `FINAL PROTOTYPE` (`92:2219`). They describe the inspected default light frames and named styles. Use the editable frames for locale and state overrides. Dimensions are in Figma pixels at the reference size. Android should use adaptive dp, scalable sp and native window insets. [Final Figma page](https://www.figma.com/design/xMtRoNWCKQ6DOx6sLYTPcR/Untitled?node-id=92-2219)

## Color and effects

| Role or layer | Verified value |
|---|---|
| Home, Home Simple, Add method, Keypad, Review, Income, Goals gradient | Top `#F7FFFC` to bottom `#C0E6F8`, vertical, stops 0% and 100%, fully opaque |
| Activity and Profile gradient | Top `#F5FDFD` to bottom `#C0E6F8` |
| Language gradient | Top `#F5FDFB` to bottom `#C0E6F8` |
| Main ink and navigation glyph strokes | `#18353D` |
| Primary Home actions, center Add, expense Continue and Save | `#FFC700` |
| Selected keypad chips and Home progress fill | `#5DE0E6` |
| Home progress track and On track chip | `#C0E6F8` |
| Home cards, chips, and nav surface | `#FFFFFF` |
| Home budget insight | `#DDF4FA` |
| Expense note outline | `#BFD6DE` |
| Home balance card shadow | `#18353D` at 6% opacity, offset (0, 6), blur 20, spread 0 |
| Expense saved overlay backdrop | `#18353D` at 88% opacity |

## Typography

Sizes below are listed for Heading, Body, Label and Button, in that order. All 12 named styles use 0% tracking.

| Figma style group | Heading, 26 | Body, 16 | Label, 14 | Button, 16 | Line height |
|---|---|---|---|---|---|
| SPENDLY/English | Playfair Display Bold | Inter Regular | Inter Regular | Inter Semi Bold | 140% |
| SPENDLY/Sinhala | Abhaya Libre Bold | Abhaya Libre Regular | Abhaya Libre Regular | Abhaya Libre Bold | 150% |
| SPENDLY/Tamil | Noto Serif Tamil Bold | Noto Sans Tamil Regular | Noto Sans Tamil Regular | Noto Sans Tamil Bold | 150% |

Observed English layer overrides include Home greeting Inter Regular 14, name Inter Semi Bold 28, amount Inter Semi Bold 36, section titles Inter Semi Bold 18, button text Inter Semi Bold 16, and bottom labels Inter Semi Bold 10. These Home layers use 140% line height and 0% tracking. The English entry headers use Inter Semi Bold 24 with 140% line height. Activity title uses Playfair Display Bold 24 with a fixed 32 line height.

## Layout and components

Core frames listed in the reference document are 390 × 844. Values in the table describe the authored layer geometry and can be used as Compose reference measurements.

| Component | Figma measurement and treatment |
|---|---|
| Home body `92:2225` | 24 horizontal and bottom padding, 0 top padding inside the Figma scroll viewport, 20 vertical gap. Greeting uses a 12 horizontal gap. |
| Home notification and privacy | Bell surface 48 × 48, radius 16, glyph 24. Eye control 44 × 44, glyph 20. |
| Remaining budget `92:2233` | 342 × 262, radius 20, padding 20, vertical gap 12. Amount and 72 × 72 flower share a row. Progress 302 × 8 with radius 4. Status pill radius 30 with padding 8. |
| Money actions `92:2261` | Two 165 × 60 yellow buttons with gap 12, radius 16 and internal padding 14. |
| Quick add `92:2267` | Two stacked 342 × 50 white pills, radius 30, gap 8, padding 14. |
| Streak and savings `92:2272` | Two 165 × 149 white cards with gap 12, radius 20 and padding 20. |
| Recent activity `92:2296` | Heading and See all control in a 44-high row. Example transactions are 342 × 68 with radius 20, horizontal padding 20 and vertical padding 14. |
| Bottom navigation `92:2316` | White 390 × 96 bar, 12 top and side padding, 366 × 48 row with gap 4. Four tab frames of 75.5 × 44, 3 between glyph and label. Center Add is 48 × 48, radius 28, in the row. The inspected default Home bar has no colored active pill. |
| Add method `92:2398` | Body side inset 24, vertical gap 20. Four white 342-wide method cards, radius 20, padding 20, gap 12. Keypad card height 104 includes Last used, other three are 88 high. |
| Keypad and Review | 342 × 122 amount card, padding 20, radius 20. Category pills height 44, radius 100, gap 8. Date control height 52, radius 16. Note card height 76, radius 20, padding 20 horizontal and 16 vertical. Numeric keys are 62 high with radius 16. Primary Continue and Save are 342 × 52, radius 16. |
| Activity | Header 76 high, body side inset 20 and vertical gap 16. Search surface 350 × 56, radius 22. Transaction groups radius 20 and padding 18. |
| Goals | Header 66 high. Content padding 20 and gap 14, white savings summary 350 × 146, radius 18. New goal action 350 × 52, radius 24. |
| Profile | Header 66 high, content inset 20, section gap 16. Preference and support cards radius 20 and padding 18. Switch footprint 48 × 28, radius 14. |
| Language | Body side inset 24, top padding 16, body gap 18, Continue 342 × 52 with radius 16. |

## Icons and artwork

| Asset | Figma source and observed construction |
|---|---|
| Home, Activity, Add, Goals, Profile | `92:2319`, `92:2323`, `92:2327`, `92:2330`, `92:2334`. House, list, plus, target and person line glyphs in 24 × 24 frames with 1.8 ink strokes. |
| Home bell and eye | `92:2231` and `92:2237`, 24 and 20 respectively. |
| Method and entry controls | Back `92:2406` (24), keypad `92:2410`, type `92:2419`, scan `92:2427`, mic `92:2435` (28 each), chevron `92:2416` (20), delete `92:2503` (24). |
| Logo and Penny | Full lockup raster instance `92:9845`, 180 × 135, FIT. Penny instance `92:9849`, 176 × 176. Home assistant vector group `146:3461`, 60 × 68. |
| Allowance flower | `251:2873`, 72 × 72. Happy `251:2874`, neutral `251:2890`, sad `251:2906`. The latter two are hidden in the base Home frame. |
| Streak fire | Home instance `285:5636`, 28 × 28. Supplied fire GIF reference `279:6917`, 512 × 512. Resting frame `281:3562`. |
| Authentication logos | Reference group `300:3308`. Sign-in examples Google `300:3333`, Apple `300:3354`, both 20 × 20. |

Asset IDs locate original layers for later export. Android asset exports and animation timing were outside this documentation pass. When implementing, keep glyph geometry independent of native touch target size, use meaningful labels and selected semantics, and check text scaling and contrast on device.

## Milestone 9.2 native refinements

Simple Home uses 52 dp minimum entry and income actions with 16 dp corners and the 20 dp shared vertical rhythm. Standard Home retains 60 dp primary actions. The Simple income action uses the active surface and ink tokens. On the text-entry card the 150 dp minimum and 20 dp radius remain, with outlines on focus, error and High contrast. Profile language and text-size controls share available row width, with 48 dp minimum height and scalable text.

Transparent scaffold content takes the active background foreground. Selected chips take the secondary foreground and High contrast adds a visible outline. Shared loading uses localized status text and, unless Reduce motion is enabled, a compact progress indicator. The splash lockup is 300 × 225 in node `92:2739`. The 180 × 135 measurement in the artwork table describes a different instance. See [VISUAL_AUDIT.md](VISUAL_AUDIT.md) for verified viewport and asset licensing notes.

Interactive receipt and voice controls keep visual scale separate from assistive semantics. Camera action is 64 dp, voice microphone is 96 dp, entry method cards are at least 88 dp high, and primary/manual actions use at least 48 dp. Clickable manual-entry and voice text-fallback surfaces expose a button role in addition to their localized visible label. Keep these hit regions at or above 48 dp when changing visual density.

### Keyboard and Activity accessibility

Sentence entry supports keyboard Done and the visible Continue button through the same parsing and review action. Both clear field focus. The activity requests IME resizing and Compose applies its existing IME insets to scrollable content. Activity search keeps its localized label while a query is present. The Reports action has a 48 dp minimum height.

Opaque token checks give approximate contrast ratios of 9.85:1 for ink on the light gradient's darker stop, 8.31:1 on yellow, 8.21:1 on cyan, and 10.17:1 for dark-theme text on its lighter gradient stop. These checks cover the named text and backgrounds. Charts, disabled controls, artwork and physical display behavior require separate checks.

Wide localized amounts in populated Home, Activity and the Daily report adapt when the measured text width exceeds the available space. Activity moves the intact value under the transaction details. The Home flower keeps its side placement when it fits and moves below when the amount needs the full row. The report total uses an existing smaller type role when needed. Text remains scalable and untruncated.

Home's expanded balance and the stacked Daily-report average wrap at localized digit-group boundaries while keeping the original full amount in accessibility semantics. Home preserves its headline size, and decimal fractions stay intact on the same line as their final digit group. The Daily-report average label and value share one row only when their measured widths plus spacing fit. Otherwise the label and value use separate lines, with the amount aligned to the end.

## Milestone 9.3 multilingual accessibility

Report navigation keeps the previous, date and next controls in reading order. If the date and Export control would compete for space, or the effective font scale reaches 125%, Export moves to a separate row below. The date keeps a localized accessibility action, button role and 48 dp minimum height. Android's picker remains the date-selection surface.

Wide Activity amounts, Home's unallocated funds, and report headline, income and net values use the existing digit-group wrapping. The Home caption normally stays inline and separates its label from the amount only when needed. The transaction delete dialog has a localized pane title and vertically scrollable content.
