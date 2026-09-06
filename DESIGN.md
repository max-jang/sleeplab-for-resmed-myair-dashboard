# SleepLab for ResMed myAir Design System

## 0. Reference Log

- Primary reference: `genesis-DESIGN.md`, supplied by the user on 2026-09-06.
- Adopted: editorial typography, warm light canvas, flat white surfaces, indigo interaction color, restrained borders, 4px spacing rhythm, and low-shadow elevation.
- Adapted: the community-gallery patterns are replaced with compact therapy metrics, charts, filters, and records. Existing myAir data and behavior remain unchanged.

## 1. Intent

SleepLab is a precise therapy-data dashboard with an editorial calm. It should feel clear, trustworthy, and modern: high information density inside generous page spacing, with white analytical surfaces on a warm neutral canvas.

The memorable visual is the contrast between the quiet page, crisp indigo controls, and semantic chart colors. It is an operational product, not a marketing page.

## 2. Color And Material

- Page: `#f7f7f5`
- Surface: `#ffffff`
- Raised surface: `#fbfbfc`
- Text: `#111113`
- Muted text: `#6b6b72`
- Border: `#e7e7eb`
- Border strong: `#d7d7dd`
- Primary indigo: `#6366f1`
- Primary hover: `#4f46e5`
- Good: `#10b981`
- Caution: `#d97706`
- Alert: `#dc2626`
- Chart tooltip: `#18181b`
- Chart tooltip text: `#fafafa`

Static surfaces use borders, not shadows. Hoverable controls may use a small neutral shadow and a 1px lift. Focus uses a 3px translucent indigo ring. Decorative gradients are not used; chart fills may use gradients when they encode data.

## 3. Typography

- Display and headings: `Avenir Next`, `Helvetica Neue`, system sans-serif.
- Body and controls: `Inter`, `Helvetica Neue`, system sans-serif.
- Numeric data: the body stack with tabular numerals.
- Page title: 22px/1.2, 700.
- Panel title: 15px/1.25, 700.
- Body: 14px/1.5, 400-600.
- Small: 12px/1.4, 500-600.
- Overline: 11px uppercase, 700, 0.08em tracking.

Type never scales with viewport width. Large metrics remain compact and must not dominate the page.

## 4. Spacing And Layout

- Base unit: 4px.
- Scale: 4, 8, 12, 16, 20, 24, 32, 40, 48, 64px.
- Desktop content width: up to 1440px with 24px page gutters.
- Dashboard grid: twelve columns, 12px gaps.
- Panel padding: 16px.
- Section spacing: 16-24px.
- Sidebar: fixed 68px rail; the document owns vertical scrolling.
- At 900px and below: hide the rail, stack dashboard groups, and use a two-column mini-stat grid.
- At 560px and below: controls become full width; charts and records remain readable without page-level horizontal overflow.

## 5. Primitives

### App Shell

Warm neutral canvas, white sticky navigation rail, and white top command bar. The main content is centered and capped at 1440px.

### Navigation

Sidebar and tabs use indigo only for active or interactive state. Hover uses a neutral background. Focus is always visible. Sidebar collapse keeps its existing smooth transition.

### Controls

Buttons and inputs use 6px radius and 38-42px height. Primary actions use indigo fill with white text; secondary actions use white with a border. Hover lifts interactive controls by 1px; active returns them to rest.

### Analytical Panel

White surface, 1px neutral border, 8px radius, no static shadow. Panel headers use a small overline above a compact title. Panels do not contain decorative cards.

### Metric Cards

Metric rings and compact stats use the same analytical panel surface. The five summary stats share one framed strip on desktop and reflow to two columns on small screens. Average-hours compliance uses the Good color only when the existing threshold state is active.

### Charts

Charts use indigo, green, amber, and red consistently. Axes and grid lines are neutral. Tooltips are dark for contrast. Chart panels reserve stable height.

### Records Table

White table surface with compact rows, neutral separators, uppercase headers, tabular numbers, and a subtle neutral hover state. Horizontal scrolling is owned by the table wrapper only.

### Loading And Error States

Skeletons mirror the final geometry with neutral gray shimmer. Errors use a light red surface, red border, and direct copy.

### Login

The login screen uses a centered two-column white panel. The visual preview sits on a pale indigo field; the form remains quiet and direct. On mobile the preview compacts above the form.

## 6. Motion And Interaction

- Interaction transition: 180-220ms ease.
- Buttons may move by 1px on hover and return on press.
- Static cards do not animate.
- Skeleton shimmer is the only continuous motion.
- `prefers-reduced-motion` removes nonessential transitions and animation.

## 7. Accessibility

- Maintain WCAG AA contrast for text and controls.
- Preserve semantic buttons, labels, headings, tables, and landmarks.
- Focus indicators must remain visible on every interactive element.
- Do not rely on color alone for data meaning already expressed numerically or textually.
- Korean and English labels must not clip or create orphaned single-character lines.
- Controls must not resize while loading.

## 8. Content And Data Boundaries

- Preserve the existing myAir data contract, filters, charts, and records.
- Do not add medical conclusions, recommendations, unsupported metrics, or fake data.
- Do not expose app keys, credentials, internal debugging tools, or discovery methods.
- Keep copy direct and operational.

## 9. Accepted Debt

- General Sans and DM Sans are represented with privacy-safe system font fallbacks rather than new remote font dependencies.
- Chart canvases retain their existing rendering code; this redesign changes their token inputs and surrounding surfaces only.
