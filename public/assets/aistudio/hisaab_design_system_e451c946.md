---
name: "Hisaab — Sunlit Terracotta & Coastal Teal"
description: "A structured, minimal, India-first mobile design system for effortless group expense splitting in English and Hinglish."
---

## Overview

Hisaab is built for college students, flatmates, trip crews, and office colleagues across India (ages 18–35) who want to split bills in under 20 seconds without awkward money conversations. The visual personality is **warm, candid, and structured**: sunlit cream paper surfaces replace sterile clinical white, burnt terracotta anchors primary actions with energy, and coastal teal + crisp semantic status tones make who-owes-whom scannable at a single glance.

The design style is **Structured Minimal** — crisp `1px` borders, `8px` (`rounded-lg`) corners, zero drop shadows, and a balanced, scannable two-line rhythm for groups and expenses.

## Colors

The palette pairs a sunlit cream canvas (`#FDF9F3`) with a high-contrast burnt terracotta primary (`#9B2F00` / `#C2410C` container) and coastal teal secondary (`#006A61`). Semantic `success` (green) and `error` (red) roles are reserved strictly for money owed to you (`+ milna hai`) and money you owe (`− dena hai`), always paired with explicit text labels and `+`/`−` signs for accessibility.

```yaml
colors:
  success: "#15803D"
  on-success: "#FFFFFF"
  success-container: "#DCFCE7"
  on-success-container: "#14532D"
  warning: "#B45309"
  on-warning: "#FFFFFF"
  warning-container: "#FEF3C7"
  on-warning-container: "#78350F"
  light:
    primary: "#9B2F00"
    on-primary: "#FFFFFF"
    primary-container: "#C2410C"
    on-primary-container: "#FFECE7"
    secondary: "#006A61"
    on-secondary: "#FFFFFF"
    secondary-container: "#86F2E4"
    on-secondary-container: "#006F66"
    tertiary: "#0051AF"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#0069DE"
    on-tertiary-container: "#ECF0FF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FDF9F3"
    on-background: "#1C1C18"
    surface: "#FDF9F3"
    surface-dim: "#DDDAD4"
    surface-bright: "#FDF9F3"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F7F3ED"
    surface-container: "#F1EDE7"
    surface-container-high: "#EBE8E2"
    surface-container-highest: "#E6E2DC"
    on-surface: "#1C1C18"
    surface-variant: "#FFDBD0"
    on-surface-variant: "#59413A"
    outline: "#65635E"
    outline-variant: "#E6E2DC"
    inverse-surface: "#31302D"
    inverse-on-surface: "#F4F0EA"
    inverse-primary: "#FFB59D"
  dark:
    primary: "#FFB59D"
    on-primary: "#5D1800"
    primary-container: "#C2410C"
    on-primary-container: "#FFECE7"
    secondary: "#6BD8CB"
    on-secondary: "#003732"
    secondary-container: "#29A195"
    on-secondary-container: "#001D1A"
    tertiary: "#ADC6FF"
    on-tertiary: "#002E69"
    tertiary-container: "#0069DE"
    on-tertiary-container: "#ECF0FF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#141310"
    on-background: "#E6E2DC"
    surface: "#141310"
    surface-dim: "#141310"
    surface-bright: "#3A3935"
    surface-container-lowest: "#0F0E0B"
    surface-container-low: "#1C1C18"
    surface-container: "#20201C"
    surface-container-high: "#2B2A26"
    surface-container-highest: "#363531"
    on-surface: "#E6E2DC"
    surface-variant: "#59413A"
    on-surface-variant: "#E1BFB5"
    outline: "#A88A81"
    outline-variant: "#59413A"
    inverse-surface: "#E6E2DC"
    inverse-on-surface: "#31302D"
    inverse-primary: "#AC3400"
```

## Typography

**Sora** brings geometric clarity and modern Indian fintech confidence to headlines and section titles. **Nunito Sans** keeps group names, Hinglish copy, and metadata warm and legible at small mobile sizes. **Fira Code** renders `₹` currency figures and balances with crisp `tabular-nums` alignment so columns of numbers scan effortlessly.

```yaml
typography:
  display-lg:
    fontFamily: "Sora"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Sora"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-lg:
    fontFamily: "Sora"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.3px
  headline-md:
    fontFamily: "Sora"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.2px
  title-md:
    fontFamily: "Sora"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: -0.1px
  body-lg:
    fontFamily: "Nunito Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Nunito Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Nunito Sans"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Nunito Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-lg:
    fontFamily: "Fira Code"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.3px
  mono-md:
    fontFamily: "Fira Code"
    fontSize: 15px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: -0.2px
  mono-sm:
    fontFamily: "Fira Code"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first **Fluid Grid** at `390px` viewport width with `16px` horizontal page margins and a strict `4px`/`8px` spacing rhythm. Cards use crisp `14px`–`16px` internal padding and `8px`–`10px` vertical row gaps for a scannable, balanced density.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 24px
  page-margin: 16px
```

## Elevation & Depth

**Low-contrast outlines & flat tonal layers.** Zero drop shadows (`shadow-none`) across cards, chips, and navigation bars. Hierarchy is conveyed through surface steps (`surface` `#FDF9F3` → `surface-container-lowest` `#FFFFFF` for interactive cards, `surface-container-low` `#F7F3ED` for summary banners) paired with crisp `1px` `outline-variant` (`#E6E2DC`) borders.

## Shapes

Structured minimal geometry: `8px` (`rounded-lg`) is the default radius across cards, buttons, inputs, and badges, with `4px` (`rounded-sm`) for tight inline tags and `9999px` (`rounded-full`) reserved for filter chips, avatars, and the floating action button.

```yaml
rounded:
  sm: 4px
  DEFAULT: 8px
  md: 8px
  lg: 12px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp and immediate, matching the 20-second expense entry goal. Button presses and chip toggles respond within `100ms`, while tab switches and bottom sheets decelerate smoothly over `200ms`. Nothing loops or bounces.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Friendly, direct, Hinglish-first — like a reliable friend who keeps the group's accounts clean ("Hisaab kitaab, bina jhagde ke").
- **Capitalisation:** Sentence case for headings, labels, and Hinglish phrases ("Aapko milna hai", "Pehla group banao").
- **Terminology:** Always use `Group`, `Expense`, `Split`, `Settle up`, `Milna hai`, `Dena hai`, `Settled`.
- **Button labels:** Action-first verb phrases (`+ Add expense`, `Settle up`, `Create group`).
- **Numbers:** Always use Indian Rupee symbol `₹` with `tabular-nums` (e.g., `₹1,450`, `+₹820`, `−₹340`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Searchbar** → `@components/searchbar.html` — `searchbar-standard`, `searchbar-with-suggestions`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
