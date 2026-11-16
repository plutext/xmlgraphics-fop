# CR-048: a header's or footer's wrapped shape in the measured extents

- **Status:** DRAFTED 2026-11-16. §8 DECIDED by Jason the same day (§8.6), nothing built.
  - Word's probes (§8.4) and a Fable review (§8.5) come first.
  - The build then needs his word here.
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
`mso-wrap-distance-top`/`-bottom`, 12pt) and p4a-48 (DrawingML `distT`/`distB`). This was not measured in a header or
footer.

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
- **docx4j doesn't write it there today, with one latent exception** (docx4j-cc, 2026-11-16).
  - b517's FOs (docx4j 6ba966dfc on r91), 556 across the four corpora, have no `fox:wrap` inside static content.
  - Text boxes, groups, pictures and frames get it in the body only.
  - `WordLayoutFixups.anchorFloatingTable` can mark a page-anchored floating table without asking where it is, so a
    header's or footer's floating table could carry it. No corpus document has one. docx4j guards that path itself,
    ahead of this CR.
  - So §3.5's guards move nothing that docx4j writes.

## 3. The change

### 3.1 The marker

`fox:wrap` on an absolutely positioned or fixed `fo:block-container` inside `fo:static-content`, for a region that
carries `fox:extent="measured"`. Any value but `none` marks the container. `fox:wrap-distances` (before, after, start,
end) grows its band, as in the body. `fox:wrap-sides` is not read.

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
Word's rule in the body is that the lines meeting the band go below it (findings §13.1), and a region's extent can't
express that. §6 lists this case with the others that are not measured.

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

1. **Recording.** While `measureRegion` runs, a marked container's `BlockContainerLayoutManager` records its viewport
   area and its distances in the measuring context. It registers no obstacle.
2. **The walk.** After the layout, a walk of the scratch block's areas finds each recorded area's rectangle. It uses
   the path-oriented renderer's arithmetic (`AbstractPathOrientedRenderer.renderBlockViewport`,
   `AbstractRenderer.renderBlocks` and `renderBlock`):
   - stacked blocks advance by their allocation, after their space-before;
   - a stacked viewport's content rectangle, or a reference area's, is the origin for what it holds;
   - an absolute viewport sits at its offsets from that origin, less its border and padding before.

   The scratch block has no border or padding of the region's, so the region's border and padding before are added,
   as `measureRegion` already adds them to the extent.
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

### 3.6 `fop/CR-045` (item 73)

`Page.getBodyTopMove` and `getBodyBottomMove` read the body's rectangle as `MeasuredExtents.adjust` gives it. With the
reach in `adjust`, a shape positioned relative to the margin would follow the body as the header's shape moved it.
- Item 73's rule is Word's against "the header's bottom", measured with headers of text.
- Whether a wrapped shape moves Word's margin box is not measured.
- Recommended: keep CR-045 on the text's edges, so that nothing gated moves, until a probe says otherwise (§8,
  decision 3).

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
8. **A holder after two header paragraphs**, one of them with `space-before`, and one relatively positioned. This
   checks the walk.
9. **Two masters with different marked headers:** each measured on its own (CR-018 test 3's shape).
10. **A marked container in a region not measured:** nothing changes.
11. **Side effects.** A marked header in a page-sequence whose body has no obstacle. `PageSequence.hasObstacles()`
    stays false and the registry stays empty. The body's lines are the same as without the marker, but for the edge.
    A test case class, since a layout test can't read either.
12. **CR-045** under a marked header, as decision 3 settles.
13. **The capability count:** 40.

## 6. Not addressed, and what Word hasn't shown

- **A band that doesn't reach the body's edge.** Word's rule in the body is that lines meeting the band go below it.
  The general answer is design B: a region's marked shapes as obstacles on every page made with the master, through
  CR-024's machinery. That is larger, one to two weeks, given CR-024's history. Worth doing only if Word's probes and
  the corpus show such shapes.
- **A narrow shape wrapped square.** The probes' shapes span the column. With room beside a narrow one, Word may run
  the body's text beside it, as in the body (CR-024 phase B). §3.2 would move the body below it. docx4j can leave such
  a shape unmarked until a probe says.
- **A shape outside the column**, in a page margin. Not read here: §3.2 counts by the vertical band alone. docx4j
  decides what to mark.
- Distances in a header or footer, tight and through wrapping, a footer in mode 15, and a shape relative to the page or
  the margin in a header or footer (findings §13.5).
- **Per-page measurement.** CR-018 measures once per master, and so does this.

## 7. Size

About two and a half to three days to a drop:
- the recording, the walk and the reach in `MeasuredExtents`: a day;
- the two guards of §3.5 and the capability: half a day;
- the thirteen tests: a day;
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
5. **A Fable review:** before the build, §9 when it is in.

**The gate** (docx4j-cc), on a drop:
- **The control** (docx4j writing no marker), against the baseline: 0 movers, events equal.
- **The candidate** (docx4j marking):
  - p4a-10, 11, 12, 44 and 46: the body's first line at Word's;
  - p4a-40, 41 and 43: the body's last line above the shape's top;
  - p4a-42 and 45 unchanged;
  - no corpus document moving but those with a marked shape, each read.
