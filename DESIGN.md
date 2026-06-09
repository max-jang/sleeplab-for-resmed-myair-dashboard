# SleepLab for ResMed myAir Design System

## Intent

SleepLab for ResMed myAir is a focused therapy-data dashboard. It should feel like a precise monitoring console: quiet, dense, trustworthy, and fast to scan. The interface is not a marketing site and should not use a landing-page hero, decorative illustrations, or oversized promotional composition.

The visual direction blends:

- IBM-like structure: disciplined grid, restrained components, clear labels, accessible contrast.
- Sentry-like density: operational panels, compact charts, low-friction scanning, strong error/status clarity.
- Cohere-like data richness: refined dark surfaces, crisp chart accents, polished score visualizations.
- ClickHouse-like analytical clarity: tables and charts remain direct, legible, and close to the data.

## Product Surface

The primary screen is the dashboard after myAir login. Preserve the existing data contract and displayed metrics:

- Device model, device image, and start date.
- Score, average AHI, average leak, average hours.
- Usage score, AHI score, mask score, leak score.
- Nightly hours, therapy signal, leak trend, score trend, score breakdown, mask on/off trend.
- Daily records table with date, score, hours, AHI, leak, and mask count.

Do not add unsupported claims, recommendations, medical interpretation, fake metrics, or new API-driven fields unless the backend data contract is explicitly changed.

## Layout

- Use a dense twelve-column desktop dashboard grid inspired by the provided dark console reference: left navigation rail, top command bar, first-row device/score/stat cluster, chart rows, and a full-width records table.
- Preserve existing tabs: All, Trends, Records.
- Keep filters and refresh controls near the top, directly above the dashboard canvas.
- The left rail should feel like an instrument cluster: device identity, primary score rings, leak state, compact score summaries.
- Chart panels should be dense but breathable, with consistent panel headers and stable chart heights.
- Tables should feel analytical, not decorative: compact rows, clear separators, tabular numbers.
- On mobile, collapse to one column with filters full width and no horizontal overflow.

## Color System

Use a dark-only professional palette. Avoid one-note blue/purple gradients and avoid warm beige/cream themes.

Core palette:

- Page background: `#0b0d10`
- Secondary background: `#111418`
- Panel: `#171b20`
- Raised panel: `#1d2229`
- Text: `#f4f7fb`
- Muted text: `#9aa7b4`
- Border: `rgba(255,255,255,0.10)`
- Blue action: `#4c8dff`
- Teal good: `#35d0ba`
- Amber caution: `#f0b84b`
- Coral alert: `#ff6b5f`

## Typography

- Use system sans-serif fonts.
- Use tabular numerals for dashboard values, chart labels, table cells, and date-like values.
- Headings should be compact and utilitarian.
- Section labels are uppercase, small, and tracked slightly.
- Large numeric values should be strong but not hero-scale.
- Do not scale type by viewport width. Use fixed responsive breakpoints.

## Components

Panels:

- Border radius: `8px` maximum.
- Use thin borders and low shadows.
- Avoid nested cards. Repeated mini stats may use small framed panels.
- Header spacing should be compact: eyebrow label above a short title.

Controls:

- Buttons use clear command styling with strong focus states.
- Date inputs and selects use the same height and border model.
- Tabs use segmented control behavior, with a clear selected state.

Charts:

- Chart panels must reserve stable height so layout does not jump.
- Use teal, blue, amber, and coral consistently by meaning.
- Score breakdown should read as a stacked score composition.
- Keep legends visible and compact.

Tables:

- Use compact row height.
- Use tabular numerals.
- Header text is uppercase and muted.
- Row hover may subtly lift contrast, but should not look like a card.

Device Card:

- Device image should sit in a technical frame, not a decorative orb.
- Fallback letter is acceptable only when the image is unavailable.

## Motion and States

- Loading skeletons should match panel geometry and chart density.
- Hover states should be subtle: border, background, or text color changes.
- Respect `prefers-reduced-motion`.
- Error messages should be visible, precise, and not hidden only in tooltips.

## Accessibility

- Maintain high contrast in the dark theme.
- Preserve semantic buttons, inputs, tables, and headings.
- Focus states must be visible.
- Controls must not resize or shift the layout when loading.
- Mobile text and controls must not overlap or clip.

## Content Rules

- Keep copy direct and operational.
- Do not mention internal debugging tools or implementation discovery methods.
- Do not show medical conclusions or treatment advice.
- Keep app-key details out of frontend code and screenshots.
