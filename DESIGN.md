---
name: Waqfah
description: A pause, never an obstacle — ink on warm paper before every app open
colors:
  # Canonical instance: Light theme + Sage accent. Sibling palettes (Dark,
  # Stone, Matte Black, Material Light, Material Dark) and accent variants are
  # documented in the Colors section; the source of truth is ui/theme/Color.kt
  # + Theme.kt.
  paper: "#F6F3EC"
  ink: "#2A2823"
  ink-muted: "#736C61"
  ink-soft: "#B7AF9C"
  hairline: "#E4DFD2"
  sage: "#5D6B4E"
  sage-ink: "#FBFAF6"
  sage-soft: "#E3E8DA"
  danger: "#A15C4B"
typography:
  title:
    fontFamily: "system default sans (Roboto)"
    fontSize: "22sp"
    fontWeight: 600
    lineHeight: "28sp"
    letterSpacing: "-0.2sp"
  body:
    fontFamily: "system default sans (Roboto)"
    fontSize: "14sp"
    fontWeight: 400
    lineHeight: "22sp"
  label:
    fontFamily: "system default sans (Roboto)"
    fontSize: "11sp"
    fontWeight: 600
    letterSpacing: "0.9sp"
rounded:
  pill: "50% (full capsule)"
  card: "16dp"
  inner: "12dp"
  field: "7dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "10-14dp"
  lg: "16dp"
  xl: "20dp"
  gutter: "28dp"
components:
  button-primary:
    backgroundColor: "{colors.sage}"
    textColor: "{colors.sage-ink}"
    rounded: "{rounded.pill}"
    height: "48dp"
  chip-selected:
    backgroundColor: "{colors.sage}"
    textColor: "{colors.sage-ink}"
    rounded: "{rounded.pill}"
  tab-selected:
    backgroundColor: "{colors.sage-soft}"
    textColor: "{colors.sage}"
    rounded: "{rounded.pill}"
  switch-on:
    backgroundColor: "{colors.sage}"
    rounded: "{rounded.pill}"
  card-preview:
    backgroundColor: "{colors.hairline}"
    textColor: "{colors.ink}"
    rounded: "{rounded.card}"
---

# Design System: Waqfah

## Overview

**Creative North Star: "The Quiet Page"**

Waqfah's interface is a page, not an app chrome: warm paper, one voice of
ink, hairline rules where a heavier system would draw boxes or cast
shadows. The reading pause it inserts into someone's day is visually the
same object as the Home tab that teaches it — a quiet page of ink on warm
paper that appears, is read or skipped, and falls away. Nothing glows,
nothing blurs, nothing begs. The system is calm, warm, and literary: a
printed page that happens to glow.

Depth is conveyed by ink density, never by elevation: a 1dp hairline in
`line`, or a faint tint of the same color, separates content from paper.
Motion is tactile but restrained — springs on selection, small press-shrinks,
instant color swaps where animation would read as lag. Confirmed
anti-references: neon accent glow, glass blur, gamified streaks, Material's
default ripple and floating-label fields.

**Key Characteristics:**
- Paper-like backgrounds with a full ink-to-muted-to-soft text ladder — warm in
  Light, Dark and Stone, neutral in Matte Black, accent-tinted in the Material
  palettes
- Full-capsule (pill) geometry for every interactive element
- Flat surfaces: 1dp hairline borders and line-tinted fills, zero shadows
- No ripples; press feedback is scale-shrink and a slow-fading highlight
- One accent voice per theme, swappable from five hand-tuned accents
- Two bundled Arabic typefaces as first-class content, not decoration

## Colors

A low-chroma family: every palette is paper-and-ink at heart, with a single
muted accent doing almost no work — its rarity is the point. Most are warm, but
Matte Black is deliberately neutral and the two Material palettes let the accent
tint the surface itself. The app ships six palettes plus a System entry that
follows the device — Light, Dark, Stone, Matte Black, Material Light and
Material Dark — and the five-choice accent picker applies to all of them except
Stone. Every value below is hand-written per palette and per mode (never
runtime-derived), so treat `ui/theme/Color.kt` as the source of truth.

### Primary
- **Sage** (`sage`, light `#5D6B4E` / dark `#93A87D`): the default accent.
  Selected pills, primary buttons, progress, links, the mark-read pending
  state. Each of the five accents ships its own hand-tuned soft and ink
  companions for light and dark (see variant table).

### Secondary
The accent picker's alternatives, light/dark pairs — **Clay** (`#925743` /
`#C98F79`), **Slate** (`#51697F` / `#86A4BE`), **Plum** (`#7C5975` /
`#AC8AA3`), **Ochre** (`#7E622C` / `#C7A667`). Only one is ever live.

### Tertiary
**Danger** (`#A15C4B` light / `#C97A64` dark): the sole warning voice,
terracotta rather than red, matching the paper family.

### Neutral
- **Paper** (`#F6F3EC`): the light background — warm off-white, never pure
  white.
- **Ink** (`#2A2823`): primary text, warm near-black.
- **Ink Muted** (`#736C61`): secondary text.
- **Ink Soft** (`#B7AF9C`): disabled controls, chevrons and other glyphs. Too
  pale for words anyone has to read; those take Ink Muted.
- **Hairline** (`#E4DFD2`): 1dp borders, dividers, toggle track, and — at
  12% alpha — the settings preview card's paper fill.

### Material palettes
**Material Light** and **Material Dark** are the only palettes where the accent
seeds *every* role — surface, text and on-accent text alike — so nothing in them
is neutral. The page is a low-chroma tint of the chosen accent's own hue, so
Slate gives a cool blue-tinted paper and Clay a warm terracotta one. Light and
Dark, by contrast, keep their warm cream or warm charcoal paper whatever the
accent is, and paint plain near-white/near-black on their accent fills. Values
are frozen literals from an offline CIELAB tonal run (tone = L*, the axis
Material's HCT also calls tone). `accent` and `accentSoft` are shared with the
accent table above, so the picker swatch cannot drift from what is painted;
`accentInk` is re-derived per palette, because the shared copy is deliberately
near-neutral. A near-white cannot hold much chroma, so the light on-accent text
is only faintly tinted — that is the colour space, not a shortcut.

"Material" here means Material's *colour* model only — its tonal shade ramps.
The app's geometry, motion and chrome are untouched: no ripple, no elevation,
no floating-label fields, per the anti-references above.

### Matte Black
A flat neutral surface (`#151515`) — matte grey-black rather than an OLED-glossy
void, and the darkest of the palettes (L* 6.8, below Dark's 10.4). Deliberately
untinted, so the accent is the only colour on screen. Takes the accent picker
exactly like Light and Dark. Its hairline sits *above* the surface (`#282828`),
picked to match Dark's hairline contrast almost exactly (1.24 vs 1.26); a line
at or below the surface value renders as nothing at all.

### Fixed-accent palette
One theme ships a fixed accent (no picker): **Stone** (monochrome sage-gray
`#B0BAB0`, accent = ink — the only palette where accent and ink are the same
voice).

### Named Rules
**The One Voice Rule.** The accent appears on at most one or two elements
per screen. If a second element needs emphasis, promote it with ink weight,
not a second color.

**The Ink Ladder Rule.** Hierarchy is ink → inkMuted for text, then inkSoft for
glyphs — never opacity fades of ink and never new grays. Every palette ships all
three.

**The Readable Rule.** Text reads at 4.5:1 or better (WCAG AA) in every palette:
ink, inkMuted, accent and danger on the page, ink and accent on accentSoft, and
accentInk on accent. inkMuted does not reach that on accentSoft, so text on a
soft-accent card is ink, ranked by size and weight. `PaletteContrastTest`
enforces the pairs.

**The Hand-Tuned Rule.** Never derive a companion color at runtime (lerps,
luminance thresholds). Every accent/palette/mode combination is a
hand-written value, because derivation visibly drifts in dark themes. The
Material palettes' tinted surfaces follow the same rule: their tonal ramp was
computed offline and frozen into `Color.kt` as literals — the math is allowed,
a runtime call to it is not.

## Typography

**Display Font:** none — the UI scale tops out at Title; the system default
sans (Roboto) carries every UI string.
**Body Font:** system default sans, with fallback.
**Content Fonts:** Digital Khatt Indopak and Amiri — the two bundled Arabic
faces, user-selectable per script (Indopak/Uthmani).

**Character:** The UI type is deliberately invisible — small, close-set,
system-native — so the user's chosen Arabic face is always the largest,
most beautiful thing on screen. UI type never competes with scripture.

### Hierarchy
- **Title** (SemiBold, 22sp, -0.2sp): screen titles (SettingsScaffold).
- **Body** (Regular, 14sp/22sp): primary reading-level UI text.
- **Body Small** (Medium, 13-13.5sp): list titles, stepper values.
- **Label** (SemiBold, 11sp, +0.9sp): tab labels and small caps-like tags.
- **Arabic ayah** (user-set size, `sp`-scaled): the only display-scale text.

### Named Rules
**The System Voice Rule.** UI text uses the system font at modest sizes;
custom typefaces are reserved for Quranic content. Importing a display font
for chrome would break the page metaphor.

## Layout

Single-column phone layout, edge-to-edge: the theme's root `Surface` paints
the full screen and an inner box applies safe-drawing insets, so system bars
never expose an unthemed gap. Screen gutters are 28dp on sub-screens
(SettingsScaffold) and 20dp around the floating tab bar; card interiors use
16dp; list and control rhythm clusters at 4/8/10/14dp. Density is airy by
default — generous vertical padding around rows (10-12dp) and section
separation via dividers or spacing, not boxed cards.

## Elevation & Depth

**The Hairline Rule.** This system is flat by conviction: there is not one
shadow in the codebase, and `Modifier.shadow` never appears. Depth is
conveyed three ways only — a 1dp hairline border in `line` (the crisp card
treatment), a 12%-alpha tint of `line` as a fill (the settings preview
card's paper), and a lightening of floating surfaces to read as a lifted sheet
(the tab bar lerps toward white: 7% in dark themes, 82% in light ones).
Never introduce shadows, gradients-as-depth, or blur.

## Shapes

The form language is round: **every** interactive element is a full capsule
(`RoundedCornerShape(50)` or `CircleShape`) — buttons, chips, switches,
steppers, the mark-read pill, the search field, the floating tab bar. Cards
use 16dp; small inner surfaces 12dp; text-field-adjacent boxes 7dp. Corners
are never sharp; borders are always 1dp `line`, never 2dp, never darker
than `line`.

## Components

### Buttons
- **Shape:** full pill (50%), 48dp tall, full-width for primary CTAs.
- **Primary:** accent fill, accentInk text, 15sp SemiBold. Disabled: accent
  at 35% alpha, accentInk at 70%.
- **Press:** the shared press language is scale-shrink (0.96-0.97, spring)
  — never a Material ripple.
- **Pill actions** (Grant, Mark Read): smaller capsules, accentSoft fill
  with accent text, 12.5-13sp SemiBold.

### Chips
- **Style:** pill; selected = accent fill + accentInk SemiBold; unselected =
  transparent, inkMuted Medium, no border.
- **State:** radio-style selection (one live at a time) with real
  `Role.RadioButton` semantics; groups flow-wrap with 8dp gaps.

### Cards / Containers
- **Corner Style:** 16dp.
- **Background:** `line` at 12% alpha over paper.
- **Shadow Strategy:** none — see The Hairline Rule.
- **Border:** 1dp `line`.
- **Internal Padding:** 16dp.

A bordered 16dp card is drawn in exactly one place: the settings preview
card. The reading card is not boxed — see "Signature: the Reading Card".

### Inputs / Fields
- **Style:** hairline pill search field — 1dp `line` border, paper-tone
  fill, no floating label, forced LTR so RTL content never flips the caret.
- **Focus:** border remains `line`; the field does not glow or thicken.
- **Toggles:** custom slim switch (44×26dp, 20dp paper knob, 3dp inset);
  on = accent, off = `line` track; the whole row is the switch, with real
  `Role.Switch` semantics, so its title is its name.

### Navigation
Floating detached pill bar, three destinations (Home, Bookmarks, Settings),
20dp side insets. Selected tab: accentSoft pill behind a 22dp icon + 11sp
SemiBold label; unselected: transparent, inkMuted. The pill is one shared
element that slides between tabs, and the icon and label colors tween with it
(250ms). Light themes add the 1dp hairline.

### Signature: the Reading Card
The system's reason to exist, identical on Home and in the interstitial:
no card chrome — the page runs edge to edge on the theme background, and
the frame that once boxed it was dropped because a box around a single ayah
read as chrome rather than as a kept page; a centered surah header, a
floating pill wherever the host has somewhere to send the reader; the ayah
label flanked by 20dp hairline rules, solid and never dashed; the Arabic
face at user-chosen size; optional transliteration and translation stacked
beneath short center rules. All content centered, all sizing
user-controlled in `sp`, RTL handled per-segment rather than app-wide.

### Signature: the Mark-Read pill
The single gamification-free reward: pending = solid accent ("Mark read"),
marked = accentSoft with accent check. State swaps snap when swiping between
ayahs (no cross-fade lag) and tween smoothly (160ms) on direct taps.

## Do's and Don'ts

### Do:
- **Do** use the 9-role custom palette (`WaqfahTheme.colors`) — accent,
  accentInk, accentSoft, background, ink, inkMuted, inkSoft, line, danger.
- **Do** put every interactive element in a capsule; circle for icon-only.
- **Do** give press feedback as scale (springs, MediumBouncy for selection)
  or the row highlight (60ms in, 220ms out).
- **Do** hand-write every new color's light and dark values per palette.
- **Do** give custom controls real semantics (Role.Switch, Role.RadioButton,
  Role.Tab) and merge duplicated TalkBack announcements away.

### Don't:
- **Don't** add shadows, elevation, blur, or gradient depth — The Hairline
  Rule has no exceptions.
- **Don't** use Material's default ripple, Switch, floating-label TextField,
  or filled arrow icons (the hand-drawn two-segment chevron exists because
  Material's glyphs read heavier).
- **Don't** invent grays or fade ink with alpha — climb the ink ladder.
- **Don't** let a second color compete with the accent on one screen.
- **Don't** animate a color swap that must feel instant (ayah-swipe state) —
  snap it.
- **Don't** fix Arabic text sizes in `dp` or hardcode LTR around RTL content.