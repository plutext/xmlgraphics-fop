# CR-088: The anchor listener told of a marked block's lines, and Word's decoration rules

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 790ba4daf on 2026-12-14, on Jason's word here ("merge CR-088 and CR-089"), after
  docx4j-76's gate x772/x773 on r143 (§5.1); `fop/CR-089` merged on it at cd4378083. Built on branch
  `CR-088-anchor-lines`, cut from `2.12-docx4j.4` at d52408130 (code a7e6be88f and eefb8d629), drop r143.
  - Ordered: by Jason here on 2026-12-14 ("Build all three"), on docx4j-76's request from docx4j CR-100 phase 7
    (change bars), the three parts as put to him: a block's lines reported, static content's anchors on every page,
    Word's double strike and double underline. Then ("Fold into CR-088", the same day), Word's single rules from the
    font on the device's dots (§3), which Jason had agreed in docx4j-76's session, the doubles built from them. Then,
    on Jason's "yes" in docx4j-76's session (relayed the same day), the change-lines of §2: a line reported for each
    tracked change on it, so docx4j's bars need no marker elements.
- **Serves:** docx4j CR-100 phase 7 (change bars and author inks; its §6 item 7, "Not built, and why"); Enterprise
  CR-001 §6.6 item 121 (FOP's own formula for underline and line-through), added and closed with the merge, agreed
  with docx4j-76. The anchors are new capabilities for CR-100, no §6.6 item.
- **Capabilities:** `anchor-lines`, the 50th (§2's lines and static content); `decoration-rules`, the 51st (the font's
  rules and the doubles).
- **Upstream:** none. The anchor listener is the fork's (`fop/CR-082`); a double rule isn't XSL.
- **Registry:** `fop/CR-088`, done.

## 1. Why

docx4j draws Word's change bars as page overlays from the anchor listener (`fop/CR-082`'s `anchor-positions` and
`page-overlays`). The listener told it of an id once, for its first area. So (docx4j CR-100 §6 item 7):
- a change that runs over a page break or into another column was barred beside its first and last lines only
  (bars-page-break's PB1, nine lines: on Word's pages five and four; docx4j's one and one), with a report entry
  `render.revisions.bar_partial`;
- a header's or footer's change was barred on the first page only, the static content's ids being reported once;
- moved text, which Word strikes through twice or underlines twice, was drawn single: FOP has no double decoration.

Word's bars (CR-100 §3.9, rounds gold-n11 on Windows and mac-run1 on the Mac): black, 0.72pt wide, at the page's
margin, each changed line's height with its paragraph's space before and after; over a page break to the last line on
the first page and from the first on the next; in a second column at the page's margin too.

FOP implements XSL 1.1's `fo:change-bar-begin` and `fo:change-bar-end` (`Block.getChangeBarList`,
`AbstractRenderer.drawChangeBars`). Its bars are offset from the column's edge, where Word's are at the page's margin
beside a second column too (bars-columns), so docx4j's overlays stand.

## 2. The change

**Lines of a block.** An `fo:block` with an id and `docx4j:anchor="lines"` (the attribute CR-082's markers use,
another value; `BlockLayoutManager` carries it to each of the block's areas, its page parts included) is reported to
the listener once for each of its own line areas, a nested block's apart, as `IFRenderer` draws it
(`reportLineAnchor`): kind `line` (`AnchorKeys.KIND_LINE`), the block's id, the page and page sequence, x (the line
area's start), the line's top and bottom with its half-leading and without, upright, and:
- `column`: the column in its span from 0, as the renderer steps through them; -1 outside the body's columns (a
  region, a footnote, a float);
- `region`: "body", "before", "after", "start", "end" or "overlay";
- `line-index`: from 0, in the order the lines are drawn across pages and columns; in static content counted on each
  page;
- `block-top` and `block-bottom`: the block's part on that page, its border box with its space before and after as
  laid out there: a part that begins after a break has no space before, and one that ends at one no space after (asked
  by docx4j-76: Word's bar takes the paragraph's spaces, which a break truncates, and only the renderer knows which part
  kept what).

**Static content.** In a region other than the body, a marked block's lines are reported on every page the region is
painted on (its areas are made afresh for each), and so are the anchors of the inline areas on its lines (CR-082's
markers): `anchorID` keys them by id and page there. Other ids in static content keep the first page only, so a
header's comment marker outside a marked block gives no repeats.

**Change-lines** (added on Jason's "yes" in docx4j-76's session: docx4j's start and end markers, empty
`fo:wrapper`s and later bookmark ends, still moved an emergency break in a narrow cell where they sat between two runs:
gate x768/x769, 4 ndb documents and the probe cell-emergency-break-runs). docx4j writes `docx4j:change="n"` (a tracked
change's number, the same on all its runs, no id, so its merging of like inlines stands) on each `fo:inline` of a
change, and on an `fo:block` for an empty changed paragraph. `InlineLayoutManager` carries it to the area it makes for
the inline on each line, `BlockLayoutManager` to each of a block's areas. `IFRenderer` (`reportChangeLines`) tells the
listener of each line whose inline areas, nested ones included, or whose block carry one, once for each distinct change
on it: kind `change-line` (`AnchorKeys.KIND_CHANGE_LINE`), `change`, the line's x and extents, its column and region,
the holding block's part on that page (`block-top`, `block-bottom`, kept for every stacked block while the listener is
set) and the block's id where it has one. In static content each page's lines are their own, so the calls come on
every page. A marked block with no line on a page part is told of its place (`reportEmptyChangeBlock`). The calls come
from whatever render the listener is set on; docx4j still needs the places before it writes its overlays (§6).

**A paragraph mark's change** (docx4j-76's proposal, accepted): Word bars the last line of a paragraph whose mark is
inserted, deleted or moved, though nothing on that line changed (CR-100 §3.9: marks M5 and M6, bars B9), and the mark
draws nothing to carry `docx4j:change`. So `docx4j:change-mark="n"` on the paragraph's `fo:block`: its line manager
marks the block's last line (the last line of its last paragraph, where it is the block's last child;
`LineLayoutManager.markChangeMark`), and that line is told of once more as a change-line of n. A first try marked the
block's last part from `BlockLayoutManager.addAreas`'s `isLast`, which passed in FOP's layout but not in Word mode,
where the leading after the last line is moved behind the break (fop/CR-031).

**Double rules.** An inline with `docx4j:text-decoration-style="double"` (the innermost inline carrying it decides;
`TextLayoutManager` marks its text areas through `WordLineLayoutManager.markDecorationStyle`, whatever the layout mode)
has its underline and line-through drawn double by `IFRenderer.renderTextDecoration`, in Word's shape relative to its
single rule (docx4j-76's readings, `word-rules-measured.txt`, 12pt Liberation Serif):
- **Strike:** two rules of the single's thickness either side of its band. Windows -2.88 to -2.40 and -1.92 to -1.44
  around its single's -2.40 to -1.92; the Mac -3.60 to -3.12 and -2.64 to -2.16 around -3.12 to -2.64. Exact on both.
- **Underline:** two rules of half the single's thickness, centred on it, 2.5 thicknesses apart top to top. The Mac
  0.72 to 0.96 and 1.92 to 2.16 around 1.20 to 1.68, exact; Windows 0.48 to 0.72 and 1.68 to 1.92 around 0.72 to 1.20,
  so 0.24 lower than centred: a pixel at its 300 dpi.
- The pair keeps to the single rule FOP draws (`AbstractPathOrientedRenderer`: a sixteenth of the descender either side
  of half the descender below the baseline; the strike at 0.45 of the cap height), so the doubles follow the singles.
  The overline is drawn as before.

## 3. Word's single rules from the font

Found here first: at 12pt Liberation Serif FOP's underline is centred 1.29 below the baseline and 0.32 thick, its
strike centred 3.53 above; Word for Windows' are 0.72 to 1.20 below and 2.40 to 1.92 above, 0.48 thick. Word takes them
from the font, on its device's dots (docx4j-76's readings, gold-n11; Jason agreed it in docx4j-76's session, then
"Fold into CR-088" here):
- an underline's **top** at the post table's underlinePosition below the baseline (Liberation Serif -123/2048: 0.721pt,
  drawn from 0.72), as thick as its underlineThickness (100/2048: 0.586pt, drawn 0.48);
- a line-through's **top** at OS/2's yStrikeoutPosition above the baseline (420/2048: 2.461pt, drawn from 2.40), as thick
  as its yStrikeoutSize (whether Word reads that or the underline's can't be told: both are about 100 in both faces);
- on the device's dots: the top to the nearest dot, the thickness to the nearest whole dot, at least one (24pt: 1.172pt,
  4.88 dots, drawn 1.20, top 1.44). Word for Mac the same in the face it draws (Times New Roman: 1.307 drawn from 1.20,
  3.105 from 3.12).

**Built:** `docx4j:decoration-rules="font"` on fo:root (`TextLayoutManager` marks an underlined or struck text area,
`WordLineLayoutManager.markDecorationStyle`) has `IFRenderer` draw the rules so. FOP's font loader keeps a rule's centre
(`OFFontLoader` takes half the thickness off the font's figure, as an AFM font's is), so the top is that plus half the
thickness. The device's dots are the page's paint grid (`docx4j:paint-grid`, `fop/CR-085`, which docx4j writes from its
deviceResolution setting); without one the figures are exact. Unmarked, FOP's own rules stand. The doubles are taken
from the single so placed (§2), on the grid each top a unit and each thickness whole units.

**Measured** on docx4j-76's marks probe with the attribute and a 0.24pt grid added by hand (Liberation Serif, plain FOP
in Word mode, overlay on r142): M0, M1, M11 underlined 0.72 to 1.20; M2, M10 struck -2.40 to -1.92; M3, M12 struck
twice -2.88 to -2.40 and -1.92 to -1.44: all Word for Windows' to the hundredth. M4, M13 underlined twice 0.24 to 0.48
and 1.44 to 1.68, a unit above Word's 0.48 and 1.68 (open, §6).

## 4. Tests

- `AnchorLinesTestCase` (FOP's layout, DejaVu LGC Serif 12pt on 14pt lines, a 200 by 160pt page):
  - a marked block over four pages: one call a line, indexes in order, the first page's part from its space before
    (78, its first line at 88), that part ending at its last line, later parts from the region's top, the last part 6pt
    below its last line (its space after); a nested block's line not told as the marked block's;
  - two columns: each line's column and x (20 and 105), the index running on;
  - a header's marked block and its marker on every page, its line index 0 on each; an unmarked header block's marker
    on the first page only;
  - unmarked, no line is told;
  - change-lines: a change over pages told on each line, as the block's own lines; two changes on a line, a call each;
    an unchanged line none; an empty marked block its place; a changed run in the header on every page; a paragraph
    mark's change once, on the block's last line.
- `DoubleDecorationTestCase` (the intermediate format's rules): a double strike either side of the single's band, a
  double underline of half rules centred on the single; both at once; another value, and the innermost inline's
  "single", draw the single rule.
- `DecorationRulesTestCase` (DejaVu LGC Serif 12pt): the font's underline (0.756 below, 0.528 thick) and strike (3.108
  above, 0.600 thick) exact without a grid; on a 0.24pt grid 0.72 and 0.48, 3.12; the doubles from the snapped single;
  without the attribute FOP's rule.
- Without the change, 7 of `AnchorLinesTestCase`'s 8, 3 of `DoubleDecorationTestCase`'s 5 and all of
  `DecorationRulesTestCase`'s 5 fail. `Docx4jHooksTestCase`: 51 capabilities.

## 5. Measured

- docx4j-76's FOs with the marking (`~/claude-scratch-archive/docx4j/cr088-fo-for-fork/docx4j-with-lines/`, docx4j
  0c5228f50) laid out on an overlay of r142 in Word mode, Liberation Serif, the listener set (plain FOP, not docx4j's
  renderer):
  - **bars-page-break:** PB1's nine lines told, five on the first page (block part 637.42 to 716.76; Word's bar 637.44
    to 716.64) and four on the next (72.00 to 135.48; Word 72.00 to 135.36); PB2 151.35 to 183.08 (Word 151.44 to
    183.12). The 0.12 at a foot is docx4j's line pitch, 15.869 to Word's 15.84.
  - **bars-columns:** C2 and C3 in column 1 (x 324), C1 in column 0; C3's changed second line 135.05 to 150.92 (Word
    135.12 to 150.96).
  - **bars-parts:** the header's line in region before with its paragraph's 10pt after (35.40 to 61.27; Word 35.28 to
    61.20), the footer's (730.73 to 756.60; Word 730.80 to 756.72), the footnote's in the body, column -1.
  - **marks:** M3 and M12 struck twice, M4 and M13 underlined twice, as §2; with the font's rules on a 0.24pt grid,
    Word's (§3).
- docx4j-76's FOs with `docx4j:change` and `docx4j:change-mark` and no markers
  (`~/claude-scratch-archive/docx4j/cr088-change-fo-for-fork/fo-with-change/`, docx4j 3a3990c4c), on an overlay of r142:
  - **bars-page-break:** change 0 on its nine lines over both pages, its mark (1) on PB1's last line; change 2's two
    lines, its mark (3) on the last: Word's bars as above.
  - **marks:** the change-lines' extents, joined, 97.87 to 193.08, 208.95 to 224.82, 240.69 to 256.56, 288.30 to
    335.90, 351.77 to 367.64: Word's five bars within 0.12; the marks 5, 6, 12, 14, 16, 18 each on their paragraph's
    last line.
  - **cell-emergency-break-runs:** with `docx4j:change` in place of the markers it lays out line for line as with bars
    off ("L" alone at 414.96, "i" at 428.19), where the markers had kept "L" and "i" together (docx4j-76's gate
    x768/x769).
- CI's command: 4490 tests, 0 failures (5 skipped), checkstyle 0, spotbugs 0 (10:59 to 11:01, the portfolio's slot;
  the first build, a7e6be88f, 4481/0).
- Drop r143: `~/fop-renderers/r143-CR-088-eefb8d629/`, core sha256 55e82a02...; events and util are r142's. r7910 has
  it at `~/cp/r143/`.
- The corpus (fs9, 556 documents) on r7910, r143 against r142 (`cmpfs9.py`): 540 the same; the other 16 differ only in
  digits, every line in its place with its text equal once digit runs are masked (`datecheck.py`): date fields, r143
  run on the next UTC day. No corpus FO carries the new attributes.

### 5.1 The gate

docx4j-76 on r7910, 2026-12-14: **x772/x773**, docx4j's side (`docx4j:change` and `docx4j:change-mark` in place of the
marker elements, decoration rules on; merged in docx4j at d984f6309) with its footer shapes, on r143.

- Every change the marker elements had caused reverses: cell-emergency-break-runs 0.958 to 1.0, ndb 25897f5751 0.937
  to 1.0, aeb0ace263 up, e1047ee31c and 1aff6b41d6 back to their values before phase 7.
- The corpora and the commented sets unchanged. One real2 document down (9838), which docx4j-76 reads as docx4j's own
  and is checking.
- Before the gate, on r143 locally (docx4j-76): all 17 probes and the 73 ndb re-saves phase 7 had moved lay out
  identically to bars off; the bars within 0.05pt (x) and 0.36pt (y) of Word's.

Nothing against r143 from docx4j's side. **The merge is Jason's.**

## 6. Limits and open

- Without `decoration-rules`, the doubles keep to FOP's single rules, not Word's.
- The double underline is centred on the single, the Mac's; Windows' is a unit lower (0.48 and 1.68 at 12pt Liberation
  Serif, where this draws 0.24 and 1.44). docx4j-76 found no rule that fits both faces; open.
- The doubles were read at 12pt only; docx4j-76 offers a probe at another size.
- The listener is called from the render it is set on; docx4j draws its bars as overlays from the places, so it still
  lays out once to learn them unless it reuses another layout's (docx4j-76 hopes to drop the extra measuring layout of a
  tracked document with no comments; that's docx4j's).
- Not built: per-inline `docx4j:underline-position`, `-thickness`, `strikeout-position` for a substitute whose figures
  differ from the document font's; docx4j has no table of Word's faces to write them from yet.
- A marked block's line in a table cell, a float or a block-container is told with column -1 where it isn't in the
  body's flow; its x is the line area's start, not the cell's.
