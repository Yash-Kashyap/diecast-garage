---
name: DieCast Garage
description: A light, card-wall collector app for scanning and tracking die-cast cars, on Android and the web.
colors:
  ground: "#F4F4F2"
  surface: "#FFFFFF"
  surface-2: "#EDEDE9"
  outline: "#D6D6D0"
  outline-soft: "#E6E6E1"
  ink: "#141414"
  ink-2: "#55554F"
  track: "#FF6B1A"
  track-press: "#E85A0C"
  track-soft: "#FFE6D6"
  on-track-soft: "#7A2E00"
  rare: "#E4002B"
  rare-soft: "#FFE1E6"
  link: "#0049FF"
  link-soft: "#E3EBFF"
  on-link-soft: "#0033B3"
  ok: "#0E7A43"
  ok-soft: "#DDF3E6"
  warn: "#8A5300"
  warn-soft: "#FFF0D1"
  error: "#B3261E"
  error-soft: "#F9DEDC"
  card-mainline: "#1E4FD8"
  card-teal: "#0B7F77"
  card-purple: "#6A3FD0"
  card-green: "#2C7A35"
  card-yellow: "#F2B705"
  card-black: "#1B1B1B"
  card-silver: "#6F757E"
typography:
  display:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "34px"
    fontWeight: 900
    lineHeight: 1
    letterSpacing: "-0.01em"
  headline:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "26px"
    fontWeight: 900
    lineHeight: 1.05
    letterSpacing: "-0.005em"
  title:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "18px"
    fontWeight: 900
    lineHeight: 1.15
  section:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "13px"
    fontWeight: 800
    lineHeight: 1.2
    letterSpacing: "0.08em"
  body:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.45
    fontFeature: "tnum"
  body-sm:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: 1.4
  label:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "15px"
    fontWeight: 800
    lineHeight: 1
  caption:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "12px"
    fontWeight: 500
    lineHeight: 1.3
  code:
    fontFamily: "Archivo, system-ui, sans-serif"
    fontSize: "13px"
    fontWeight: 700
    lineHeight: 1.2
    letterSpacing: "0.06em"
    fontFeature: "tnum"
rounded:
  tag: "6px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  fab: "18px"
  card-top: "22px"
  sheet: "28px"
  pill: "999px"
spacing:
  base: "4px"
  gutter-phone: "20px"
  gutter-desktop: "32px"
  card-gap: "12px"
components:
  button-primary:
    backgroundColor: "{colors.track}"
    textColor: "{colors.ink}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    padding: "0 20px"
    height: "48px"
  button-primary-hover:
    backgroundColor: "{colors.track-press}"
    textColor: "{colors.ink}"
  button-tonal:
    backgroundColor: "{colors.surface-2}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
    height: "48px"
  button-outline:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
    height: "48px"
  button-text:
    backgroundColor: "transparent"
    textColor: "{colors.link}"
    padding: "0 12px"
    height: "48px"
  fab-scan:
    backgroundColor: "{colors.track}"
    textColor: "{colors.ink}"
    typography: "{typography.title}"
    rounded: "{rounded.fab}"
    padding: "0 22px 0 18px"
    height: "60px"
  chip:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.sm}"
    padding: "0 12px"
    height: "32px"
  chip-selected:
    backgroundColor: "{colors.link-soft}"
    textColor: "{colors.on-link-soft}"
  tag-rare:
    backgroundColor: "{colors.rare}"
    textColor: "{colors.surface}"
    rounded: "{rounded.tag}"
    height: "24px"
  blister-card:
    backgroundColor: "{colors.card-mainline}"
    textColor: "{colors.surface}"
    rounded: "{rounded.card-top}"
    padding: "18px 10px 12px"
  blister-card-rare:
    backgroundColor: "{colors.rare}"
    textColor: "{colors.surface}"
  blister-card-missing:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink-2}"
  search-field:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    height: "52px"
  nav-item-active:
    backgroundColor: "{colors.track-soft}"
    textColor: "{colors.on-track-soft}"
    rounded: "{rounded.lg}"
    size: "64px 32px"
---

# Design System: DieCast Garage

## Overview

**Creative North Star: "The Peg Wall"**

Every car sits on its own little retail blister card, the way a collector first meets it hanging on a shop peg. The garage reads as a wall of cards, not a database table. The ground is a light zinc, surfaces are white, and colour belongs to the cards and to exactly one orange action per view. Headings are heavy, italic and uppercase, the speed-stripe voice of the toy aisle, while body text stays plain and readable with tabular figures for counts and toy numbers.

The system refuses two looks: the dark streaming-catalogue screen and the plain grey Material list. Structure on Android is honest Material 3 (navigation bar, extended FAB, bottom sheet, snackbar, 48dp targets); the brand lives in colour, type and the blister card, not in custom controls. The website is a near-identical twin of the app built from the same tokens.

Light theme only for v1. Android dark scheme is a later design task, and dynamic colour stays off so the orange never shifts with the wallpaper.

**Key Characteristics:**
- Light zinc ground, white surfaces, ink text; colour reserved for cards and the one primary action.
- Track orange with ink (black) text for the primary action, never white text.
- Blister card as the unit of every car: hang tab, collector-number badge, bubble window, toy number.
- Archivo 900 italic uppercase headings over Archivo body with tabular figures.
- Material 3 structure on Android, mirrored on the web.

## Colors

A quiet neutral stage with three loud, strictly assigned voices: orange acts, red marks rarity, blue links and selects.

### Primary
- **Track Orange** (#FF6B1A): the one primary action per view (Get started, Email me a sign-in link, the Scan FAB), active navigation pill tint, track progress segments, active tab underline and the wordmark accent. Pressed and hover state is **Track Press** (#E85A0C). **Track Soft** (#FFE6D6) with **On Track Soft** (#7A2E00) fills the active navigation pill; Track Soft also tints text selection.

### Secondary
- **Electric Blue** (#0049FF): links, text buttons, focus rings (3px outline, 2px offset), checked checkboxes and the focused search border. Selected chips and segmented buttons use **Link Soft** (#E3EBFF) with **On Link Soft** (#0033B3).

### Tertiary
- **Hot Wheels Red** (#E4002B): Treasure Hunt and Super Treasure Hunt only, as the rare card colour and the rare tag. **Rare Soft** (#FFE1E6) is its container.

### Neutral
- **Zinc Ground** (#F4F4F2): app background and the peg-hole cut-out on every card tab.
- **White Surface** (#FFFFFF) and **Surface 2** (#EDEDE9): panels, fields, sheets; Surface 2 for tonal buttons, image wells and quiet notices.
- **Outline** (#D6D6D0) and **Outline Soft** (#E6E6E1): field borders, chip strokes, list dividers, panel hairlines.
- **Ink** (#141414) and **Ink 2** (#55554F): primary text and secondary text (6.9:1 on ground).
- **Status**: OK #0E7A43 on #DDF3E6, Warn #8A5300 on #FFF0D1, Error #B3261E on #F9DEDC; used for tags, notices and the scan proof strip only.

### Card colours (data, by product line)
Mainline blue #1E4FD8, black #1B1B1B (Premium in Compose), teal #0B7F77, purple #6A3FD0, green #2C7A35, yellow #F2B705 (ink text), silver #6F757E. White text on all except yellow. Red is not a card colour.

### Named Rules
**The One Orange Rule.** A view carries one orange action. Everything else is tonal, outline or blue text. Text on orange is always ink (#141414), never white.

**The Red Is Rare Rule.** Hot Wheels red (#E4002B) appears only on Treasure Hunt and Super Treasure Hunt cards and tags. It is never decoration, never an error colour (errors use #B3261E), never a series card. A car illustration's own paint colour is product data and does not count.

**The Blue Means Go-There Rule.** Electric blue is links, selection and focus. It is never a fill for a primary button.

## Typography

**Display Font:** Archivo at weight 900, italic, always uppercase (system-ui, sans-serif fallback). Wide, heavy and slanted, it carries the toy-aisle energy.
**Body Font:** Archivo 400 to 800 upright, with tabular figures on by default so counts, toy numbers and prices line up.

On Android the headings are Archivo Black Italic, uppercased at the call site (`text.uppercase()`) so screen readers get normal case. Static TTFs ship in `res/font/`; the web uses the variable woff2 files with latin and latin-ext subsets and font-display swap.

### Hierarchy
- **Display** (900 italic uppercase, 34px/1.0, -0.01em; Compose displaySmall 34sp): screen-level statements such as the welcome headline.
- **Headline** (900 italic uppercase, 26px/1.05; Compose headlineMedium 26sp/28sp): screen titles and the hero card name.
- **Title** (900 italic uppercase, 18px/1.15; Compose titleLarge 18sp/21sp): card titles, the Scan FAB label; card names render at 15px (titleLarge x 0.84).
- **Section** (800 uppercase, 13px, 0.08em tracking; Compose titleSmall): section headings such as Recently added, Buy, Badges, always a real heading that names the content below it.
- **Body** (400, 16px/1.45; bodyLarge 16sp/23sp) and **Body small** (400, 14px/1.4, ink-2; bodyMedium).
- **Label** (800, 15px; labelLarge) for buttons; 700 13px (labelMedium) for chips and field labels; 700 12px (labelSmall) for nav labels and card series.
- **Caption** (500, 12px/1.3, ink-2; bodySmall): disclaimers and meta lines.
- **Code** (700 to 800, 11 to 13px, 0.06 to 0.08em tracking, tabular, uppercase): toy numbers such as HTB12. The collector-number badge uses 900 italic 12px tabular.

## Layout

A 4px spacing base. Screen gutter is 20px on phone and 32px on desktop web. The garage and recent cars sit in a two-column card grid on phone (12px column gap, 14px row gap); desktop widens to more columns beside a navigation rail. Section heads sit 28px above their content with 12px below. List rows are at least 72px tall with 14px gaps and soft dividers. Top app bar is 64px tall. Reference phone frame is 390 x 844; desktop web frames are 1280 wide.

## Elevation & Depth

Mostly flat with tonal layering: panels are white on zinc with a 1px inset hairline rather than a shadow. Shadows are offset plus soft blur only, never hard offset.

**Shadow Vocabulary**
- **shadow-1** (`0 1px 2px rgb(20 20 20 / 0.06), 0 1px 3px rgb(20 20 20 / 0.06)`): blister card bodies and collector-number badges (Compose 1dp).
- **shadow-2** (`0 4px 12px rgb(20 20 20 / 0.10), 0 2px 4px rgb(20 20 20 / 0.06)`): snackbar.
- **shadow-fab** (`0 6px 16px rgb(232 90 12 / 0.30), 0 2px 4px rgb(20 20 20 / 0.12)`): the Scan FAB only, an orange-tinted lift.
- **sheet** (`0 -8px 24px rgb(20 20 20 / 0.12)`): bottom sheets.

Missing (not-owned) cards drop their shadow and become an outline.

## Shapes

Soft, friendly corners on a fixed ladder: tags 6px, chips and snackbar 8px, fields and notices 12px, panels 16px, FAB 18px, sheet tops 28px, buttons fully pill. The blister card has its own shape: large top corners and smaller bottom ones (22px top, 12px bottom; hero 28px top, 16px bottom), with a centred hang tab 46% wide and 24px tall (30px hero) rounded 12px at the top, cut by a 30 x 8px peg hole in ground colour. A skewed bar (skewX -20 to -24deg) is the recurring speed motif: under the wordmark and in every series-progress segment.

## Components

### Buttons
Rounded pills, at least 48px tall (56px large), label 800 15px. **Primary**: track orange, ink text, Track Press on hover, scale 0.98 on press. **Tonal**: Surface 2 with ink. **Outline**: white with a 1px inset outline. **Text**: electric blue, 12px side padding. **Disabled**: Surface 2 with #9A9A94 text.

### Scan FAB (extended)
The single Scan action on Android: track orange, ink text, 60px tall, 18px corners, scan icon at 28px plus SCAN in title type, orange-tinted shadow, pinned bottom right above the navigation bar. On the rail it collapses to a 56px square icon FAB at the top.

### Chips and tags
Filter chips are 32px visual with a 48dp touch area, 8px corners, white with a 1px inset outline; selected chips turn Link Soft with a blue stroke. Tags are 24px, 6px corners, 800 12px: own (ink), rare (red), ok, warn, error and quiet (Surface 2).

### Blister card (signature component)
The unit of every car. Anatomy top to bottom: hang tab with peg hole; card body in the product-line colour; round white collector-number badge (38px, 52px hero) pinned top right, showing "3/10" or "TH"/"STH"; a pale bubble window (16:10, 14px corners) holding the car image, on web with one diagonal plastic sheen; then the toy number in code type, the name in italic uppercase title (up to 3 lines), the series in label small, and optional footer tags (quantity, line, condition).

Variants:
- **Default**: product-line card colour, white text (ink on yellow), shadow-1.
- **Rare**: Hot Wheels red body for Treasure Hunt and Super Treasure Hunt, with a TH or STH badge.
- **Missing / ghost**: white body with a 2px outline stroke, no shadow, ink-2 text, Surface 2 bubble and a faded greyscale car; for wishlist and series gaps.
- **Hero**: larger shape (28/16px), 30px tab, 52px badge, name at headline size; on scan result and car detail.
- **Owned** (web): an ink "own" tag sits over the bubble's lower left.

Web and Compose mapping: `.bc` is `BlisterCard()`; `.bc--{colour}` is the `CardColor` enum (black is `Premium`); `.bc--rare` is `CardColor.Rare`; `.bc--missing` is `missing = true`; `.bc--hero` is `hero = true`; `.bc-num` is `badge`; `.bc-tn` is `toyNumber` in `CodeStyle`; `.bc-foot` is `footer`. Compose merges the card into one semantics node ("name, toy number, series, badge"). The list-row `.thumb` is a miniature card (64 x 48px) used in lists.

### Navigation
**Android compact**: Material navigation bar, 80px, four destinations (Home, Search, Garage, Profile), active item shown with a 64 x 32px Track Soft pill and a filled icon, plus the extended Scan FAB. **Expanded and desktop web**: a 96px navigation rail with the icon Scan FAB on top and the same four destinations. **Tabs**: 48px, active tab ink with a 3px track-orange underline. **Segmented**: 40px pill group, selected segment Link Soft.

### Inputs
Search field and form fields are 52px, white, 1px outline, 12px corners; focus turns the border electric blue with a 1px ring. Field labels 700 13px above. Checkboxes 22px, checked in electric blue. Quantity stepper is a pill with 48px buttons.

### Sheets, snackbars, notices
Bottom sheet: white, 28px top corners, 32 x 4px handle. Snackbar: #2A2A27 with #F4F4F2 text, 8px corners, action as a text button in #FFB084. Notices: 12px corners on Link Soft, Warn Soft or Surface 2. The scan **proof** strip (ok-soft, with the matched code stamped in a white chip underlined in orange) shows what matched on every scan answer.

### Series progress
A row of skewed segments (10px tall, 3px gaps), filled segments track orange, empty ones outline, with a caption row ("7 of 10").

### Ad slot
A quiet white row with a hairline and an "Ad" quiet tag. Never in the scan flow.

### Motion
Material standard easing (`cubic-bezier(0.2, 0, 0, 1)`) at 150ms for state changes and 300ms for medium transitions. The signature move is **bc-drop**: a newly added car drops onto the wall like a card hung on a peg (from 28px up and -4deg, settling through a 3px overshoot, 520ms, `cubic-bezier(0.16, 1, 0.3, 1)`, pivoting from the top centre). Under reduced motion all transitions and animations collapse to near zero.

## Do's and Don'ts

### Do:
- **Do** show every car on a blister card (or its `.thumb` miniature in lists), with its toy number visible.
- **Do** keep one track-orange (#FF6B1A) action per view, with ink (#141414) text.
- **Do** reserve Hot Wheels red (#E4002B) for Treasure Hunt and Super Treasure Hunt.
- **Do** use electric blue (#0049FF) for links, selection and the 3px focus ring.
- **Do** write headings in Archivo 900 italic uppercase and keep body text upright with tabular figures.
- **Do** use Material 3 structure on Android: navigation bar with four destinations plus the extended Scan FAB, rail on expanded widths, bottom sheets, snackbars, 48dp touch targets.
- **Do** use the app's own icon and DieCast Garage wordmark, and carry the "Independent fan app, not affiliated with Mattel" line on welcome and about.
- **Do** label every buy link as an affiliate link, and show the stamped proof of what matched on every scan answer.
- **Do** honour reduced motion.

### Don't:
- **Don't** use the Hot Wheels logo, flame mark or Mattel artwork anywhere.
- **Don't** put white text on track orange or use orange for more than one action in a view.
- **Don't** use red as a series card colour, a decoration or an error colour.
- **Don't** place ads in the scan flow.
- **Don't** ship a dark theme or dynamic colour in v1.
- **Don't** use hard offset shadows; elevation is soft blur only.
- **Don't** turn the garage into a plain grey list or a dark catalogue grid.

## Open items
- Desktop web home and search frames are not drawn yet (desktop covers garage and car detail only).
- Authored SVG car illustrations stand in for real car imagery until user uploads and Commons photos exist.
- Android dark scheme to be designed later.
