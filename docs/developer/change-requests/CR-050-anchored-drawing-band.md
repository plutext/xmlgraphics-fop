# CR-050: an anchored drawing's band, placed once and kept below the top margin

- **Status:** MERGED to `2.12-docx4j.2` by fast-forward at 16e1f6e39 on 2026-11-18, on Jason's word ("yes"), after
  docx4j-cc's gates on drop r97 (952df3e7b; b534 and b535, §15). RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).
  - §16, the follow-up (an overlapping pair stacked; allowOverlap), was merged at adda172dc on 2026-11-18 after the
    gates on r99 (b539, b540). The
  first drop was r94 (6db117ba2, §11); r95 fixed a span fault the gate found (§12); r96 and r97 measure from the
  paragraph's top and its share (§13, §14).
  - Ordered 2026-11-18: Jason, "CR-050 §8 decisions as recommended" (§8.5).
  - Fable's review is in (§9), and so is Word's round cr050-probes (§10). Both revised §3 and §5 to §7: square wrap
    is in, the clamp's edge is the body's top as laid out, a paragraph's drawings settle in turn, and the page's
    first line needs a restart the breaker lacked.
  - Next: docx4j-cc's gate on r94, then the merge on Jason's word.
- **Requested:** docx4j-cc raised Enterprise items 78 and 79 (Enterprise ecd63cb) from docx4j CR-082's Word round
  anchor-top. Jason in that session: "raise it with the fork session".
- **Serves:** Enterprise CR-001 §6.6 items 78 and 79. It touches item 10 and CR-024's obstacles (§3).
- **Capability:** a new one, `anchored-drawing-band` (proposed), the 41st. docx4j writes the marker only where the fork
  reports it.
- **Upstream:** none. Word's rule, a docx4j hook.
- **Registry:** `fop/CR-050`, in_progress (docx4j-portfolio's `tasks.yaml`).

## 1. What Word does

These come from docx4j-cc's round anchor-top (bridge 157341a), probes an01 to an09: mode 15, a 544pt page, margins
36pt, a 12pt label paragraph, then the anchor's paragraph. The source is docx4j `CR-082-notes/phase1-findings.md` §5
and Enterprise items 78 and 79. The positions below were re-read here from Word's PDFs, in points from the page's top:

| probe | drawing, anchor, wrap | Word's drawing | label line | anchor paragraph |
|---|---|---|---|---|
| an01 | picture 200 x 100, paragraph +0, stated effect t=103, top and bottom | 139 | 240 to 252 | 264 |
| an02 | picture, paragraph +0, t=6, top and bottom | 48 | 149 to 161 | 173 |
| an03 | picture, paragraph +0, t=20; the label two lines | 60 | 149 to 173 | 197 |
| an04 | picture, page +10, top and bottom | 10 | 111 to 123 | 135 |
| an05 | picture, paragraph -30, nothing stated, top and bottom | 36 | 137 to 149 | 161 |
| an06 | picture, paragraph -30, no wrap | 18 | 37 to 49, unmoved | 61 |
| an07 | WordArt turned, paragraph +0, no wrap | | unmoved | |
| an08 | WordArt turned, margin +0, top and bottom | | pushed (224) | |
| an09 | WordArt 432 x 72 unturned, paragraph +0, t=20, top and bottom | about 56 (box 59.5) | 129 to 141 | 153 |

**Word's rule, read from these and from round cr050-probes (§10):**
1. **Placed once (item 78's ground).** A wrapped drawing anchored in its paragraph is placed from where that
   paragraph lies before the drawing's own band applies. In an02 the label then goes below the band and the
   paragraph after it, but the drawing stays at 48. It doesn't follow its paragraph down.
   - Several drawings in one paragraph are placed in turn, in document order. Each is placed from where the
     paragraph lies after the bands placed before it, and none moves again (§10, c08 and c09).
2. **Kept below the top of the body (item 78).** Relative to its paragraph, its box's top less its stated effect
   extent's top is moved down to the body's top where it would be above it: an01 at 36 + 103, an05 at 36, an09 at
   about 56.
   - The edge is the body's top as laid out, below a header that runs past the margin (§10, c06 and c07).
   - The wrap distance doesn't count (c04 and c05).
   - Square wrap is clamped too (c01 to c03).
   - Not for no wrap (an06, an07), nor relative to the page or the margin (an04, an08).
3. **Every line meeting its band goes below it (item 79),** before its anchor or after: the label in an01 to an05,
   an08 and an09.
   - With square wrap, the lines meeting the band go beside it, the label included (§10, c01 to c03).

## 2. What the fork does now

Reproduced here on r93's code (2.12-docx4j.2, CR-049 merged), with FOs in docx4j's obstacle form: a zero-height holder
in the anchor paragraph holding a positioned container with `fox:wrap="top-and-bottom"`. Tools are in this session's
scratchpad, `cr050/`.

| shape | the fork | Word |
|---|---|---|
| paragraph +0, distance before 6 (an02) | label 37.4, drawing about 148, anchor 149 | label 149, drawing 48, anchor 161 |
| paragraph -30 (an05) | label 37.4, drawing about 88, anchor 119 | label 137, drawing 36, anchor 161 |
| page +10, fixed (an04) | label 37.4, drawing 10, anchor 111 | label 111, drawing 10, anchor 135 |

docx4j-cc's marked FOs of both rounds, rendered here on r93 through docx4j's `RenderFo`, read the same way. Every
label stays at the body's top. Each paragraph-anchored top-and-bottom drawing is dragged down with its holder: an01 to
an03 and c04 at 148, an05 and c05 at 88, c06 at 178, c07 at 118. The square ones stay at their offset from the
paragraph, unclamped: c01 and c03 at 48, c02 at 18.

**Two faults:**
- **No line before the anchor moves.** The label stays even where the band covers it, for an anchored band and for a
  page-anchored one. CR-024 §10.1's restart from the page's first break was meant for a band starting above the
  current position. Its rules for a band at the page's top come from frames: §11.15's test case 21, "nothing moves",
  read from Word on 5218's frames, and a pending band wholly above the next line given up.
  - Traced (§9, finding 1): at a list that begins at the page's top, `PageBreakingAlgorithm.armObstacleHeldBy` reads
    the page again from the list's start, but never takes the page's top as the edge. The list's start node is no
    break, so the edge is the first legal break after which a line crosses the band's top, after the label.
- **A drawing whose band starts at or above its holder is dragged down with it.** The band pushes the anchor
  paragraph's first line, and with it the zero-height holder, below the band. The drawing is placed from the holder,
  so it ends up over its own paragraph's text.

  This is why docx4j's writer uses the obstacle path only where the band starts a line or more below the paragraph's
  top (`anchorImage`, `off - distT >= linePitch`). Otherwise it reserves the band in the flow at the paragraph,
  which leaves the label and can't clamp.

## 3. The design

Revised after Fable's review (§9) and Word's round cr050-probes (§10).

**A marker for Word's drawing rule:** `docx4j:anchored-band="word"` on a positioned `fo:block-container` with
`fox:wrap`. docx4j writes it on wrapped drawings (pictures, shapes, WordArt, text boxes), never on frames. So CR-024's
frame rules, its test case 21 among them, stay as they are. The marker is ignored on a container in a table cell,
whose layout managers are made again (§9, finding 7).

1. **Settled once, in turn.**
   - A marked container anchored in its paragraph (absolute) is settled where its holder lies when it is first armed.
     Its row in the flow, and the page it lies on, are recorded on its `Obstacle` there.
   - Marked obstacles settle one at a time, in the list's order. One is armed only in a reading where every marked
     obstacle before it on the page is settled and its band applied. The first page's scan (`scanObstaclesOfFirstPage`)
     arms no marked obstacle after the first unsettled one; each later one is met again by `handleBox` after the
     restart that applies the one before (§9, finding 4; §10, c08 and c09). docx4j writes a paragraph's drawings in
     document order.
   - A settled row doesn't move again. `moveAnchoredBands`, `deferUnreadAnchoredBands` and `placeUnreadBand` skip it:
     §13.9 item 3's move with the holder stays for unmarked bands.
   - It is drawn at the settled position. At `addAreas` the viewport is made a fixed one, x the column's start edge
     on the page plus its left, y the body's top on the page plus the settled flow y (§9, finding 6). Where its holder
     has landed on another page than the settled one, it is drawn at the holder, as today (§6).
2. **Kept below the top of the body.**
   - `docx4j:top-clamp="<length>"`, the drawing's stated effect extent's top. Where the box's top less that length
     lies above the flow's top, the box and its band move down by the difference:
     `shift = max(0, clamp - boxTopInFlow)`, before the row is made.
   - The flow's top is the body's top as laid out, CR-018's measured extents included, so the clamp needs no page
     value (§9, finding 3; §10, c06 and c07).
   - It is applied where an obstacle is first armed and where a deferred one is taken up (`takeDeferredObstacle`).
   - docx4j writes it only for a drawing relative to its paragraph. The band's wrap distances are not part of it
     (§10, c04 and c05).
3. **Every line meeting the band goes below it, or beside it for square wrap.**
   - Where a marked band starts above the current position, the breaker reads again from the page's first break with
     the band registered, as §10.1 intended.
   - At a list that begins at the page's top, where the first line's text crosses a marked band's top, the page's top
     is the edge (`takePageTopEdge`). `PageBreaker.handleFloatLayout` gains the restart for that edge: the flow's first
     block read again from its start, at block level, as CR-034's split edge does (§9, finding 2).
   - For a marked page-anchored container (fixed) it is the same: an04 and an08.
   - The "nothing moves" of test case 21 stays for unmarked bands.
4. **Both modes; top and bottom, and square.** A marked square band takes the clamp and the page-top edge, and the
   lines meeting it are narrowed beside it, by CR-024's segments, not cleared (§10, c01 to c03).

**What docx4j would write**, on the capability:
- A wrapped drawing relative to its paragraph, top and bottom or square, takes the obstacle path whatever its offset
  (no longer only a line or more below the paragraph's top). It carries the marker and `docx4j:top-clamp`, its
  stated effect top.
- One relative to the page or the margin carries the marker without the clamp.
- A paragraph's drawings in document order.
- No wrap and frames: as today.

## 4. Capability

`Docx4jFop.ANCHORED_DRAWING_BAND = "anchored-drawing-band"` (proposed), the 41st. Without it docx4j keeps its
reservation in the flow, as today.

## 5. Tests

On a page shaped like the rounds': 544pt, margins 36, a 12pt label, then the anchor paragraph. Each case asserts the
drawing's viewport on the page as well as the lines (§9, finding 10): drawing it at its holder passes every test of
lines alone.
1. **an02's shape:** the label goes below the band, the drawing stays at 48, and the anchor paragraph follows the
   label.
2. **an01's and an05's:** clamped to 36 + the clamp. The label goes below the clamped band.
3. **an03's:** a two-line label goes below whole.
4. **an04's, page-anchored:** the label goes below.
5. **c01 to c03's, square:** clamped where Word clamps, the label and the anchor paragraph beside the band.
6. **c04's and c05's:** a wrap distance with the clamp. The clamp ignores it, the band keeps it.
7. **c06's and c07's:** a header past the margin. The clamp is to the body's top as laid out.
8. **c08's and c09's:** two marked drawings in one paragraph, settled in turn. The first stays where it settled, and
   the second's band moves the label again in c09.
9. **Unmarked bands** of each shape: as today, test case 21 included.
10. **No wrap, marked:** nothing moves, and no clamp. A guard only: `registerObstacle` registers nothing for no wrap.
11. **A marked band crossing the page's foot:** CR-024 §13.9's deferral, with the drawing settled once on the page
    it lands on.
12. **A holder pushed to the next page** by its own band: drawn at the holder (§6).
13. **Word mode and FOP's own managers.**
14. **The capability count:** 41.

docx4j-cc's marked FOs of both rounds are the corpus reproducers: `~/fop-session-tools/2026-11-18-cr050/`,
`docx4j-fos-anchor-top/` and `docx4j-fos-cr050-probes/`.

## 6. Not measured, and limits

- **The clamp's edge in a later column,** and under a header's wrapped shape (CR-048 §3.3), which moves the same flow
  top: unmeasured.
- **A drawing on a page after its anchor's line,** where its own band pushes the anchor paragraph past the foot: drawn
  at its holder, as today. What Word does is unmeasured.
- **A marked band met in a float's list after a page break** is given up there, as an unmarked one is
  (`armObstacleHeldBy`, the `handlingFloat()` branch): no restart, no clamp, drawn at its holder (§9, finding 9).
- **A turned shape's band** (an08): docx4j's FO states the unturned box as the band, so the fork's label would go to
  108, not Word's 224. The band of a turned shape is the writer's to state (§9, finding 8).
- **Table cells:** the marker is ignored there.
- **A retained space-before below a band** (§11 item 5): measured, Word's (§13): a paragraph moved below a band keeps
  its space-before, at the page's top and in both modes.
- **A drawing's origin and a pushed paragraph's space** (§13, §14): measured, Word's, for marked drawings. The
  paragraph's share of the gap is its space-before less the space-after before it.
- **A retained space-before mid-page** (§14): a block read again after a band's edge mid-page loses a retained
  (`conditionality="retain"`) space-before, so it lies at the band's foot. That is CR-024's restart, for side floats
  and unmarked bands too. docx4j writes retain only on a paragraph at a page's top, where nothing precedes it.
- **Frames:** unmarked, CR-024's. Whether Word keeps the share below a frame is unmeasured. docx4j-cc has the frame round
  (f00 to f02) for Jason's word; if Word keeps it, it is a fork CR of its own against CR-024.
- **A list that can't be read again from its start** (§11 item 4): one begun inside a flow child, after a nested
  block's break-before, or a restart that carried a non-restartable manager's elements over, takes no edge at its
  start, and its band is CR-024's.

## 7. Size

Six to eight days to a drop (§9, finding 10):
- the settle-once state, the settle order and the first-page scan: a day and a half;
- the page-top edge at a list's start, and `handleFloatLayout`'s restart for it: two days;
- the clamp at both arming sites: half a day;
- drawing a settled container as a fixed one: a day;
- square wrap through the same paths: half a day;
- the tests and CI: a day and a half;
- the corpus render against r93 and the hand-off: half a day.

## 8. Decisions for Jason

1. **Take it on now.** Recommended. It is the last of round anchor-top's findings, and docx4j has no workaround.
2. **The marker.** Recommended: `docx4j:anchored-band="word"` with `docx4j:top-clamp`, in the `docx4j:` namespace by
   his rule of 2026-11-14, since it is Word's rule and not a FOP one.
3. **Word's probes first.** Recommended: one small round from docx4j-cc, in parallel with the build, not before it:
   - square wrap, for both rules;
   - a distT with an effect extent;
   - a header that runs past the margin;
   - two drawings in one paragraph.
4. **A Fable review before the build.** Recommended, since it changes how CR-024's obstacles are taken up again.

### 8.5 Decided

Jason, 2026-11-18, in this session: "CR-050 §8 decisions as recommended".
1. **Taken on now.**
2. **The marker:** `docx4j:anchored-band="word"` with `docx4j:top-clamp`, in the `docx4j:` namespace.
3. **Word's probes in parallel, not blocking:** square wrap, a distT with an effect extent, a header running past the
   margin, two drawings in one paragraph. docx4j-cc runs them once the bridge's pause for the VM's dry run ends.
4. **A Fable review before the build.**

docx4j-cc confirmed on 2026-11-18 that frames keep 5218's "nothing moves" and docx4j won't mark them. It will send
the FOs for an01 to an09 in the marked obstacle form from a scratch build of its writer change.

## 9. Fable's review, 2026-11-18

Jason's decision 4. It was a read-only reading against `2.12-docx4j.2` at d0b460234, with nothing run, given round
cr050-probes' provisional numbers partway through. Each finding below was checked against the code here. Findings 1
to 6 changed the design; 7 to 10 confirmed it, added limits or resized it.

1. **The rule that keeps the label is traced.**
   - `armObstacleHeldBy` (`PageBreakingAlgorithm`, lines 1009 to 1023) takes the page's top as the edge
     (`takePageTopEdge`) only for a band covering the page's top in a list that begins mid-sequence
     (`pageStart.line > 0`).
   - At a list's start (`pageStart.line == 0`, the page's top here) it reads again from the list's start instead.
     The edge is then the first legal break after which a line crosses the band's top (`considerLegalBreak`), and the
     start node is no break (`rewindRequested`). So the edge falls after the label, and the clearance pushes only the
     anchor paragraph and its holder: §2's table exactly. an04's fixed band takes the same branch.
   - 7bf13d689's give-up of a band above every line doesn't fire here, and test case 21 is that give-up's shape. So a
     change confined to marked bands leaves it alone.
   - Now §3.3: at a list that begins at the page's top, the page's top is a marked band's edge.
2. **That edge needs a restart the breaker lacks.**
   - `takePageTopEdge` makes the edge node at the page start's position, which at the list's start is its first
     element. `PageBreaker.handleFloatLayout` (lines 1514 to 1516) throws `UnsupportedOperationException` unless the
     edge's position is a `SpaceHandlingBreakPosition`.
   - §11.2 built the page-top edge for a real break node, and §11.5 for a forced break.
   - Now §3.3: a branch reads the flow's first block again from its start, at block level (CR-034's split-edge form),
     so that docx4j's line manager isn't restarted inside a paragraph (§11.5's lesson). Both modes go through it.
   - Unsettled by reading: what `getElement(0)` is where the list opens with elements ignored at its start.
3. **The clamp needs no page value.**
   - The breaker's flow heights are measured from the body's top as laid out: `columnGeometryInPage`
     (`PageSequenceLayoutManager`, lines 695 to 709) reads the region-body viewport, which CR-018's measured extents
     have already moved.
   - So the clamp is a shift in flow coordinates. c06: the box at flow 12, clamp 103, so a shift of 91, at page
     66 + 103 = 169, Word's. c07: 12 - 30 = -18, shifted 18, at page 66, Word's.
   - Now §3.2, applied at both arming sites. A header's wrapped shape (CR-048) moves the same zero, unmeasured (§6).
4. **The settle order against the first page's scan.**
   - `scanObstaclesOfFirstPage` (lines 783 to 817) arms every obstacle whose holder lies on the first page, where it
     lies in the first reading. c09's two drawings would both be armed at flow 12: the second at page 48 where Word's
     is at 178.
   - `moveAnchoredBands` (lines 664 to 692) moves an anchored row with its holder but would not clamp it again.
   - Now §3.1: marked obstacles settle in turn, and a settled row doesn't move. A band that begins above its holder
     (bandTop below 0) is already outside `moveAnchoredBands` today.
5. **Square wrap is in scope, through the same two paths.**
   - c01 to c03 (§10). The page-top edge and the clamp are what square lacks. Its lines beside the band come from
     `Obstacle.intrusionsIn` and CR-024 phase B's segments, unchanged. `continueBesideObstacles` already narrows from
     an edge at the page's top.
   - Now §3.4.
6. **Drawing at the settled position: a fixed viewport.**
   - An absolute viewport is placed from the graphics state of its nearest viewport (`AbstractPathOrientedRenderer`,
     lines 603 to 615); the holder is a block-container, so the drawing follows it. A fixed one breaks out to the page
     (`breakOutOfStateStack`, line 605).
   - So at `addAreas` (`BlockContainerLayoutManager`, lines 1052 to 1073) a settled container is made fixed, at the
     column's start plus its left and the body's top plus its settled flow y.
   - Keeping it absolute and taking off the holder's own position would depend on its space-before, borders and the
     flow's progress, as `topSpaceGivenBack` does, and is fragile.
   - Now §3.1, and the limit where the holder lands on another page (§6).
7. **The settled state survives a restart.**
   - An edge's restart resets the flow's layout managers (`AbstractLayoutManager.reset`) without making new ones, and
     `ObstacleRegistry.register` keeps the first registration for a layout manager. So an `Obstacle`'s state lasts.
   - A table cell's managers are made again (`TableCellLayoutManager`). The review proposed keying the registry by FO.
     Not adopted: it would change what an unmarked obstacle in a cell does today. The marker is ignored in a cell
     instead (`BlockContainer.isInTableCell`), §3.
8. **an08 is no test of the fork from docx4j's FO.**
   - docx4j writes it as a fixed 432 x 72 box at the margin's top with `docx4j:margin-y="top"`, the turned WordArt in
     an inner absolute child that registers nothing. The band is the unturned box, 36 to 108, so the fork's label
     would go to 108 where Word's is 224.
   - CR-045's `margin-y` and the clamp both read the body as laid out and don't conflict.
   - Now a limit in §6.
9. **A marked band met in a float's list after a page break is given up.** `armObstacleHeldBy`'s `handlingFloat()`
   branch starts it with no row. A limit, §6.
10. **Tests and size.**
    - Missing from §5: square, a distance with the clamp, a header past the margin, two drawings, an03's two-line
      label, a holder pushed to the next page, and the viewport's position: a drawing left at its holder passes every
      test of lines alone. Test 5 (no wrap, marked) checks nothing, since `registerObstacle` registers nothing for no
      wrap: kept as a guard.
    - The capability count of 41 is right.
    - Four to six days assumed §10.1's machinery reached the page's first line and left square out. Six to eight is
      honest. Now §5 and §7.

**Confirmed sound:** the marker's namespace; the clamp leaving out the distances, the band still beginning at the box
less its distance before (`Obstacle.getBandTop`); the foot deferral as the path for a band crossing the foot, the clamp
applied there too; widows and orphans untouched, the page-top edge lying before the paragraph, so an03's two-line label
goes below whole as Word's does; fixed obstacles found by the same scan.

**Not settled by reading:** `getElement(0)` at a list that opens with ignored elements (finding 2); whether
`contentWithin`'s deferral misfires for a marked fixed band clamped near the foot.

## 10. Word's round cr050-probes, 2026-11-18

Decision 3's round, run by docx4j-cc (Word 16.0.20326, bridge 958f35f, all nine opened silently; the builder is docx4j
`CR-082-notes/build_cr050.py`). The setup is anchor-top's: a 544pt page, margins 36, a 12pt label, then the anchor's
paragraph, each picture 200 x 100 and relative to its paragraph. Word's PDFs (`bridge/portfolio/c01-...` to
`c09-...`) were re-read here: the pictures' boxes are as docx4j-cc gave them, and the lines' tops within the two
readers' difference. "Lines" are the line boxes' tops.

| probe | drawing | Word's picture | lines |
|---|---|---|---|
| c01 | square, +0, stated t=103 | 139 = 36 + 103 | label beside, at x 236; anchor paragraph beside |
| c02 | square, -30, nothing stated | 36 | label beside, at x 236 |
| c03 | square, +0, t=6 | 48, no clamp | label beside, at x 236 |
| c04 | top and bottom, distT 20, t=20, +0 | 56 = 36 + 20 | label below the band, 156 |
| c05 | top and bottom, distT 20, -30 | 36 | label 136 |
| c06 | a header of four exact 12pt lines from 18, its foot at 66; top and bottom, +0, t=103 | 169 = 66 + 103 | label 269 |
| c07 | the same header, -30 | 66 | label 166 |
| c08 | two, top and bottom: A +0 t=103; B +150 at x 240 | A 139, B 401 | label 239, anchor 251 |
| c09 | two, top and bottom, +0: A t=30 at x 0; B t=60 at x 240 | A 66, B 178 | label 278, anchor 290 |

**What it shows:**
1. **Square wrap clamps too,** and the lines its band meets go beside it, the preceding paragraph's label included
   (c01 to c03). CR-050 §3.4 as first written, a marked square band treated as unmarked, is withdrawn.
2. **The clamp is the stated effect top alone,** not the wrap distance: c04 at 56, not 76; c05 at 36.
3. **The clamp's edge is the body's real top,** below a header that runs past the margin (c06 and c07, at 66), not
   the stated margin.
4. **A paragraph's drawings are placed in turn,** each from where the paragraph lies after the bands placed before
   it, then clamped, and none moves again:
   - c08: B at 401 = 251, the paragraph after A's band, + 150. Placed first, B would be at 198, its band meeting
     neither the label nor the paragraph; so the order is A's first.
   - c09: A clamped to 66, its band 36 to 166 moving the label to 166 and the paragraph to 178. B at 178; its band,
     118 to 278, moves the label again, to 278, and A stays at 66.
   - docx4j's writer puts each anchor wrapper at the paragraph's start, so a paragraph's drawings come out in reverse.
     Its writer change keeps document order, and the c08 and c09 FOs were rewritten so.

docx4j-cc wrote the marked FOs from a scratch build (`docx4j-fos-cr050-probes/`, its README): c01 to c03 as the
paragraph-anchored line-segments obstacle (`fox:wrap="square"`, `fox:wrap-sides="both"`), c04 to c07 top and bottom,
c06 and c07 with the header as docx4j writes it today. On r93 the label stays at the body's top in each. c06 and c07's
body starts at 66 there, the measured extents' edge Word clamps to.

## 11. As built, 2026-11-18

Branch `CR-050-anchored-drawing-band`, cut from `2.12-docx4j.2` at dae465776; code 6db117ba2. Drop r94 is at
`~/fop-renderers/r94-CR-050-6db117ba2/` (core sha256 f9c8aaf3...; version `2.12-docx4j.2-SNAPSHOT`, 41 capabilities).

**The trace (§2, §9 finding 1), confirmed by running.** On r93 the breaker's debug log for an02 reads "Obstacle armed
... band 6000..112000 in list ... read again from 0": the list's start, which is no break, so the edge fell after the
label.

**What was built:**
1. **The marker** (`BlockContainerLayoutManager.markWordBand`): `docx4j:anchored-band="word"`, and on an absolute
   container `docx4j:top-clamp`, one length of 0 or more (a warning and no clamp otherwise). Ignored in a table cell.
   `Obstacle` carries the mark, the clamp and the settled place.
2. **The clamp** (`Obstacle.clampShift`): `max(0, clamp - (holder + top))` in the page's flow, applied in
   `armObstacleHeldBy` before the band is used and again in `takeDeferredObstacle` on the page the paragraph lands on.
   The deferral keeps the band's top unclamped, so the clamp isn't taken twice.
3. **Settled once** (`settleWordBand`): where an anchored drawing's row is made, its box's place on that page is
   recorded, from `columnGeometryInPage` on the page the part lies on. `moveAnchoredBands` and
   `deferUnreadAnchoredBands` skip a marked band.
4. **The page's first line:**
   - Where a marked band is the page's first obstacle and the page's first line's text crosses its top, the page's
     start is the edge: `takePageTopEdge` at a break, as before.
   - At a list's start, the edge's part adds nothing (`addAreasForFloats`). `PageBreaker.handleFloatLayout` then reads
     the list again from where it began, using CR-026's `ListOrigin`: a flow child from its start, or the position it
     was read again from.
   - Only where the list can be read so (`PageBreaker.listRestartable`). That is a list begun at a flow child's start,
     the child before finished or having given only the break-before the list before ended at; or a restart that
     carried nothing over. Otherwise the band is CR-024's.
5. **The restart at a list's start is a plain one, not CR-034's float restart.** The first version used the float
   restart, which keeps a block's space-before as the list before resolved it. At a list's start nothing had resolved
   it: a retained 10pt space-before on c01's label was lost, the label drawn at 36 beside the band where it had been at
   46. Now the flow reads the child as a fresh list at the page's top, its break-before suppressed
   (`FlowLayoutManager`, `restartAtStartLM`): the label is at 46 beside a square band, and 10pt below a top-and-bottom
   band's foot.
6. **In turn:**
   - A marked drawing whose holder lies at or below the top of a marked band armed in the same reading waits for the
     list after that band's edge (`wordBandTopInFlow`). Its holder has no height and the edge is the first break
     after which a line crosses the band's top, so the holder lies after the edge.
   - A marked drawing met once the edge is taken (the first page's scan goes on after an edge at the page's top) is
     left pending, where an unmarked one is given up. c09 found that: the scan took A's edge and then gave B up, so
     B was drawn at its holder and the label went below A's band only.
7. **Drawn where settled** (`BlockContainerLayoutManager.settledDrawing`): on the settled page, the viewport is made
   fixed at the settled place. On another page it is drawn at its holder, absolute, as before.
8. **The capability** `anchored-drawing-band`, the 41st, and the README's rows.

**Departures from §3:**
- The restart at a list's start is the plain one of item 5, not CR-034's form, so that the first block's space is the
  list's first reading's.
- The registry stays keyed by layout manager (§9 finding 7).
- The settle-order rule is inclusive: a holder exactly at the earlier band's top waits.

**Measured: docx4j-cc's marked FOs of both rounds through `RenderFo` on r94, against Word's PDFs**
(`~/fop-session-tools/2026-11-18-cr050/build/out94-vs-word.txt`):
- **At Word's places,** the pictures' boxes and the label's and anchor paragraph's line tops within 0.2pt: an01,
  an02, an04, an05, an06; c01, c03 to c05, c07 to c09.
- **an08 and an09 at Word's lines** with docx4j-cc's corrected FOs, which carry the stated effect extent in
  `fox:wrap-distances`. an08's label is at 211.2, Word's 211.2. Its first FO stated no distance, and the label went to
  108, the unturned box's foot, as §9 finding 8 expected. docx4j's `anchorTextBox` left the effect extent out of a text
  box's band where `anchorImage` adds it; docx4j-cc fixed the FOs and takes the writer change, and the unmarked text
  boxes, to Jason.
- **Not CR-050's:** an03, an07 (unmarked, no wrap), c02 and c06. Word's Aptos label wraps to a second line and the
  substitute font's doesn't. an03's paragraph therefore lies 12pt higher and its drawing is clamped to 56 where
  Word's sits unclamped at 60; the others' anchor paragraphs are 12pt higher.

**Tests:** `AnchoredDrawingBandTestCase`, 16 tests on the rounds' page, each in both modes, each asserting the
drawing's viewport on the page with the lines.
- Of the first 15 tests, with the marker unread, 12 failed: all but the capability, the unmarked case and the no-wrap
  guard.
- Of the same 15, drawn at the holder, 11 failed.
- Without the settle-order rule all 15 passed: c08 and c09 go through item 6's second rule. So a 16th test was added,
  two paragraphs' drawings, which fails without it.

**CI's command:** 4266 tests, 0 failures; checkstyle 0; spotbugs 0.

**The corpus:** r94 against r93 on the 556 documents through `RenderFo`, whose FOs carry no marker: all 556 the same,
byte for byte but for dates, IDs and stream lengths (`corpus/cmp94.py`), every render exiting 0 with r94 alone on the
classpath, 41 hooks.

**Added to §6** (below):
- A paragraph moved below a top-and-bottom band at the page's top keeps its retained space-before above its first
  line, as the list was first read. What Word does is unmeasured.
- A list that began inside a flow child (after a nested block's break-before), or a restart that carried a
  non-restartable manager's elements over, takes no edge at its start; its band is CR-024's.

## 12. The gate on r94 (docx4j-cc, 2026-11-18), and a fault of the fork's in a span="all" block

**Control b532:** docx4j bce5c4cf7, writing no marker, on r94 against b531 on r93: 0 movers, events equal, 41 hooks.
PASS.

**Candidate b533:** docx4j's writer change, uncommitted, on the capability, against b532: four movers.
- **The writer change:**
  - the marker and `docx4j:top-clamp`;
  - the `off - distT >= linePitch` condition and the negative-offset branch dropped for marked drawings;
  - square both-sides paragraph-anchored pictures marked;
  - page-relative top-and-bottom ones marked, with no clamp;
  - `anchorTextBox` always the obstacle, marked, its effect extent in the band;
  - a paragraph's wrappers in document order.
- **Toward Word:** 1137 +30, its pages 16 to 15 (Word's 15); 13232 +0, pages 5 to 4 (Word's 4); 5604 +1.
- **The regression:** 3236 -20, pages 20 to 21 (Word's 20).
- **The probes** by both routes on r94, with the real writer change: within 0.6pt of Word but for the label wraps of
  an03, an07 and c06.

**3236, traced here.** Its one drawing is a picture relative to its paragraph, +0, top and bottom, at the top of the
document's first `span="all"` block, a one-column section before two columns, in one page-sequence. Page 1 was the
control's; page 2 laid the two-column section in one column, so the page ended early.
- **The candidate FO on r93**, where the marker is unread, does the same. So the fault isn't CR-050's code: it is
  CR-024's band, which docx4j wrote here for the first time once the `off - distT >= linePitch` condition went.
- **The mechanism:**
  - The band's edge restarts the list inside the `span="all"` block.
  - `AbstractBreaker.getNextBlockList` restores, for a list read again, the span the layout context reports (CR-026's
    `restoreSpan`). The list before had been read to the change to two columns, and after a change the context
    reports none.
  - So the rest of the block was read as in two columns. Its own span was taken for a change, which a restart doesn't
    act on, and the two-column paragraphs after it, now in the same span as the context, joined the list with no
    change signalled. The break trait that makes the new span never came, and they were laid in the block's one
    column.
- **The fix** (967b452ad): `PageBreaker.getNextBlockList` restores the page's current span (`spanAllActive`) for any
  list read again from inside the list before. For CR-026's restart between columns that is the span it already
  restored, none.
- **Test:** `AnchoredDrawingBandTestCase.bandInASpanAllBlockBeforeTwoColumns`, marked and unmarked, both modes. It fails
  without the fix, unmarked too: the fault was there for any float's or obstacle's edge in a `span="all"` block whose
  list runs to a change of span.
- **Measured:**
  - CI's command: 4267 tests, 0 failures; checkstyle 0; spotbugs 0.
  - Drop r95 (`~/fop-renderers/r95-CR-050-967b452ad/`, core sha256 acc1ca86...): 3236's candidate FO at 20 pages, its
    text the control's.
  - The 18 probes as on r94.
  - The corpus against r93: all 556 the same (`corpus/cmp95.py`). No corpus document holds an edge in a
    `span="all"` list that runs to a change of span without the marker.
- docx4j-cc confirmed 3236 on r95 with its candidate change: 20 pages, every page's text the control's.

## 13. Word's round cr050-space, and a drawing measured from its paragraph's top (2026-11-18)

Jason ordered the round in this session: "probe Word for: when a paragraph with spacing before is pushed below a
top-and-bottom drawing at the page's top".
- docx4j-cc built and ran it (Word 16.0.20326.20318, bridge 958f35f, all silent). The marked FOs came from docx4j's
  writer change, in `docx4j-fos-cr050-space/`.
- The setup is anchor-top's: 24pt before, retained (`space-before.conditionality="retain"`).
- s00 and s03 were re-read here from Word's PDFs. Lines are line tops.

| probe | Word | r95 |
|---|---|---|
| s00, no drawing | the label at 60: the 24pt kept at the page's top | 60 |
| s01, s01m12: label 24pt before, picture +0, t=6 | picture 72 to 172; the label at 196, the foot plus 24 | the same |
| s02, s02m12: label 24pt before, picture page +10 | picture 10 to 110; the label at 134 | the same |
| s04, mid-page control | picture 96 to 196; the anchor paragraph at 196 | the same |
| s05, square | picture 72 to 172; the label beside at x 236, at 60 | the same |
| **s03: the anchor's own paragraph first, 24pt before, picture +0, t=6** | **picture 42** to 142; the line at 166 | picture 60; the line at 184 |

**What it shows:**
1. **Word keeps a pushed paragraph's space-before below a band,** at the page's top and in modes 15 and 12, as r94
   does (§11 item 5). §6's point holds as built.
2. **Word measures a drawing relative to its paragraph from the paragraph's top above its space-before.** s03: 36,
   plus the offset 0, clamped to 36 + 6 = 42. r95 measured from the holder, after the 24pt, at 60, where the clamp
   didn't act.

**Decided by Jason, here:** "Fork now, probe in parallel".
- The fork measures it, since only the fork knows whether a paragraph's space survived at a page break.
- docx4j-cc probes mid-page (m01 to m04: after plain lines; after a paragraph with 18pt after; at -12; square).
- docx4j-cc's gates wait for r96.

**Built:** `PageBreakingAlgorithm.paragraphAboveHolder`.
- A marked drawing's origin is its holder less what lies before the holder in its own paragraph: the paragraph's
  space-before, border and padding as resolved, other holders read past.
- It is capped at what the paragraph states, so a space-after before it is not taken, and at the page's top. That is
  CR-023's reference for a float's anchor (§10 there).
- The clamp acts from that origin, in `armObstacleHeldBy` and `takeDeferredObstacle`.

**Measured:**
- The round on the overlay: s03 at Word's 42, its line at 166; the other cases unchanged.
- Tests s01 and s03 were added. The s03 test fails without the origin.
- Drop r96 (87f3d1a19, `~/fop-renderers/r96-CR-050-87f3d1a19/`, core sha256 ec7846af...):
  - CI's command: 4269 tests, 0 failures.
  - The 18 probes of the first two rounds as on r95.
  - r96 against r93 on the 556 corpus documents: all the same (`corpus/cmp96.py`).

**Word's round cr050-mid** (docx4j-cc, the same Word and bridge, all silent) was re-read here against r96 (87f3d1a19).
The setup is five plain 12pt lines, then the anchor paragraph with 24pt before, the picture top and bottom, +0,
nothing stated.

| probe | Word | r96 |
|---|---|---|
| m01 | picture 96 to 196; the anchor's line at 220, the foot plus 24 | the same |
| m02: the line before with 18pt after | picture **114** to 214; the line at 220, the foot plus 6 | picture 96; the line at 220 |
| m03: the picture at -12 | picture 84 to 184; line 5 pushed to 184; the anchor at 220 | the same |
| m04: square | picture 96 to 196; the paragraph beside at 120 | the same |

**docx4j-cc's model fits every probe of both rounds:**
- The gap between two paragraphs is the greater of the space after and the space before.
- The paragraph's own share of it is that gap less the space after: 6 in m02.
- A drawing is measured from above the share, and a paragraph pushed below a band keeps the share.

r96 takes the whole resolved gap, 24 in m02, as both. So its picture is 18pt high, and its line is right only because
the two errors cancel. The model rests on m02 alone. In the common case, a paragraph with no space-before after one
with space-after, the share is 0, and r96 already measures from the holder.

**Decided by Jason:** "Probe first, then decide". docx4j-cc's gates on r96 wait for a confirming round (p00 to p05),
which asks:
- whether the gap is the greater or the sum;
- whether the share holds for after 12 with before 24, after 24 with before 12, and after 18 with before 18;
- whether a pushed label keeps its share;
- square.

## 14. Word's round cr050-share, and the share built (2026-11-18)

Jason: "Probe first, then decide". docx4j-cc ran round cr050-share (Word 16.0.20326.20318, bridge 958f35f, all
silent; FOs in `docx4j-fos-cr050-share/`). p01, p02 and p04 were re-read here from Word's PDFs. The setup is five plain
lines, line 5's foot at 96, its space-after given; then the anchor paragraph, its space-before given, the picture top
and bottom, +0, nothing stated.

| probe | after / before | Word: picture; lines | r96 |
|---|---|---|---|
| p00, no drawing | 18 / 24 | the next line at 120: the gap is the greater, 24 | the same |
| p01 | 12 / 24 | 108; the anchor at 220, the foot plus 12 | 96; 220 |
| p02 | 24 / 12 | 120; the anchor at 220, the foot | 108; 208 |
| p03 | 18 / 18 | 114; the anchor at 214 | 96; 214 |
| p04: a label, 24 before after 18, the picture -30 from the anchor's paragraph | 18 / 24 | 102; the label at 208, the foot plus 6; the anchor at 220 | 102; the label at 226 |
| p05: square | 12 / 24 | 108; beside at 120 | 96; beside at 120 |

**The share model holds in all six:**
- The gap between two paragraphs is the greater of the space after and the space before, the space after first.
- A drawing relative to its paragraph is measured from the previous paragraph's foot plus its space-after, above the
  paragraph's share of the gap: max(0, before less after).
- A paragraph a top-and-bottom band pushes keeps only its share below the band, whether it holds the anchor or
  precedes it.

**Decided by Jason, here:** build the share for marked drawings now, as drop r97 ("go ahead with 1 and 2", 1 being
this build). On frames see §6.

**Built:**
- `paragraphAboveHolder` takes the paragraph's share: the resolved gap before the holder less the space-after of the
  block before it, where that block is on the same page, no more than the paragraph's own space-before, border and
  padding.
- At a marked band's start edge mid-page, `PageBreakingAlgorithm.keptSpaceOfBlockBeforeEdge` gives the part of the
  space the block after the edge keeps that is the space-after before it. That is its resolved space-before less its
  share. `PageBreaker.continueBesideObstacles` shortens the clearance by it, so the areas and the list after the edge
  agree.
- At a page's top nothing precedes the block, and nothing changes: s01 to s03.

**Measured, on the overlay:** every probe of rounds cr050-space, cr050-mid and cr050-share at Word's places, the
pictures and every line within 1pt. The one exception is s05's lines after the label, where Word's Aptos label wraps to
two lines. The 18 probes of the first two rounds are unchanged, and 3236's candidate FO is the control's.

**Drop r97** (952df3e7b, `~/fop-renderers/r97-CR-050-952df3e7b/`, core sha256 e0ef71e8...):
- CI's command: 4270 tests, 0 failures; checkstyle 0; spotbugs 0.
- On the jar: the three rounds as on the overlay, the 18 earlier probes as on r96, 3236's candidate the control's.
- r97 against r93 on the 556 corpus documents: all the same (`corpus/cmp97.py`).
- Handed to docx4j-cc for both gates on r97.

**Tests:** `shareOfTheGap`, p01 to p04 in both modes, in docx4j's form, the spaces mid-page not retained. Without the
pushed share it fails. With a retained space-before mid-page the pushed paragraph lies at the foot whatever its share
(§6).

## 15. The gates on r97: PASS (docx4j-cc, 2026-11-18)

**Control b534:** docx4j b531's classes, no marker, on r97 against b531: 0 movers, every event count equal.

**Candidate b535:** docx4j's writer change, uncommitted, on the capability, against b534: four movers, all toward
Word.
- 1137 +30, its pages 16 to 15 (Word's 15).
- 2823 +2.
- 5604 +1.
- 13232 +0, its pages 5 to 4 (Word's 4).
- 3236 doesn't move: 20 pages, Word's.

**Events:**
- `line` 7104 to 7123, in four documents that don't move: 8371 +6, 11257 +7, 719 +4, 11256 +2. They are FOP's existing
  overflow warnings, the same amounts logged more often (11257's 19280mpt one 12 times for 7), as a band's edge reading
  the same lines again would. No new amount appears (docx4j-cc's reading).
- `linebig` 114 to 115 (8371 +2, 12851 -1).
- `clip` +1, in 1137, with its page gained back.

**b535 on r97 is the candidate's baseline.** docx4j's side goes on with its writer change, its tests and a Fable
review before its commit, gated on the capability. The merge is Jason's word.

**Merged** to `2.12-docx4j.2` by fast-forward at 16e1f6e39 on Jason's word ("yes"). Unreleased, local. Enterprise items 78
and 79 are closed in the fork.

## 16. Two overlapping drawings in one paragraph were stacked (2026-11-18)

**Found by the Fable review of docx4j's writer change** and reported by docx4j-cc; reproduced here on r97 from its
FOs (`docx4j-fos-side-by-side/`). Mid-page, five plain lines, then one paragraph with two marked top-and-bottom pictures,
200 by 100:
- sb01, +10 and +12 at x 0 and 240: at 106 and 108, side by side, as Word places them.
- sb02, both +0 at x 0 and 150, overlapping by 50: r97 put the second at 196, below the first, and the paragraph's line
  at 296. The control (unmarked, docx4j's shared band) has both at 96 and the line at 196.
- Word's: docx4j's round anchor-side-by-side (17.2.0, `WordLayoutFixups.bandWith`): such a pair is banded together at
  its offsets, the later drawn over the earlier, as Word's default `allowOverlap="1"` lets it.

**The cause: §11 item 6's settle-order rule was too broad.**
- It made a drawing wait whenever its holder lay at or below an earlier marked band's top.
- What Word does (c08, c09, sb01, sb02): a drawing is placed from its paragraph's top, which a band moves only where it
  meets the line before the paragraph. In c08 and c09 the band met the label, and the second drawing followed the
  paragraph down. In sb01 and sb02 the first band meets only the paragraph's own lines, and both are placed at once.
- So `drawingsOfTwoParagraphsInTurn`'s first version asserted a rule inferred here, not measured: the second
  paragraph's line at the first band's top was taken to move its top.

**The fix (`armObstacleHeldBy`):** a marked drawing waits only where an armed marked band's top lies above the text
bottom of the line before its paragraph (`textBottomBeforeHolder`, holders and glue read past); with no line before it
in the list, it doesn't wait.

**Tests:**
- `twoDrawingsInOneParagraphMidPage`: sb01's shape at +6 and +8 (its +10 would start below Courier's text in FOP's own
  mode), and sb02.
- `drawingsOfTwoParagraphsInTurn` corrected: the first band (+12) meets the line before the second paragraph, and the
  second drawing follows.
- With the old rule, the sb02 test fails; with no waiting, the two-paragraph test does.

**Measured, on r97 plus the change:** sb01 and sb02 at Word's places (the control's), the line at 196. Every probe of
the four earlier rounds is unchanged. Drop r98 (291194001, `~/fop-renderers/r98-CR-050-291194001/`, core sha256
10e9795e...): CI's command 4271 tests, 0 failures; against r93 on the 556 corpus documents all the same.

**Jason, here: "Wait and gate both together".** r98's gate waits for the allowOverlap half, so that §16 goes to
docx4j-cc as one drop and one merge.

**allowOverlap, Jason's decision here: "Fix it and carry allowOverlap".**
- docx4j writes `docx4j:allow-overlap="0"` on a marked drawing whose anchor states `allowOverlap="0"` (docx4j-cc; gate
  b538 against b537, 0 movers; committed at docx4j 04608a440, for pictures, text boxes and WordArt). docx4j's model reads an anchor that omits the attribute as 0; Word always writes it.
- Word's placement with `allowOverlap="0"` is unmeasured. docx4j-cc's round cr050-overlap (sb02 and o01 to o05, FOs in
  `docx4j-fos-cr050-overlap/`) is built and not staged; it waits for Jason's word in docx4j-cc's session. The fork's
  half waits on its readings.

**Word's round cr050-overlap** (docx4j-cc; Word 16.0.20326.20318, bridge 958f35f, all silent). The pair is in one
paragraph mid-page at V 0, 200 by 100, at H 0 and 150.

| probe | allowOverlap | Word | r97 | r98 plus the change |
|---|---|---|---|---|
| sb02 | 1, 1 | x 36 and 186, both at 96; the line at 196 | the second at 196 | Word's |
| o01 | 0, 0 | x 36 and **236**, both at 96 | the second at 186/196 | Word's |
| o02 | 1, 0 | x 36 and 236 | as o01 | Word's |
| o03 | 0, 1 | x 36 and 236 | as o01 | Word's |
| o04 | 0, 0, two paragraphs | x 186 at 208, below the first band in its own paragraph, not overlapping | Word's | Word's |
| o05 | 0, 0, page y 100 | x 36 and 236, both at 100 | x 186 | Word's |

**Word's rule:** where a pair would overlap and either says `allowOverlap="0"`, the later one in document order moves
right, to the earlier one's right edge, at its height. The band is the same, and so are the lines. Word's save keeps
the offset; the move is made at layout only.

**Built** (d64c0e8aa):
- `docx4j:allow-overlap="0"` is read onto the drawing's `Obstacle`.
- `PageBreakingAlgorithm.overlapShift` compares the drawing's box with the marked drawings settled before it on the
  page (`ObstacleRegistry.settledOn`), and moves it right to the edge of each it would overlap where either forbids
  it. Its band's room moves with it.
- Page-relative marked drawings are now recorded as settled too, and drawn where settled: the same place unless moved.
- Where the move would pass the column's end, the drawing stays.
- Measured: the six at Word's places; every probe of the earlier rounds unchanged; an04 and an08 identical to r97.
- Test `allowOverlapMovesTheLaterRight`, both modes; it fails without the move. CI's command: 4272 tests, 0 failures.

**Not measured, now probed:** Jason, here: "Let's measure the unmeasured 3 cases". docx4j-cc's round cr050-overlap2
asks three questions:
- a move to the left: d01 has B overlapping A from the left, with room on both sides; d02 is its mirror;
- no room to the right: r01 has room on the left, r02 none on either side;
- wrap distances in the clearance: t01 to t03. docx4j writes no start or end distance on a top-and-bottom band, so if
  Word counts them, its writer adds them.

r98 plus the change reads them as the rule above: d01 at 322, d02 at 272, r01 and r02 left overlapping, t01 to t03 at
236. The round waits for Jason's word in docx4j-cc's session.

**Word's round cr050-overlap2** (docx4j-cc; Word 16.0.20326.20318, bridge 958f35f, all silent). allowOverlap is 0 on
both, the pair in one paragraph at V 0, the column from x 36 to 508. The later drawing B overlaps the earlier A.

| probe | A | B stated, then Word's | the anchor line |
|---|---|---|---|
| d01: 100 wide, B over A from the left | x 222 at 96 | 172, to **322** (A's right edge) | 196 |
| d02: 100 wide, from the right | x 172 | 222, to **272** | 196 |
| r01: 200 wide, no room to the right | x 308 | 258, to **108** (A's left edge) | 196 |
| r02: 200 wide, no room either side | x 172 | 136, to **136 at 196** (below A, at its own x) | **296** |
| t01: distL and distR 9 on both | x 36 | 186, to **236** | 196 |
| t02: distR 18 on A | x 36 | 186, to **236** | 196 |
| t03: distL 18 on B | x 36 | 186, to **236** | 196 |

**Word's rule, completed:**
- B goes to A's right edge if it fits there, whichever side it overlaps from.
- Otherwise it goes to A's left edge if it fits there.
- Otherwise it goes below A, to A's foot, at its own x. Its band then runs to its foot, and the lines below it follow.
- The move is flush: the wrap distances don't count, so docx4j writes nothing more.
- Not separated: whether "fits" is reckoned against the column or the page. Neither r01 nor r02 tells them apart. The
  fork takes the column.

**Built:** `overlapShift` returns a move right and down: right where it fits, else left, else below at the stated x.
The band's top and foot move with it, in `armObstacleHeldBy` and in `takeDeferredObstacle`.

**Measured:**
- The 13 probes of both overlap rounds at Word's places: the pictures exact, the anchor lines within 0.1pt, r02's at
  296.
- Every probe of the earlier rounds unchanged; sb01, sb02 and 3236 as before.
- Test `allowOverlapRightLeftOrBelow`: d01, r01 and r02 in both modes.

**Drop r99** (1bd1ad59f, `~/fop-renderers/r99-CR-050-1bd1ad59f/`, core sha256 9bf89c8a...), §16 whole: the stacking fix
and allowOverlap.
- CI's command: 4273 tests, 0 failures; checkstyle 0; spotbugs 0.
- Against r93 on the 556 corpus documents: all the same.
- On the jar: the 18 probes of the first two rounds as on r97; 30 of the later rounds' 34 probes at Word's places. The
  four left are s05 (the font's label wrap), f01 (docx4j's frame), f02 (CR-051's) and o04 (two lines of one text,
  which `cmp2.py` pairs wrongly; read directly, both at Word's places).
- Handed to docx4j-cc for the gate of §16 as one drop (Jason: "Wait and gate both together").

**The gates on r99: PASS** (docx4j-cc):
- Control b539 (b531's docx4j classes, no marker, on r99) against b534: 0 movers, every event count equal.
- Candidate b540 (docx4j's writer at 04608a440) against b538, the same writer on r97: 0 movers, events equal. No corpus
  document has an overlapping marked pair.
- Against the control b539: the same four movers toward Word as b535's (1137 16 to 15 pages, 13232 5 to 4, 2823 +2,
  5604 +1), events as before. 3236 doesn't move.
- **b539 and b540 on r99 are the baselines.**

**§16 merged** to `2.12-docx4j.2` by fast-forward at adda172dc on 2026-11-18, on Jason's word ("yes"). Unreleased,
local.

## 17. A drawing moved off another fits on the page (2026-11-18)

Jason ordered the probe in docx4j-cc's session: "do the column-or-page probe". docx4j-cc ran round cr050-fits (Word
16.0.20326.20318, bridge 958f35f, all silent; FOs in `docx4j-fos-cr050-fits/`). allowOverlap is 0 on both, the column
36 to 508 on the 544pt page.

| probe | A | Word's B | r99's B |
|---|---|---|---|
| cp01: right fits the page only, left the column | 336 to 436 | **436** to 536 | 236, left |
| cp02: right fits the page only, left nothing | 86 to 436 | **436** | below A, at 196 |
| cp03: left fits the page only, right nothing | 108 to 458 | **8** to 108 | below A |

**Word's rule:** a move to the earlier drawing's right or left edge fits where it stays on the page, in the margin if
need be. The order is as in §16: right, then left, then below. Whether the bound is exactly the page's edge isn't
separated, since both moves leave 8pt.

**Built** (38d6a68e0), Jason: "Both in one drop, r100": `overlapShift`'s bounds are the page's edges, not the
column's.

**Measured:** all 16 overlap probes at Word's places. Test `allowOverlapFitsOnThePage`, both modes. In drop r100 with
`fop/CR-051`.

**Gated PASS on r100 with CR-051** (b544, b545; CR-051 §7). Merged to `2.12-docx4j.2` at 32014f31a on 2026-11-18, on
Jason's word ("yes").
