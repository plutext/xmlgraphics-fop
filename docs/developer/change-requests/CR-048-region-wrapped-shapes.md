# CR-048: a header's or footer's wrapped shape in the measured extents

- **Status:** MERGED to `2.12-docx4j.2` by fast-forward at ff79057d3 on 2026-11-17, on Jason's word ("Merge now"),
  after docx4j-cc's control gate b520 on r92 (0 movers, events equal; §11). RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).
  - The candidate gate PASSED the same day. docx4j CR-086 phase 4b (97a318f39) writes the marker; its b523 on r92
    against b520 had one mover, corpus 12363, its page 1 body to within 2pt of Word's (§11).
  - Drafted 2026-11-16, §8 decided by Jason the same day (§8.6), built 2026-11-17.
  - Fable's review is in (§9).
  - Word's probes are in (§10, round cr086-phase4b, 2026-11-17). D3 is answered: CR-045 stays on the text's edges.
  - A header's shape is an obstacle to the body wherever it is. Decision 6, Jason 2026-11-17: "D6: A as recommended",
    so design A is built now, and design B is a later CR if the corpus calls for it (§8.7).
  - Built on branch `CR-048-region-wrapped-shapes`, cut from `2.12-docx4j.2` at 4401c4b78 (code 83d1e75a7, drop r92,
    §11).
- **Requested:** by docx4j-cc for docx4j CR-086 phase 4b. Jason agreed the docx4j side in that session; this CR is the
  fork side, for his review as usual.
- **Serves:** docx4j CR-086 phase 4b, on `fop/CR-018`'s hook `measured-region-extents`.
  - No Enterprise CR-001 §6.6 item covers it yet; text for one goes to docx4j-cc with this draft.
  - Item 73 bears on it, since `fop/CR-045` reads the body's edges (§3.6). So does item 25, the reason CR-018
    measures at the region's full width.
- **Capability:** a new one, `region-wrapped-shapes` (proposed), the fortieth. docx4j writes the marker only where the
  fork reports it (§3.7).
- **Upstream:** none. A docx4j hook on a docx4j hook.
- **Registry:** `fop/CR-048`, proposed.

## 1. What Word does

These are docx4j-cc's two bridge rounds of 2026-11-16, cr086-phase4a and cr086-phase4a2. The source is docx4j
`docs/developer/change-requests/CR-086-notes/phase0-findings.md` §13, at 6ba966dfc. All are A4 with 72pt margins, the
header and footer at 35.4pt, and mode 12 unless stated.

**A header's wrapped shape.** The shape is wrapped top and bottom or square, VML or DrawingML, 451.3 by 54pt (the
column's width), at the header paragraph's top (35.4 to 89.4):
- **The header's own text doesn't move.** A second paragraph stays at its line (yMax 63.37). Text in the shape's own
  paragraph stays under the box (48.73).
- **The body starts below the shape's foot.** The first body line's top is at 89.3 (DrawingML) to 90.3 (VML), where
  with a header of text alone it is at 72.
- The probes are p4a-10 (a paragraph holding only the box, then one of text), p4a-11 (the box in a paragraph of text)
  and p4a-12 (DrawingML), all top and bottom, and p4a-44 (VML) and p4a-46 (DrawingML), both square.
- **Not wrapped** (p4a-45): no effect, so the body is at the margin.
- **Mode 15** (p4a-51, top and bottom): the header's text goes below the box, as in the body. docx4j already reserves
  the room in the region's flow there, within 2.3pt, so mode 15 needs nothing from the fork.

**A footer's wrapped shape.** The shape is 200pt high, anchored at the footer paragraph's top (793.1): p4a-40 top and
bottom, p4a-41 square, p4a-43 DrawingML.
- **Word moves it up onto the page:** VML at 640.9 to 840.9, DrawingML at 641.9 to 841.9, on a page 841.92 high.
- **The body's foot stops above the shape's top.** The last body line's yMax is 636.2, where with a footer of text
  alone it is 756.9.
- **Not wrapped** (p4a-42): the shape stays at its paragraph, running off the page (791.85 to 991.85), and the body is
  unaffected.
- Round 1's 80pt box was moved up the same way, to 760.9 to 840.9. Its top was below the body's last line (757.4), so
  that round could not tell whether the shape bounds the body. Round 2 shows that it does.

**Distances.** In the body, the band is the box grown by its wrap distances: p4a-47 (VML
`mso-wrap-distance-top`/`-bottom`, 12pt) and p4a-48 (DrawingML `distT`/`distB`). Round cr086-phase4b measured the same
in a header and a footer (§10).

**Round cr086-phase4b** (2026-11-17), the probes of §8.4, is §10. It shows a header's wrapped shape to be an obstacle
to the body wherever it is, not only an edge the body starts below.

## 2. What the fork does

**The measurement counts no shape.** `PageSequenceLayoutManager.measureRegion` lays the region's static content into
a scratch block and takes `block.getBPD()`. An absolutely positioned or fixed `fo:block-container` adds nothing to the
stack, by design: CR-018 §3.2, and its layout test `measured-region-extents_absolute.xml`.
- docx4j writes a header's floating shape as a zero-height in-flow `fo:block-container` holding the shape in an
  absolute container (CR-018 §9, from its first gate). So the shape takes no room in the extent.
- docx4j can't size a spacer itself. It doesn't know at FO time how tall the region's own content will be, so it
  can't tell whether the shape's foot or the text's is the lower.

**`fox:wrap` inside static content today would do harm and no good.**
- **The FO.** `BlockContainer.bind` marks the page-sequence as holding an obstacle (`PageSequence.noteObstacle`) for
  any positioned container with `fox:wrap`, wherever it is. The body's line managers then emit the boundary break
  elements of CR-024 §11.4 throughout the page-sequence (`LineLayoutManager`, `hasObstacles`).
- **The layout.** `BlockContainerLayoutManager.registerObstacle` registers the container in the page-sequence's
  `ObstacleRegistry` each time the static content is laid out. No body box ever holds it, so it is never started,
  and `hasPending()` stays true for the rest of the sequence. That is the condition `PageBreakingAlgorithm` tests
  near line 785.
- So writing `fox:wrap` in a header today would change the body's element lists and breaking, and would not move the
  body's edge.
- **docx4j doesn't write it there today** (docx4j-cc, 2026-11-16 and 17).
  - b517's FOs (docx4j 6ba966dfc on r91), 556 across the four corpora, have no `fox:wrap` inside static content.
  - Text boxes, groups, pictures and frames get it in the body only.
  - **Retracted 2026-11-17:** this section said that `WordLayoutFixups.anchorFloatingTable` could mark a header's
    floating table, a latent exception that docx4j would guard. That was wrong. All three floating-table paths
    (`anchorFloatingTable`, `floatFloatingTable`, `inFlowOffset`) return unless the table's parent is the `fo:flow`,
    since docx4j d5f067249 (2026-09-06). docx4j's FO for p4b-16 and 17 has no `fox:wrap`. No guard is needed.
  - So §3.5's guards move nothing that docx4j writes.

## 3. The change

### 3.1 The marker

`fox:wrap` on an absolutely positioned or fixed `fo:block-container` inside `fo:static-content`, for a region that
carries `fox:extent="measured"`. Any value but `none` marks the container. `fox:wrap-distances` (before, after, start,
end) grows its band, as in the body. `fox:wrap-sides` is read only for a square band's room (§3.2).

Inside static content, this CR gives the marker its meaning: the body keeps clear of the container where it reaches
the body's edge (§3.2). That is what Word does with the shapes it measured. It reuses the vocabulary docx4j already
writes on body shapes (`WordLayoutFixups`, CR-032 phase 5), so docx4j sets the same attributes in a header as in the
body.

A `docx4j:` attribute of its own is the alternative (§8, decision 1).

### 3.2 What counts

A marked container's **band** is its viewport's allocation (border and padding included), grown by its before and
after distances.

**Region-before.** The body's top edge as the text alone sets it is the larger of:
- the region-body's stated margin;
- the measured extent.

Both are measured from the region's top, as CR-018's `MeasuredExtents.adjust` takes them. A band counts if its top is
at or above that edge, so that it reaches the body. The edge then moves to the band's foot, if that is lower. A chain
of bands, each reaching the edge the one before it set, moves the edge to the last band's foot.

**Region-after.** The mirror: measured up from the region's foot, a band whose foot is at or below the body's bottom
edge moves that edge up to the band's top.

**A band that doesn't reach the edge is ignored, as now.** An example is a header shape placed below the body's top.
Word clears such a band as it clears a body obstacle's (§10, p4b-04 to 08), and a region's extent can't express that.
Design B does (§6).

**Not counted, though marked** (D2, from §10). docx4j can then mark every shape Word wraps, and design B changes the
fork alone.
- **A container inside an `fo:table-cell`.** Word doesn't clear a box in a header table's cell: the body's first line
  runs under it (§10, p4b-18 and 19).
- **A square band that leaves room beside it in the body's column**, on the sides `fox:wrap-sides` allows. "Room" is
  as CR-024 measures it: at least `Obstacle.MIN_SEGMENT` (18pt) where text runs on both sides, at least
  `Obstacle.MIN_ROOM` (1pt) on one side. Word runs the body's lines beside a narrow square box (§10, p4b-01 and 02),
  where this design would put the whole body below it. A top-and-bottom band counts at any width (p4b-03).
- **A container with `docx4j:margin-y`** (§3.6).

### 3.3 The region keeps its text's extent

`MeasuredExtents` gains a **reach** per side, apart from the extent:
- region-before's and region-after's rectangles stay as tall as their text measured, as now;
- the region-body's margin on each side becomes the largest of the stated margin, the extent and the reach;
- region-start and region-end move with the extent only, as CR-018 §10 has them.

This keeps the header's text where it is (Word, §1) and the footer's text at the foot. It also keeps `display-align`
out of it, since the region is exactly as tall as its content.

The shape is drawn where its container puts it, past the region's rectangle, as docx4j's zero-height holder already
does today. A region with `overflow="hidden"` would clip it, as it would now.

### 3.4 The measurement

1. **Recording.** While `measureRegion` runs, a marked container's `BlockContainerLayoutManager` records three things
   in a list on the page-sequence layout manager, set up for each `measureRegion` call. It registers no obstacle.
   - **Its viewport area,** used only to find the viewport in the walk. It is recorded in `addAreas` before
     `viewportBlockArea` is cleared.
   - **Its height:** `vpContentBPD` plus its border and padding, as `registerObstacle` takes it, not the area's BPD.
     An auto-height viewport is made with a BPD of 0 and grows by its content alone, so the area falls short of CR-024
     §11.18's minimum, where the obstacle doesn't (§9, finding 3).
   - **Its distances.**

   The layout manager knows it is measured from the page-sequence layout manager's `measuring` field, which is in the
   same package. A measurement makes fresh layout managers and adds each one's areas once. The list is still
   deduplicated by layout manager, as `ObstacleRegistry.register` does.
2. **The walk.** After the layout, a walk of the scratch block's areas finds each recorded viewport. It follows the
   path-oriented renderer (`AbstractPathOrientedRenderer.renderBlockViewport` and `renderReferenceArea`,
   `AbstractRenderer.renderBlocks` and `renderBlock`). The rule for an absolute viewport is not the stacking position
   (§9, finding 2).
   - **Its origin** is the content rectangle of its nearest ancestor viewport or reference area. The renderer
     translates the graphics state that the ancestor established. The plain blocks stacked in between don't count.
   - **A stacked viewport** establishes its content rectangle at its stacking position: after its space-before, its
     border and padding before, and its start indent.
   - **A reference area** establishes its rectangle at its stacking position plus its own x and y offsets and its
     space-before. Its border and padding before are then added, since it isn't a viewport. A table cell is such an
     area, positioned absolutely by its y offset within its row, and a header's letterhead is often a table.
   - **A plain block** advances the stacking by its allocation, after its space-before. A relatively positioned one
     is shifted by its offsets.
   - **An absolute viewport** sits at its x and y offsets from its origin, less its border and padding before. Its
     band runs from there for its recorded height.
   - **A container directly under the static content,** with no holder, takes the region viewport's corner as its
     origin, not the content rectangle. The region's border and padding before count only for what is stacked. For
     what is stacked, they are added, as `measureRegion` adds them to the extent.
   - **`fox:transform`** is concatenated onto the position by the renderer, and the walk doesn't read it. docx4j
     writes none (§6).
3. **A fixed container** is placed in page coordinates. Its band is taken against the region's viewport on the
   measuring page. The edge that viewport is anchored at doesn't depend on the extent: region-before's top, or
   region-after's foot.
4. **An absolute container in region-after** is placed from the region's top. With the extent equal to the text's,
   the region's top is its foot less the extent. docx4j means to write a footer's shape fixed, where Word moves it,
   but both are measured.

### 3.5 Outside the measurement

When static content is laid out on a page:
- a marked container is drawn as now and registers no obstacle;
- `fox:wrap` on a container inside `fo:static-content` doesn't mark the page-sequence as holding obstacles.

So the marker changes only the body's edge, as §3.3 moves it, and §2's side effects can't arise. Where the region
isn't measured, the marker does nothing.

**Where the guards go** (§9, finding 5):
- **`BlockContainer.bind`:** its walk up to the page-sequence stops at an `fo:static-content`.
- **`registerObstacle`:** it does nothing under a `StaticContentLayoutManager`. Each page's static content gets fresh
  layout managers, so without this guard the registry would grow by one pending obstacle a page.
- **No other reader needs one.** `intrusionLeftOut` also reads `getWrap()`, but only under `handlingFloat()`, which is
  false in static content. Everything else reads through `hasObstacles()` or the registry.

### 3.6 `fop/CR-045` (item 73)

CR-045 reads the body through `area.Page` in two forms (§9, finding 1):
- `getBodyTopMove` and `getBodyBottomMove`, from `MeasuredExtents.adjust`;
- `getBodyTop` and `getBodyBottom`, from the body's viewport as laid out, which `marginYShift` prefers wherever
  `docx4j:margin-box` is written. docx4j writes it with every `margin-y`.

Both come from `adjust`. So with the reach in `adjust`, every margin-relative shape would follow the body as a
header's shape moved it. Leaving the moves alone would not prevent that.

**Measured (decision 3, §10, p4b-12 to 15 and 21): on the text's edges.**
- A margin-relative shape stays at the stated margin under a wrapped header box at the top or below the margin.
- It follows a header of text, as item 73 has it.
- In mode 15 it follows the text that the box pushed down.

So `MeasuredExtents` also gives a body rectangle without the reach, and `Page` computes both forms from it. The
moves, and the body's top and bottom, are the text's.

**A marked container that also carries `docx4j:margin-y` is not counted.**
- The measuring page is made with no measured extents, so during the measurement the container is shifted from the
  stated margins. On the real page it is shifted from the text's edges, or from the reach.
- Its band would be measured in the wrong place by that difference, and with the reach it would be circular.
- docx4j writes neither together; such a shape is relative to the margin, and Word's measured ones are relative to
  their paragraph. If the corpus shows the case, a second pass is the way to count it: the reach measured on a page
  made with the text's extents.

### 3.7 Capability

`Docx4jFop.REGION_WRAPPED_SHAPES = "region-wrapped-shapes"` (proposed name), added after `SVG_GSUB_FEATURES`; the count
becomes 40.

docx4j writes `fox:wrap` inside static content only where the capability is present. On an older fork the marker
would bring §2's side effects.

## 4. What is unchanged

- Any FO without `fox:wrap` inside static content.
- A region not measured.
- A positioned container without the marker, which counts for nothing, as now (Word's p4a-42 and p4a-45).
- The regions' rectangles and their content's layout.
- `fox:wrap` in the body.

## 5. Tests

Layout tests, each checking the region-body's viewport and the regions' rectangles in the area tree:
1. **A header box at the region's top**, 54pt, in a zero-height holder in the first paragraph, top and bottom. The
   body starts at the box's foot. Region-before stays as tall as its text, and a second header paragraph keeps its
   place.
2. **The same box unmarked:** the body at the stated margin, as now.
3. **A band wholly above the edge** (a 20pt box): no change. **A band below the edge** (relative to the region, 80pt
   down): no change.
4. **Distances:** `fox:wrap-distances="0pt 12pt"` puts the body 12pt lower.
5. **A chain:** two boxes, the second starting above the first's foot. The body starts at the second's foot.
6. **A footer box, fixed**, 200pt with its foot at the page's foot. The body's foot is at the box's top, and the
   footer's text stays at the foot.
7. **A footer box, absolute**, in a holder in the footer's paragraph: the same rule, through §3.4's region-after
   placement.
8. **The walk** (§3.4 step 2), with a case for each origin. Test 1's holder can't tell a wrong walk from a right one,
   since there the origin and the stacking position coincide.
   - a holder after two header paragraphs, one with `space-before`, one relatively positioned;
   - an absolute container inside a plain block that is stacked below other content, which must take the nearest
     viewport's origin, not the block's place;
   - a marked container in a letterhead table's cell: not counted (§3.2), whatever its band;
   - an absolute container directly under the static content, with the region's border and padding;
   - an auto-height container with `block-progression-dimension.minimum` above its content.
9. **Two masters with different marked headers:** each measured on its own (CR-018 test 3's shape).
10. **A marked container in a region not measured:** nothing changes.
11. **Side effects.** A marked header in a page-sequence whose body has no obstacle. `PageSequence.hasObstacles()`
    stays false and the registry stays empty. The body's lines are the same as without the marker, but for the edge.
    A test case class, since a layout test can't read either.
12. **CR-045** under a marked header, in both forms (`margin-y` alone, and with `margin-box`): the shape at the
    text's edge, not the reach (§10). A marked container with `docx4j:margin-y` is not counted.
13. **The capability count:** 40.
14. **A square band at the top:**
    - 144pt wide, with `fox:wrap-sides` both: not counted, since room is left beside it;
    - the column's width: counted;
    - 144pt wide, top and bottom: counted (p4b-01 to 03's shapes).

## 6. Not addressed, and what Word hasn't shown

**What this design (A) leaves as today, where Word differs** (§10). The body runs under the box in both cases:
- **A band below the body's edge**, just below the margin (p4b-04 to 07, 20) or mid-page (p4b-08). Word clears it as
  a body obstacle's band.
- **A narrow box wrapped square at the top** (p4b-01, 02). Word runs two lines beside it.

**Design B covers both.** A region's marked shapes become obstacles on every page made with the master, in page
coordinates from §3.4's walk, through CR-024's machinery: the band cleared, the segments beside a square box, the
distances.
- It subsumes A's reach: a band at the body's top is an obstacle whose first lines go below it.
- It reuses A's recording, walk and guards, and the CR-045 rectangle. A's reach in `MeasuredExtents`, about half a
  day, would be replaced.
- Its own part:
  - seeding each new page's obstacle set from its master's shapes. A fresh element list after a forced break drops
    the set (CR-024 §11.11), so it is seeded again there;
  - an identity per page for each obstacle, since the registry keys on layout managers;
  - CR-024's restart and edge rules at a page's top.
- Size: one to two weeks, given CR-024's history of gate rounds.
- docx4j's side is the same marker for A and B. A shape that A ignores, B counts.

**The rule is discontinuous at the edge** (§9, finding 7). Word clears a box whose top is 1pt below the margin (p4b-05),
which A ignores. A tolerance of about a line would cover p4b-04 and 05, not p4b-08. Design B needs no tolerance, so
none is proposed.

**Other limits:**
- **A shape outside the column,** in a page margin. Not read here: §3.2 counts by the vertical band alone. Design B
  would read it as CR-024 reads a body obstacle's.
- **A header's floating table.** Word clears it as it clears a shape (§10, p4b-16 and 17). docx4j keeps it in the
  region's flow today, so the header's text goes below it. Positioning it and marking it would be docx4j's change; the
  fork's side is the same.
- **Not measured:** tight and through wrapping, a footer in mode 15, and a shape relative to the page or the margin in
  a footer (findings §13.5). A page-relative header box mid-page is measured (p4b-08).
- **Not read by the walk:** `fox:transform` on a marked container, and a holder that is an `fo:inline-container` in a
  line. docx4j writes neither: its holder is a block child.
- **Side regions under `precedence="true"`** lie between the regions' rectangles, and so above a band's reach. docx4j
  writes no region-start or region-end.
- **Per-page measurement.** CR-018 measures once per master, and so does this.

## 7. Size

About three to three and a half days to a drop. Fable's review added half a day: the walk's origins, the reach-free
body rectangle and its tests.
- the recording, the walk and the reach in `MeasuredExtents`, with CR-045's body rectangle: a day and a half;
- the two guards of §3.5 and the capability: half a day;
- the fourteen tests, with §10's table-cell and square-room rules: a day;
- CI's command, the corpus render against the previous drop, and the hand-off: half a day.

## 8. Decisions for Jason

1. **The marker.**
   - Recommended: `fox:wrap`, given its meaning inside static content by this CR. It is one vocabulary with the body,
     and it brings the distances.
   - The alternative is an attribute of its own in the `docx4j:` namespace, by his rule of 2026-11-14 ("fox is
     appropriate for fop and for PRs fop might accept"). This hook is docx4j's, as CR-018's `fox:extent` is, though
     `fox:extent` predates the rule.
2. **Who decides what reaches the edge.**
   - Recommended: the fork (§3.2). It alone knows where the region's text ends and where the shape lands.
   - The alternative is that every marked band counts, and docx4j marks only those that reach.
3. **CR-045's margin-relative shapes.**
   - Recommended: they keep to the text's edges until Word's probe.
   - The alternative is that they follow the body as the shape moves it.
4. **Word's probes before the build.** Recommended: one round from docx4j-cc, covering:
   - a narrow box wrapped square at the header's top;
   - a header box placed below the margin;
   - distances on a header box;
   - a margin-relative shape on a page whose header has a wrapped box below the margin.

   The first two say whether design B is needed. The last settles decision 3.
5. **A Fable review before the build**, as CR-045 to CR-047 had. Recommended, since the walk mirrors the renderer's
   arithmetic and a slip there is silent.

### 8.6 Decided

Jason, 2026-11-16, in this session: "CR-048's §8 decisions: D1, D2, D4, D5 as recommended. D3: measure it."
1. **The marker:** `fox:wrap`, as §3.1 has it.
2. **Who decides what reaches the edge:** the fork, as §3.2 has it.
3. **CR-045:** measured before it is built. The fourth probe of §8.4 settles it, and §3.6 follows the reading. Until
   then, §3.6's recommendation stands as the default, not as a decision.
4. **Word's probes:** all four, from docx4j-cc, before the build. docx4j-cc agreed them the same day as the first step
   of docx4j CR-086 phase 4b, a round named cr086-phase4b. A header's floating table was suggested as a fifth case,
   if cheap (§2).
5. **A Fable review:** before the build. Done the same day, §9.

D3's measurement is in (§10): the text's edges. §3.6 is now that rule, not a default.

### 8.7 Decision 6, after Word's probes: design A now, or design B

Word treats a header's wrapped shape as an obstacle to the body wherever it lies (§10). Design A models a band that
reaches the body's edge: the shapes of 4a's round, a top-and-bottom box at the top at any width, a footer's shape, and
the distances. It leaves the rest as today (§6).
- **Recommended: A now**, about three to three and a half days, with B as a follow-up CR if the corpus calls for it.
  - docx4j's marker is the same for both. So B, when it comes, changes the fork alone.
  - A's recording, walk, guards and CR-045 rectangle are B's first half.
  - A's reach (half a day) is the only part B would replace.
  - What A leaves is today's output, so nothing A ships is worse than now.
- **B now**, one to two weeks, covers every probe of §10.
- **Either way, a count first, if Jason wants one:** docx4j-cc can count the corpora's wrapped header and footer shapes
  outside table cells, by class:
  - bands reaching the body's edge, which A models;
  - narrow square boxes at the top;
  - bands below the edge.

  That says what B would gain in the corpus. It need not hold A.

**Decided:** Jason, 2026-11-17, in this session: "D6: A as recommended". Design A is built now, and B is a follow-up CR
if the corpus calls for it.

**The gate** (docx4j-cc), on a drop:
- **The control** (docx4j writing no marker), against the baseline: 0 movers, events equal.
- **The candidate** (docx4j marking):
  - p4a-10, 11, 12, 44 and 46: the body's first line at Word's;
  - p4a-40, 41 and 43: the body's last line above the shape's top;
  - p4a-42 and 45 unchanged;
  - from §10, under design A:
    - p4b-03, 09, 10, 11 and 12 at Word's;
    - p4b-12 to 15 and 21's margin-relative box at the text's edge;
    - p4b-01, 02, 04 to 08, 18 and 19 unchanged, as today;
  - no corpus document moving but those with a marked shape, each read.

## 9. Fable's review, 2026-11-16

Jason's decision 5. It was a read-only reading against `2.12-docx4j.2` at c87353c5c, with nothing run. Each finding below
was checked against the code here. Findings 1 to 3 changed the design; 4 to 8 confirmed it or added limits.

1. **§3.6 didn't keep CR-045 on the text's edges, and the measurement misplaces a margin-relative shape.**
   - `marginYShift` prefers `Page.getBodyTop()` and `getBodyBottom()` wherever `docx4j:margin-box` is present
     (`BlockContainerLayoutManager`, lines 842 to 852). Those come from the body's viewport as laid out
     (`area.Page`, lines 164 to 167), so the reach would reach them whatever was done to the moves.
   - The measuring page is made with no extents (`PageSequenceLayoutManager` line 126, `layoutmgr.Page` line 55). So a
     `margin-y` container is shifted from the stated margins while measured, and from the edges when drawn.
   - Now §3.6: both forms come from one rectangle, chosen by decision 3's reading; a marked container with `margin-y`
     isn't counted.
2. **The walk's origin.**
   - An absolute viewport is placed from the graphics state that its nearest viewport or reference area established,
     not from the stacking position (`AbstractPathOrientedRenderer`, lines 597 to 690 and 741 to 744).
   - Table cells are reference areas positioned absolutely by a y offset (`RowPainter`, lines 475 to 481).
   - A container directly under the static content is placed from the region viewport's corner (line 118).
   - docx4j's holder makes the origin and the stacking position coincide, so test 1 can't catch a wrong walk.
   - Now §3.4 step 2, and test 8's five cases.
3. **The recorded height.**
   - An auto-height viewport is made with a BPD of 0 (`BlockContainerLayoutManager`, lines 999 to 1003) and grows by
     its content.
   - The body's obstacle takes `vpContentBPD`, which holds CR-024 §11.18's minimum (lines 551 to 558).
   - So a marked at-least frame would have had a shorter band in a header than in the body. Now §3.4 step 1 records
     the layout manager's height.
4. **The recording seam is clean.**
   - `measuring` is reachable from `BlockContainerLayoutManager`.
   - A measurement makes fresh layout managers, so masters don't share recordings.
   - Areas are added once (`LocalBreaker.doPhase3`).
5. **§3.5's two guards are the right two, and §2's account holds.** Now with where each goes. `hasPending()` is
   "registered and not started".
6. **A reach fits `MeasuredExtents` and `Page`.**
   - `adjust` is the one consumer of the extents.
   - The cache holds the `MeasuredExtents` object, so the reach travels with it to CR-017's fresh pages.
   - Column widths and `getLastPageIPD` read only the inline direction.
   - No constructor changes. Side regions under `precedence` are now noted in §6.
7. **§3.2's arithmetic matches Word's probes:** the header's body at 89.4, where Word's is 89.3 to 90.3, and the
   footer's foot at 641.9. The chain is defined once bands are taken in order of their tops. The rule is discontinuous
   at the edge, now in §6 with what the second probe decides.
8. **Others.**
   - No signature change reaches docx4j: `docx4j-export-fo` subclasses no layout manager since `fop/CR-031`.
   - Word mode's line areas need nothing.
   - `fox:transform` and an inline-level holder go unread; now in §6.

## 10. Word's probes: round cr086-phase4b, 2026-11-17

Jason ordered the round in docx4j-cc's session ("Run Word round cr086-phase4b"), as decision 4 asked.
- 21 probes, Word 16.0.20326.20318, all opened silently.
- Mode 12 unless stated; A4, 72pt margins, the header and footer at 35.4pt.
- The source is docx4j `CR-086-notes/phase0-findings.md` §15, read from the file here, uncommitted in docx4j's tree
  at the time.
- The control body's first line ends at 85.45, its top at 72. A line is 13.44pt.

1. **A narrow box at the header's top**, 144 by 54 at 35.4 to 89.4.
   - **Wrapped square** (p4b-01 VML, p4b-02 DrawingML): the body's lines run beside it. L01's two lines start at
     x 225.9 and 225.2, the box's right edge plus its 9pt distance, at their usual heights. L02 is back at x 72 below
     the box's foot.
   - **Top and bottom** (p4b-03): the body goes below it, its top at 90.25. The width is irrelevant.
2. **A header box below the margin: Word clears it wherever it is.**
   - At 80 to 134, the body's top is at 134.44: p4b-04 (VML, top and bottom), p4b-06 (VML, square, column-wide) and
     p4b-20 (mode 15). It is at 133.96 for p4b-07 (DrawingML).
   - At 73 to 127 (p4b-05), the body's top is at 127.72.
   - Relative to the page at 300 to 354 (p4b-08), L16 ends at 286.89 and L17 starts at 354.83. The lines skip the
     band mid-page, as they skip a body obstacle's.
3. **Distances, 12pt.**
   - **A header box** with distance after: the body's top is at 102.25 (VML, p4b-09) and 101.29 (DrawingML, p4b-10),
     against 90.25 and 89.29 without the distance.
   - **A footer box** with distance before (p4b-11): the last line ends at 622.74, against 636.2 without it, one line
     fewer.
   - The band includes the distances in both regions.
4. **A margin-relative shape** (decision 3).
   - It is at 72.0, the stated margin, under a wrapped header box at the top (p4b-12 VML, p4b-13 DrawingML) and under
     one below the margin (p4b-14).
   - Under four header lines ending at 102.49 (p4b-15), it is at 102.55, item 73's rule.
   - In mode 15 (p4b-21), the header's text goes below the box to 117.37 and the shape follows it, to 117.48.
   - So it keeps to the text's edges.
5. **A header's floating table**, one cell 54pt high: Word clears it as it clears a shape.
   - At the page's 35.4 (p4b-16), the body's top is at 89.77.
   - At its paragraph (p4b-17), the body's top is at 90.01.
   - The header's paragraph after it stays on its line (48.73).
6. **A box in a letterhead table's cell** (one row exactly 30pt; a 200 by 60 box wrapped top and bottom in cell 2;
   p4b-18 VML, p4b-19 DrawingML): the body is not moved by the box.
   - The body starts below the header's text, at 79.21.
   - Its first line runs under the box.

**What it changed here:**
- §3.2: a container in a table cell isn't counted, and a square band leaving room beside it isn't counted.
- §3.6: CR-045 is on the text's edges.
- §2's latent floating-table claim is retracted.
- §6: what design A leaves, and design B.
- §8.7: decision 6.

## 11. As built, 2026-11-17

Branch `CR-048-region-wrapped-shapes`, cut from `2.12-docx4j.2` at 4401c4b78, on Jason's decision 6 ("D6: A as
recommended"). It is §3 as revised by §9 and §10, with these particulars.

**The classes.**
- `layoutmgr.RegionShapes` (new).
  - It records each marked container once, by layout manager: its viewport, whether it is fixed, its height
    (`vpContentBPD` plus border and padding), its distances, `fox:wrap` and `fox:wrap-sides`.
  - Its walk places them, following `AbstractRenderer.renderBlocks` and `renderBlock`,
    `AbstractPathOrientedRenderer.renderReferenceArea` and `IFRenderer.renderBlockViewport`.
  - An absolute viewport takes the transform of its nearest viewport or reference area, and a fixed one the page's.
    A stacked viewport establishes `CTM(containingIP, currentBP) × its CTM`, a reference area its offsets and
    space-before. Plain blocks and lines advance the stacking.
- `PageSequenceLayoutManager`.
  - `measureRegion` sets the record while the region's static content is laid out.
  - `addBands` turns each placed container into a band from the region's anchored edge, in page coordinates from the
    measuring page's region and body viewports. Region-after's top is its foot less the extent.
  - `hasRoomBeside` is the square rule: with `fox:wrap-sides` both, either side at least `Obstacle.MIN_SEGMENT`;
    left, right or largest, that side at least `Obstacle.MIN_ROOM`. It reads room against the body's whole width.
- `BlockContainerLayoutManager`.
  - `recordRegionShape`, called in `addAreas` after `flush()`, while the viewport is alive.
  - `registerObstacle` returns for a container in static content.
- `fo.flow.BlockContainer`: `isInStaticContent()` and `isInTableCell()`, and `bind`'s walk stops at
  `fo:static-content`.
- `area.MeasuredExtents`.
  - `addBand(regionId, near, far)`.
  - `reach(edge, bands)`, a loop to a fixed point, so that a chain needs no sort.
  - `adjust` takes the reach for the body; `adjustText` leaves it out.
- `area.Page` computes CR-045's moves and its body top and bottom from `adjustText`. Without bands that is
  `adjust`'s rectangle, so nothing gated moves.
- `docx4j.Docx4jFop.REGION_WRAPPED_SHAPES`, the fortieth capability.

**What building it found.**
- **Relative positioning is out of the walk's reach.** FOP's layout never sets `Block.RELATIVE`, so §5 test 8's
  relatively positioned case can't arise. The walk follows the renderer's offsets for it all the same.
- **Room is read against the body's whole width,** not its columns.
- **In `rl-tb`, room is read as laid out.** With text on both sides, which is the default, the rule is the same mirrored.
  One-sided room in `rl-tb` is untested.

**Tests.** `RegionWrappedShapesTestCase`, 19 tests on Word's page of round cr086-phase4a: A4, 72pt margins, the header and
footer at 35.4pt. §5's fourteen are merged into them:

| §5 | test |
|---|---|
| 1 | `aBoxAtTheHeadersTopPutsTheBodyBelowIt`: 89.4 (Word 89.3 to 90.3), the header 16pt; square the same |
| 2 | `anUnmarkedBoxMovesNothing` |
| 3 | `aBandThatDoesNotReachTheEdgeMovesNothing` |
| 4 | `theDistancesGrowTheBand`: 101.4 (Word 101.29 to 102.25) |
| 5 | `aChainOfBands` |
| 6 | `aFootersFixedBoxBoundsTheBody`: 641.9, and 629.9 with a distance |
| 7 | `aFootersAbsoluteBoxIsPlacedFromTheRegionsTop` |
| 8 | `theWalkCountsSpaceBefore` (after and inside a spaced paragraph), `anAbsoluteContainerInAPlainBlockTakesTheNearestViewportsOrigin`, `aContainerDirectlyInTheRegionIgnoresItsPadding`, `anAutoHeightContainerKeepsItsMinimum`, `aBoxInATableCellIsNotCounted` |
| 9 | `eachPageSequenceIsMeasuredOnItsOwn` |
| 10 | `aRegionNotMeasuredIsUnchanged` |
| 11 | `inAHeaderTheMarkerIsNoObstacle`: `hasObstacles()` false and nothing pending, measured or not; a body container still an obstacle |
| 12 | `aBoxWithMarginYIsNotCounted`, `aMarginRelativeShapeKeepsToTheTextsEdge` (72 under a body at 89.4, with and without `margin-box`) |
| 13 | `theCapabilityIsAdvertised`, and `Docx4jHooksTestCase` at 40 |
| 14 | `aNarrowSquareBoxIsNotCountedATopAndBottomOneIs`, with `fox:wrap-sides` right and left |

**CI's command** (`mvn -B package checkstyle:check spotbugs:check`): 4247 tests, 0 failures, 5 skipped; checkstyle 0;
spotbugs 0. A first run found two lines over 120 characters, now rewrapped.

**Drop r92**, at `~/fop-renderers/r92-CR-048-83d1e75a7/`:
- core sha256 d5bd5498...: the build of 83d1e75a7's code;
- util and events: r91's, carried from r90.
- The core jar holds `RegionShapes`, and `Docx4jFop` reports 40 capabilities, `region-wrapped-shapes` among them.

**Corpus, r92 against r91** (the 556 documents of the four corpora, b485's FOs, through RenderFo on r92's classpath):
- every one rendered with exit 0, the renderer line naming 40 hooks;
- the PDFs byte for byte r91's, but for dates and IDs: 556 the same.
No corpus FO carries `fox:wrap` in static content (§2), so nothing reaches the new path. The guards change nothing that
docx4j writes.

**Checked that the tests can fail:**
- On `2.12-docx4j.2`'s main code, 13 of the 19 fail. The other six pin what doesn't move, and the capability.
- Four mutations of the walk are each caught:
  - an absolute container placed at the stacking position;
  - the region's padding in the origin;
  - the area's height in place of the layout manager's;
  - a plain block's space-before dropped. The first version of `theWalkCountsSpaceBefore` missed this one, because the
    stacking after a spaced block counts the space anyway. So the holder inside the spaced paragraph was added.

**Gate, control: PASS** (docx4j-cc, 2026-11-17).
- b520 is docx4j HEAD 4a009ee45, writing no marker, on r92. Its comparison is b519, the same classes on r91.
- Over the four corpora and the probes: 0 movers, every event class equal.
- The drop's three jar hashes matched.
- The scoreboard's renderer line names 40 hooks, `region-wrapped-shapes` among them.
- It is recorded in Enterprise `attempts.md`, uncommitted there.

**The candidate** is docx4j CR-086 phase 4b marking header and footer shapes. It is not built yet, and needs Jason's
word in docx4j-cc's session.

**Gate, candidate: PASS** (docx4j-cc, 2026-11-17). Jason gave the word for docx4j CR-086 phase 4b in that session.
- **What docx4j writes** (97a318f39, VERSION_17_3_7), on `region-wrapped-shapes` with measured extents:
  - It marks a header's or footer's shape wrapped square or top and bottom, with `fox:wrap`, its sides and its
    distances. There is no inset adjustment, since the band includes padding.
  - The shape is positioned so that it takes no room in its region.
  - It doesn't mark a shape in a table cell, a margin-relative one, a mode 15 header's, a band docx4j estimates
    doesn't reach the body's edge, or one after a table in the region.
  - A footer's shape that would run off the page is fixed with its foot at the page's foot, and a header's that would
    start above the page is fixed at the page's top. Word's round cr086-phase4b2 confirmed the header rule.
- **The gates:**
  - b521 (without the header's move down) against b520: 0 movers, events equal.
  - b523 (as committed) against b520: one mover, 15_fr-BE_num_tbl_12363 in real2 and real-c2. Its page 1 body went
    from 37.4pt high to within 2pt of Word's. Its line parity went 0.9380 to 0.9351, from pages 2 and 3, which are off
    for another reason. Events equal; the probes' scoreboard unchanged.
- **The probes on r92:**
  - the header's bands at Word's to 0.7pt;
  - the footers line for line;
  - p4b-12's margin-relative box at 72, on the text's edge as Word's;
  - p4b-01 and 02, the narrow square box, as designed: no line beside it under design A.
- **docx4j's load survey:** 397 documents with wrapped header or footer shapes, 74 marked, 7 moved. All seven are
  letterhead banners wrapped square across the column, each consistent with Word's rule.
- Recorded in Enterprise `attempts.md` at 349bea1.
