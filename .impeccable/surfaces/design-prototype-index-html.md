---
version: 1
slug: "design-prototype-index-html"
primary_target: "design/prototype/index.html"
related_targets: []
---

# DieCast Garage: app and website UI (all v1 screens)

Scope: design system and every v1 screen for the Android app (Compose, Material 3) and the companion website (Astro + Tailwind 4), near-identical. Mode: Operate. Audience and job: see PRODUCT.md (collectors 13+ in India; aisle scan, garage at home).

Constraints: light only for v1; owner-pinned palette roles (track orange primary, Hot Wheels red only for rare, electric blue links/selection); heavy uppercase headings; no Hot Wheels logo or Mattel artwork; affiliate disclosure on every buy link; ads never in the scan flow; Material 3 structure and controls on Android.

## Direction contract

THESIS: Every car in the app sits on its own little retail card, the way collectors first meet it on the shop peg; the collection reads as a wall of cards, not a database table. It refuses both the dark streaming-catalogue look and the plain grey Material list.

OWN-WORLD: Light zinc ground #F4F4F2 and white surfaces; track orange #FF6B1A with black text for the one primary action; series-coloured blister cards (mainline blue #1E4FD8, plus teal, purple, green, yellow, black) with a hang-hole tab, a round collector-number badge and a pale bubble window holding the car; Hot Wheels red #E4002B only on Treasure Hunt and Super Treasure Hunt cards; electric blue #0049FF for links and selection; Archivo Black italic uppercase headings, Archivo body with tabular figures; Material Symbols Rounded icons.

STORY: The collector opens the app, sees their latest cards and a big orange Scan button, scans a carded car in the aisle, sees the match as a blister card with the stamped proof of what matched, and adds it to the garage or wishlist in one tap. At home they browse the garage as a card wall, track series completion, and follow honest buy links.

FIRST VIEWPORT: Home on a 390 x 844 phone: top app bar with the DieCast Garage wordmark and avatar; search field; an orange extended Scan FAB pinned bottom right above the navigation bar; "Recently added" as a two-column grid of blister cards; series progress strip; Material navigation bar Home, Search, Garage, Profile.

FORM: Blister card (the carded pack on the store peg), my top-ranked grounded candidate (position 1), chosen by the owner over the assigned roll (Stamped base, position 7). seed:e0e951fe424fbcba. Raises kept from the roll: red held back for rare only; every scan answer shows its proof; toy number shown as the identifier on every car; tabular figures for counts.

FINISH: "unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance"

## Open decisions
- Real car imagery: authored SVG illustrations stand in until user uploads and Commons photos exist.
- Dark theme: out of scope for v1 (owner chose light); Android dark scheme to be designed later.
