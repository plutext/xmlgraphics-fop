# CR-099: the flow read again after an edge only as far as the page breaker reads it (CR-096 phase 0c)

- **Status:** MERGED to `2.12-docx4j.5` at becbdd9e5 on 2026-12-15 (a merge commit), on Jason's word here ("do the
  merges"), after docx4j-76's gate x822/x823 on r156 (§12.1, §12.2). Unreleased. Written 2026-12-15 by the fork
  session on Jason's word ("fix Fault 2 and in parallel Write 0c's design"). Decided the same day (§7.1): decisions 1
  to 6 as recommended, 7 not pursued (Jason: "CR-099 decisions 1 to 6 as recommended. 7: don't bother."). Reviewed
  (§11) and built (§12) the same day on branch `CR-099-reread-on-demand`, under Jason's standing order; drop r156.
- **Serves:** `fop/CR-096` phase 0c, its §6.1 bound (i). The cost is in `fop/CR-093` §10 and CR-096 §13: with a body
  obstacle on every page, the time grows with the pages squared. Built, it unblocks CR-093 (whose "simpler route",
  CR-093 §9, takes a restart on every page) and lifts the cap on body obstacles that CR-096 §5 puts on phase 1.
- **Capability:** none. A performance change has to change no break and no area, so docx4j has nothing to gate. If a
  switch is kept for the gate's A/B, it is a system property, not a capability (§7, decision 4).
- **Upstream:** Apache's own restart after a change of column or page width (`AbstractBreaker` 459-487) reads to the
  flow's end the same way, so the design would serve it too. Inference, not measured: a document whose page widths
  change at every page would pay the square on Apache FOP. Not offered for now (§7, decision 7).
- **Registry:** `fop/CR-099`, done.

Code is cited at 800d45d6e on `2.12-docx4j.5`, whose code is the `.4` version commit 2935a3b75's. Paths are under
`fop-core/src/main/java/org/apache/fop/`.

## 1. The cost

From CR-096 §13 (plain XSL through FOP's own layout on r152, one page-anchored `fox:wrap` square a page; docx4j's
documents through docx4j alike):
- narrow (lines beside the shape): 1.10, 3.91, 8.86 and 35.88s at 100, 200, 300 and 600 pages, against 0.11 to 0.76s
  plain. Wide (no room beside it): 0.57 to 15.96s.
- The re-read after each edge is 83 to 95% of the samples, and 95% of FOP's layout under docx4j. narrow-300 takes 601
  page-breaking passes and collects 7,946,402 elements, where the plain run collects 25,802.
- The obstacle registry's scans are 1.4 to 5.8%, and most of that is `deferUnreadAnchoredBands`' walk to the list's
  end, which is the re-read's reach again.

## 2. The mechanism today

### 2.1 A pass

`AbstractBreaker.doLayout` (395-503) loops while the flow has content: it reads a list (`getNextBlockList`), and for
each list makes a `PageBreakingAlgorithm` and walks it (`findBreakingPoints`, 436). Then:
- `balanceUnequalColumns` (440; CR-026 phase B; `PageBreaker` 411-436, never in a pass with a float or obstacle edge);
- the page-position checks (`shouldRedoLayoutWithoutPagePositionOnly`, 453 and 576-596; `lastPageHasIPDChange`, 449),
  both of which read `hasMoreContent()`;
- then one of three: `handleFloatLayout` where the walk took a float's or an obstacle's edge (456); Apache's restart
  for a change of width on the next page (458-487); or `doPhase3`, which adds every area of the list (493).

**The walk ends at the edge.** In `BreakingAlgorithm.findBreakingPoints` the main loop (570) returns through
`handleFloat` once no node is active while a float is being handled (584-586). While a float is handled, every node is
deactivated at its first feasible break (1048-1053). So the walk stops about a page past the list's start.
`PageBreakingAlgorithm.handleFloat` (3505-3509) takes the breaks up to the edge node.

### 2.2 The restarts

Each calls `getNextBlockList` with a position, a layout manager, or elements to restart from:
- `PageBreaker.handleFloatLayout` (1682-1805):
  - CR-034's split edge: the anchor's block, from its start;
  - CR-050's list-start edge: the list read again from where it began (`lastListOrigin`);
  - the general edge: the position at the break, and the manager the next box's chain names (CR-024 §11.12, CR-067).
- Apache's restart for a change of width (`AbstractBreaker` 459-487): CR-026 phase A's columns of unequal width, or a
  page master of another width.

Each first adds the areas up to the edge (`addAreas`) and notes the committed position (`noteCommittedTo`, CR-017).

### 2.3 Reading a list

- `PageBreaker.getNextBlockList` (274-338) notes the list's origin (`recordListOrigin`, 371-400, for CR-026's trials)
  and restores the span.
- `AbstractBreaker.getNextBlockList` (815-900) calls `PageBreaker.getNextKnuthElements` (584-615), which calls the
  flow's. Then:
  - `containsFootnotes` (519-537) goes over the whole list, adding each cited note's elements to its box, and makes
    the separator;
  - the list becomes a `BlockSequence`, closed by `endBlockSequence`;
  - `ownPagesOfNewList` (466-500) scans the whole list for CR-017's parts (`PageOwnership.scan`, 285);
  - `lastListLastChild` is found by reading the list from its end (`PageBreaker` 327-335).
- `FlowLayoutManager.getNextKnuthElements` (96-163) clears the keeps pending (106, CR-032). At a restart it sets the
  current child from the restart manager or the position, and resets each following child before collecting it (143).
  `reset` is recursive (`AbstractLayoutManager` 497-509); the managers are kept, not made again, except a table's
  cells (`RowGroupLayoutManager` 106-107). The list ends at:
  - a forced break (`addChildElements`, 167-209, returns);
  - a span change;
  - the flow's end (`SpaceResolver.resolveElementList`, then `setFinished`, 160-161).
- In Word mode `WordFlowLayoutManager` (87-92) post-processes the whole list: `moveLeadingBehindBreaks` and
  `boundKeepChains`.

### 2.4 What a pass keeps, and what it throws away

It keeps the areas up to the edge. The rest of the list is thrown away, and the next pass reads the flow again from
the edge to its end. A list read beside a band is read narrowed throughout, since the width is the page-sequence's
state (`PageSequenceLayoutManager` 584-605), so the useful part of it ends at the band's foot.

### 2.5 How much of each list the walk reads (a sketch, measured)

A measurement-only overlay of `AbstractBreaker` records the highest index the walk reads from the list, through
`get`, while `findBreakingPoints` runs. Files: `~/fop-session-tools/2026-12-15-cr099-0c/`; the overlay source is
`src/`, the logs `out/` and `dx/out/run.log`. It is a sketch, not the design. It counts reads through `get` during
the walk only: reads through an iterator, and reads after the walk (§4.6), are not counted.

| run | passes | elements in the lists | read by the walk | most read in one pass | most read past the edge |
|---|---|---|---|---|---|
| narrow-100, FOP's own layout | 201 | 888,802 | 12,909 (1.5%) | 88 | 47 |
| wide-100, FOP's own layout | 101 | 418,302 | 8,447 (2.0%) | 88 | 47 |
| docx4j narrow-100 and wide-100, Word mode (fs9's harness) | 300 | 1,419,220 | 27,098 (1.9%) | 185 | 53 |

- **The reach is a height on the page, not a count of elements.** A pass reads from its list's start to its edge, which
  is at most the distance between two consecutive edges, and then about half a page past the edge, until no node is
  still active. So in FOP's layout the walk reads at most about a page, and in docx4j's wide documents, where a list
  after a band's foot runs to the next page's band, at most about two pages (185 elements at 88 a page, never more
  than 53, 0.6 of a page, past the edge; docx4j's narrow documents at most 98 at 96 a page).
- **Measured at three text densities** (Jason's question, 2026-12-15: "what if the font size was 6 points or even 3
  points?"), the 0b reproducer's narrow-100 (`gen2.py`, one shape a page, one-line paragraphs on lines of 16, 8 and 4pt),
  FOP's own layout on r152:

| text | elements a page | the walk read of those collected | most read in a pass | most read past the edge |
|---|---|---|---|---|
| 12pt on 16pt | 86 | 12,909 of 888,802 (1.5%) | 88, 1.02 pages | 47, 0.55 pages |
| 6pt on 8pt | 174 | 25,715 of 1,777,402 (1.4%) | 176, 1.01 pages | 93, 0.53 pages |
| 3pt on 4pt | 348 | 51,127 of 3,534,602 (1.4%) | 350, 1.01 pages | 185, 0.53 pages |

  - The walk's reach is a page whatever the density; in elements it grows with the density, as the plain run's cost
    does. So D's cost stays a fixed multiple of the plain run's at any density, and grows with the pages, not their
    square.
  - Today's cost grows with both: narrow-200 against plain-200 is 3.69 against 0.21s at 12pt, 7.44 against 0.47s at
    6pt, and 14.99 against 0.86s at 3pt (the median of two, `out/density-times.txt` in the 0b tools).
  - A denser page holds more lines beside a band (13 at 3pt against 4 at 12pt), but no more edges: edges come with the
    bands, not the lines.
- Each list holds the rest of the flow: up to 882 elements at 10 pages, 9,756 in docx4j's.
- At 10 pages narrow, the walk alternates between the band's foot (edge 7, highest read 46) and the next band's top
  (edge 79, highest read 81).

## 3. The designs

### 3.1 (A) A window: end the list a page or two on, then go on from the last decided break

This is the form CR-096 §6.1 gave (i).

**The breaks after the window's end can't be made identical by construction.**
- A restart at the window's end is a restart the full list doesn't have. A fresh walk begins with a new node, with
  fitness class 1 and totals 0 (`BreakingAlgorithm` 561), not with the node it restarts from.
- A page's demerits after it then differ wherever the fitness term applies (1387-1391), and a note carried across a
  restart has its own history (CR-061).
- Committing only the breaks on every active node's common ancestor keeps the committed breaks identical. It doesn't
  keep the walk that follows identical.

**(A') Read a window, walk it, and read in full and walk again where the walk reaches the window's end.** This keeps
the breaks, but the walk changes state outside the algorithm, so a second walk starts from different state:
- an obstacle is set started (`PageBreakingAlgorithm` 1000-1002);
- a band's row is moved (`moveAnchoredBands`, 773-800; `deferUnreadAnchoredBands`, 816-839; `placeUnreadBand`,
  849-880);
- the page's next event is noted (`pslm.setNextEventIsTop`).

It would need a snapshot and restore of all of it, and a restart replayed at the same position. That is possible, but
fragile, and every state the walk ever gains would have to join the snapshot.

### 3.2 (B) Reuse the tail of the list before

Rejected.
- **A beside-list's tail is never the full width's.** A list read beside a band is narrowed throughout (§2.4). The
  full-width tail from two reads back is stale too: the beside-list's read reset and collected the same managers at
  the narrow width (`FlowLayoutManager` 143), so the old elements' managers hold the narrow read's state.
- **Elements carry what earlier passes did to them.** `containsFootnotes` adds a note's elements to its box each time
  it reads the box (`PageBreaker` 528-532), so a spliced tail would carry them twice.
- **Knowing where the lists agree again** needs an element-by-element comparison.

Once the reads are bounded by D, there's nothing left for B to save.

### 3.3 (C) Others

- **C1, CR-093 §9's page-start edges.** One restart a page is still the square; CR-093 §9 says so. It is a user of
  the bound, not a bound.
- **C2, an edge that doesn't end the pass:** a width per line, read from the band during one walk. In the body the
  line manager breaks lines before the page breaker knows the band (CR-096 §4.1: a line never asks for its width), so
  this is CR-024's architecture replaced (CR-024 §10). Out of scope.

### 3.4 (D) The list read on demand: recommended

After an edge, the list isn't read to the flow's end. It is a list the walk pulls from: the next flow child is
collected when the walk first reads past what is collected.
- The walk sees the same elements in the same order. No list is cut and nothing is walked twice, so the breaks are
  the full list's by construction.
- That holds provided the elements made on demand are the ones an eager read makes. That proviso is the design's
  risk (§4.7, §8).
- A pass then collects the walk's reach plus a flow child: about a page or two (§2.5), not the rest of the flow.

## 4. The design (D)

### 4.1 Scope

- **Re-reads only:** a `getNextBlockList` with a position, a restart manager or first elements. That covers every
  edge, CR-034's split edge, CR-050's list start, and Apache's restart for a change of width.
  - The first read of a list stays eager. So the obstacle registry is complete as today, and `hasPending`,
    `firstHeldBy` and the first page's scan see what they see today.
  - That read is once a list, so linear in the flow.
  - The page-sequence's obstacle flag is set when the FO tree is built (`fo/flow/BlockContainer` 136), not by
    collection.
- **Not in a page-sequence with a `page-position="last"` or `"only"` master.** The redo checks read `hasMoreContent()`
  (`AbstractBreaker` 576-596; `PageBreaker` 1075-1081, 1087-1101), and an open list leaves the flow unfinished.
  docx4j writes `page-position="first"` only (its `LayoutMasterSetBuilder` 780, docx4j 3d13f85f0).
- **Not while an element-list observer is active.** The observer reads the list before the walk (`AbstractBreaker`
  386, 426). The layout tests' element-list checks then see today's lists.
- **Columns alike.** Balancing runs only in a pass with no edge (`PageBreaker` 420), whose walk reads its list to the
  end, completing it. A later column under a balancing cap reads its list through the same pulls.

### 4.2 Collection as a cursor

`FlowLayoutManager.getNextKnuthElements`' loop over its children (140-158) becomes resumable. It keeps:
- the elements so far;
- the layout context, with its keeps pending;
- the restart's state (the stack of managers, whether to reset);
- CR-020's and CR-050's marks (`floatRestartLM`, `restartAtStartLM`).

A pull adds the next flow child, with the break between it and the child before (`addInBetweenBreak`). A list still
ends at a forced break, a span change or the flow's end, and is closed there as today.

### 4.3 Space resolution and Word mode's processing in chunks

- **Space resolution is local.** `SpaceResolver.resolveElementList` (627-) resolves each group of unresolved elements
  around a break. A chunk is resolved up to its last resolved element, and the trailing group waits for the next
  chunk.
- **A chunk ends only at a break that isn't an infinite keep.** `WordFlowLayoutManager.boundKeepChains` bounds each
  chain of infinite penalties by the chain's height, so a chain must never be cut. A chain of keeps longer than any
  window is simply read whole, as now.
- **`moveLeadingBehindBreaks` is local.**
- Whether `resolveElementList`'s `first` and `last` flags (631-632, 657-677) come out the same in chunks is for the
  review and the equality runs (§4.8).

### 4.4 The list

- **`BlockSequence` pulls in `get(i)`** when i is beyond what is collected.
- **`size()` never reports the end before the list has truly ended.** While the list is open, it pulls until at least
  one element lies beyond the highest index read. Every `for (i = ...; i < par.size(); ...)` loop then reads exactly
  what it reads today.
- **Iterators go through `get` and `size`.** Any other bulk access (`subList`, `toArray`, a search from the end)
  completes the list first. `KnuthSequence` is an `ArrayList`, whose iterators bypass `get`, so each access path has to
  be overridden.
- **Reads relative to the list's end, audited:**
  - `PageBreakingAlgorithm` 3412 and 3420 and `AbstractBreaker` 714 / `PageBreaker` 1870 compare a node's position,
    which the walk has read, with `size() - 1`. They are safe under the rule above.
  - `PageBreaker` 327-335 (`lastListLastChild`, read from the end) moves to the list's completion. Only the next fresh
    list reads it, and a fresh list follows a completed one: an edge's restart doesn't read it.

### 4.5 The steps over the whole list, made per chunk

- `containsFootnotes` runs per chunk; the separator is made once a list.
- CR-017's ownership scan (`PageOwnership.scan`, 285) becomes incremental. Or, in a first build, a page-sequence with
  page-master-by-content parts is read eagerly (§7, decision 3).
- `observeElementList` runs only under the observer, which keeps the read eager (§4.1).

### 4.6 The scans to the list's end after the walk

- **`deferUnreadAnchoredBands` must be bounded.** At each foot's edge (`PageBreaker` 1992) it walks from the edge to
  the list's end (`PageBreakingAlgorithm` 816-839). Unchanged, it would complete every list read beside a band.
- **The bound, by inference:** the scan's end can be the page's foot plus the walk's reach.
  - The scan acts only on obstacles already started.
  - An anchored obstacle is started on the page its holder lies on: by `armObstacleHeldBy` (961), or by the first
    page's scan (`armObstaclesOfPageAfter`, 922-950, which stops at the page's foot).
  - So its holder lies before that page's foot.
- **A check mode** runs the bounded and unbounded scans side by side and reports any difference, in the equality runs.
- **The other forward scans:** `PageBreakingAlgorithm` has 24 `i < par.size()` loops, and most stop at a box, a forced
  break or a height. The review should list each one's bound (§9).
- **`fop/CR-098` adds two** (written after this draft, read here): `nextLegalBreakCrossesPageFoot` scans from a legal
  break to the next legal break, which a chain of keeps can make long but which the walk would read anyway; and
  `PageBreaker.endBandAtPageFoot` calls `deferUnreadAnchoredBands` from a list's start, so the bound above must hold
  there too.

### 4.7 What the walk changes that a pull may read

A pull happens inside the walk. So collection sees state the walk has changed, where an eager read saw the state
before the walk began.

**Checked here:**
- **The intrusions and the band's segments:** set between passes (`handleFloatLayout`, `startObstacle`), not by the
  walk.
- **The current page:** moved on by `addAreas`, not by the walk.
- **`nextEventIsTop`:** read by the walk (`PageBreakingAlgorithm` 455), not by collection.
- **The page-sequence's obstacle flag:** set at FO-tree build.
- **The registry:** collection registers obstacles, and `register` deduplicates on the manager (`ObstacleRegistry`
  48-56), so a re-read adds nothing. The exception is a cell's managers, made again by `RowGroupLayoutManager`, which
  add an entry each time today (CR-096 §6.7). Under D they add one each time the table is read again, which is no
  more often.

**Not yet checked:**
- the footnote state that collection reads;
- the table layout managers' state;
- whether any collection path reads an obstacle's settled page or row (CR-050's `settledDrawing` is read where areas
  are added, by inference).

The equality runs (§4.8) are the test.

### 4.8 The equality runs

- **A switch:** a system property turns D off, and every run below is made both ways.
- **The comparisons:**
  - the layout tests, both modes, area trees compared;
  - fs9's 556 FOs on r7910, layout-identical by `cmpfs9.py`, documents with obstacles among them;
  - the 0b reproducer and docx4j-76's float and obstacle probes (floats0, floats1, regionobst, regionobst2), PDFs
    compared.
- **For debugging,** a pass digest: under a property, a hash of the list's elements up to the walk's highest read, and
  the breaks taken, logged per pass. Eager and lazy logs are compared, so a difference is found at its first pass.

### 4.9 The registry's index, with it

With D, a pass collects about a page or two. What still grows with the square is the registry's linear scans, run
for every box of every pass:
- `firstHeldBy` over every entry (`ObstacleRegistry` 105-115);
- `hasPending` over the entries started (88-95);
- `register`'s check at each collection (48-56).

So the index belongs with D:
- each obstacle listed under each of its manager's ancestors, in registration order;
- a count of the obstacles pending;
- the first unstarted entry found from the box's leaf, in that order.

`firstHeldBy`'s answer is the same by construction: the first unstarted obstacle in registration order whose manager
descends from the leaf. It is recommended as this CR's last commit, measured on its own (§7, decision 2).

## 5. Acceptance, tests and the gate

- **Acceptance** (CR-096 §6.1): CR-093 §10's 100, 200 and 300 pages grow linearly, within 1.5 times the plain run:
  docx4j-76's a1 documents, docx to PDF, the median of three. The plain-XSL reproducer of CR-096 §13 must do the
  same.
- **An estimate, not measured:** a pass collects about the walk's reach plus a flow child. For narrow-300 that is 601
  passes of about 200 elements, about 120,000 elements against 7.9 million. At CR-096 §13's 1.07 µs an element read
  again, that is about 0.13s over the plain run's 0.38s: 1.35 times. The sketch measured the reach (§2.5), not D.
- **0 movers by construction.** The gate:
  - the layout tests, both modes, with D on and off;
  - fs9 on r7910 against the drop before, layout-identical;
  - docx4j-76's control gate with no docx4j change, events equal;
  - the timing runs on r7910, wrapped in `timeout`.
- **Tests, in both modes where the mode applies:**
  - a band on every page, narrow and wide, with the area tree equal with D on and off, and the elements collected
    bounded (a counter, not the observer);
  - notes cited beside a band;
  - a chain of keeps longer than a page beside a band;
  - a table across a band;
  - a span change after an edge;
  - page-master-by-content parts;
  - Apache's restart for a change of width (columns of unequal width);
  - CR-050's list-start edge and CR-034's split edge;
  - a cell holding a `fox:wrap` container.

## 6. Recommendation and size

**D, for re-reads only, with the index, after a review.** Build it after `fop/CR-098` merges: both change the edge's
path in `PageBreaker` and `PageBreakingAlgorithm`.

**Size: 9 to 13 days:**
- the cursor in `FlowLayoutManager` (§4.2): 2;
- space resolution and Word mode's processing in chunks (§4.3): 1.5;
- the lazy list, and the whole-list steps per chunk (§4.4, §4.5): 1.5;
- bounding the scans after the walk, with the check mode (§4.6): 0.5;
- the scope guards (§4.1): 0.5;
- the equality runs and the digest (§4.8): 1;
- tests: 1;
- the index: 1;
- CI, a drop, fs9 and the timing runs: 1.5;
- the review's changes, and a second drop if the gate finds a difference: 1 to 3.

**What the size rests on:** the fork's restarts have needed more than one drop before (CR-024 §11.4 to §11.17,
CR-081's three, CR-083/084's three). The equality runs exist to find a difference before the gate does.

## 7. Decisions for Jason

1. **D (read on demand) over A (a window and a restart, as CR-096 §6.1 framed it).** A can't be gated at 0 movers by
   construction (§3.1).
2. **The index** in this CR as its last commit (recommended), or a CR of its own.
3. **The first build's scope:** re-reads only; not with page-position `last` or `only` masters; page-master-by-content
   sequences eager until the ownership scan is incremental (or include it, about a day more).
4. **The switch:** kept after the gate as a system property, for an A/B on a reported difference (recommended), or
   removed.
5. **The review:** a Fable agent that didn't write this, read-only, before the build, as CR-050, CR-081 and CR-093 had.
6. **The order:** after `fop/CR-098`. CR-096 phase 1 may go ahead under its cap meanwhile.
7. **Upstream:** whether to measure Apache FOP on a document whose page widths alternate, and draft a JIRA if it shows
   the square.

### 7.1 Decided, 2026-12-15

Jason: "CR-099 decisions 1 to 6 as recommended. 7: don't bother."
1. D, the list read on demand.
2. The index in this CR, as its last commit, measured on its own.
3. The first build's scope: re-reads only; not in a page-sequence with a `page-position="last"` or `"only"` master;
   page-master-by-content sequences read eagerly until the ownership scan is made incremental.
4. The switch kept after the gate, as a system property.
5. A read-only review by a Fable agent that didn't write this, before the build.
6. The build after `fop/CR-098` (merged to `2.12-docx4j.5` at 70a627df0 the same day). CR-096 phase 1 may go ahead
   under its cap meanwhile, on its own order.
7. Not pursued: no measurement of Apache FOP's restart for a change of width, no JIRA.

## 8. Risks

- **The pull inside the walk** (§4.7): the main risk. Collection that reads state the walk changed would make
  different elements, silently. The equality runs are the defence; the corpus shows only what it reaches.
- **The chunks' seams** (§4.3): a space or a keep resolved differently at a seam would move a line.
- **The whole-list steps** (§4.4, §4.5): a read relative to the list's end that the audit missed sees an open list's
  last element.
- **The scans after the walk** (§4.6): a bound that is too tight changes a band's row.
- **Little to save** in a flow that is one child (a 300-page table, or a document in one wrapping block): no saving,
  no loss. docx4j's FOs are flat: narrow-300's flow has 14,100 child blocks among 45,901 nodes.
- **Memory:** lists are shorter. No risk found.

## 9. What the review should check

- §2's reading of the pass, the restarts and the list's end, against the code.
- That a pull can't see different state (§4.7), path by path:
  - what `BlockLayoutManager`, `LineLayoutManager`, `WordLineLayoutManager`, the table managers,
    `BlockContainerLayoutManager` and the footnote handling read during `getNextKnuthElements`;
  - which of those the walk writes.
- That chunked space resolution equals whole-list resolution (`SpaceResolver` 627-, its `first` and `last`), and that a
  chunk ending at a finite break leaves `boundKeepChains` and `moveLeadingBehindBreaks` unchanged.
- Every reader of the page list, during and after the walk: the 24 forward scans in `PageBreakingAlgorithm`, the reads
  relative to its end (§4.4), and the bulk reads (`ownership.scan`, `containsFootnotes`, `observeElementList`,
  `UnequalColumnBalancer`).
- The bound of §4.6, or a counter-example.
- That A really can't be made exact (§3.1), or a commit rule that makes it so.
- The scope guards (§4.1), and whether the first read can stay eager without losing the saving: it is read once a list.

## 10. Sources read for this draft

- `AbstractBreaker`, `PageBreaker`, `BreakingAlgorithm`, `PageBreakingAlgorithm`, `FlowLayoutManager`,
  `WordFlowLayoutManager`, `SpaceResolver`, `ObstacleRegistry`, `PageOwnership`, `PageSequenceLayoutManager` and
  `AbstractLayoutManager`, at 800d45d6e;
- `fo/pagination/PageSequence`, `fo/flow/BlockContainer`;
- docx4j's `LayoutMasterSetBuilder` (3d13f85f0);
- CR-096 §4.1, §5, §6.1, §6.7, §13 and §14; CR-093 §9 and §10; CR-024 §10;
- the 0b reproducer and recordings (`~/fop-session-tools/2026-12-15-cr096-0b/`).

## 11. The independent review, 2026-12-15

Decision 5's review, by a Fable 5.1 agent that didn't write this CR: read-only, the code at aae32303f, nothing run. Its
text is `CR-099-review-fable.md`, beside this file. **Its verdict: build with changes.** D holds, the same elements in
the same order, once four gaps are closed; none argues for A or B. Each High finding was checked against the code here
before it was taken.

**High, all four taken:**
- **H1, the footnote separator.** Confirmed: `createPageBreakingAlgorithm` hands the breaker's
  `footnoteSeparatorLength` to the algorithm when it is made (`AbstractBreaker` 516-521); `handleFootnoteSeparator`
  sets it only after `containsFootnotes` has read the list (`PageBreaker` 593-596). Change: when a pull first meets a
  box citing a note, the separator is made and set on the running algorithm before that box is exposed. A test: body
  obstacles on pages 1 to 4, the flow's first footnote on page 5, D on and off.
- **H2, the passes look ahead.** Confirmed: `moveLeadingBehindBreaks` drops a `LeadingGlue` with nothing after it as
  the flow's last line (`WordFlowLayoutManager` 493-497); `resolveElementList` resolves a trailing group with `last`
  (`SpaceResolver` 657-689); `boundKeepChains` judges a trailing chain without the break's width and lowers penalties
  in place (`bound`, 377-379). §4.3 is replaced by **the settled frontier, as built here:**
  - the pass's raw elements (as collected, before the three passes) are kept; each pull re-runs space resolution, the
    leading pass and the chain pass, in today's order, over all of them, after setting back any penalty the chain
    pass lowered last time;
  - the frontier is the last penalty that is finite before the chain pass and has a content box after it. Every
    group before it is resolved with what follows, every leading glue before it finds its target at or before it, and
    every chain before it is closed by it, so nothing up to it depends on where the raw elements end;
  - only the elements up to the frontier are exposed, and only appended: those exposed before are never replaced;
  - a note's elements are added to its box once, when the box is collected, not at each re-run;
  - at the list's end (the flow's end or a forced break) the list is completed in place, as `endBlockSequence` does
    it on a copy today, and the rest exposed.
  - A check mode (a system property, for the tests and the equality runs) re-runs the passes over the whole list read
    eagerly and compares every exposed element.
- **H3, §4.6's bound.** The counter-example (a holder pushed down a page by the lines narrowed beside a band) is
  reasoning, not run, but it stands: the bound inferred in §4.6 is withdrawn. Under D a scan to the list's end is
  correct, since a read past the frontier pulls, but it reads the rest of the flow. Change: `deferUnreadAnchoredBands`
  reads the collected elements, and an obstacle whose holder isn't among them is put off the page when its holder lies
  after the collected elements in the document (the holder's flow child against the last collected one). With the
  check mode the unbounded scan runs beside it. The two-paragraph shape becomes a test.
- **H4, the observer.** Confirmed: `LayoutEngineTestCase` adds an `ElementListCollector` to every test (140-141). Change:
  under an observer the list is read eagerly, as today, unless a system property forces D; the layout suite runs twice,
  the second time with D forced and the element-list checks left out.

**Medium, all seven taken:**
- **M1, the span signal:** page-sequences whose flow has a `span="all"` child are read eagerly in the first build.
- **M2, the list's end:** `nextSequenceStartsOn` and the end's break class come from the list's completion record,
  read by `doLayout` when the list completes.
- **M3, the list's surface:** the lazy list keeps its elements in a field of its own, the `ArrayList` storage empty,
  so a missed access path reads an empty list and fails at once. `get`, `getElement` (which asks `size()` first),
  `size`, the iterators, `indexOf`, `add(int, ...)` (CR-063's insertion at the head) and the rest are overridden;
  `size()` pulls until an element lies beyond the highest index read.
- **M4, a cell's container registered at every re-read:** page-sequences with a `fox:wrap` container in a table cell
  are read eagerly in the first build (docx4j writes none yet, item 114).
- **M5 and M6, the estimate and the size:** about 1.4 to 1.6 times the plain run, not 1.35, the collected-elements
  counter read on the first drop; 12 to 18 days, two drops likely, not 9 to 13.
- **M7, the scope:** page-sequences with columns of unequal width (`fox:column-widths`) are read eagerly; `RestartAtLM`
  and the side-float edges (CR-023, CR-033, CR-034) are among the readers and get tests.

**Low:** L1 (line numbers moved with CR-098; re-cited as built), L2 (§2.1's mechanism, the conclusion right), L6 (a
table beside a band is pulled whole) and L7 (the digest to hash the settled prefix and the registry's state) are
taken. L3, L4, L5 and L8 confirm §4.7, §4.4, §3.1 and the finish flags.

**The first build's scope, revised:** D for re-reads only, and not in a page-sequence with a `last` or `only` page
master, page-master-by-content parts, unequal columns, a `span="all"` flow child, or a `fox:wrap` container in a cell;
not under an element-list observer unless forced.

## 12. As built, 2026-12-15

Under Jason's standing order of 2026-12-15 ("let CR-099 run through its review and build, with phase 1 after it"), on
branch `CR-099-reread-on-demand` from `2.12-docx4j.5` at fa8670732, in the worktree `../fop-cr099-wt`.

**The commits:**
- dfac6e47c, design D (§4 as revised by §11):
  - `FlowLayoutManager.Collector`: the flow's children collected one at a time, the old loop's state kept (the keeps
    pending, the restart's stack and reset, CR-020's and CR-050's marks); the eager method steps it to the end.
    `resolveBeforeChains` and `boundChains` are the passes the eager list gets (`WordFlowLayoutManager` overrides
    both).
  - `OnDemandBlockSequence`: the list, its elements in a field of its own, the `ArrayList` storage empty, every read
    path overridden (§11, M3).
  - `PageBreaker.ReReadSource`: each pull collects at least four children and doubles what it holds; the passes re-run
    over everything collected, the penalties the chains lowered at the pull before set back first; the elements up to
    the settled frontier exposed, append only (§11, H2); a note's elements read once per box, the separator handed to
    the running algorithm on the first (H1); the list completed in place at its end, with its forced break's class
    (M2). A check mode (`-Dorg.apache.fop.layoutmgr.rereadOnDemand.check=true`) compares every exposed element at
    each pull.
  - `PageBreakingAlgorithm.deferUnreadAnchoredBands`: for a list read on demand, collected until every candidate's
    holder is, then scanned over what is collected (H3).
  - The scope of §11: re-reads only; eager with `last` or `only` masters, page-master-by-content parts, masters of
    several columns, a `span="all"` flow child, a `fox:wrap` container in a cell, and under an element-list observer
    unless `.underObserver=true` forces it, the list then observed whole after its walk (H4).
- dec6da7b7, the registry's index (decision 2): each obstacle under its manager and every ancestor, in registration
  order, with a count of those pending, which `Obstacle.setStarted` and `takeUpAgain` keep. The check mode runs the
  old scans beside it.
- cc685e702 and f73ed5d9a: the test puts aside observers a test before left registered for the JVM; spotbugs.
- e1a6992c9, a defect of `fop/CR-024` §13.10 the equality runs found (below).
- 4192d79ac: a pull collects in the page-sequence state its pass began with (the intrusions, the band's segments),
  §4.7's hazard made impossible rather than checked. No difference was seen without it.
- 62bb6ef5c: `WordSegmentsTestCase`'s gap reader (below).

**Measured** (the 0b reproducer, FOP's own layout, `TimeFo`, the median of three; r152 with the branch as an overlay):

| pages | narrow, eager | narrow, D | wide, eager | wide, D | plain |
|---|---|---|---|---|---|
| 100 | 1.10s | 0.17s | 0.57s | | 0.11s |
| 300 | 8.86s | 0.47s | 4.14s | 0.40s | 0.35 to 0.41s |
| 600 | 35.88s | 0.95s | 15.96s | 0.78s | 0.66s |

Linear in the pages: narrow-600 is 1.44 times the plain run, narrow-300 1.16 to 1.35 (the plain run varies by 15%
between runs). Without the index narrow-300 was 0.54s. The same at every size line for line, eager and on demand.

**The equality runs:**
- The 0b reproducer at 100 and 300 pages, narrow, wide and plain: every line the same.
- The 24 FOP-mode cuts of `fop/CR-094` and `fop/CR-098`, and docx4j-76's 21 regionobst2 FOs through docx4j's managers
  (RenderFo), the check mode on: the same.
- The layout suite with D forced under the observer and the check mode on (on r7910): 802 tests, 0 failures. D read
  on demand in 29 of the 31 layout tests with floats or obstacles; the other two have no edge or are
  page-master-by-content.
- `OnDemandRereadTestCase`: six shapes (a band on every page, narrow and wide; the flow's first note cited late; a
  pair of anchored pictures; forced breaks, keeps and a table; a fixed tab below a band), both modes, the area tree
  read on demand equal to the eager one, the children collected bounded.
- **fs9 on r154** (f73ed5d9a) against r153, the check mode on: 547 of 556 the same (5361 and 11875 dates), six renders
  of four documents not (2451 and 5075 in two corpora, 8985, 12851). D off on the same jar was r153's. The page
  breaker's lists and breaks were the same in every pass; the area trees differed in one thing only, a fixed tab's
  space leader drawn as a space character (`<text><word> </word></text>`) eagerly and as a space on demand, nothing
  moved on the page. **The cause is `fop/CR-024` §13.10's:** a breaking beside an obstacle measures a fixed tab and
  sets the stop's leader on its area (`WordLeaders.setLeaderPattern`, a space leader written as a space character), and
  a later breaking elsewhere put back the tab's length but not its area. An eager re-read beside a band breaks every
  later paragraph beside it, so pages below the band a fixed tab kept that pass's leader. e1a6992c9 keeps the area FOP
  built and puts it back with the length: eager and on demand then agree on all four, and against r153 those leaders
  lose the space character. `WordSegmentsTestCase.fixedLeadingTabKeepsItsLengthOutsideTheBand` had passed on it: its
  gap reader took any space for a segment's gap, and the leader is a space again (62bb6ef5c reads a gap as a space of
  no height).

**Found on the way, not this CR's:** paragraphs each holding an unmarked paragraph-anchored `fox:wrap` obstacle make
the layout throw ("Don't know how to restart at positionnull"), in `.2` to `.4`, three in a row from `.4`. Enterprise
CR-001 §6.6 item 126; docx4j's marked drawings don't reach it. `OnDemandRereadTestCase`'s pair shape keeps to one pair.

**Drop r155** (62bb6ef5c; `~/fop-renderers/r155-CR-099-62bb6ef5c/`, core sha256 fdfb2ffa...): CI's command 4526
tests, 0 failures, checkstyle 0, spotbugs 0 (r7910). fs9 on r7910 run twice on the one jar, D on with the check mode
and D off (`-Dorg.apache.fop.layoutmgr.rereadOnDemand=false`):
- against r153: the fixed tab's leaders, in the four documents and in 2823, 4253 and 4102 too, the dates;
- D on against D off: 2823 alone. A space leader was 5pt high eagerly, 1pt on demand: `WordLeaders.setLeaderPattern`
  built a tab's leader from the area the paragraph's last breaking left, so a stop an eager pass reached beside the
  band (a dot leader, 5pt high) left its height when a later breaking blanked it. 026bc8825 sets every breaking's
  leader from the area FOP built.

**Drop r156** (026bc8825; `~/fop-renderers/r156-CR-099-026bc8825/`, core sha256 27675c10...; events and util r153's;
r7910 `~/cp/r156/`): CI's command 4526 tests, 0 failures, checkstyle 0, spotbugs 0 (r7910). fs9 on r7910, D on with
the check mode and D off (04:14 to 04:27 UTC):
- **D on against D off: all 556 the same** but 11875's times.
- **Against r153:** 545 the same; 5361 and 11875 dates; nine renders of seven documents (2451 and 5075 in two corpora
  each, 2823, 4102, 4253, 8985, 12851) differ by tabs' leader areas alone, a space character where a space leader was
  written as one, or a space leader's height, nothing moved on the page: the two fixes above.
- The check mode found nothing in either run.

Handed to docx4j-76's control gate against x820/x821, with the timing runs of §5.

### 12.1 The gate, 2026-12-15: PASS

docx4j-76's gate x822/x823: fs112 (docx4j fbbb4be81) with r156's core, its sha256 checked, against x820/x821 (fs112
on Central `.4`, docx4j's baseline since its P2 fix).
- **Every scoreboard the same:** real, real2, real3, real-c2, the probes, ndb n and o, cn, balloons, docx4j CR-100's
  probes. The leaders' text-layer changes don't reach a scoreboard.
- **Events fewer in five documents, in no other:** 4083 (bcov 50 to 46, bcovi 72 to 60), 1616 (bcov 8 to 5, bcovi 4
  to 2), 8985 (line 6 to 0), 8371 (linebig 30 to 0, line 48 to 18), 2451 (linebig 10 to 0). docx4j-76 read them by
  the switch: on r156 the five give x822's counts on demand and x820's exactly with
  `-Dorg.apache.fop.layoutmgr.rereadOnDemand=false`, their line parity and median dy the same both ways. They were
  overflow warnings from breakings the eager re-read made and threw away, beside a band, of paragraphs that were laid
  out later at their own width: nothing they named reached a page. (r7910 `~/evcheck-r156/`.)
- **The acceptance of §5 (CR-096 §6.1), met:** CR-093 §10's a1 documents, docx to PDF, the median of three after a
  warm-up, docx4j-76's machine, the classpath alike but the core (r153 against r156):

| document | r153 | r156 | r156 against plain |
|---|---|---|---|
| plain, 100 / 200 / 300 pages | 1084 / 2196 / 3444 ms | 1084 / 2182 / 3417 ms | 1.00 |
| wide | 2377 / 6950 / 14153 ms | 1198 / 2383 / 3630 ms | 1.11 / 1.09 / 1.06 |
| narrow | 3784 / 12815 / 27327 ms | 1251 / 2549 / 4061 ms | 1.15 / 1.17 / 1.19 |

  Linear: each further 100 pages costs the narrow document 1251, 1298 and 1512 ms on r156, the plain 1084, 1098 and
  1235; on r153 the narrow document's time roughly doubled each time. Within 1.5 times plain: 1.19 at most. Logs:
  `~/fop-session-tools/2026-12-15-cr099-build/timing-docx4j76/` (copied from docx4j-76's
  `~/claude-scratch-archive/docx4j/cr099-timing-20261215/`).
- **x822/x823 on r156 are the baselines** for `fop/CR-100`'s control gate; docx4j's own stays x820/x821 until CR-099
  is released.

### 12.2 The merge, 2026-12-15

Merged to `2.12-docx4j.5` at becbdd9e5 (a merge commit; `.5` had moved on by docs only), on Jason's word here ("do the
merges"), then `fop/CR-100` on it at ea5e8a1eb. The merged head (ea5e8a1eb, CR-099 and CR-100 together): CI's command
on r7910 4535 tests, 0 failures, checkstyle 0, spotbugs 0; its core jar equal to r157's in all 2849 entries. The
worktree `../fop-cr099-wt` is removed; the branch is kept, local.
