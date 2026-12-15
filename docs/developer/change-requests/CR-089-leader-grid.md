# CR-089: A leader's characters on the device's dots, or on none

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` at cd4378083 on 2026-12-14 (a merge commit, on `fop/CR-088`'s fast-forward), on Jason's word here
  ("merge CR-088 and CR-089"), after docx4j-76's gate x774/x775 on r144 (§5.1). Built on branch `CR-089-leader-grid`,
  cut from `2.12-docx4j.4` at d52408130 (code 0c4b4d9df), drop r144.
  - Ordered: by Jason here on 2026-12-14, "Build it after CR-088 (Recommended)", then "Start CR-089 now
    (Recommended)".
- **Serves:** docx4j CR-100 (the 1000-document Mac and Windows benches); docx4j-76's round dpiaudit (da01, da02).
- **Capability:** `leader-grid`, the 52nd (after `fop/CR-088`'s two). No Enterprise CR-001 §6.6 item: a new
  capability for docx4j CR-100's benches.
- **Upstream:** none. A word processor's device grid, in the fork's Word mode.
- **Registry:** `fop/CR-089`, done.

## 1. The case

Word lays out a dot leader on a grid. The fork's model of that grid comes from `fop/CR-031` (docx4j's 17.2.0): each
character steps by its advance at the stated size rounded to 1/300 inch, and the run opens on a whole multiple of that
step from the page's left edge (`WordLeaders.roundToGrid`, `gridPhase`). docx4j-76's round dpiaudit printed the same
documents through Word 365 for Windows to two devices, FX DocuPrint C2255 (300 dpi) and Microsoft Print to PDF (600
dpi), and through Word for Mac. On those PDFs the 1/300 inch model is right only for the 300 dpi device, and only where
the stated size is already on its dots.

## 2. The measurements

**da02** (dot leaders after "Entry 1", "Entry 2", in Aptos 10 to 12 and Times New Roman 11 and 12, to a right tab):

| face, size | 300 dpi: drawn size, step | 600 dpi: drawn size, step | the 1/300 inch model's step |
|---|---|---|---|
| Aptos 10 | 10.08, 2.88 | 9.96, 2.88 | 2.88 |
| Aptos 11 | 11.04, 3.12 | 11.04, 3.12 | 3.12 |
| Aptos 12 | 12.00, 3.36 | 12.00, 3.48 | 3.36 |
| Times New Roman 11 | 11.04, 2.88 | 11.04, 2.76 | 2.64 |
| Times New Roman 12 | 12.00, 3.12 | 12.00, 3.00 | 3.12 |

- The device draws text at a size on its dots, rounded half up (11 → 11.04 on both, 10 → 10.08 at 300 and 9.96 at 600;
  CR-085's paint grid has the same).
- A leader character steps by its advance at that size, rounded half up to whole dots. Times New Roman 11's full stop
  at 11.04 is 2.76, 11.5 dots at 300 dpi, so 12 dots, 2.88; at 600 dpi it is 23 dots, 2.76. The 1/300 inch model takes
  the advance at 11, 2.75, 11.46 units, 11, 2.64: wrong on both devices.
- Each device opens the run on a whole multiple of its step from the page's left edge.
- **Word for Mac** has no grid: the step is the advance at the stated size, and the run opens on the next whole
  multiple of that step from the page's left edge (Times New Roman 12 from 218.34 at 73 steps of 3.00, 219.00; Aptos
  10 from 141.55 at 50 steps of 2.8567).

**da01** (paragraph and cell bottom borders): a double border's two rules and its gap are whole dots each. w:sz 12 is
drawn as two rules of 1.44 with a gap of 1.44 on both devices; w:sz 4 as 0.48, 0.48, 0.48. CR-085's paint grid
truncated the border's whole width to the grid, which for w:sz 12 at 600 dpi (4.5pt, 37 dots of 0.12) gave three parts
of 1.48.

## 3. The design

- **`docx4j:leader-grid` on `fo:root`** (`WordLayoutElementMapping.LEADER_GRID`):
  - a length (`0.24pt`, `0.24`, `0.12pt`): the device's dot. A leader character's size is taken onto the dots
    (rounded half up), its advance scaled to it, and the step is that advance rounded half up to whole dots. The run
    opens on a whole multiple of the step, counted in dots from the page's left edge (`gridPhase` with the unit).
  - `none`: Word for Mac's. The step is the advance at the stated size, unrounded, and the run opens at
    ceil(from / step) × step from the page's left edge (`WordLeaders.phase`).
  - absent, or unreadable (`0pt`, a word): the 1/300 inch model, as before. No FO today carries the attribute, so
    nothing moves until docx4j writes it.
- `WordLeaders.forRoot` reads it once per line manager (`WordLineLayoutManager`) and per list item's label leader
  (`WordListItemLayoutManager`). All three of Word mode's leader paths take it: a tab's leader (`setLeaderPattern`, the
  phase in `WordLineLayoutManager`), a table-of-contents entry's stretching leader and a label's leader
  (`gridPlacedLeader`).
- **The double border** (`IFRenderer.gridWidth`): under `docx4j:paint-grid` a double border's width is three times
  its third truncated to whole units, used both for the border's width and for where its far edge is placed. Other
  styles keep CR-085's rule. This needs no attribute of its own: the paint grid is the device's.
- Capability `leader-grid` (`Docx4jFop.LEADER_GRID`): docx4j writes the attribute only when it is present.

## 4. As built

Code on `CR-089-leader-grid`. Tests:

- `LeaderGridTestCase` (Word mode, Courier): the step without the attribute, at 300 dpi, at 600 dpi, with none, and
  with an unreadable value; a tab's run's blank and a table-of-contents leader's, on the grid and with none. Five of
  its seven fail without the change; the two that pass are the unchanged default.
- `DoubleBorderGridTestCase`: a 4.5pt double bottom border at 0.12pt is 4.32 (4.44 before), at 0.24pt 4.32; 1.5pt is
  1.44 on both; a solid border at 0.12 keeps 4.44; off the grid nothing changes. The 600 dpi case fails without the
  change.
- `Docx4jHooksTestCase`: 50 capabilities.
- Overlay on r142's jars: `TabStopTestCase`, `PaintGridTestCase`, `JustifiedTabLineTestCase`,
  `ReplacedLeaderJustifiedTestCase`, `PageNumberCitationWidthTestCase`, `TabPastCellTestCase`, `WordSegmentsTestCase`
  and the two new classes, 80 of 80.

## 5. Measured

- **CI's command** on r7910 (its first run there; `~/fop-session-tools/ci-r7910/rci.sh`): 4483 tests, 0 failures,
  checkstyle 0, spotbugs 0. r7910's core jar differs from r142's only in the classes this change touches and the
  manifest: the machine builds the unchanged sources byte for byte as this one does.
- **Drop r144** (`~/fop-renderers/r144-CR-089-0c4b4d9df/`, the core jar from that build, sha256 3071242d...; events
  and util r142's). r7910 has it at `~/cp/r144/`.
- **The corpus** (fs9, 556 documents) on r7910, r144 against r142 (`cmpfs9.py`): 540 the same; the other 16 differ only
  in digits (`datecheck.py`): date fields, run on another UTC day. No corpus FO carries the attribute; the double
  border's rule acts only on the paint grid, which no corpus FO carries either.
- **da02 through docx4j** (`Fidelity render` on r144, then the FO with `docx4j:leader-grid` added by hand, laid out
  with RenderFo): the five steps with `0.24pt` are the 300 dpi device's (2.88, 3.12, 3.36, 2.88, 3.12), and with
  `0.12pt` the 600 dpi device's (2.88, 3.12, 3.48, 2.76, 3.00); without the attribute Times New Roman 11 steps 2.64.
  The run's start is on the grid measured from the line's unstretched width, and lands late by the stretch of the
  entry's spaces (§6): Times New Roman 12 at 600 dpi opens at 219.00 plus 4.88, where Word opens at 219.05.

### 5.1 The gate

docx4j-76 on r7910, 2026-12-14: **x774/x775**, docx4j 85d0576ea writing `docx4j:leader-grid`, on r144, against
x770/x771 on r142: no down in any set, events equal. The only movers are docx4j's own footer-shape fix (8f36ed144a
0.949 to 0.958, 3936a8fe56 0.946 to 0.954). The leader grid moves no score: it places dots, not lines. Locally,
docx4j's dot pitches on r144 equal Word's at 300 dpi, at 600 dpi and on the Mac; a run still opens 2.5 to 4.8pt late,
which is the stretched entry text `fop/CR-091` fixes.

Nothing against r144 from docx4j's side. **The merge is Jason's.**

## 6. Open

- A leader character's advance is scaled from the stated size to the size on the dots. Where docx4j's widths
  (`WordWidthsLazyFont`) are rounded at the stated size, the scaled advance can differ from Word's at the drawn size
  by a fraction of a millipoint, which can move a step by a dot where the advance sits on a half dot. Not seen in
  da02.
- The run's start on the dots is counted from the page's left edge, as the 1/300 inch model counts it. With CR-082's
  paint transform (the markup page) the dots are the page's, not the content's; unmeasured.
- **Older than this change, found measuring it: a table-of-contents entry's spaces stretch.** docx4j writes a right tab
  at the margin with a leader as a stretching leader on a line with `text-align-last="justify"`. FOP's justification
  gives the entry's spaces their share of the slack as well as the leader, where Word gives it all to the leader:
  on da02, "Entry 1 Times New Roman 12" ends at 223.44 where Word's ends at 218.58 (ours unstretched 218.56), five
  spaces 0.98pt wide each. `WordLineLayoutManager.gridTocLeaders` measures where the run begins from the areas'
  widths before that stretch, so every such run opens late by it, on any grid. Built as `fop/CR-091` on Jason's word
  ("let's fix the table-of-contents style line issue"), on its own branch.
- Word opens a run on the grid at or up to a dot before the text's end (Times New Roman 12 at 300 dpi: the text ends
  at 218.58, the first dot at 218.50, its cell at 218.40). `gridPhase` refuses a start before the text, and opens
  such a run at the text's end, up to a dot later than Word. Unchanged here; seen with `fop/CR-091`'s widths.
