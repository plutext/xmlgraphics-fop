# CR-085: Word for Mac's 1/300-inch paint grid

- **Status:** DRAFTED from measurements, not ordered; nothing built. Jason, on docx4j-76's brief ("brief the fork on Mac
  grid painting"): "Measure first" (2026-12-13).
- **Serves:** docx4j CR-100's Mac target (the neurotic bench's oracle is Word for Mac 16.115.3). A new Enterprise CR-001
  §6.6 item (117, proposed): Word for Mac paints text, rules and shading on a 0.24pt grid, and the fork paints at
  layout precision. Item 27 (Word's 1/300-inch step for leaders, in layout) is the nearest; this is painting.
- **Capability:** `paint-grid`, the 48th, proposed.
- **Upstream:** none. It's a word processor's rendering, not XSL.
- **Registry:** `fop/CR-085`, to propose.

## 1. Why

docx4j-76's finding (bench clean/f0070fef24): our page matches Word's text to 0.02pt, in the same face, yet scores 86.9
where the two leading renderers score 99. The raster's ink overlap with Word's is 0.722.

Word's content stream paints each line in 0.24pt units: `q 0.24 0 0 0.24 0 601.92 cm`, an 11pt run at size 46 (11.04pt),
its baseline a whole unit. A per-line Tc and small TJ adjustments bring the 0.4% larger glyphs back onto the layout's
advances.

docx4j-76 post-processed our PDF (11.04pt, one constant Tc, baselines rounded): ink overlap 0.929, and the bench score
86.9 to 96.9.

## 2. Measurements

Word's PDFs (`~/ndb_upstream_2612/corpus/word/`) against our Word-fonts render
(`~/claude-scratch-archive/docx4j/bench-c48cc4dec/macos-wordfonts/`), read through `mutool draw -F trace` (mutool
1.28.5). A value is on the grid within 0.002pt of a multiple of 0.24pt. Tools are in
`~/fop-session-tools/2026-12-13-macgrid/` (`gridmeasure.py`, `sidebyside.py`, `survey.py`; bench material, not
redistributable).

| what | Word for Mac | ours |
|---|---|---|
| text sizes, page 1 of 40 documents | 106 of 111 on the grid | 29 of 101 (the sizes that are multiples already) |
| baselines | 1293 of 1296 on | 25 of 1351 |
| line starts | 1065 of 1296 on; the rest centred, right-aligned or CJK lines | 654 of 1351 |
| filled paths (rules, borders, shading) | 2473 of 2473 on | 585 fills, none on; 2621 strokes, none on |
| images, page 1 of 120 documents | 5 of 78 on | 0 of 77 |

- **Text sizes:** rounded to the nearest unit, half up, for every size from 2pt to 38pt, across 155 run pairings on
  80 pages: 9 → 9.12, 10 → 10.08, 11 → 11.04, 14 → 13.92, 16 → 16.08, 20 → 19.92. There are two exceptions:
  - a subscript, drawn at 6.96 where 7.15 rounds to 7.20 (Word's sub- and superscript size is to measure);
  - text Word scales to fit (11.8818, 8.83), off the grid.
- **Baselines:** Word's equal ours rounded to the nearest unit wherever the layout agrees. On 28033140a2's seven lines
  this holds to 0.001pt (82.474 → 82.56, 107.916 → 108.00, ..., 237.126 → 237.12). Word's line pitches are whole units
  too (25.44, 25.92), against ours' 25.442 and 25.942: the layout's metric, not painting.
- **Line starts:** not rounded. A centred line starts wherever the centring puts it (457.685), and a run after the first
  on a line at its layout x (f0070fef24's 526.1678 units). Left-aligned lines start on the grid because their margins
  and indents are on it.
- **Glyph origins within a line:** Word's match ours to about 0.02pt. Its larger glyphs are brought back onto the
  layout's advances.
- **Rules and borders:** painted as filled rectangles whose edges and thickness are on the grid. A 0.5pt border is
  0.48pt (2 units): 28033140a2's cell rules are 71.76 to 72.24 and 148.32 to 148.80, where ours stroke 0.5pt centred on
  66.6 and 148.576. Ours round to Word's: the edge nearest the stroke's, the thickness rounded to whole units.
- **Shading:** 188 coloured fills larger than a rule, every one on the grid.
- **Images:** not on the grid. Word places them at layout precision, so they are left as they are.
- **The markup page (CR-100's balloons, fop/CR-082's paint transform):** the grid is in content space, before the page's
  scale. Word's text transform there is 0.1792 = 0.24 × k (k = 224/300), its sizes whole units before the scale
  (7.5264 = 42 × 0.1792, 10pt snapped to 10.08 then scaled), and every glyph baseline a whole unit in content space
  (3168 of 3168 on 0edc50c464's page 1).

**Also seen, not painting (docx4j's):** Word for Mac places 28033140a2's table with its left rule at 71.76, the margin,
where ours is at 66.35, a cell margin to the left.

## 3. Design

A `docx4j:paint-grid` attribute on `fo:simple-page-master` (for example `"0.24pt"`), read by the renderer from the page
as `docx4j:paint-transform` is (fop/CR-082). docx4j writes it on every master under its Mac target (agreed with
docx4j-76), so Windows output is unchanged. It is applied in `IFRenderer`, so PDF, PostScript and the intermediate
format carry it, and an IF replay paints the same. It works in content space, before any paint transform:

1. **Text sizes:** a run's font size is rounded to the nearest unit, half up. Excepted: sub- and superscript runs, until
   Word's rule is measured, and text a consumer scales.
2. **Glyph origins:** each glyph's adjustment gets (advance at the layout size − advance at the painted size), so every
   glyph stays where the layout put it. Kerning and letter spacing are as now. This is exact, where Word's Tc and TJ
   approximate it.
3. **Baselines:** each text area's baseline is rounded to the nearest unit in content space.
4. **Rules and borders:** a border's thickness is rounded to whole units (at least one), and its outer edge to the
   nearest unit.
5. **Fills** (backgrounds, shading): edges are rounded to the nearest unit.
6. **Untouched:** line starts and every other x, images, and the layout itself.

## 4. Size and tests

- **Text (1 to 3):** 2 to 3 days.
- **Rules, borders and fills (4, 5):** 1 to 2 days. FOP paints borders through `BorderPainter`, which may want the
  rounding at the IF painter rather than the renderer.
- **The switch, capability, README and tests:** half a day.

Tests: the IF and the PDF of a page with and without the attribute, every size, baseline and edge on the grid with it
and as now without it, glyph origins unchanged. Measurement: f0070fef24 to about 97, 28033140a2's rules at Word's
edges. Gate: docx4j-76's 1000-document Mac render against 71.52, the Windows gates unchanged.

## 5. Open

- Word's sub- and superscript size on the grid (one case: 6.96 for an 11pt subscript).
- What Word for Windows does is not measured. Its PDFs come from another painter; the attribute is not to be written
  there until it is.
- The order: text alone first (1 to 3, docx4j-76's experiment's 97 on f0070fef24), then rules and fills.
