# Independent review of CR-103 (the local way: CR-096 phases 2 and 3), 2026-12-16

Reviewer: a Fable 5.1 agent that did not write the design. Read-only. The design is
`docs/developer/change-requests/CR-103-local-wrap.md` at aa93c473d on `2.12-docx4j.5`; the code is cited at the same
commit (the design cites 14b4c6b50; the files it cites are unchanged between the two). Paths are under
`fop-core/src/main/java/org/apache/fop/`. Nothing was built or run; Word's PDFs and the two bench docx files were read
with `mutool` and a scratch XML reader, and the probe readings from docx4j's `word_float_probes.py` docstring at
47a4695f8.

**What I checked.** Every `file:line` cite in §3 and §4 of the design against the code (all of them hold; the design's
line numbers are accurate, which is unusual and worth saying). The mechanisms the brief named: the running height and
`SpaceResolver`, two passes in one reading, a cell's managers made again, the growth through `computeRowHeights`, the
band keep at the page foot, the shared geometry, segments in Word mode's greedy breaker. CR-096 §2, §2.1, §4.1, §4.3,
§5 to §9, §11 and §12; CR-087, CR-048 §3.2 and §4, CR-093 §4, CR-024 §13.2, §13.5 and §13.10, CR-050's placement rule,
CR-018's measuring pass. The Word evidence: the probe docstring for fz17 to fz32, fz49 to fz53, fz73, fz74, fz90 to
fz97, fz102 to fz109, fz112, fz115 to fz117, fz138 to fz140 and fz310 to fz319; Word's PDFs and the header XML of
715d3d2b67 and 28edf41599; 5936's Word PDF page count (11). docx4j's `WordLayoutFixups` at the four `anchored-band`
call sites and the `wideObstacle` condition.

**Verdict: build with changes.** None of the findings says the design fails or would lose content. Five need a change
before a build; the rest are corrections to the record, sizes and probes.

## Findings

### 1. The registration walk must stop at a table cell, or phase 2 misplaces a band in a header's table (major)

- **Section:** §4.2 (registration), §4.3 ("A header's table is a block-level box ... Before phase 3 a band doesn't
  reach into them"), §4.4.
- **Claim:** `registerObstacle` looks up the manager tree for the nearest context; "the walk stops at a
  `BlockContainerLayoutManager` that is not the holder, and at the flow."
- **Found:** nothing stops the walk at a `TableCellLayoutManager`. In phase 2 a cell has no context, so a marked
  container in a header's cell (3cccdeb956's shape; fz52, fz53) walks past the cell and the table to the static
  content's context. Its rectangle is then "turned into context coordinates with the holder's top" (§4.2, §4.5), but
  the holder is inside a cell whose elements the region's frames never see: the table reaches the region's frame as
  the stepper's step boxes (`TableStepper.java:226`), and the cell's children are collected by
  `TableCellLayoutManager.getNextKnuthElements` (`table/TableCellLayoutManager.java:189-222`), which has no hook in
  phase 2. So the holder's running top is undefined and the band is placed from whatever the region's frame holds at
  the time the table is collected, in the region's coordinates: wrong on both axes, the header's other paragraphs
  narrowed by a band that belongs to the cell, and the cell's own lines not narrowed at all. That contradicts §4.3's
  limit and would also break the shape the design says released `static-content-wrap` already covers (§2.4,
  3cccdeb956): today `registerLinesObstacle` (`BlockContainerLayoutManager.java:806-832`) serves it through the
  holder's `BlockLayoutManager` regardless of the cell.
- **Change:** the walk stops at a `TableCellLayoutManager` too. In phase 2 a marked container whose walk stops at a
  cell takes CR-087's path (`registerLinesObstacle`), as an unmarked one does; in phase 3 the cell is its context.
  Say so in §4.2, and add the guard to increment 2.1's test list ("a marked container in a header's cell registers
  with no region context and keeps `StaticContentWrapTestCase`'s lines"). While there: say where a marked container
  goes when the walk stops at a text box's container with no context above it (today: the page's registry,
  `BlockContainerLayoutManager.java:789-792`).

### 2. The cap for the growth and the band keep has no page height inside a nested table (major)

- **Section:** §4.10 ("A row taller than a page"), §4.11 ("The keep is capped with the growth").
- **Claim:** "The height is the page breaker's stack limit (`AbstractBreaker` 405), which the row group passes to its
  cells (`RowGroupLayoutManager` 117). That it arrives unchanged through `TableLayoutManager` is to be checked in the
  build."
- **Found:** it does not arrive. `TableCellLayoutManager.getNextKnuthElements` gives every child a stack limit of
  zero: `MinOptMax stackLimit = context.getStackLimitBP();` (`table/TableCellLayoutManager.java:177`) and
  `childLC.setStackLimitBP(context.getStackLimitBP().minus(stackLimit));` (`:192`), which is Apache's code and is
  `x - x`. A nested table's `TableLayoutManager` therefore reads `availableBPD` of 0 (`table/TableLayoutManager.java:275`),
  and its row group hands its cells 0 (`RowGroupLayoutManager.java:117`). Only an outer table's cells see the page's
  stack limit. The design's one firm phase-3 document is exactly the nested case: 5936's floating photo is "in a cell
  of a nested layout table" (§2.4; Enterprise item 114). With the cap read from the context's stack limit, the growth
  of 5936's cell is capped at 0 "with an event" (so the row does not grow and the photo overlaps the next row) and the
  band keep is dropped as "a span taller than the flow" on every nested cell.
- **Change:** take the page height from the page-sequence (`PageSequenceLayoutManager.getCurrentPV().getBodyRegion().getBPD()`,
  as `PageBreaker.bodyFoot()` does at `layoutmgr/PageBreaker.java:1972-1974`), or from the outermost table's limit,
  never from a cell's own context; and in a region take the region's extent only where it is fixed. Add "a band in a
  nested table's cell grows the row and keeps it" to increment 3.3's tests, since the probes (fz17 to fz32) are all
  outer-table cells.

### 3. The marker's safety claim is wrong for a cell, and the §3.2 fault stays open for unmarked containers (major)

- **Section:** §4.2 ("Without it, nothing changes ... an unmarked one in a cell keeps today's behaviour"; "That closes
  §3.2's fault in both modes"), §6 ("The marker reused"), decision 6.
- **Claim:** "if docx4j writes `anchored-band` in static content or a cell before the capability, released renderers
  do CR-050's body path with it. In static content, `registerObstacle` returns before `markWordBand` (772-782); in a
  cell, `markWordBand` skips it (920)."
- **Found:** both cites hold (`BlockContainerLayoutManager.java:772-782`, `:920`), but the conclusion drawn from them
  is the wrong one for a cell. `markWordBand` skipping the marker leaves the container an ordinary `fox:wrap` obstacle,
  which `registerObstacle` still sends to the page's registry (`:789-792`); that is the §3.2 fault itself (armed at
  the table's first step box by `ObstacleRegistry.firstHeldBy`, `layoutmgr/ObstacleRegistry.java:174-201`, through
  the cell's parent set at `RowGroupLayoutManager.java:107`; one more entry per re-read, `ObstacleRegistry.java:60-66`;
  the page-sequence flagged at bind, `fo/flow/BlockContainer.java:126-140`). So a released renderer given docx4j's cell
  form is not "CR-050's body path": it is a band in the wrong place on the wrong axis. What keeps that from happening is
  only that docx4j writes no `fox:wrap` in a cell today, and the design must say that the whole cell form (`fox:wrap`,
  the marker and `docx4j:cell-extent`) is written under `cell-wrap` alone. Separately, §4.2 says both that "an unmarked
  one in a cell keeps today's behaviour" and that the registration change "closes §3.2's fault in both modes"; it
  closes it for marked containers only.
- **Change:** keep every `fox:wrap` container in a cell off the page's registry and the page-sequence's flag, marked
  or not (the bind-time note at `BlockContainer.java:131-139` already stops at `StaticContent`; add `TableCell`). An
  unmarked one then narrows nothing, which is still better than today. Reword §6's risk: the hazard is `fox:wrap` in a
  cell on a renderer without `cell-wrap`, and docx4j's gate on the capability is what prevents it. Decision 6 can stand
  (reuse the marker) with that said.

### 4. Page-anchored (`fixed`) shapes in a header or footer are out of the design without being said (major)

- **Section:** §1.1, §2.1, §4.2 ("The rectangle is CR-087's"), §4.14, §8.
- **Claim:** phase 2 narrows a region's lines round "a wrapped drawing in a header or footer, written as CR-087's
  frames are: an absolute container".
- **Found:** CR-087's rectangle comes from `registerLinesObstacle`, which refuses a fixed container
  (`BlockContainerLayoutManager.java:807`: `isFixed()` returns). docx4j writes a header picture positioned against the
  page as a fixed container (`WordLayoutFixups.positioned(..., pageY, ...)`), and a logo anchored to the page's corner
  is a common header shape. In Word the header's own text wraps round such a shape as round any other; none of the
  phase-2 probes says which anchor it used (fz49 to fz53, fz112, fz139 and fz140 read as paragraph-relative), and the
  two bench documents are column- and paragraph-relative (715d3d2b67: `positionH relativeFrom="column"`,
  `positionV relativeFrom="paragraph"`; 28edf41599 the same). So the design's rules are measured for absolute
  containers only, and a fixed one would stay as today (the lines under it) with nothing in the text saying so. Taking
  a fixed container into the context is not free: its rectangle is in page coordinates, and the region's place on the
  measuring page (stated extents, `PageSequenceLayoutManager.java:132`) differs from its place on the real page
  (measured extents), so the same shape would translate to two region-relative rectangles, and the two layouts of §4.3
  would not "reach the same bands".
- **Change:** decide it. Either (a) state the limit in §1.2 and §4.14 (docx4j keeps the page-anchored header picture
  as it is, the lines under it) or (b) bring fixed containers in, with the translation from page to region coordinates
  done per layout from the region viewport each layout has, and a probe: a header picture anchored to the page over
  the header's paragraphs, with text beside it. Either way it is a decision for Jason that §9 is missing, and (b)'s
  probe belongs in §8 before phase 2's build.

### 5. Pass 1 in a region must be a collection, not CR-018's layout; and the drawn shift must stay an absolute offset (major)

- **Section:** §4.8 (pass 1 "on managers made for it (`AbstractLayoutManager.recreateChildrenLMs` 511-; for a region,
  a fresh static-content manager, as CR-018 makes one, 164)"; "The drawing ... as `settledDrawing` (878-888) draws a
  word band in the body"), §4.15.
- **Found, two parts:**
  - CR-018's fresh manager runs `doLayout()` (`PageSequenceLayoutManager.java:164-169`), and `LocalBreaker.doPhase3`
    adds every part's areas (`layoutmgr/LocalBreaker.java:139-152`). Area addition is where ids and markers are
    registered and where `recordRegionShape` records the shape for CR-048 (`BlockContainerLayoutManager.java:962-979`,
    called from the container's `addAreas`). A pass 1 made that way inside the measuring layout would record each
    shape twice in `RegionShapes` and, on the real page, register ids twice. The alternative the design also names,
    `recreateChildrenLMs` on the static content's manager inside `StaticContentBreaker.getNextKnuthElements`, stops at
    the element list, which is what pass 1 needs (`AbstractLayoutManager.java:511-530`; `TableCellLayoutManager.java:563`
    already uses it on a cell). The text should name that form only.
  - `settledDrawing` draws a settled body drawing by making its viewport fixed, in page coordinates (CR-050 §4,
    "At `addAreas` the viewport is made a fixed one"). A region's container must not take that form: CR-048's
    `addBands` reads a fixed shape's `placed.getX()/getY()` as page coordinates and an absolute one's relative to the
    region (`PageSequenceLayoutManager.java:207-208`), and a region-after's block is placed from the page's foot by the
    measured extent (`:201`). The shift (the holder's settled top less its laid top) has to be applied to the absolute
    offset, so that the measuring page's walk and the real page's placement both read it. The design says "as
    `settledDrawing`", which reads as the fixed-viewport form.
- **Change:** in §4.8, pass 1 is `recreateChildrenLMs` within the owner's own collection, both for a region and for a
  cell; the shift is an adjustment of the absolute `top`, never a fixed viewport. Size 2.4 up (finding 14).

### 6. The one-pass trigger should read the band's top, and the dropped one-pass case costs 28edf41599 a pass (minor)

- **Section:** §4.8.
- **Claim:** "No marked container in the context's FO has a negative top. Then no band can reach a line before its
  holder."
- **Found:** a band reaches above its holder by its distance before as well: 715d3d2b67's picture is at +20.63pt with
  distances of 12 (`distT="152400"` EMU in its `wp:anchor`), so its band's top is +8.63, which is fine; but a container
  at +5pt with 12pt before has a band top of -7, which the trigger misses. The rectangle the context gets is CR-087's,
  whose top is grown by the distance before (`BlockContainerLayoutManager.java:830-831`, through `Obstacle`'s band).
  Also, CR-096 §4.3 had a one-pass case the design dropped: "the holder opens the context, or its band is clipped to
  the holder's top". 28edf41599's holder is the header's first paragraph, so no line lies above it and pass 1 settles
  nothing pass 2 would not; two passes are run for nothing (only cost).
- **Change:** trigger on the band's top (top less distance before) being negative and the holder not opening the
  context.

### 7. 715d3d2b67's paragraph 2 is not centred (minor)

- **Section:** §2.4 ("Paragraphs 1 to 6 are beside it, centred in the room"), R3's bench evidence.
- **Found:** in `header1.xml` paragraph 2 ("100 Palmer Place") has no `w:jc` and `w:ind w:left="4860"` (243pt); Word's
  PDF has it at x 315.0, which is 72 + 243. It lands in the room by its indent, not by centring. Paragraphs 1 and 3 to 6
  are centred with `w:ind w:left="-180" w:right="-630"`, so their range is 63 to 571.5pt and their centre in the room
  (120.1 to 571.5) is 345.8; measured 347.6 to 352.8 with trailing spaces. Everything else in the entry checks: the
  picture is drawn at 26.30, 56.60, 81.8 by 86.6 (`fill_image` transform), paragraph 7's rule begins at y 164.64, and
  the offsets convert (-581023 EMU = -45.75pt, 261938 = 20.63pt). 28edf41599's entry checks as well, with one
  reading to sharpen: paragraph 4 ("DOS CABEZAS CULTIVATION", y 130.25) is centred at 357, which is the centre of its own
  indented range (`w:ind w:left="1980"` = 99pt: 171 to 540), not of the column; "at full width" means its own range.
  Its distances are `distT="0" distB="0"`, so the band's foot is 123.05 and the line's top 130.25 is below it, which is
  R2 as stated.
- **Change:** say "paragraphs 1 and 3 to 6 centred; paragraph 2 by its indent". It also means the test for R3 should
  include a left-aligned paragraph with an indent inside the room, which 715d3d2b67 will exercise.

### 8. The three unread docx4j call sites: now read, the inference holds (minor)

- **Section:** §4.2 ("its three other call sites were not read. So it is free in static content and in cells").
- **Found:** `WordLayoutFixups.java` at 47a4695f8: 3474 is under `inCell == null && ... && inBodyFlow(para)` (3459);
  3631 is under `pageY && ... && obstaclesInTheLine() && inBodyFlow(para)` (3627-3628); 6831 is under `clear`, which
  is set only in the `else if` after `!inBodyFlow(para)` has forced `kind = "square"` (6676-6680); 6871 is under
  `wideObstacle`, set only with `inCell == null && wideBoxAsObstacle() && inBodyFlow(para)` (6747-6752). So the marker
  is written in the body's flow only, outside cells and list items, as the design inferred.
- **Change:** mark the sentence as checked rather than inferred.

### 9. Decision 10 applies a body measurement to the unmeasured contexts while the body keeps a different rule (minor)

- **Section:** §2.3, §4.6 ("An empty line asks with an 18pt floor"), decision 10.
- **Found:** D (fz106 to fz109) was measured in the body, beside a table and a picture, both Words. The design applies
  it in a region and a cell, where it says it is "not measured; taken as the body's", and leaves the body on its
  present rule "until phase 4 takes rule 8 there". That is the right order of work (the body's change is a gate of its
  own on the restart path), but the recommendation should be called what it is: an extension of a body rule into
  contexts where it is unmeasured, with the body itself still not carrying the measured rule.
- **Change:** say so in decision 10, and add the empty-paragraph case to the cell probe list (P8's shape can carry it:
  an empty paragraph beside the picture with 12 and 20pt of room).

### 10. The band keep works for fz30 and fz32 through the stepper's first step, not through the cell's penalties alone (minor)

- **Section:** §4.11.
- **Claim:** "fz30 and fz32 have their holders at the row's top, so the row's first legal break is past the band's
  foot, and the stepper moves the row whole."
- **Found:** true, and the mechanism is `TableStepper.computeRowFirstStep` (`table/TableStepper.java:386-391`): a
  row's first step is the largest of its cells' first legal breaks (`ActiveCell.getFirstStep`,
  `table/ActiveCell.java:378-381`), so a cell with no legal break before the band's foot pushes the row's first step
  past it. After the first step the combination is different: a step's penalty is the maximum over the active cells
  (`TableStepper.java:273-278`, `:299`), and a cell not included in a step contributes the penalty of the break its
  part ended at (`ActiveCell.java:602-608`). So for a holder mid-cell after splittable lines (P4), another cell's legal
  break can split the row inside the kept cell's span: the kept cell's part ends at its last legal break above the
  holder, and the holder, the band and the lines beside it go to the next page together. That may be Word's rule too;
  P4 is the right probe and the design asks for it.
- **Change:** state the mechanism in §4.11 so the build tests it (a two-cell row: the kept cell and a cell of
  splittable lines), and note that the keep is per cell, not per row.

### 11. The drop as the first line's `spaceBefore` is viable, with two places to carry it (minor)

- **Section:** §4.6 ("The move is the first line's `spaceBefore`").
- **Found:** a line's `spaceBefore` is in its block box (`inline/LineLayoutManager.java:1677`) and its area trait
  (`:2454`), and both renderers step by it (`render/AbstractRenderer.java:837`, `render/intermediate/IFRenderer.java:1465`);
  Word mode's "atLeast" rule already uses it for a shortfall. But the greedy breaker's own height bookkeeping does
  not: `lineFootOf` sums `wordLine`'s box and leading (`inline/WordLineLayoutManager.java:393-406`) and
  `bandIntrusions` tests `top + wordLineBox` (`:414-428`). A drop that lives only in the position would leave the next
  visual line's top a band short.
- **Change:** carry the drop into the foot and the crossing test (the per-visual-line state of §4.6 is the place), and
  test a dropped line followed by a line that meets a second band.

### 12. The growth box: give it a position and keep breaks off it (minor)

- **Section:** §4.10.
- **Found:** `AreaAdditionUtil.addAreas` skips a null position (`layoutmgr/AreaAdditionUtil.java:59`) and
  `TableCellLayoutManager` already adds a `KnuthBox(0, new Position(this), true)` for an empty cell (`:233`), so a
  trailing box is safe either way; but a positive-width box with no position is new in a cell's list, and a legal
  break between the last line and the box would let the stepper end the row's part before the growth, which the band
  keep must cover (the box lies inside the band's span). `TableStepper` reads widths only, so a position is harmless
  to it.
- **Change:** the box carries the cell's position and is auxiliary; the keep's span runs to the growth's end.

### 13. §4.5's parenthetical on `BlockStackingLayoutManager` (minor)

- **Found:** the child loop at `layoutmgr/BlockStackingLayoutManager.java:287-361` is Apache's unchanged; the fork's
  CR-020 change is in `addFirstVisibleMarks` (`:409-420`, the `isFloatRestart` branch). The hook goes into Apache's
  loop, which is the merge risk §6 names; the parenthetical understates it slightly by saying the loop is already the
  fork's.
- **Change:** cite `:409-420` for CR-020 and say the loop is Apache's.

### 14. Sizes (minor)

- **Section:** §5.
- **Found:** the itemisation is more credible than CR-096 §5's 6 to 9 days, and the cite-level accuracy of §3 supports
  it. Three increments are light for what the findings add:
  - 2.1 gains the cell stop and the unmarked-container rule (findings 1 and 3): +0.5.
  - 2.4 at 1 to 1.5 days assumes the fresh-manager form of pass 1 and `settledDrawing`'s drawing (finding 5); with the
    collection-only pass, the offset shift, the FO-keyed records across recreated managers and the muting, 2 to 3.
  - 3.3 gains the page height for nested cells (finding 2): +0.5.
  Phase 2 then reads 12.5 to 19.5 with segments (11.5 to 17.5 one-sided), phase 3 8.5 to 14. The segment delta (1 to 2
  days now against 3 to 4 later) looks right: the visual-line rework is the same code either way, and the one-piece
  path would otherwise be written twice.
- **Change:** adjust the table; the recommendation in decision 3 follows from the corrected numbers as well.

### 15. Probes: two to add, one needless as ordered (minor)

- **Section:** §8, decision 11.
- **Found:**
  - **Missing, before phase 2:** (a) a page-anchored header picture with header text beside it (finding 4); (b) centred
    text in two segments: R3 is measured one-sided (715d3d2b67, fz49) and J (fz140) is read as "three lines in two
    segments" with no word on alignment, while §4.6 says "a centred line centres in its room" for one segment and says
    nothing for two. A header of centred paragraphs round a mid-column picture settles whether each segment centres
    its own text.
  - **Missing, before phase 3:** (c) a header shape anchored outside a header table whose band crosses the table's
    cells: §4.3 treats a header's table as a block-level box the band does not reach into, and §4.9's block-level rule
    would set the table beside or below the band. Whether Word narrows the cells' lines instead is unmeasured and
    decides whether the "block-level box" reading is right for a table in a region.
  - **Can wait:** P2 (fills per segment) is a stated limit of the first build and changes no decision; it need not
    precede phase 2.
- **Change:** add (a), (b) to P1's "before phase 2" list; (c) to phase 3's.

### 16. R5's "the lines after it follow below" is trivially true in fz112 (minor)

- **Section:** §2.1 R5.
- **Found:** fz112's shape is 300 by 40 at the header's top (35.4 to 75.4); line 2's word goes below the foot at 86.6,
  and lines 3 and 4 at 101.3 and 115.9 are below the band whatever rule applies. The probe measures the drop of the
  wide word; it says nothing about a later line that would otherwise fit beside the band.
- **Change:** cite R5 for the drop alone. §4.6's "the scan restarts there" gives the same result either way, so no
  design change.

### 17. Interactions checked and found clean (record only)

- **CR-087's path:** kept for unmarked containers; `linesBands()` (`WordLineLayoutManager.java:4714-4733`) and
  `getLinesObstacles` (`BlockLayoutManager.java:292-298`) serve only the line manager after the holder, as §3.1 says;
  `linesTopNext` is per manager and reset in `beforeLineBreaks` (`:4697`), which is why CR-087 reaches one block only.
- **CR-048 and CR-018:** `recordRegionShape` excludes a cell (`:965`) and `addBands` ignores a square band with room
  (`PageSequenceLayoutManager.java:211-213`); the region's extent is the laid block (`:173`), so R10 needs no code, as
  the design says. The only coupling is the shift's form (finding 5).
- **CR-093:** reads the same record; nothing in phase 2 changes it (§4.15 holds).
- **The body's obstacles (CR-024, CR-050, CR-100 to CR-102):** `markWordBand` skips a cell (`:920`), `paragraphOrigin`
  skips a cell (`:897`), and a cell's line managers never read the page's segments or intrusions (`inFlowBlocksOnly`,
  `:4866-4879`; `obstacleStartIntrusion`, `:4672-4683`). Taking a cell's container off the registry removes the only
  path by which the body's machinery saw it.
- **Footnotes:** a cell's line boxes carry their footnotes to the stepper (`TableStepper.java:222`); the growth box
  carries none and the keep's infinite penalties change no footnote placement. A region has no footnotes. Nothing
  found.
- **The page-sequence flag:** stops at `StaticContent` at bind (`BlockContainer.java:131-134`); extending the stop to
  `TableCell` is finding 3.
- **FOP's own layout:** `linesBands()` needs `wordLineBox > 0` (`:4715`) and `hasLeadingBelowLines` the same (`:3198`),
  so nothing of the local way runs outside Word mode; a cell's container kept off the registry in both modes is right.
- **Two passes in a cell:** `recreateChildrenLMs` is already used on a cell at area time (`TableCellLayoutManager.java:563`),
  and nothing is kept on `PrimaryGridUnit` (§4.12), so CR-065's trial state is untouched; the FO-keyed record survives
  the recreated managers.
- **The junction resolution** (§4.5): `calcContentLength` counts boxes and glue only (`ElementListUtils.java:143-163`)
  and spaces are `SpaceElement`s until `resolveElementList` (`SpaceResolver.java:627`), so the design's correction of
  CR-096 §4.3 is right; resolving each run between two sentinel boxes with `first` true at the context's start matches
  what the resolver does to the whole list. In Word mode the run is delimited on the left by the paragraph's trailing
  `[INFINITE penalty][LeadingGlue][aux box]` (`LineLayoutManager.java:1701-1703`), which no manager moves in a cell or
  a region (only `WordFlowLayoutManager` does, in the flow), so the glue is in the frame's sum and in the resolved
  list alike.

## On the decisions (§9)

1. Review before build: yes; this is it.
2. Phase 2 first, 2.0 possibly alone at 0 movers: follows from the evidence. 2.0 alone is worth doing: it carries the
   body's risk and nothing else.
3. Segments in phase 2: follows (finding 14).
4. Item 114 "not yet", with docx4j's two trials first: follows. Add that 5936, the one firm point, sits in a nested
   table (finding 2), so phase 3's value depends on the nested case being right.
5. Release `.5` first: yes.
6. The marker reused: acceptable with finding 3's rewording and docx4j's gate on the whole cell form.
7. Frames with junctions resolved and a check mode: the right choice over the measured first pass; the list-item
   objection (`ListItemPosition` hides the lines) is real. Finding 5 narrows how pass 1 is made.
8. `docx4j:cell-extent`: yes.
9. Word mode only, the cell's container off the registry in both modes: yes, extended to unmarked containers
   (finding 3).
10. The 18pt floor locally: yes, worded as an extension (finding 9).
11. P1 before phase 2: yes, with (a) and (b) of finding 15.

**Missing decisions:** page-anchored shapes in a region, in or out (finding 4); whether the fork's phase 2 keeps
docx4j's fs118 interim under `cell-wrap` or docx4j drops it (§4.14 leaves it to docx4j; it changes what the candidate
gate measures on 1d80defeab); and whether the growth and keep take the page height from the page-sequence (finding 2).

## Verdict

**Build with changes.** Findings 1 to 5 change the design's text and two of its mechanisms before a build (the cell
stop in the walk; the page height for the cap; the marker's risk and the unmarked cell container; fixed shapes in or
out; pass 1 as a collection and the shift as an absolute offset). The rest are corrections to the record, sizes and
probes. The design's reading of the code is accurate at every cite checked, its Word rules are supported by the probes
and the two bench documents (with the one slip of finding 7), and its correction of CR-096 §4.3 on the running height is
right.

Count: 0 blockers, 5 major (1 to 5), 11 minor (6 to 16), plus the record of clean interactions (17).
