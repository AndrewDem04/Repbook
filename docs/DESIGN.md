# Design

Match the web app (`reference/screenshots/*-light.png` and `*-dark.png`). Clean white cards on a warm grey background, a bold color per training day, big readable numbers. Phone first; it must be usable one-handed between sets.

## Colors

Use a custom Material 3 `ColorScheme`. Dynamic (wallpaper) color is **off** by default, because day colors carry meaning.

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| background | `#F3F2EE` | `#131317` | screen background |
| surface (card) | `#FFFFFF` | `#1D1D23` | cards, bottom bar |
| onSurface (fg) | `#1D1C21` | `#ECECF1` | main text |
| muted | `#6F6D78` | `#9B99A7` | secondary text, labels |
| outline (line) | `#E7E5DF` | `#2B2B34` | field borders, dividers |
| chip | `#EFEEE9` | `#27272F` | chips, secondary buttons |
| accent | `#FF6B4A` | `#FF6B4A` | app accent, selected tab icon |
| ok | `#1FB877` | `#1FB877` | done sets, completed exercises |
| danger | `#E2532F` | `#E2532F` | delete and discard |

**Day colors** come from the program JSON (`color`). The default palette for days without a color is `#FF6B4A`, `#3D8BFD`, `#1FB877`, `#E8A317`, `#9B6CF0`, `#E0559B`. Text on a day color is white.

## Type

Bundle the fonts in `res/font` (both under the SIL Open Font License, from Google Fonts). Both support Greek.

| Role | Font | Size / weight |
| --- | --- | --- |
| Screen title | Manrope | 30sp / ExtraBold, tracking -0.02em |
| Band title (workout) | Manrope | 26sp / ExtraBold |
| Card title | Manrope | 16–17sp / Bold |
| Body | Manrope | 15sp / Medium |
| Secondary | Manrope | 13–14sp / Medium, muted |
| Eyebrow / group heading | Manrope | 12–13sp / ExtraBold, ALL CAPS, tracking 0.14–0.2em |
| Numbers (targets, inputs, timer, volume) | JetBrains Mono | 16–22sp / Bold, tabular |

## Shape and spacing

- Side padding 16dp. Gaps between cards 8–10dp.
- Cards: 18dp corner radius, padding 14×16dp, no elevation in dark mode and a hairline shadow in light.
- Header band (workout): full width, day color, bottom corners 26dp.
- Inputs: 10dp radius, 1.5dp border; dashed border for optional sets.
- Done toggle: 44×42dp, 10dp radius; green fill when done.
- Touch targets: at least 48dp.

## Components (put them in `core/designsystem`)

`RepbookCard`, `DayCard` (colored left edge, big number, title, meta, trailing action), `SectionHeading` (eyebrow style), `ResumeCard`, `ConfirmCard` (inline confirmation with a danger border), `TargetLabel` ("4 +1 × 10" / "rest 1:30"), `SetRow`, `SwapChips`, `RestBar`, `HistoryCard` (expandable), `EmptyState`, `MessageBanner` (ok / error).

## Screens

Follow the screenshots for layout and copy. Android-specific changes:

- Bottom bar: Material 3 `NavigationBar`, tabs Train · History · Settings, icons outlined. Selected icon in accent.
- Edge-to-edge. The workout band runs under the status bar, with its content padded by the status bar inset.
- Number fields use `KeyboardType.Decimal` for weight and `KeyboardType.Number` for reps, with IME action "Next" moving weight → reps → the next set.
- Dialogs: use the inline `ConfirmCard`, as in the web app, for delete and discard. Use a Material `AlertDialog` only for "workout already in progress".
- Motion: subtle. Progress bar animates its width, a completed card fades in its outline, the rest bar slides up. Respect the system animation scale.

## App icon

Adaptive icon based on `reference/app-icon.svg` (accent background `#FF6B4A`, white dumbbell built from rounded rectangles: plates 40×120 and 44×184 on a 512 grid, bar 140×36). Include a monochrome layer for themed icons.
