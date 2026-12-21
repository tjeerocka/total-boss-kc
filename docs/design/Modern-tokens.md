# Total Boss KC · Modern

The artboard uses the same component order and sizes as Final.dc.html. Its 242 × 720 frame reserves 225 px for content and 17 px for the scrollbar. Rows remain 35 px tall. The rank, 18 px top-boss sprite, name and age, KC, and chevron share one row. The profile card retains Final’s larger 32 px sprite. The artboard's theme tweak compares Modern with RuneLite; the panel itself has no theme button, the style is chosen in the plugin config.

## PanelTheme mapping

| Field | Swing value | Use |
|---|---|---|
| background | #1A1B1E | Header, toolbar and footer |
| panel | #222327 | Card and odd rows |
| rowAlt | #27292D | Even rows |
| inset | #151619 | Search, detail panel, list well and row dividers |
| accent | #FFCA62 | Title, rank, section headings and period labels |
| count | #FFE1A0 | Card, row and boss KC |
| gain | #86E879 | Period totals and per-boss gains |
| muted | #BABDC4 | Age, placeholder, count bar, chevrons and secondary text |
| pale | #F1F2F5 | Names, search text, boss names and footer |
| button | #32343A | Controls, search outline and section rules |
| buttonText | #E6E8EC | Inactive navigation and toolbar actions |
| selected | #35322A | Selected tab, open row and active period |
| selectedText | #FFD478 | Active label, own name, hover text |
| selectedEdge | #FFBD46 | Active underline, card outline, expansion edge |
| edgeLight | null | No raised bevel |
| edgeDark | null | No sunken bevel |

## Swing integration

- **Fonts:** `PanelFonts.SANS` (logical sans-serif: 15 bold title, 22 bold card total, 12 plain names and totals, 11 plain small text). Old School and RuneLite keep `PanelFonts.RUNESCAPE`.
- **Flat accent lines:** when `edgeLight` is null and `selectedEdge` is set, `PanelTheme` draws a 2 px underline on the selected tab, a 1 px outline on the player card and a 2 px left line on expanded details. Each line is taken from the padding, so sizes don't change.
- No radius, hover or effect token. All fills are opaque and square. Boss icons come from `BossIcons` (RuneLite's Hiscores sprites).

## WCAG contrast

Calculated using sRGB relative luminance. Every foreground token clears 6.6:1 on every surface; the lowest pair is muted on button at 6.61:1.

| Text | panel | rowAlt | selected | button |
|---|---:|---:|---:|---:|
| muted | 8.35 | 7.75 | 6.80 | 6.61 |
| gain | 10.34 | 9.60 | 8.43 | 8.19 |
| accent | 10.37 | 9.63 | 8.46 | 8.22 |
| count | 12.36 | 11.47 | 10.07 | 9.79 |
| pale | 14.02 | 13.02 | 11.43 | 11.11 |
| buttonText | 12.80 | 11.88 | 10.43 | 10.14 |
| selectedText | 11.17 | 10.37 | 9.10 | 8.85 |
