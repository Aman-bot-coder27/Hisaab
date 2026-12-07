---
name: "Hisaab — Tactile Obsidian & Brushed Gold"
description: "Tactile luxury dark-titanium and brushed-gold design system for Hisaab, an Indian expense-splitting Android app."
---

## Overview

Hisaab is a high-craft Indian expense-splitting Android app built around **tactile luxury** and **metallic precision**. Inspired by the physical weight of machined dark titanium, brushed gold hardware, and matte obsidian surfaces, the interface turns everyday group settlements into calm, high-trust financial moments.

The visual language pairs deep matte obsidian (`#0B0D11`) with brushed dark-titanium cards (`#151820`) that catch a subtle 1px top inner specular highlight (`#2C3240`). Warm brushed gold (`#E5A93C`) anchors primary actions and chamfered hardware accents, while crisp mint emerald (`#2CEAA3`) and coral red (`#FF5A65`) communicate receivables and payables with unmistakable clarity.

## Colors

The palette preserves exact user-specified obsidian, titanium, brushed-gold, mint-emerald, and coral-red surfaces and accents, paired with high-contrast foreground tokens calibrated for dark-mode legibility.

- **Obsidian & Titanium Surfaces:** `#0B0D11` serves as the matte canvas ground; `#151820` forms elevated brushed-titanium cards; `#0F1218` creates recessed inner metric wells; `#2C3240` provides the 1px top specular highlight and subtle hairline borders.
- **Brushed Gold (`primary`):** `#E5A93C` drives the floating "+ Add Expense" pill, active navigation states, avatar ring, and subtle corner chamfers, paired with deep espresso `#1F1400` text for crisp contrast.
- **Semantic Financial States:** `#2CEAA3` (`receivable`) signals money owed to the user ("Aapko Milna Hai"), and `#FF5A65` (`payable`) signals money the user owes ("Aapko Dena Hai"). Never use these hues decoratively.

```yaml
colors:
  background: "#0B0D11"
  on-background: "#F4F5F8"
  surface: "#151820"
  on-surface: "#F4F5F8"
  surface-recessed: "#0F1218"
  on-surface-recessed: "#E0E2ED"
  surface-elevated: "#1B1F2A"
  on-surface-elevated: "#F4F5F8"
  surface-muted: "#949AA8"
  specular: "#2C3240"
  outline: "#242936"
  primary: "#E5A93C"
  on-primary: "#1F1400"
  primary-container: "#2B2110"
  on-primary-container: "#FABC4D"
  receivable: "#2CEAA3"
  on-receivable: "#002113"
  receivable-container: "#0B241C"
  on-receivable-container: "#2CEAA3"
  payable: "#FF5A65"
  on-payable: "#400009"
  payable-container: "#2A1217"
  on-payable-container: "#FF5A65"
  neutral-70: "#A9ABB6"
  neutral-50: "#747781"
```

## Typography

**Red Hat Display** brings geometric authority to currency totals and screen headers, while **Commissioner** provides open, crisp legibility for bilingual Indian fintech labels ("Aapko Milna Hai", "Paid by Ganesh"). **Reddit Mono** handles tabular metadata and codes when needed. All currency figures and counts must apply `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Red Hat Display"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 44px
    letterSpacing: -0.75px
  display-lg-mobile:
    fontFamily: "Red Hat Display"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Red Hat Display"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.25px
  title-lg:
    fontFamily: "Red Hat Display"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Commissioner"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Commissioner"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Commissioner"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Commissioner"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.15px
  label-md:
    fontFamily: "Commissioner"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.4px
  label-sm:
    fontFamily: "Commissioner"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.6px
  mono-sm:
    fontFamily: "Reddit Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
```

## Layout & Spacing

Designed mobile-first for a 390px native Android viewport on a strict 4px/8px spatial grid. Screen horizontal padding is 20px, with 20px–24px vertical rhythm between major sections and 12px–16px internal card padding. Bottom navigation is fixed with generous clearance so the floating "+ Add Expense" pill never obscures list content.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 20px
  section: 24px
  page-margin: 20px
```

## Elevation & Depth

Hierarchy is expressed through **machined metallic layering** rather than bright borders or neon glows:

- **Elevated Titanium Cards (`#151820`):** Carry a crisp 1px top inner specular highlight (`inset 0 1px 0 0 #2C3240`), a subtle outer hairline (`1px solid #242936`), and a deep soft drop shadow (`0 16px 32px -12px rgba(0, 0, 0, 0.72)`) to lift them off the matte obsidian ground.
- **Recessed Inner Wells (`#0F1218`):** Sit inside titanium cards with a subtle inner top shadow (`inset 0 1px 3px rgba(0, 0, 0, 0.6)`) and faint bottom edge (`1px solid #242936`) to feel physically milled into the metal.
- **Chamfered Gold Action Pill:** Uses a warm brushed-gold linear sheen (`#F0B94E` to `#D99B2B`), a crisp top specular rim, and a deep grounded shadow.
- **Frosted Dark Bottom Bar:** Uses translucent obsidian (`rgba(11, 13, 17, 0.88)`) with `backdrop-blur-md` and a 1px top specular divider (`#242936`).

## Shapes

Controlled, hardware-inspired radii balance precision with approachability. Hero cards use `20px` (`xl`), group list cards use `16px` (`lg`), recessed inner tiles and icon badges use `12px` (`md`), and pills/avatars use `9999px` (`full`).

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 20px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel weighted, crisp, and mechanical—like detents on a precision dial. Press feedback settles within 100ms using subtle scale (`0.98`) and specular brightness shifts. Nothing loops or pulses decoratively.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone:** Direct, grounded, and authentically Indian fintech—clear Hindi-English ("Aapko Milna Hai", "Aapko Dena Hai") paired with crisp English labels ("NET BALANCE", "Your Groups", "Settled"). Never use gamified text, XP, levels, or generic hype.
- **Currency & Numerals:** Always format Indian Rupees with the `₹` symbol, Indian comma grouping (`+₹3,181`, `+₹4,500`, `-₹1,319`, `₹0`), and `tabular-nums`.
- **Conciseness:** Keep group metadata on a single scannable line separated by middle dots (`2 members · Paid by Ganesh`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
