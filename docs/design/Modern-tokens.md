# Total Boss KC · Modern

The artboard uses the same component order and sizes as Final.dc.html. Its 242 × 720 frame reserves 225 px for content and 17 px for the scrollbar. Rows remain 35 px tall. The rank, 18 px top-boss sprite, name and age, KC, and chevron share one row. The profile card retains Final’s larger 32 px sprite. The existing preview switch compares Modern with RuneLite.

## PanelTheme mapping

| Field | Swing value | Use |
|---|---|---|
| background | #1C1B1A | Header, toolbar and footer |
| panel | #242322 | Card and odd rows |
| rowAlt | #292826 | Even rows |
| inset | #171615 | Search, detail panel, list well and row dividers |
| accent | #FFCA62 | Title, rank, section headings and period labels |
| count | #FFE1A0 | Card, row and boss KC |
| gain | #86E879 | Period totals and per-boss gains |
| muted | #C0B9AF | Age, placeholder, count bar, chevrons and secondary text |
| pale | #F6F0E7 | Names, search text, boss names and footer |
| button | #35322E | Controls, search outline and section rules |
| buttonText | #EEE5D8 | Inactive navigation and toolbar actions |
| selected | #393126 | Selected tab, open row and active period |
| selectedText | #FFD478 | Active label, own name, hover text |
| selectedEdge | #FFBD46 | Active underline, card outline, expansion edge |
| edgeLight | null | No raised bevel |
| edgeDark | null | No sunken bevel |

## Swing integration

- **One additional theme setting** called fontFamily can select the default Swing sans family for Modern. Existing styles retain their FontManager choices. Derive sizes and weights from the Swing label font. Use 15 bold for the title, 22 bold for the card total, 12 bold for profile name, KC, tabs and headings, 12 plain for names, search and boss rows, 11 plain for toolbar, ranks, periods, units and footer, 11 bold for gains, and 10 plain for ages. Browser sans-serif approximates the platform Swing font.
- **Flat borders** need a paint-only branch in PanelTheme. Current styleTab passes selectedEdge as a bevel highlight even if edgeDark is null. When edgeLight is null and selectedEdge is present, use a 2 px bottom matte border on active tabs, a 1 px line border on the card, and a 2 px left matte border on details. Deduct each stroke from the matching empty padding to keep all insets fixed. Preserve existing behavior for the other themes.
- No new color, radius, hover or effect token. Use selectedText for hover and accent for focus. All fills are opaque and square. No new controls. The data and search results are local examples.
- The mockup uses embedded Wise Old Man metric sprites. Use the existing BossIcons cache in Swing.

## WCAG contrast

Calculated using sRGB relative luminance. Every foreground token tested against all six surface tokens clears 4.5:1. The lowest pair is muted on button at 6.56:1.

| Text | panel | rowAlt | selected | button |
|---|---:|---:|---:|---:|
| muted | 8.07 | 7.57 | 6.58 | 6.56 |
| gain | 10.33 | 9.70 | 8.43 | 8.40 |
| accent | 10.37 | 9.73 | 8.45 | 8.43 |
| count | 12.35 | 11.59 | 10.07 | 10.04 |
| pale | 13.85 | 13.00 | 11.29 | 11.25 |
| buttonText | 12.58 | 11.81 | 10.26 | 10.22 |
| selectedText | 11.16 | 10.48 | 9.10 | 9.07 |
