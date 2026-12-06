# CR-065: a column-balancing trial's table managers give the grid units back their layout state

- **Status:** MERGED to `2.12-docx4j.3` by fast-forward at fd9e74812 on 2026-12-01, with `fop/CR-066` and
  `fop/CR-067`, on Jason's word ("merge"), after docx4j-76's gate on drop r109 (b601 against b600, 0 movers, every
  event count equal; `fop/CR-067` §7). RELEASED in `2.12-docx4j.3` (Maven Central 2026-12-06, version commit 1ebcdfac1). Built on branch `CR-065-balancing-trial-grid-units`, cut from
  `2.12-docx4j.3` at ea87b033d (code 9be580055).
  - Ordered: by Jason here on 2026-12-01 ("build the fixes; you pick the order"), after docx4j-76's hand-off of
    docx4j CR-089 round 8 for a reading. Built first of the three: it loses a table without a message, and has done
    so since `2.11-docx4j.6`.
- **Serves:** Enterprise CR-001 §6.6 item 100, docx4j CR-089 round 8's class AY: `Docx4J.toPDF` lost corpus document
  `b3be5bff58…` with a `NullPointerException` in `InlineLayoutManager.addChildArea`.
- **Capability:** none. docx4j writes nothing new and needs no workaround.
- **Upstream:** none. The fault is the fork's own, from `fop/CR-026` phase B (1d6dd8be6).
- **Registry:** `fop/CR-065`, done.

## 1. The failure

On drop r108, through docx4j's own FOP path (RenderFo, docx4j-76's FO):

```
NullPointerException: Cannot invoke "org.apache.fop.area.Area.addChildArea(...)" because "parent" is null
  at InlineLayoutManager.addChildArea(InlineLayoutManager.java:568)
  at InlineContainerLayoutManager.getParentArea(InlineContainerLayoutManager.java:269)
  ... a table cell's addAreas, in an absolutely placed fo:block-container in an fo:inline-container
  at LineLayoutManager.makeInlineLineArea(LineLayoutManager.java:2437)
```

docx4j 17.3.7 with `2.12-docx4j.2` fails the same way (docx4j-76).

Measured here:
- **The stripped FO** (`docx4j:` attributes removed) fails the same way in the fork's Word mode alone and in its
  stock layout. Apache FOP 2.12 lays it out, 6 pages.
- **The failing box** is a 339.9pt inline text box holding a table, in a section of unequal columns
  (`fox:column-widths="346.3pt 376.15pt"`) that a `span="all"` block ends.
- **A synthetic FO of a dozen lines** fails the same way on r108 and on `.2`'s r103. It has two columns of 140pt and
  210pt, a few paragraphs, an inline text box holding a two-cell table in the first column, and then a `span="all"`
  block.
- **The silent case.** The same table straight in the flow, first in the first column, loses no PDF. On r108 and r103
  **the table is not drawn**: no cell text and no borders, and nothing is reported. Apache FOP 2.12 draws it, and
  docx4j-76 confirmed it. How many documents lose a table this way is unmeasured.

## 2. The cause

The fork's own, from `fop/CR-026` phase B (1d6dd8be6, 2026-10-08), in every release since `2.11-docx4j.6`. Traced with
print statements in an overlay on r108, not in the tree.

1. **The trials.** Before a `span="all"` block, `UnequalColumnBalancer` balances the columns of unequal width by trial.
   Each trial lays the list out again on a flow layout manager made for the purpose and thrown away after it. Its
   javadoc says the page breaker's own managers "are left as they were".
2. **The grid units.** One part of a table's layout state is not on its managers. It is on the FO tree: each cell's
   layout manager and its Knuth elements are kept on the cell's `PrimaryGridUnit`. `RowGroupLayoutManager` makes them
   there (`createCellLM`, `setElements`), and `RowPainter.addAreasForCell` draws the cell from them (`getCellLM`,
   `getElements`).
3. **The overwrite.** A trial's table managers set their own cell managers and elements on the same grid units. The
   page's own table, laid out before the trials, then drew its cells with the last trial's. Each cell's areas went to
   the trial's area tree, whose parents were never added to the page.
   - In the flow the table vanished.
   - In an inline container, the trial's inline manager had no area to add the cell's to: the
     `NullPointerException`.
4. **Where it reaches.** A table in the second column is laid out again by the page's own managers after the trials,
   at the column boundary's restart, so it was drawn. Without a `span="all"` block nothing is balanced and no trial
   runs.

## 3. The fix

**The trials run as a layout trial of the grid units'** (`PrimaryGridUnit.beginLayoutTrial` and `endLayoutTrial`,
called by `UnequalColumnBalancer.findCap` around its trials):
- **The record.** While a trial runs on the thread, each grid unit notes the layout state it held before, the first
  time a trial's managers change it. That state is the cell manager, the elements, the content length, the keeps and
  the breaks, which `createCellLM`, `setElements` and the keep and break setters change.
- **The restore.** When the trials end, each such grid unit gets that state back, so the page's managers draw the
  cells from their own.
- A trial already running goes on: only the outermost call ends it.

The class javadoc of `UnequalColumnBalancer` now says what lies on the FO tree.

## 4. Tests

`BalancingTrialGridUnitsTestCase`, both modes. Each case has two columns of 140pt and 210pt, then a `span="all"`
block, and expects one page, both cells drawn with their borders, and the block across the columns:
- **a table first in the first column.** Without the fix: no cells drawn.
- **a table in an inline text box in the first column.** Without the fix: the `NullPointerException`.
- **a table in the second column.** It passes with and without the fix, a guard for the case the trials leave alone.

## 5. Measurements

- **Before the tests, as an overlay on r108** (a fork of this session; the overlay's form differed, the rule the same):
  the synthetic FOs draw both cells with their 8 border paths. A table in the second column comes out as before. The
  document converts: RenderFo 6 pages, the stripped FO 7 pages in the stock layout and 7 in Word mode.
- **The drop:** `fop/CR-067` §7.

## 6. Not addressed

- **Other layout state on the FO tree.** The only other state a layout manager keeps on an FO node is
  `Float.layoutContinuation` (`fop/CR-034`). The trials refuse a list holding anchors (`hasAnchors`), so it is not
  reached. `RestartAtLM` sets `FObj.forceKeepTogether` on Apache's legacy restart path, a flag the page's own layout
  sets the same way; unmeasured under a trial.
- **Other trials.** `fop/CR-018`'s measured regions lay static content out before the page's own managers do, so
  their state is overwritten by the page's and needs nothing. No other trial is known.

## 7. Drop and gate

See `fop/CR-067` §7: one drop, r109, carries `fop/CR-065` to `fop/CR-067`. Gated PASS 2026-12-01 by docx4j-76 (b601 on
r109 against b600, 0 movers, every event count equal; the three documents complete under strict); merged at fd9e74812.

## 8. Tools

`~/fop-session-tools/2026-12-01-cr089-r8/fork/` (local; the FOs hold corpus text), README.txt there; `ay/` (its own
README.txt: the synthetic FOs, the trace overlay, the fix sketch, the reduction).
