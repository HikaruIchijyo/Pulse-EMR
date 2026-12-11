# Pulse EMR design language ("Modern")

One look for every screen. Style id in code is `UiStyle.Stream` (kept so saved settings still load); the user-facing name is **Modern**. Classic remains as an option, but new work targets Modern first and must still be readable in Classic.

## Principles
1. Calm and clinical: few colors, big type, generous space. The accent marks the single most important action on a screen.
2. Round everything: pills, circles and 24 to 26 dp cards. No sharp boxes, no heavy dividers.
3. Glass over glow: soft glow ground, translucent surfaces, 1 dp hairline borders.
4. Offline and private by default: no network calls, no analytics, no remote images or fonts.
5. Print is the exception: prescription paper is always ink on white, whatever the app theme.

## Tokens (never hardcode, read from the theme)
- Colors: `MaterialTheme.colorScheme` only. Primary = accent (default Lime). Cards use `surfaceContainer`, borders `outlineVariant`, muted text `onSurfaceVariant`. Allowed fixed colors: status (due amber `#FBBF24`, done green `#4ADE80`, overdue = `colorScheme.error`) and the tool-tile tints on Home.
- Ground: the root draws the glow via `Modifier.pulseGround()`. Do not add opaque full-screen backgrounds.
- Type: Bricolage Grotesque (`Display`) for titles and big numbers, Figtree for everything else. Use theme styles: `displaySmall` hero title, `headlineMedium` screen title, `titleLarge` section title, `bodyMedium` text, 12 to 13 sp for captions.
- Shape: pills and circles for buttons, chips, search, dock, avatars. Cards 26 dp. Tiles 26 dp squares. Icon chips 13 to 15 dp. Text fields 18 to 20 dp, search is a pill.
- Spacing: 20 dp screen edge (hero and tile rows run edge to edge with 20 dp content padding), 12 dp between cards, 26 dp above a section title, 128 dp bottom padding so the dock never covers content.
- Motion: 200 to 300 ms color or size changes only. Hero pager advances every 6 s and stops being important when the user taps a segment.

## Components (use these, do not re-invent)
| Need | Use |
|---|---|
| Screen title | `ScreenHeader(title, subtitle, onBack)` |
| Section title | `SectionHeader(title, action)` |
| Card | `PulseCard { }` |
| List item | `ListRow(initials, title, subtitle)` inside a `PulseCard`, or `Tile` for square items |
| Status or filter | `StatusChip` |
| Avatar | `Avatar(initials)` (circle, solid accent) |
| Icon button | `IconBox` (round) |
| Inputs | `Field`, `SmallField` |
| Empty state | `EmptyState` or `CalmCard` (Home) |
| Navigation | `FloatingNavBar`: Home, Patients, center + (new visit), Schedule, Settings |
| Primary action | filled `Button` (pill), at most one per screen section; secondary = `FilledTonalButton` |

## Screen anatomy
1. Optional hero (Home only): title, glass chips, primary pill, circle `+`, segmented dots.
2. `ScreenHeader` for every other screen, with a back button on detail screens.
3. Content as `PulseCard` groups or horizontal tile rows. Forms: one `PulseCard` per section (Vitals, Examination, Treatment...), save button last and pinned above the dock.
4. Always handle empty, loading and error states with a friendly sentence and one action.

## Per-screen notes
- Home: hero pager (today, follow-ups, backup), due follow-ups, tools row, recent patient tiles.
- Patients: pill search, filter chips, rows with circular avatar and ID chip.
- Visit: sectioned cards, large touch targets (48 dp min), keyboard-safe scrolling, draft autosave.
- Prescription: app chrome follows the theme; the paper preview and PDF stay ink on white.
- Schedule: week strip as rounded day pills, status via `StatusChip`.
- Settings: `ListRow` groups with gradient icon tiles for section entries.

## Accessibility
Contrast 4.5:1 for text, 48 dp touch targets, never color-only status (always include the word), support font scale 1.3 without clipping, content descriptions on icon buttons, light, dark and AMOLED all tested.

## Don'ts
No hardcoded hex in screens (except the allowed list), no square corners, no nested cards, no more than one filled primary button per section, no new fonts, no network assets, no emoji as icons (use Material Icons Rounded).

## Glass (Modern)
Surfaces are glass, not dark grey boxes. Use `Modifier.glass(shape)` (theme package) for cards, tiles, chips, round buttons and fields' containers. It lifts the glow behind it with a light translucent fill and draws a gradient edge highlight. Never build a surface from `surfaceContainer*.copy(alpha = ...)`; that darkens and flattens. `PulseCard` already does this. The dock uses a stronger fill so content scrolling under it stays readable. The status bar area fades the ground over scrolling content so text never collides with the clock.
