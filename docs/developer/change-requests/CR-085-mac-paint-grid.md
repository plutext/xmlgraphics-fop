# CR-085: Word for Mac's 1/300-inch paint grid

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 1cadcb9ae on 2026-12-13, on Jason's word ("Remove the sizes-only form then merge").
  Built on branch `CR-085-mac-paint-grid`, cut from `2.12-docx4j.4` at 41df0a555 (§6). Gated PASS on r139 by docx4j-76
  (§8). The sizes form (§7) was withdrawn before the merge.
  - Ordered: by Jason here on 2026-12-13 ("build CR-085"), after the measurement and draft he asked for ("Measure
    first", on docx4j-76's brief "brief the fork on Mac grid painting").
- **Serves:** docx4j CR-100's Mac target (the neurotic bench's oracle is Word for Mac 16.115.3). Enterprise CR-001 §6.6
  item 117: Word for Mac paints text, rules and shading on a 0.24pt grid, and the fork paints at
  layout precision. Item 27 (Word's 1/300-inch step for leaders, in layout) is the nearest; this is painting.
- **Capability:** `paint-grid`, the 48th.
- **Upstream:** none. It's a word processor's rendering, not XSL.
- **Registry:** `fop/CR-085`, done.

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

## 6. As built

Everything happens in `IFRenderer`, on the page whose master carries the attribute (`PaintGrid`, read as
`MarkupPage` is). The grid's origin is the page's top left, the intermediate format's. Word for Mac's own pages lie on
the grid (all 200 of the Word PDFs surveyed, page 1's MediaBox; its A4 is 595.2 by 841.92pt, Letter's 792pt 3300
units), so its top-left and bottom-left grids coincide. Ours keep the FO's size (docx4j writes A4 as 841.9pt), so ours are on the
grid measured from the top, as §2 measured them.

Where it applies: the grid is applied only where the transform from the current coordinates to content space (before
fop/CR-082's paint transform) is a translation. Anything under a scale (`fox:transform`, an SVG), a rotation
(`reference-orientation`) or a shear is painted as now. Word doesn't snap the text it scales (§2), and its rotated
text is not measured.

1. **Text sizes:** a text area's size goes to the nearest unit, half up, and at least one unit
   (`PaintGrid.size`). A text area on a shifted baseline is excepted: `TextLayoutManager` marks the area where its
   alignment context, or one it lies in, has a non-zero baseline-shift (`AlignmentContext.isBaselineShifted`,
   `TextArea.isBaselineShifted`). docx4j writes a sub- or superscript as a `baseline-shift` length, so a size marker
   wouldn't find it. The mark is a field, not in the area tree's XML. An area tree replayed from XML loses it, and
   there a sub- or superscript's size goes on the grid. The intermediate format carries the sizes as painted.
2. **Glyph origins:** each glyph after a text area's first is moved by what its predecessors' advances differ by at
   the two sizes. The difference is rounded from the running total, so no glyph is more than half a millipoint from
   where it was painted. The advances are the painter's, not the layout's:
   - On the DX path, which every Latin run takes, they are the embedded font's widths at the size, which a PDF viewer
     advances by: the real typeface's (`LazyFont.getRealFont`).
   - Under docx4j the layout's metrics are `org.docx4j.fop.fonts.WordWidthsLazyFont`, Word's advances rounded at the
     size: Carlito's D is 6768mpt at 11pt there and 6765 in the PDF. The first build used the layout's metrics and
     moved glyphs up to 3.2mpt (f0070fef24). Measured on the painter's widths, 0.5mpt.
   - On the DP path (positioned glyphs, `PDFPainter.drawTextWithDP`), the painter places each glyph by the layout's
     widths, so those are used there.
   - A fixed-width space the font lacks is painted as a space made its width, as `PDFPainter` does.
   - Kerning, letter and word spacing are absolute, and stay as they are.
3. **Baselines:** each text area's baseline goes to the nearest unit in content space. A sub- or superscript's goes
   too.
4. **Rules, borders and decorations:**
   - An area's border rectangle and borders (`drawBackAndBorders`) go on the grid. Each border's top or left edge goes
     to the nearest unit, and its width is truncated to whole units, at least one. An edge with no border goes to the
     nearest unit.
   - Truncated, not rounded as §3 has it. Enterprise CR-001 measured Word truncating a border's width to this grid
     (batch 49, on Word 365's goldens: a 3pt border, 12.5 units, inks 12, 2.88pt). §2's one case, 0.5pt to 0.48, is
     the same either way. They differ only at a half unit or more (3pt, 4.5pt), which Word for Mac's PDFs of §2 don't
     show. A width within a hundredth of a unit below a whole number is taken for it, so a width already on the grid
     stays.
   - The top or left edge, not the outer one: the two cells that share a collapsed border each paint half of it, and
     both then snap the same band (§3's "outer edge" is so for a border's top and left sides).
   - Where a collapsed border is an odd number of units wide (0.75pt is 0.72), its halves meet half a unit off the
     grid. Their union is on it.
   - A rule leader's ends and top go on the grid and its thickness is truncated to it, and so for a text
     decoration (underline, overline, line-through, drawn by `drawBorderLine`).
5. **Fills:** an area's background fills the padding rectangle that the grid's border rectangle and widths leave, so
   its edges are on the grid. One that would round to nothing keeps one unit.
6. **Untouched:** line starts and other x positions, images, SVG and other foreign objects, the markup pane, the
   layout.

The intermediate format carries all of it, and its replay paints the same. A value that isn't a length from 0.001pt
to 72pt is warned of through `RendererEventProducer.markupPageAttributeIgnored` and ignored.

**Measured** (tools `~/fop-session-tools/2026-12-13-cr085-build/`, docx4j's FOs from harness fs9 on r138 with the
attribute added, through `RenderFo`; `gridmeasure.py`, `sidebyside.py` of §2):

- f0070fef24 page 1: sizes 11.04, 6 of 6 baselines on the grid (r138: 0 of 6), glyph x within 0.0005pt of r138's.
- 28033140a2 page 1: sizes 11.04, 7 of 7 baselines on the grid and equal to Word's (82.56 to 237.12). Its 48 rule
  strokes are 0.48pt wide with their bands on the grid, and the cell rule's band is 148.32 to 148.80, Word's. The x
  of its table's rules is §2's docx4j offset (66.24 to Word's 71.76).

**Corpus, drop r139 on r7910** (mutool 1.23.10 there; `~/fork/fs9/` and `~/fork/fs9/g139/`):

- **fs9 on r139 against r138's run:** 540 of 556 the same. The other 16 differ only in their date fields (12 December
  against 13 December). No FO carries the attribute, so nothing else moves.
- **r138's 556 fs9 FOs, rendered on r139 with and without `docx4j:paint-grid="0.24pt"` on every master**
  (`RenderFoBatch`, `gridcmp.py`, `pathcls.py`):
  - Every page count and every document's glyph sequence is the same; 556 rendered both ways, none failed.
  - Glyph x is within 0.002pt of the attribute-free render in 552 documents, and within 0.0041pt in the other four.
    Those four drift only past x 512pt, which is mutool's 32-bit arithmetic: the grid render adds a TJ adjustment
    per glyph, whose written values are right to 0.0002mpt a glyph.
  - All 12,778,014 baselines are on the grid.
  - 12,773,467 of the sizes are on the grid. The other 4,547 glyphs, in 137 documents, are sub- and superscripts at
    65% (7.15 for 11pt, 6.83 for 10.5pt), the most (1,594) in 4899, which has many footnote references.
  - Paths: 622,832 strokes on the grid (band edges and width) and 56,389 fills. 1,091 strokes and 1,071 fills are
    off it: in 80 documents they are shapes docx4j draws as SVG (text-box frames, 0.75pt outlines), and in the 81st,
    13118, underlines in rotated cell text. Both are left alone by design. 6,552 paths inside scaled drawings are
    left alone in both renders. Without the attribute, 4 of the 681,383 paths outside drawings lie on the grid.

**Tests:** `PaintGridTestCase` reads the PDF painted back through PDFBox, in content space:
- sizes, baselines, glyph origins, fills and strokes, with the attribute and without it, in FOP's layout and Word
  mode;
- a markup page;
- the subscript's size;
- a box under `fox:transform` left alone;
- the intermediate format's replay;
- a value not understood.

**Limits:**
- the text-effect painter (fop/CR-043) is called at the layout's size, so where it draws the glyphs they are not on
  the grid;
- PostScript's and AFP's painters place glyphs by their own widths, to within their rounding;
- Word for Windows is unmeasured (§5), so docx4j writes the attribute only under its Mac target.

## 7. Sizes alone: `docx4j:paint-grid="0.24pt sizes"` (withdrawn)

**Withdrawn before the merge**, on Jason's word here ("Remove the sizes-only form then merge", 2026-12-13). He judged the
Windows experiment of little value (+0.004 pixel overlap on 340 pages, §8), and docx4j writes only `"0.24pt"`, under
target=mac. 18e15d777's code is reverted, so the code merged is r139's (c251ba195) to the byte. `"0.24pt sizes"` is now
a value not understood: warned of and ignored. What follows is the record of the experiment as built.

On Jason's word here ("yes", 2026-12-13) to docx4j-76's request, which he had asked it to bring ("ask the fork for the
sizes-only mode").

- **Why:** an experiment on docx4j's Windows target. Word for Windows' PDFs round font sizes to the grid too (docx4j-76:
  25 goldens from fidelity-real2, 2859 spans, "9.12 Tf"), but not their baselines (97 of 2859 on 0.24pt). Their rules
  and fills are unmeasured.
  - docx4j-76's post-processed test was too blunt to tell: one Tc for every glyph, the baselines untouched, a few
    streams broken. Ink overlap fell, 0.567 to 0.471, on 80 Windows pages not placed to 0.02pt as the Mac's are.
  - docx4j writes the value only for the experiment, not as a default. If it helps, Windows gets its own measured
    rule; if not, nothing ships for Windows.
- **What it does:** a second word, `sizes`, after the length. Each run's size goes on the grid as in §6 item 1, a sub-
  or superscript's apart, and each glyph is kept where it was (item 2). Baselines, rules, borders, decorations and
  fills are painted as without the attribute.
  - `PaintGrid.isSizesOnly`, and `IFRenderer.onPaintGridGeometry` for the rest.
  - Any other word after the length is not understood: it's warned of and ignored, as a bad length is.
  - The capability stays `paint-grid`. Both forms arrive in the same release.
- **Measured** (the javac overlay without `Docx4jFop`: an overlay of it reports the version as "development" and
  docx4j turns its hooks off; CLAUDE.md's trap):
  - on f0070fef24 and 28033140a2, sizes 11.04, baselines and paths as r139 paints them without the attribute, and
    glyph x within 0.0005pt;
  - the full form's content stream byte-identical to r139's.
- **Corpus, drop r140 on r7910** (`~/fork/fs9/g140/`): the 556 fs9 FOs of §6.
  - Without the attribute and with `"0.24pt"`, r140 is the same as r139 on all 556 documents, compared with
    `cmpfs9.py`.
  - With `"0.24pt sizes"`, against the render without the attribute:
    - every page count and glyph sequence is the same, and no baseline moved;
    - glyph x is within 0.002pt, or 0.0041pt in §6's four documents;
    - 12,773,467 of 12,778,014 sizes are on the grid, as with the full form, the rest sub- and superscripts;
    - paths are as without the attribute.
- **Tests:** `PaintGridTestCase.sizesAloneLeaveTheRestAsItWas` (both layout modes), and the values in
  `valuesAndRounding`. CI's command 4459/0, checkstyle 0, spotbugs 0; code 18e15d777, drop r140
  (`~/fop-renderers/r140-CR-085-18e15d777/`, core sha256 0183cd6e...).


## 8. The gate

docx4j-76's, on drop r139, read here on 2026-12-13. Not merged: the merge is Jason's.

- **Control:** docx4j-76's x728 against x729, r139 with no FO carrying the attribute, identical to r138 but for two
  load timeouts. Nothing moves without the attribute.
- **f0070fef24:** 86.9 to 99.20.
- **The Mac A/B, 999 documents** (docx4j-76's run):
  - Setup: the same docx4j tree, Word for Mac's fonts, target=mac, balloons, the bench's scorer on r7910; af2ea13761 set
    aside for routine runs, on Jason's word.
  - Overall: r138 (no grid) 71.84, r139 72.17, **+0.33**. By state: clean (442) +0.70, tracking_without_comments (435)
    +0.06, with_comments_clean (26) +0.01, with_comments_tracking (96) −0.03.
  - Documents: 584 up, 408 down, 7 identical, 2 now perfect.
  - Gains include 5a2663625f +18.7, 9a1c0cc482 +14.9, f0070fef24 +12.3.
- **Sizes alone on Windows (§7, r140):** 340 well-matched pages, pixel overlap with Word's 0.5982 to 0.6021. Jason
  judged it of little value. docx4j's switch is removed, and docx4j writes the attribute only under target=mac, always
  `"0.24pt"`, so the sizes form has no caller.
- **The ten largest drops, read here** against Word's PDFs, from the gate's own PDFs. Tools: mutool trace, and the
  bench's scorer (`score_document`, 144 dpi) run locally, rasters deleted; it gives the gate's numbers exactly.
  - In all ten, r139 against r138:
    - the same text, glyph x within 0.0007pt, every baseline moved 0.12pt or less;
    - 99.5 to 100% of the glyphs at a size Word also uses on the page (r138 0 to 99.9%).
  
  So no drop comes from the sizes, the glyph correction, rules or fills.
  - **The scorer's single-issue drift bonus, 5:** strict scores within ±0.3 of r138's.
    - 28edf41599 −18.21: a page far from Word in both renders.
    - e1c745d784 −6.45: its drift-corrected score rose.
    - 476ab12079 −4.35 and 1ba087fe62 −4.27.
    - 16a20f25a8 −4.80: strict 81.7 to 92.5, better on every term; no bonus applies once the strict score is that good.
    - Over the 758 documents both score files hold, flips cancel (5 pages lost the bonus, 12 gained it). The strict
      score alone is +0.40, against +0.445 for the score; clean +0.64.
  - **The scorer's alignment, 2:** unshifted, r139 is as good or better.
    - 2af2b80ea6 −3.51: unshifted 79.8 to 82.6.
    - 82928b2e05 −3.25: the phase-correlation shift jumped from 3.9px to its 5px limit on a change of 0.09pt or less.
  - **A baseline snapped to the unit next to Word's, 3.** The layout's own baseline was more than half a unit from
    Word's, and at 144 dpi the snapped line falls a pixel row off where r138's error happened not to. The other lines
    of each page snap onto Word's.
    - ddfaf8c480 −8.31: one line of four. The layout's 144.771 rounds down; Word's exact 144.84, 603.5 units, rounds
      up.
    - 838af02d11 −9.46: one of five, 0.134pt off in content space.
    - 3ad98f3623 −3.14: a pitch of 15.87pt against Word's 15.84.
    
    These are the layout's errors, which the grid makes visible. Whether Word for Mac rounds a line's pitch to the
    grid is unmeasured; ddfaf8c480's alternating 153 and 154 units say it rounds positions there, as built. That is a
    question for docx4j's line metrics, not this CR.
- **Reading:** a pass. The sizes form (§7, code 18e15d777), which has no caller, is removed before the merge on Jason's
  word.
