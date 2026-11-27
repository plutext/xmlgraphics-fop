# CR-052: an obstacle's edge only where the content after it can be read again

- **Status:** MERGED to `2.12-docx4j.2` by fast-forward at 985a2e606 on 2026-11-27, on Jason's word through docx4j-76
  ("tell the fork to merge"), after docx4j-76's gate on drop r101 (b552, b553; §8). RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9). Built on branch
  `CR-052-edge-restart-resolves`, cut from `2.12-docx4j.2` at f82d1753e (code 295c20ee2). The merged head's unsigned
  release build has core, util and events jars equal to r101's, entry for entry.
  - Ordered: by Jason through docx4j-76 on 2026-11-27: "tell the fork to fix now for this release, FOP's LMiter as
    described in CR-089". `2.12-docx4j.2` waits for it.
- **Serves:** docx4j CR-089 §2, the class "FOP's layout: `NoSuchElementException`". `Docx4J.toPDF` lost two corpus
  documents whole, `1c8a341d…` and `2db5e3dc…`, found by docx4j CR-082 phase 6's toPDF run over 1,208 files
  (2026-11-25). Recorded as Enterprise CR-001 §6.6 item 80 (Enterprise 4dfd524, with the "Open:" tally).
- **Capability:** none. These are fixes to the fork's own obstacles (CR-024, CR-050) and Word mode (CR-031). A
  document that laid out before lays out the same.
- **Upstream:** none. The edges are the fork's obstacles. Apache FOP's list-item restart has the weakness fault 1
  meets (§2), but only Word mode's element lists reach it.
- **Registry:** `fop/CR-052`, done (docx4j-portfolio 72f4e6f).

## 1. The failure

Both documents fail the same way on `2.12-docx4j.1` (the jars on Central) and on the `2.12-docx4j.2` branch (drop
r100), with docx4j's jars of 2026-11-25. `java.util.NoSuchElementException` comes from `LMiter.next` in
`AbstractLayoutManager.setCurrentChildLM`, under `PageBreaker.handleFloatLayout`'s restart after an edge. The whole
render is lost.

`setCurrentChildLM(lm)` walks a manager's children until it meets `lm`. It runs off their end when the restart names a
manager that isn't one of them. Traced with prints compiled over r100 (tools below), the documents do this in two
different ways.

## 2. Fault 1: a list item's label done at a restart (`1c8a341d…`, Word mode only)

- **Where it fails:** a band's edge (one square, marked drawing) falls at the break after a list item's first step. In
  that step the label is one line, and the body goes on.
- **The label's list:** in Word mode it ends with the leading moved behind its line (`LineLayoutManager`'s Word seam):
  `[box, penalty ∞, LeadingGlue, empty box]`. None of the three trailing elements has a position of its own, so the
  label block wraps them as `NonLeafPosition(block, null)`.
- **The step:** it takes all four (`label:0-3`), so the step's label position is the block's own.
- **The restart:** `ListItemLayoutManager` treats the label as done only where the step took none of it
  (`labelLastIndex <= labelFirstIndex`, Apache's test). So it restarted the label at that position. The label's block,
  asked to restart at itself, looked for itself among its children.
- **FOP's own layout** lays the document out. A stock label ends with its line's leaf position, which the line manager
  reads past.

**The fix:** each step records whether it takes the label's last element, and the body's (`ListItemPosition.labelEnds`
and `bodyEnds`). At a restart after it, that part is done, as it is for the steps after.

## 3. Fault 2: a page's start between a table's rows (`2db5e3dc…`, both modes)

- **Where it fails:** a page-relative drawing's band covers the top of a page, and the page begins between two rows of
  a table. The page's start is then taken as the edge (`takePageTopEdge`).
- **The restart:** it is read again from the break there, a `TableHFPenaltyPosition`. A table is not read again from
  a row (CR-020), so `BlockStackingLayoutManager`'s restart was given no child to restart at.
- **Two paths take that edge:**
  - CR-050's, for a marked drawing whose band meets the page's first line. This is the path the document takes on
    r100.
  - CR-024 §11.2's, for any band covering the page's top. On `.1`, without the marker, the document fails this way.
- **Not guarded:** the other edges refuse a break inside a table (`insideNonRestartable`, `edgeRestartable`). These two
  did not.

**The fix:** `pageStartRestartable` applies those two tests to a page's start. Where it fails, the band is armed and
the page is read again from its start (CR-024 §10.1's branch). The edge is then the first break after which the content
can be read again, past the table.
- So the table's rows on that page keep their place under the band, as a table always has (CR-020's limit).
- The deferred obstacle's landing page (`takeDeferredObstacle`) takes the same test.

## 4. Found by reading, not reproduced

`takeDeferredObstacle` cleared `deferredBoxIndex` and then read the drawing's holder at it: element −1, an
`IndexOutOfBoundsException`, wherever an anchored band deferred to the next page is taken there (CR-050 §13).

24 probes of an anchored band crossing the foot, marked and not, both modes, all defer the band. Every one has its box
read again before that branch is reached, so none reaches it. The holder's index is now kept before the deferral is
cleared.

## 5. Tests

`EdgeRestartTestCase`, synthetic FOs (no corpus text), on a 544pt page, Courier 10pt:
- **`aPageThatBeginsBetweenTableRowsUnderABand`:** a 50-row table onto page 2, with a fixed drawing 20pt down that
  page. Marked and unmarked, both modes.
  - Two pages.
  - Every row, the holder and the next paragraph appear once.
  - The drawing is on page 2 at 20pt.
- **`aWordListItemAtAnEdgeAfterItsFirstStep`:** a one-line label beside a six-line body, the band's top at the body's
  second line. Top-and-bottom and square, marked and not, both modes.
  - The label and every word appear once.
  - Below a top-and-bottom band, the body's second line is at the band's foot, 130pt.
- **`aWordListItemAtAnEdgeWhereItsBodyEnds`:** a two-line label beside a one-line body. The label's second line is at
  the band's foot.

All three fail on r100 (`NoSuchElementException`) and pass with the fix. Each of the four guards reverted alone fails
its test:
- the label's done test, and the body's;
- the marked page-top edge;
- the unmarked page-top edge;
- `insideNonRestartable` in `pageStartRestartable`.

**The two documents through `Docx4J.toPDF` on r100 with the fix:**
- 1c8a… lays out in 21 pages and 2db5… in 58.
- Against the same documents with Word mode off, their words differ only in single words and page numbers, from line
  breaking. No paragraph is lost or doubled.

## 6. Seen, not fixed

In the test harness, Word mode's lines read again after an edge with `docx4j:line-rule="auto"` are about 1.53 times
their height. A 12pt line steps 18.3pt, plain paragraphs and list items alike, on r100 as with the fix. The harness
sets no font-metrics provider (`setWordLayoutFontMetrics`), which docx4j always sets. docx4j-cc's probes of lines after
edges were at Word's places. So it is taken as the harness's, unread. The tests don't assert the pitch after an edge.

## 7. Tools

`~/fop-session-tools/2026-11-27-lmiter/`:
- `ToPdf.java` and `run.sh`: `Docx4J.toPDF`'s FO route with the FO dumped, on docx4j's jars of 2026-11-25 in `jars/`.
- `Probe.java` and `probe.sh`: an FO to the area tree, Word mode or not.
- `atlines.py`: an area tree's lines.
- `trace-src/`: the scratch prints.
- `out/`: the documents' renders. These are corpus, local only.

## 8. Gate

**Drop r101:** `~/fop-renderers/r101-CR-052-295c20ee2/`, core sha256 8fdf1907...0caf2. Util's and events' entries are
r100's.

**Here, before the hand-off:**
- r101 against r100 on the 556 corpus documents (b485's FOs, through RenderFo): every PDF the same but for dates and
  IDs;
- the two documents converted.

**PASS 2026-11-27, docx4j-76** (Enterprise register `attempts.md`, 7d403fb):
- **control b552:** docx4j c5466c198 (on xalan-interpretive 11.0.1) on r100, against b551. 0 movers, every event count
  equal, the 325 probe rows the same.
- **candidate b553:** the same docx4j on r101 against b552. 0 movers, every event count equal, the probes the same; the
  scoreboard has the same 41 hooks.
- **the two documents through `Docx4J.toPDF`**, in docx4j-76's own JVM: both fail on r100 (`NoSuchElementException` at
  `LMiter.next`), and both convert on r101, 1c8a341d in 21 pages and 2db5e3dc in 58.
