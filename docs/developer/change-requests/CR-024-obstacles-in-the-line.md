# CR-024: obstacles in the line - text on both sides of a float, and around page-anchored objects

Status: PHASE B, text on both sides of an object, MERGED to `2.12-docx4j.2` by fast-forward 2026-11-11; RELEASED in `2.12-docx4j.2` (Maven Central 2026-11-27, version commit ad42bc3c9).
§13.10 (a leading tab or picture beside a band, capability `fixed-tab-beside-obstacle`) MERGED at 66905a8d2 the same
night after docx4j-cc's gates b447 and b448 on r81. §13.11 (the white-space overflow rule everywhere in Word mode,
decorated white space excepted) MERGED at 1406718f4 on 2026-11-12 after gates b449 and b450 on r83.
It was judged worth building and scoped by Jason the same day (§12.6), built on branch `CR-024-phase-b` (§13), and
gated PASS by docx4j-cc (b429 on r74 against b428, §13.8). Capability `line-segments`. What follows is phase A's
status, kept.
PHASE A, the page-anchored half, MERGED to `2.11-docx4j.7` by fast-forward on Jason's word 2026-10-15
(tip f98834c2c; gated PASS b245 on r35, §11.9; several obstacles on one page, §11.8, is in the merge and gets its
own gate with the frames on r36); unreleased, in `docs/release-notes/2.11-docx4j.7.md`. Phase B (text on both
sides) waits on Jason. Ordered 2026-10-15, built on branch `CR-024-obstacles` the same day (§11). Designed 2026-10-08, reviewed
2026-10-15 against what the fork learnt since (§10: five changes to the design, the estimate for phase A 2.5 to 3 weeks); Jason asked for it after CR-023 shipped its two hooks, on the question whether
the floating-table work is one instance of the general case of wrapping around pictures, charts and text boxes. It
is. Registry key `fop/CR-024`. Enterprise CR-001 §6.6 items 10 (text on both sides of an anchored object) and 11 (wrap
around a page-positioned object), both open since the first survey; what CR-023 §4.3 sized at three to four weeks,
re-sized here with the page-anchored half included (§6). Nothing here is built; the estimates are for Jason's
ordering against the `.6` release, the merge of Apache `main` and `fop/CR-019`.

## 1. Word's model, from its own dialogs

Jason's `floats.docx` (2026-10-08) holds Word 365's dialogs for the four kinds of thing that wrap. Pictures, text
boxes and charts get one Layout dialog: a wrapping style (in line, square, tight, through, top and bottom, behind
text, in front of text), which side the text goes (both sides, left only, right only, largest only), distances from
the text on four sides, and a position relative to the paragraph, the margin or the page. Tables get the same choices
under other names: Table Properties offers text wrapping none or around, and "around" unlocks a positioning dialog
whose horizontal and vertical anchors, distances from the surrounding text, "move with text" and "allow overlap" are
the picture dialog's position tab.

In the XML: `wp:anchor` with `wp:wrapSquare`, `wrapTight`, `wrapThrough`, `wrapTopAndBottom` or `wrapNone`,
`wrapText` both sides, left, right or largest, `distT`, `distB`, `distL`, `distR`, and `positionH`/`positionV` with
`relativeFrom` and an offset or alignment, against `w:tblpPr` with `tblpX`, `tblpY`, `horzAnchor`, `vertAnchor`,
`tblpXSpec`, `tblpYSpec`, `leftFromText` and the other three distances, and `w:tblOverlap`. docx4j already carries all
four through the same two FOs: a side float for a wrapped object, an absolutely positioned block-container for one
that does not wrap. VML text boxes and frames (`w:framePr`) arrive the same way.

**The general object.** A rectangle in the column, with an anchor (a paragraph, or the margin or page), an offset
from it in both axes, a wrap mode, a side rule, four distances, and an overlap rule. Every setting is a row of the
table below, and the fork today covers the first row.

| Word setting | Fork today | Missing |
|---|---|---|
| Square, one side, at the column's edge, anchored to a paragraph | `fo:float`: CR-020's edges, CR-022's `clear`, CR-023's offset | nothing |
| Square, both sides, or an x position away from the edge | one side, chosen by the object's centre | text on both sides (item 10): §4 |
| Largest side only | docx4j may choose the side by room today | nothing in FOP |
| Top and bottom | the band: in the flow, or `clear` | nothing |
| Behind or in front of text | block-container, no wrap | nothing |
| Anchored to the page or margin, with wrap | block-container, no wrap: the lines ignore it | an obstacle the lines know about (item 11): §4 |
| Tight and through | treated as square | contours; a rectangular picture's tight is square anyway |
| Distances from text | the float's margins | nothing |
| Allow overlap | FOP stacks same-side floats | overlapping floats; rare, not addressed |

The two missing pieces that matter are one piece: a line laid out in segments around a set of rectangles. Where the
rectangles come from is secondary, and the design below takes tables, pictures, text boxes and charts as inputs it
does not distinguish, so that the picture case is not built twice.

## 2. What the fork has

`fo:float` is one-sided (start or end). FOP lays a side float out in passes of the page breaking (CR-020 §1, CR-022
§3.5, CR-023 §3): the float's anchor box is seen, the first legal break after it is the start edge, the float's area is
placed and the page sequence's intrusion adjustment (`setStartIntrusionAdjustment`, `setEndIntrusionAdjustment`) is
set to the float's width; the content from the edge is read again with every line narrowed by that adjustment
(`PageSequenceLayoutManager.getCurrentColumnWidth`), until the first legal break after which the content and the glue
reach the float's foot (or an FO with `clear`, or a line that does not fit), where the content is read a third time
with the adjustment off. CR-023 added the offset below the anchor's top, held back by one more restart, and the page
refusing a float it cannot hold. The intrusion is a property of the column for the whole pass, not of the line: every
line between the start edge and the end edge is narrowed by the same amount on the same side.

docx4j's measured cost of the one side (CR-032 §3, 2026-10-08): the following paragraph seven lines lower than Word's
on a 40% table centred in the column (96pt), 54pt with a 41pt sliver on the near side, 15pt with a 75% table; and
the b189 documents, 6705, 1616, 9832, 8236 and 14776, which lose one to eleven lines each where Word puts single
words in the sliver and the rest on the far side. Page-anchored wrap has no fork number yet: docx4j positions the
object and the lines run under it.

## 3. FOP's line manager today

`LineLayoutManager` breaks a paragraph with one width: `ipd = context.getRefIPD()` (lines 740 and 810), and its
`LineBreakingAlgorithm` extends `BreakingAlgorithm`, whose `computeDifference` uses `getLineWidth()`, the constant.
`BreakingAlgorithm.getLineWidth(int line)` exists as a hook and returns the constant too. The only per-line variation
is the first line's text-indent. Each line's `LineBreakPosition` already records its own `lineWidth`, `startIndent`
and `endIndent`, and `addAreas` sets the line area's ipd from it (`lineArea.setIPD(lbp.lineWidth)`), so the areas
side can take a width per line as it stands; the breaking side cannot. docx4j's `WordLineLayoutManager` subclasses
`LineLayoutManager` through the `inline-access` hook (`LineBreakPosition` public with its constructor and getters),
so the manager's shape is a contract with docx4j: whatever changes here changes there.

Knuth's line breaking with a width per line is TeX's `\parshape`: the algorithm is the same, the width is looked up
by line number. A line in several segments is not in Knuth: it is a line whose width is the sum of its segments'
with a forced break between them that costs nothing, and areas that place the second segment beside the first.

## 4. Design

### 4.1 Obstacles

An obstacle is a rectangle in the page, grown by its four distances, with a side rule. Two sources:

- **A paragraph-anchored float**, as now: its rectangle is known when the float's area is placed at the start edge
  (`FloatContentLayoutManager.addChildArea`: x from the side and the start indent, y the flow's height plus the
  offset's shift, width and height from the area). Today only its width reaches the lines, as the column's
  adjustment; here the rectangle is registered on the page viewport and the adjustment goes.
- **A page-anchored object**: docx4j's absolutely positioned block-container, marked `fox:wrap="square"` with
  `fox:wrap-sides` and the four distances, registered on the page viewport when the page is made, before any line of
  the page is laid out.

`PageViewport` (or the page sequence manager per page) keeps the list; `obstaclesBetween(y1, y2)` answers which
rectangles a band of the page meets, and `segmentsAt(y1, y2, columnStart, columnEnd, sides)` the free segments of
that band after the side rule: both sides gives every free segment, left only the segment before the obstacle, right
only the one after, largest the widest.

### 4.2 Phase A: a width per line (`parshape`)

The line manager asks, for line n of a paragraph that starts at y0 with line pitch h, for the free width of the band
[y0 + n·h, y0 + (n + 1)·h]; with one obstacle at the column's edge that is the width per line. `LineBreakingAlgorithm`
overrides `getLineWidth(int line)` to answer from a width table built before breaking, and `computeDifference` uses
the width of the line the node would end (`getLineWidth(activeNode.line + 1)`), as `PageBreakingAlgorithm` already
does for pages. The `LineBreakPosition` records the width and the start indent it was broken for; `addAreas` already
honours both. The first line's text-indent composes as now.

Where y0 comes from is the question the restarts answer. For a paragraph-anchored float, the restart from the start
edge gives the paragraph's y relative to the float; the page breaker's intrusion adjustment is replaced by the
obstacle's rectangle, and the width table is built from it at the restart. For a page-anchored obstacle, y0 is known
only when the page breaker places the paragraph: so a page-anchored obstacle becomes a *virtual float*, triggered by
position rather than by an anchor box: in the page breaking's first pass, at the legal break before the first line
that would enter an obstacle's band (the same crossing test as CR-023's `nextLineCrosses`), the breaker takes a start
edge as it does for a float, with the obstacle's rectangle as the "float", and the end edge at the obstacle's foot as
CR-020 has it. No area is placed (the object is already on the page), and no anchor box is needed. Everything built
for floats in CR-020, CR-022 and CR-023 then serves page-anchored objects unchanged: the edge logic, the clearance,
the deferral into tables, the kept breaks, the walked-past edge.

The line pitch: the paragraph's line-height where it is constant, which docx4j's paragraphs are; a paragraph with
lines of different heights gets its table rebuilt from the actual heights when the breaking is run again, which
`LineLayoutManager` already does for a changed ipd (`getChangedKnuthElements`).

Phase A alone gives: one-sided wrap at any x (the lines beside a float not at the column's edge get the width of the
larger side, by the side rule), top-and-bottom and square for page-anchored objects (item 11's picture at the page's
corner no longer has text under it), and the foundation for B. It does not give text on both sides.

### 4.3 Phase B: a line in segments

A band with two free segments (left and right of a centred obstacle, or between two obstacles) breaks as two
"lines" of the breaking algorithm with a forced, free break between them, and lays out as one visual line: the
second segment's `LineBreakPosition` carries a start indent at the obstacle's far edge and a flag that it continues
the line before; `addAreas` makes a second `LineArea` at that x and the block does not advance its stacking position
for it (`BlockLayoutManager.addChildArea`, a flag on the area). Alignment is per segment: a justified segment
stretches to its own width, a centred one centres in it. Hyphenation applies at the segment boundary as at a line
end. The last-line rule (`text-align-last`) applies to the visual line's last segment.

What the breaking needs for this: the width table of A becomes a segment table (a list of widths per line), and the
line counter of the algorithm counts segments, with a map back to visual lines for line-height, widows and orphans,
which count visual lines. `LineLayoutPossibilities` and the line-count machinery of `LineLayoutManager` (the
`activePossibility`, the `lineLayouts` of `updateData1/2`) take the map.

### 4.4 What docx4j writes

- Paragraph-anchored: `fo:float` as now, with `fox:float-offset` (CR-023); new `fox:float-x` for an x position away
  from the column's edge (`tblpX`, `positionH`), `fox:wrap-sides` (both, left, right, largest) and the distances as
  the float's margins, which the obstacle grows by.
- Page- or margin-anchored: the absolutely positioned block-container as now, with `fox:wrap="square"`,
  `fox:wrap-sides` and the distances. Behind, in front and none write nothing.
- Capability `obstacles-in-the-line` for A, `line-segments` for B, so that docx4j writes `fox:float-x` and
  `fox:wrap` only where they are honoured and keeps the one-sided fallback on Apache FOP.

### 4.5 Not in scope

Tight and through contours (rectangles only; a rectangular picture's tight equals square); behind and in front
(no wrap); negative offsets; allow overlap; a float anchored in a table cell beside another obstacle.

## 5. Tests and gates

- Layout tests: a float at an x inside the column with text on the wider side (A), a page-anchored block-container
  with `fox:wrap` and lines around it (A), a centred float with text on both sides (B), two floats on one anchor with
  text between them (B), the sliver case (B), each with a control without the attribute.
- The docx4j session's probes, which are the measure: `table-floating-offset-sides` cases 1 and 3 (96pt and 54pt a
  page), `table-floating-wide-anchor-text` case 3 (the 75% table), `table-floating-pair` case 1 (two tables side by
  side with the text between), the b189 documents (6705, 1616, 9832, 8236, 14776), and for item 11 the anchored-
  picture probes of CR-001 §6.8 with a page-anchored picture, which need a Word run.
- Nothing moving on a document with no obstacle, and nothing moving on the one-sided cases CR-020 to CR-023 gated.

## 6. Estimate

| phase | content | time with the gate |
|---|---|---|
| A | the obstacle registry; the width table and `getLineWidth(line)` in the breaking; the intrusion adjustment replaced by the rectangle; page-anchored objects as virtual floats; `fox:float-x`, `fox:wrap` | 2 weeks |
| B | segments: the segment table, the line-count map, the second `LineArea`, alignment per segment; `fox:wrap-sides` | 2 to 3 weeks |
| docx4j | the attributes written, the one-sided fallback kept, the gates | with each phase |

Four to five weeks in all, against CR-023 §4.3's three to four without the page-anchored half. A is worth shipping
alone: it closes item 11's square case and the one-sided-at-any-x case, and it is what B stands on.

## 7. Risks

- `WordLineLayoutManager`: docx4j's subclass calls `LineBreakPosition`'s constructor and reads the manager's fields
  through the `inline-access` hook; A adds fields to the position and B a flag, both by setters, as CR-023 §4.2 did;
  the docx4j session is told before any signature its manager uses changes (CLAUDE.md, Hazards).
- Justification and `text-align-last` per segment, and hyphenation at a segment boundary: measured against Word on
  the probes, since Word's choices there are not in the spec.
- Widows and orphans count visual lines, which B's segment counting must map; keeps and breaks unchanged.
- Performance: a restart per obstacle a paragraph meets, as a float costs today; a page with many obstacles restarts
  as many times.
- A table beside an obstacle keeps its width and is shifted, as beside a float today; a table across an obstacle
  is not laid out around it (its rows are not lines).

## 8. Upstream

XSL-FO 1.1 has no both-sides float and no page-anchored wrap; Antenna House's `axf:float-*` is the precedent for
an extension. The fork's attributes are `fox:`, the fork's own; the `parshape` width per line in the breaking
algorithm is general and could go to Apache on its own if a use arises there.

## 9. Decisions for Jason

1. Whether to start at all, and when: after the `.6` release and the merge of Apache `main` is this session's
   recommendation, both being cheaper and overdue.
2. A alone first, or A and B as one CR.
3. The Word run for the page-anchored probes (item 11), which the docx4j session would cut from CR-001 §6.8's
   anchored-picture cases.

## 10. Review, 2026-10-15, in the light of what the fork learnt since

Jason asked for the design to be reviewed before ordering it. What changed between 2026-10-08 and now: `fop/CR-026`
phase B (a trial layout on a throwaway manager tree, because a line-level restart is destructive and docx4j's line
manager is a private copy), `fop/CR-027` (Apache's FOP-3331 puts a column-wide float in the flow), §6.6 item 50
(a tall inline doubles the line's half-leading), the docx4j session's Word probes (CR-032 §3 and §4.3: text takes
any room at all beside a float, a negative offset pulls a table into the preceding paragraph and the top margin,
the anchor's own lines split above an offset), and its question of 2026-10-15 on page-anchored tables (CR-032
phase 4), answered by measurement (a retained negative space-before on a flow's first block draws it above the
body top). Five changes follow; the model of §1 and the two phases stand.

**10.1 Where an obstacle becomes known, and the restart from the page's first break.** §4.1 says a page-anchored
object is "registered on the page viewport when the page is made, before any line of the page is laid out". It
cannot be: docx4j's page-anchored object is an absolutely positioned `fo:block-container` in the flow, laid out when
the flow reaches it, so the breaker learns of it at its element's place in the list, which is where the anchor
paragraph is, and the lines of the page above that paragraph are already in the list and may lie in the obstacle's
band. Word lets a page-anchored object, and a negative offset (CR-032 §3, `negative` case 1), affect text above its
anchor on the same page. Two ways, and the design takes both: docx4j writes a section-opening object first in its
section (cheap, and already its shape for case (a)); and the breaker, on meeting an obstacle whose band starts above
the current position on the page, restarts from the page's first break, which it holds (`startPage`), reading the
page's content again with the obstacle registered, as CR-020's float restart reads the content after an edge again.
The areas of the page are not yet added at that point, so nothing is undone; the cost is one more pass over the
page, as a float costs. That one mechanism serves page-anchored objects, negative offsets and a table a later
paragraph's float reaches up to, so it is built once, in phase A. A page-anchored object taller than its page
(CR-032 §3, `tall`) continues on the following pages in Word; FOP clips an absolutely positioned container at the
page, so the continuation is docx4j's split of the container, outside this CR, and the obstacle registry takes a
rectangle per page.

**10.2 The width per line is supplied below the line manager, not built in it.** §3 and §7 treat docx4j's
`WordLineLayoutManager` as a subclass reading fields through `inline-access`. It is more than that: a 4,600-line
copy of `LineLayoutManager` with its own private paragraph list, its own `LineBreakingAlgorithm` (a greedy breaker
that calls `getLineWidth()` at tab stops and line ends) and its own `makeLineBreakPosition` (CR-026 §9, where this
was learnt). Anything built inside `LineLayoutManager` reaches the gate only once docx4j copies it. So phase A's
width table is not the line manager's: a `LineWidthProvider` on the `LayoutContext`, set by the page breaker for the
pass (the obstacle registry, the column's x-range, the paragraph's y0), answers `widthAt(y1, y2)` for a band;
`BreakingAlgorithm.getLineWidth(int line)` consults it through the line's y, and the line position records the
width it was broken for, as it already does. docx4j's part is then one call in its greedy loop (the per-line width in
place of the constant) and the start indent on its position, gated on the capability so that it may lag. Phase B's
segment flag is the same shape. The capability names stand (`obstacles-in-the-line`, `line-segments`).

**10.3 The line pitch is not constant.** §4.2 builds the width table from "the paragraph's line-height where it is
constant, which docx4j's paragraphs are". They are not, in two known ways: docx4j places lines as Word does, each
from the tallest run on it (§6.6 item 13, §6.9), and an inline picture makes a line of its own height (item 50,
measured on 12301). So the table is built from estimated pitches, the paragraph broken, the actual line heights
read from the positions, the table rebuilt and the paragraph broken again until the bands agree, bounded at three
passes (two in practice): the fixed point §4.2 only implied. Each pass runs the breaking algorithm over stored
paragraphs, which the manager does already for a changed inline size; nothing is laid out twice.

**10.4 No trial layout, and nothing on the breaker's managers.** CR-026 phase B's lesson: a restart inside a
paragraph mutates the line manager, and areas added afterwards read that state, so a trial that must be undone has
to run on a throwaway tree. Phase A needs no trial: the virtual float is a production restart, as a float's is, and
the fixed point of 10.3 is inside one manager's breaking. Phase B's segments are likewise within the breaking. The
balancing trial of CR-026 and the obstacles coexist because the registry lives on the page viewport, which the
throwaway tree shares; the trial's lines then see the same obstacles.

**10.5 Three things the model now also covers, which the fork has as separate rules.** (i) FOP-3331's in-flow path
(CR-027: a float whose content is as wide as the space available goes in the flow) and CR-023's `float-overflow-below`
(a line that does not fit beside a float goes below it) are the obstacle model's rule for a band with no free
segment a word fits: the lines go below. Word's measured rule is "any room at all" (CR-032 §3), which phase B's
segments give exactly; in phase A the one-sided largest side keeps CR-023's rule. Neither is removed by A; B folds
them. (ii) The page-anchored tables of CR-032 phase 4: case (a), a section-opening table, needs nothing from the
fork now (the retained negative space-before, measured 2026-10-15); case (b), a table after content, is 10.1's
obstacle, so the `fox:page-y` hook offered as a three-to-five-day stopgap is not needed if A is ordered, and is
withdrawn from the design as a separate piece. (iii) Unequal columns (CR-026): `segmentsAt` takes the current
column's start and width from the span, not the body's, and an obstacle is clipped to the column it lies in.

**10.6 Estimate and decisions, restated.** Phase A: 2.5 to 3 weeks, not 2: the restart from the page's first break
(10.1) and the width provider below the line manager (10.2) are each a few days the first estimate did not hold,
the fixed point (10.3) a day. Phase B unchanged at 2 to 3 weeks. docx4j's side is larger than "the attributes
written": its greedy breaker takes the per-line width (A) and the segment flag (B), gated. For Jason: (1) whether to
order A now, which the docx4j session's page-anchored work is waiting on; (2) A alone first, as §6 recommends; (3)
the Word run for item 11's page-anchored picture probes, cut by the docx4j session from CR-001 §6.8; (4) whether
docx4j writes page-anchored objects first in their section meanwhile, which costs it nothing and removes the
page-start restart from the common case.


## 11. Phase A as built

**11.1 Increment 1, 2026-10-15: the page-anchored half, forward case.** Capability `obstacles-in-the-line`, the
twenty-sixth. `fox:wrap` (`none`, `square`, `top-and-bottom`), `fox:wrap-sides` (`both`, `left`, `right`, `largest`)
and `fox:wrap-distances` (up to four lengths, before after start end) on an absolutely positioned `fo:block-container`
(`Constants` 301 to 303, `FOPropertyMapping`, `ExtensionElementMapping`, `BlockContainer`). The obstacle
(`layoutmgr.Obstacle`: the rectangle, grown by the distances, with the side rule) is registered by
`BlockContainerLayoutManager.getNextKnuthElementsAbsolute` with the page-sequence's `ObstacleRegistry` when its
elements are made, page-relative for `fixed`, relative to the holding box's top and the column's start for
`absolute`. The page is not known then: docx4j's object is a fixed container in a zero-height wrapper at the head of
its anchor paragraph (`WordLayoutFixups.insertAnchorWrapper`), so only the wrapper's box reaches the page's list, with
the container's own box inside the wrapper's breaker. `PageBreakingAlgorithm.handleBox` therefore asks the registry
for an obstacle not yet started whose layout manager descends from one in the box's position chain, and arms it for
the page the box lands on (the active node of the highest part number): the band in list coordinates from that
page's start and the body's top in the page (`PageSequenceLayoutManager.columnGeometryInPage`, with the part's column
from `PageProvider.columnIndexOfPart`), the room in the part's column, the narrowing by the side rule
(`Obstacle.intrusionsIn`: the wider side for `largest` and, in phase A, `both`; the whole column for
`top-and-bottom`), and `pendingFloatTop` set to the band's top, which is CR-023's mechanism unchanged: the start edge is
the first legal break after which a line would cross the top (`nextLineCrosses`), and the edge node ends the
algorithm. `PageBreaker.addAreasForFloats` then finds no float placed and an armed obstacle, and `startObstacle` sets
the two intrusion adjustments and records a float of the band's remaining height from the edge
(`handleStartOfFloat(bottom - edgeY, edgeY, 0, false)`); the list is read again from the edge with the lines narrowed
through the reference IPD, and the foot ends it as a float's foot does (CR-020's edge, CR-022's clearance, CR-023's
overflow rule all apply). For `top-and-bottom` the obstacle ends at its own start edge with a clearance to the foot,
since the overflow rule tests the box after a break and the first line after the edge has none before it (measured: a
zero-width line was laid beside the band). A list that starts mid-page records where (`listStartFlowY`), so a band is
placed against the page whichever list it is found in.

So the "width per line" of §4.2 is, for an obstacle at any x in phase A, a width per band with a start indent, which
the float machinery's restarts already give at line granularity, and the narrowing reaches docx4j's line manager
through `LayoutContext.getRefIPD()` as a float's does: its greedy breaker and tab stops need no change for this half
(the docx4j session's correction of 2026-10-15 to §10.2, that its tab-stop logic reads the constant width too, is
answered the same way). The `LineWidthProvider` of §10.2 remains for the paragraph-anchored float at any x
(`fox:float-x`) and for phase B, where a line's width varies within a band.

Limits of the increment, each to be lifted or recorded: (i) a band that begins above the box that holds the
obstacle was taken from the box on; lifted by increment 2, below; (ii) an obstacle
met while a float or another obstacle is being handled waits for a later box that holds it, and is lost if none
follows (the common corpus case has one object a page; two on one page, or an object beside a floating table, is
the case to measure); (iii) the page a box lands on is read from the active node of the highest part, which is the
page in FOP's first-fit page breaking with floats and may not be under total-fit; (iv) a container taller than its
page is clipped by FOP as before, and the registry takes it for the page it starts on. Layout test
`block-container_fox-wrap.xml`, seven cases (the right margin, left only, largest at the left margin, top-and-bottom,
the four distances, an absolute container inside its paragraph, a control without `fox:wrap`): each passes;
checkstyle clean; the full suite's reading is in the commit (bf0a439c3: 3927/0).

**11.2 Increment 2, 2026-10-15: the restart from the page's first break (§10.1).** A band that begins above the box
that holds the obstacle, on the box's page, is honoured from its top. Two cases, both in
`PageBreakingAlgorithm.armObstacleHeldBy`. Where the band's top lies below the page's content top, the page's
elements are read again: every active node is dropped (`BreakingAlgorithm.removeAllNodes`) and the main loop goes
back to the page's start node with the band pending (`rewindRequested`, a hook in `BreakingAlgorithm`'s loop that
the subclass answers once; `restartFrom` resets the totals and the footnotes met since, and from the list's start
node, which is no break, the reading begins at the first element again), so the edge is found at the first legal
break before a line would cross the top as in increment 1, and the areas up to it are added once, since nothing
had been added. Where the band covers the page's top and the page's start is a break in the list, that break is the
edge itself: the edge node is made at the page start's position with its totals, every node is dropped so the
algorithm ends there, the parts before it are added, the float part is empty, and
`PageBreaker.addAreasForFloats` starts the obstacle on the new page instead of faking content on it
(`handleEmptyContent`), so the next list begins on that page with the lines narrowed from its first. The limit that
remains: a band above the start of a list that began mid-page (after a float's edge or an earlier obstacle's) is
honoured from the list's start, the lines before it being areas already; `armObstacleHeldBy` reads the earliest
point it can reach and refuses a band wholly above it. Two defects found by the test and fixed on the way: the
registry matches an obstacle to a box by the innermost layout manager of the box's position chain, the wrapper's,
since the flow's manager heads every chain and is an ancestor of every obstacle (the first box of the page claimed
it); and a block-container whose elements are made again after an edge registers its obstacle again, which the
registry now ignores, the first registration standing with what the breaker did with it. Test cases 8 (the band
above the anchor, the two one-line paragraphs before it beside the container) and 9 (the band covering the top of
page 2, the anchor mid-page, page 1 unchanged and page 2's lines narrowed from its first, the anchor's own first
line below the foot full width).

**11.3 Word's readings of the nine probes, 2026-10-15, and the text-box rule.** The docx4j session cut
`picture-page-square.docx` (nine cases, A4, 72pt margins, a 150 x 100pt picture each; its message of 2026-10-15) and
read Word 365's PDF (`~/fidelity-cr030/readings/2026-10-15-picture-page-square-word.txt`: the picture's rectangle and
every line within 20pt above and 30pt below it, with its text box and width). Against the model as built:

- Cases 1, 3, 4, 5, 6 (square at the right margin; at x 172 with `largest`, `left`, `right`; the four distances):
  the lines whose text crosses the band stop at the picture's edge less the distance (364.3 for case 1, 349.3 for
  case 6), `largest` takes the wider side (the right, from 331.1 = 322 + 9), `left` runs to 163, `right` from
  331.1. These are increment 1's `intrusionsIn` by construction: the room is the rectangle grown by the distances,
  the side rule picks the side, and the narrowed width is the column less the room on that side.
- Case 7 (a full-width picture, 250 to 330): no line in the band, the next line's pitch box starting at the foot
  (its text at 332.7): the clearance as FOP lays it after an edge. Case 8 (`top-and-bottom`): the same, the lines
  resuming at 302.8 below a 200 to 300 picture.
- Case 9 (the picture at page y 150, anchored in the seventh paragraph): Word re-wraps the paragraphs before the
  anchor, the lines from 151.7 narrowed: increment 2's restart from the page's first break, confirmed.
- Case 2 (centred, both sides): text on both sides, 72 to about 210 and from 381.8: phase B. Phase A's `largest`
  reading lays the right side only and will differ here, as §4.2 says.

One rule the fork did not have, which every reading fits: **Word's line box carries the line's leading above its
text, and a line is beside the object when that box crosses the band.** At the band's top this is the text's
bottom edge: case 1's line at 187.3 to 198.2 (its pitch box to 201.1, crossing the picture's top at 200) runs
full width, case 8's line at 187.2 to 198.2 stays above a `top-and-bottom` picture at 200, case 9's line at 137.8
to 148.8 stays full width above a picture at 150, and case 1's line at 201.1 is the first narrowed. At the foot it
is the text's top less the leading: case 6's line at 319.5 is narrowed below a band foot of 318 (its box from
316.7), and case 1's at 305.6 (box from 302.8) is not, below a foot of 300. Cases 7 and 8 show the same box from
the other side: below a cleared band the text resumes one leading below the foot (332.7 under 330, 302.8 under
300), the box's top at the foot. FOP's edge tests used the line's pitch box (`KnuthBlockBox` width = line-height
plus a half-leading each side), right at the foot within a half-leading and wrong at the top by up to the leading.
Built the same day: `nextLineCrosses` tests the next line's text bottom (`LineBreakPosition.getSpaceBefore() +
getLineHeight()`), the foot test takes the next line's box as Word draws it (its pitch top less the half-leading
below, `-getSpaceAfter()`), and `deactivateNode` leaves a line whose box lies below the foot where it is (no
clearance, the content after the edge starting at its top) while a forced edge still clears to the foot. This
serves floats too, which are the same model (§10.5); on the corpus it moved nothing (the docx4j session's control
gate b233, docx4j HEAD on r31 against `.6`: 0 movers on the four corpora and the probes). For docx4j's own line
manager, which gives the line its box with the leading below the text (Enterprise CR-001 item 14), the rule reads
its position's space-before and line-height as it sets them: its foot test is then the text's top, one leading
below Word's; its pitch question, open in its register. Test case 10 pins the rule (a band the fourth line crosses
by its leading only, full width; the eleventh beside the container by its box).

*Corrected 2026-12-16 (`fop/CR-104`, Enterprise CR-001 §6.6 item 127):* the sentence above on docx4j's line manager
has the sign wrong for Word mode as the fork has it. Since `fop/CR-031` moved Word mode into the fork and
`fop/CR-041` moved its leading behind the break, a Word-mode line's box is Word's line box: its `spaceBefore` the
font's line gap above the text, inside the box, and its `spaceAfter` the auto multiple's extra, which the box leaves
out and the line manager emits after the break as a `LeadingGlue`. The box begins at the line's top as Word draws it,
so the foot test, still taking `-getSpaceAfter()` above the box, read every Word-mode line spaced by a multiple above
1 one leading *above* Word's, not below: a line whose top lay within that leading below the foot was set beside the
float or band, narrowed (ndb d94268aa8a, 0354a8143c, 3cb3ce78a0, 1.897pt at Arial 11 x 1.15). `fop/CR-104` marks such
a line's position (`LineLayoutManager.LineBreakPosition.isLeadingOutOfBox()`) and reads its top at its box's top.
FOP's own lines keep their leading inside the box and the rule as built, and test case 10, FOP's own lines, still
pins it; single-spaced Word-mode lines have no space-after and are unchanged.

**11.4 Two defects from the docx4j session's r31 run of the probes (2026-10-15), fixed.** It rendered the probes
through docx4j with `fox:wrap` written (its CR-032 phase 5 candidate) and read them against Word's lines
(`~/fidelity-cr030/readings/2026-10-15-picture-page-square-r31-cand.txt`; reproducers under
`~/fidelity-cr030/repro/r31-*.fo`, which reproduce here through FOP's stock managers). (i) The band started one line
late wherever its top fell inside a paragraph's first line (cases 3 to 6 and 9, and the table probe's case 3):
orphans and widows leave no break element between a paragraph's first and second lines (and last two), so the first
legal break after the anchor box, where the edge could be made, was after the second line; setting orphans and
widows to 1 on the reproducer gave Word's lines exactly. Fixed in `LineLayoutManager`: at a boundary orphans or
widows keep, a `BreakElement` of infinite penalty and class line is emitted, which the page breaker never takes as
a page break (an infinite penalty), and which `PageBreakingAlgorithm.handlePenaltyAt` considers only when a band is
pending and the next line would cross its top, so that it becomes the edge (`startPendingFloat` inside
`considerLegalBreak`, `elementCanEndLine` then allowing it while a float is handled). The element is emitted only
in a page-sequence that carries an obstacle (`BlockContainer.bind` marks its `PageSequence`, `noteObstacle`;
`PageSequenceLayoutManager.hasObstacles`): emitted always, it changed the element list's shape and failed eight of
Apache's element-list tests (`block_space-before_space-after_2`, `block_margin_inherit` and six more), whose areas
it had not moved. docx4j's line manager emits its own elements with the same orphan and widow gap, so its copy
needs the same break element where `PageSequenceLayoutManager.hasObstacles()` is true, gated on the capability;
told. (ii) A container as wide as the column (the probe's case 7, the table probe's case 3) left no
room on either side, and the lines were laid one word each at zero width down the band, CR-023's overflow rule
not ending it (the first line after an edge has no break before it to be tested at): `Obstacle.intrusionsIn` now
returns the whole column when the side the rule names has no room, and `PageBreaker.startObstacle` clears to the
foot as for `top-and-bottom`. Test cases 11 and 12; on the reproducers, every defect page now reads as Word's
(page 3's line at 186.1 at 331.0 against Word's 331.1; the table's flow resuming at 208.1 against Word's 209.4).

**11.5 Two defects from the docx4j session's r32 corpus gate (b236, 2026-10-15), fixed.** The gate's good part:
the probes move to Word (`picture-page-square` 0.7273 to 0.9564, every defect page of §11.4 matching Word's
reading; `table-floating-page-after` 0.8085 to 0.9504), and corpus documents with page-anchored objects (13544
to 0.9815, 4621 and 4253 to 1.0, 5075 to Word's pages). Its control b235 (r32 without `fox:wrap`, against b233)
had one mover, 2189 at -2 lines, the foot rule of §11.3; unread. Two renderer defects, each losing content,
reproducers under `~/fidelity-cr030/repro/r32-*.fo`:

(A) 3475, a page-anchored logo at the top of its last page, the page drawn with one line under docx4j's managers.
The page starts at a forced break (`break-before="page"` on an empty paragraph before the anchor), so the page-top
edge of §11.2 is that forced break. `PageBreaker.handleFloatLayout` resolves the restart from the edge's position:
for a break between blocks (`addInBetweenBreak`, the parent's position) the restart is the next block, read again
from its start; for `break-before` the break element carries the block's own position
(`addKnuthElementsForBreakBefore`), so Apache's resolution restarted one level inside that block, at its line
manager, with the block's auxiliary position. FOP's own line manager survives that (the shape renders here); a
consumer's copy need not, and docx4j's lost the page. Fixed: at a forced break whose position belongs to a child of
the flow, the restart is that block itself, as a restart for a change of width reads a block. Test case 13.

(B) 8362, a column-wide page-anchored table at page y 66.65, anchored after a two-page table: the page the
breaker first met its box on lost its lines and the table was drawn on the next. The band, clearing the column,
pushed the content from the page's top down by its height, the anchor box with it, past the page's foot; the page
then broke before the box, which landed on the next page with the fixed container, and the first page's lines had
been cleared for nothing. The model's own answer, Word's too, is that the object moves with its anchor: when a
clearing band would push its box past the page's foot (`boxY + bandHeightInPage >= pageHeight`), the obstacle is
deferred: `computeDifference` returns too long for every break after the box on a page that cannot hold the box
below the band, so the page breaks before the box as CR-023's `pageCannotHoldFloat` breaks before an anchor; and
the obstacle is taken up for the page the box lands on, at the first legal break after the box by the first active
node whose page holds it (`takeDeferredObstacle`, the page-top edge at that node), or in `handleBox` again when
the algorithm's restart reads the box again. A band that no page holds with a line below it is given up, the
object drawn where it lands. Test case 14 (a 400pt column-wide container at the page's top anchored at 480pt: the
page keeps its thirty lines, the next opens with the container and the anchor below it). On the reproducer here
page 3 keeps its content and breaks before the anchor, which lands below the table on page 4.

Noted from the same gate, the docx4j session's side: a page-anchored table taller than the room below its
`tblpY` is clipped by FOP (limit (iv) of §11.1), so docx4j keeps such tables in the flow.

**11.6 The r33 gate (b238, b239; 2026-10-15) and 3475 traced under docx4j's managers.** Control b238 (r33 without
`fox:wrap`, against r32's) 0 movers. Candidate b239 (with `fox:wrap`, docx4j's edge-only break elements and its
tall-table guard) against b238: 17 movers; 8362 from -51 to +1 (§11.5 B holds), the probes keep their gains
(picture 0.73 to 0.96, after-content tables 0.81 to 0.95), 13544 +33, 4621 and 4253 to 1.0, 5075 to Word's pages;
left 3475 -30, 3955 -2, 6603 -2 (the last two unread). 2189 (§11.5, the foot rule) is not a candidate mover; its
float's area height is the docx4j session's to measure. 3475 was not fixed by (A) of §11.5 under docx4j's managers,
so it was traced here with their classpath (its recipe `~/fidelity-cr030/repro/r33-3475-howto.txt`, the renderer's
classes first): page 6 is a page-sequence of its own, so the band covers the list's start and the edge is the first
legal break on the page, after the empty break-before paragraph (a break between blocks, `Position:-1(Flow)`,
parts 0); the breaker then asks the flow to read again from its direct child. That child is not the anchor paragraph but
the empty paragraph carrying `break-before="page"` (the edge falls among its trailing elements under docx4j's
line manager), and a second trace, with prints in FOP's own flow and block managers, placed the loss in FOP:
`FlowLayoutManager`'s restart resets the block (`reset()`, with FOP's own note "won't work with forced breaks"),
the reset block serves its break-before again as a one-element list, the flow returns that list at once as a
forced break, the breaker strips the trailing break and has nothing, and the flow, still marked finished from the
first reading, is not read again: the page-sequence ends with the empty paragraph. docx4j's managers override
none of this; its element shape merely routes the restart to that block, where FOP's stock shape (test case 13)
routes it one level inside, to the block's line manager, where no reset happens. Fixed in `FlowLayoutManager`:
a block read again after an edge (`floatRestartLM`) gets `SUPPRESS_BREAK_BEFORE` on its context with
`FLOAT_RESTART`, since its break-before was served when the list before was read and the edge lies on the page
it starts. Under docx4j's managers, by its recipe, page 6 then draws 1714 characters against the control's 1713.
The forced-break restart of (A) never fires on either shape (the page-top edge's element is the keep penalty after
the forced break, not the break), and is harmless; it stays as a guard.

**11.7 The r34 gate (b241, b242; 2026-10-15): 13544 fixed, the frames withdrawn for now.** Control b241 (r33 to
r34 alone) 0 movers; candidate b242 15 movers, every gain held, 3475 off the list. Left: 13544 (+33 lines but 4
pages against Word's 3) and two frame documents, 3955 and 6603, which the docx4j session has taken out of the
obstacles on its side meanwhile (they keep their measured hidden band copy; gate b243).

13544, reproduced here from `~/fidelity-real/score/b242/fop/16_en-US_tbl_13544.fo`: a column-wide page-anchored
table at page y 513.8, its band 441.8 to 686.1 in a 697.9pt flow, so it clears the column and leaves 12pt below
its foot, where the anchor's first line does not fit and goes to page 2. The clearance to the foot (`PageBreaker.
pendingFloatClearance`, taken by the next part's `addAreas` as its space-before, fop/CR-022) was then applied to
page 2's first part, which began 240pt down ("Bottle Buddy Planning Sheet" at 311 against the control's 70.3 and
Word's 76.0). The clearance belongs to the page the edge lies on: `startPart` now drops it when it opens a new
page, so the content that did not fit below the foot starts the next page at its top (70.5 here). This guards
CR-022's `clear` and a `top-and-bottom` object at a page's foot the same way. Test case 15.

3955 (an address frame whose own lines were drawn 609pt low in b242) does not reproduce here on r34 with either
FOP's stock managers or docx4j's (its recipe's classpath, the frame's lines at 147.4 against Word's 149.8), and
the docx4j session retracted it: its comparison had paired Word's address line with the footer's repeat of the
same text; the frame is at 134.1 in control and candidate alike. Gate b243 (r34, frames out) against b241: 13
movers, every one a gain or neutral. 6603 (seven `top-and-bottom` frames on one page, each its own container at
its own paragraph, two pairs with identical positions; the body 86pt above Word's) is limit (ii) of §11.1,
several obstacles on one page: §11.8.

**11.8 Several obstacles on one page, 2026-10-15 (limit (ii) of §11.1 lifted; 6603's seven frames).** The breaker
took one obstacle at a time: an obstacle met while another was on waited for a later box, and was lost if none
followed. Now the page's obstacles are a set, and the lines at any height are narrowed by every obstacle whose
band holds it.

- `PageBreaker` keeps the obstacles taken up on the page being filled, in its flow coordinates (top, foot, the two
  intrusions, whether it clears the column), cleared when `startPart` opens a new page. `activeObstaclesAt(top, y)`
  gives the narrowing below a height, the largest start and end intrusions over the obstacles whose band begins at
  or above the top the edge was taken for and ends below the height, and whether any clears; `nextObstacleEventAfter`
  the next height at which that set changes, the lowest foot among the active or the lowest top below.
- At a start edge (`startObstacle`) the armed obstacles join the set, the active ones set the intrusions, and the
  float being handled runs to the next event. At an end edge the event is read back from the float's foot
  (`floatHeight + floatYOffset`): if obstacles are still active there, their intrusions replace the old ones and a
  new float is handled from the event to the next one (`handleStartOfFloat` again, or the clearance path when one
  clears the column), so the foot of one obstacle is the start of the rest; only when none is left does the float
  end as before. A list starting mid-page with an obstacle of the set whose top lies below it (`PageBreakingAlgorithm.
  initialize`, `nextObstacleTopAfter`) has the edge pending from that top.
- The event at an obstacle's top differs from one at a foot: the lines change from the first line whose text
  crosses the top, as at a start edge (`nextLineCrosses`), with no clearance, where at a foot they change from the
  first line whose box lies below it (`floatEndsAtTop`, carried from the breaker to the algorithm for the list).
- Arming (`armObstacleHeldBy`) takes every obstacle of the page: a second one while the first is pending joins the
  armed set and the edge is taken for the earlier top; one met while a float or an obstacle is on joins the page's
  set and brings the next event forward to its top, with the list read again from its start when the top lies
  above the box. The deferral of §11.5 and the page-top edge of §11.2 apply to the first obstacle of a page.
- Before the list's first box is handled, the boxes within its first page are scanned for the obstacles they hold
  (`scanObstaclesOfFirstPage`), each armed as if met where it lies: without this an obstacle whose box lay after
  the foot of another was never met in that float's list, which ends at the foot, and the list after the foot,
  starting below the obstacle's top, honoured it a line late (test case 18 found it).

Test cases 16 to 18: two obstacles on opposite sides with overlapping bands, held by one paragraph, by two, and
with the second's box after the first's foot: the lines beside one at 301pt, beside both at 151pt, beside the
other at 301pt, then full, in each. What remains of the limit: an obstacle met after a page break inside a float's
list, or at its edge, waits for a later box; and the scan covers a list's first page only, later pages of a long
list being walked as before.

**11.9 The r35 pair (b244, b245; 2026-10-15): the page-anchored half gated.** Control b244 (docx4j HEAD on r35)
against b241: 0 movers. Candidate b245 (`fox:wrap` written, frames out) against b244: 13 movers, no line lost:
`picture-page-square` +63, `table-floating-page-after` +20, the openers +6, `table-floating-anchor` +7, 13544 +33,
4621 and 4253 to 1.0, 9919 +4, 8362 +1, 13102 +1, 5075 at Word's pages; events equal but for one line overflow each
in 4253 and 5075. 13544 still ends a page over Word (4 to 3): its page 2 begins about 25pt lower than Word's (the
heading at 101.9 against 76.0, an empty line at 85.3, the anchor paragraph that did not fit below the table on page
1); Word's placement of that paragraph is unread. docx4j's side is written up (CR-032 §4.5 as built, its register,
CR-001 §6.6 item 11), uncommitted until Jason says; the merge of r35's commit (42f51bdd1) to `2.11-docx4j.7` is his
word; the frames return with r36 (§11.8) as their own gate.

**11.10 Phase A's remainder, decided by Jason 2026-10-15.** `fox:float-x` (§4.4, §6) is dropped from phase A: with a
line laid in one piece, a paragraph-anchored float at an x inside the column narrows the lines to the column less
the float's far edge, which docx4j already produces with the padding it writes inside the float, and CR-023's gates
measured that one-sided cost; the attribute would add nothing until a line can be laid in segments. The width
provider of §10.2 therefore belongs to phase B, where a line's width varies within a band, and is not built in
phase A. Phase A closes with the frames' gate on r36 (§11.8); phase B waits on Jason's word.

**11.11 The frames' control (b246, 2026-10-15): a regression of §11.8, fixed.** Control b246 (docx4j 597b168c9,
frames out, on r36, which is the merged head) against b245 on r35: 5 movers, all losses: `picture-page-square`
0.9564 to 0.7418 and 9 pages to 17, every case's page preceded by a page holding only the case's first line;
`table-floating-anchor` -4; 5075 -1; 6251 -1; 4253's overflow events up. Reproduced here from
`~/fidelity-real2/score/fidelity-probes-b246/fop/picture-page-square.fo` (17 pages) and traced. The probe's cases
are separated by forced page breaks in one page-sequence, which split the flow into several element lists; a fresh
list after a forced break begins a new page, but the page's obstacle set (§11.8) was cleared only when the breaker
opened that page, in `startPart`, which comes after the list's algorithm has run. So at the top of case 2's list the
set still held case 1's picture, whose top was found "pending" from the list's start (`nextObstacleTopAfter`), a
spurious edge was taken after the page's first line, the breaker started an obstacle that was not active there and
the page ended, and the case's real picture was handled on the page after. Two fixes in
`PageBreakingAlgorithm.initialize`: a fresh list, neither beside a float nor after its foot, drops the page's set
(`clearPageObstacles`), since it begins a new page or column whatever page the breaker has open; and the pending
check from the set applies to a list after a float's foot only, a list beside a float running to the next event
itself (on a float list it had taken a second edge one line below the first, for the obstacle just taken up). The
scan of a list's first page also stops at a forced break, a box after one lying on a later page. Test case 19 (two
cases in one page-sequence separated by a forced break, each with its picture). The probe renders 9 pages again
here, page 2's and page 3's pictures as on r35; the other four movers were not reproduced separately and are read
by the gate on r37.

**11.12 The frames' pair on r37 (b248, b249; 2026-10-15): a crash and two edges, fixed; one form's frames left.**
Control b248 (frames out, r37 against r35): the picture probe back, 6251 and 4253 gone; left
`table-floating-anchor` -4 and 5075 -1. Candidate b249 (frames on) found 5218, a form with eight small
`top-and-bottom` frames in two columns, throwing `NullPointerException` in `PageBreaker.handleFloatLayout`.
Three mechanisms, each reproduced here from the docx4j session's FOs:

- *The crash* (`~/fidelity-cr030/repro/r37-frames-npe-5218.fo`). The edge was taken at a keep penalty after a
  paragraph's last line, whose position is the line manager's own, where the next box with content is a nested
  block of the same paragraph; the restart resolution walked the next box's chain for the line manager, found it
  as the chain's leaf, and read a position below it that is not there. Now a break is an edge only where the
  restart from it resolves (`PageBreakingAlgorithm.edgeRestartable`, mirroring the resolution: a leaf position, a
  list item's, or a manager's own position with the next content box's chain passing through that manager, or
  the nearest of its ancestors, to a child, or the manager itself as the chain's leaf), and `handleFloatLayout`
  resolves the same way, with a fallback to the next block of the flow and a warning. A break before a box without
  content (a block's end marker) is no edge either. The form renders as its control, 4 pages, nothing lost; but
  its page-top frames are not honoured, since the one break before the picture line their band covers is that keep
  penalty of an empty inline run, from which the line manager, restarted at its own position, produces nothing
  new. A limit for now: `top-and-bottom` frames whose band lies in a paragraph's nested picture block.
- *`table-floating-anchor` -4, page 5* (`~/fidelity-real2/score/fidelity-probes-b248/fop/table-floating-anchor.fo`):
  case 5's margin-anchored table is CR-023's offset float, case 6's narrow table a `fox:wrap` obstacle, on one
  page. With the float's intrusion pending, the obstacle's arming took the second-obstacle path of §11.8, whose
  reference top had never been set, and the pending top collapsed to zero: the line at 156, whose text ends above
  the float's top, was narrowed. An obstacle met while an offset float is pending is now left for a later list
  (as r35 did), and the set-driven pending sets the reference top. The line is full width again; page 5's
  remainder (P07 over the float's table) is FOP's stock layout, the same on r35, r37 and now.
- *5075 -1*, two empty lines near a column-wide page-anchored table at the page's foot: unread here (the empty
  lines carry no text to measure by); read on r38 by the gate.

**11.13 The r38 pair (b250, b251; 2026-10-15): the head gated, the frames deferred.** Control b250 (docx4j HEAD
597b168c9, frames out, on r38) against b248: one mover, `table-floating-anchor` +4, back to 0.9000; every event
count equal. Candidate b251 (frames as `fox:wrap`, `both` sides, distances vSpace vSpace hSpace hSpace, replacing
the hidden in-flow copy that reserves the band): 5218 clean; 3955 (1.0 to 0.9804, -2 lines, 3 pages as Word) and
6603 (0.8788 to 0.8182, -2 lines) lose; nothing else moves. docx4j keeps the hidden band copy for frames and its
phase 5 (pictures, text boxes, tables) stays as committed, renderer-gated on `obstacles-in-the-line`. Of 6603's
ten frame containers four have no height (hRule auto), so they are absolute containers without a
block-progression-dimension; the body still ran into their bands. Answered: such a container's extent is known
before any line is broken beside it, its content being laid out on its own breaker and the obstacle registered
from that height (`registerObstacle`), so the cause lies elsewhere (the 5218 limit of §11.12, a box met after a
page break inside a float's list, or the set resolving to the wider side); the FOs are asked for, local only.
With this pair the page-anchored half of phase A, merged at f98834c2c and carried to c79fefc86, is gated on the
fork's head: control b250 against b245 through b248 is 0 movers but the +4 recovery, and the gains of §11.9 hold.

**11.14 6603's frames read (2026-10-15): a clearance over consecutive bands, and `fox:wrap="below"` for frames.**
The two frame documents' FOs (local only, `~/fidelity-cr030/repro/r38-frames-*.fo`) rendered here: 3955's
candidate is identical to its control under FOP's stock managers (its -2 is docx4j's managers' or its pagination,
not read further); 6603's body sat 148pt above its control's, which reserves the frames' band with a hidden copy.
Two things, both measured against Word's PDF of 6603 (`~/fidelity-real-c2/goldens-nofields/`, the body's heading
at 300.2 below the lowest frame's foot at 276.5):

- *The clearance ran to the first event only.* Ten frames with overlapping bands (tops 85.1 to 241.05, the
  tallest to 152.7): the first edge cleared to the small frame's foot at 22.7 in the flow, the next list knew only
  tops below that, and the taller frame still active there was forgotten, so lines were laid under it, and again
  at each later event. `PageBreaker.continueBesideObstacles` now serves both the start edge and the end edge: from
  the content's height it skips every consecutive clearing band as one clearance, then hands over to what is still
  beside the lines there (a float to the next event with the union's intrusions) or, with nothing, reads the next
  list as after a float's foot with the later tops pending; and every band begun by the content's height counts,
  not only those at or above the top the edge was taken for (frames anchored a few points apart). The event
  search after a start edge keeps the edge's top as its reference (an edge lies above its band, and the band's own
  top was being taken for the next event: test case 5 gained a line until that was put back).
- *Word does not lay a frame's text in the gaps.* With `top-and-bottom`, the model laid the heading in the 34pt
  gap between the second and fourth frames (177 against Word's 300): a Word frame that text does not wrap around
  is laid in its band and the text after its anchor continues below it, where a picture with top-and-bottom wrap
  has text up to its top (probe case 8). So a frame's band runs from its anchor to its foot: `fox:wrap="below"`
  (`EN_BELOW`), clearing the column like `top-and-bottom` with the band's top at the box that holds the
  container when the band lies below it. With it 6603's body starts at the lowest foot, 276.5, as Word's; the
  heading itself lands 82pt below Word's through the FO's own spacing (a 68pt heading block and a 12.6pt paragraph
  written for the hidden band copies), the docx4j session's to read. Test case 20 (two frames anchored at the
  page's top with a gap between, the body below the lower one).

**11.15 The frames on r39 (b253 to b255; 2026-10-15): 5218 and 3955 read.** Control b253 (r39 against b250) 0
movers; candidate b254 (frames as `below` for no-wrap frames, `square` otherwise) 3955 -2 and 5218 -3 with a page
over Word; 6603 held, its remaining 81pt the docx4j session's (its footer table's hidden band copy, measured
against the body's foot where the page's foot is right: b255, 0 movers, 6603's maxDy 22.8 to 16.9).

5218 (`~/fidelity-cr030/repro/r39-frames-below-5218-*.fo`, reproduced here, 5 pages to the control's 4): all
twenty-four frames are anchored in the empty paragraphs at the flow's start, the eight form rows at the page's
foot among them, so with `below` every band runs from those anchors and the body after them goes below the
lowest frame, at the page's foot. That is §11.14's rule, and Word's on 6603, but on 5218 Word keeps the body at
the same height as the foot frames ("1. ООО И." at x 118 beside a frame at x 130); both documents carry
`w:wrap="notBeside"`, so Word decides by something else, and which frames get `below` is the writer's choice
from the docx (told). Two renderer fixes found on the way: the deferral of §11.5 estimated what a clearing band
pushes down by the band's height, where it is the content laid within the band (`contentWithin`; a band above
every line pushes nothing); and a pending band wholly above the next line is given up rather than taking an edge
that would clear the page's content down by its height (`armedBottomInList`). Test case 21 (a column-wide frame at
the page's top anchored in the page's last paragraph, the body beginning 300pt down: nothing moves).

3955 (a `square` frame, no `below`): the candidate splits a three-line list item at the page's foot where the
control and Word start it on the next page; widows and orphans are 1, the stock managers render both FOs alike,
and CR-024 changed none of `ListItemLayoutManager`, `BlockLayoutManager` or `BlockStackingLayoutManager`, in
`FlowLayoutManager` only `addChildElements` (§11.6), which docx4j's subclass inherits. The restart at an edge
inside a list item goes through Apache's `ListItemPosition` path and docx4j's `WordListItemLayoutManager`'s
restart variant, where the difference must lie; offered to compare the element lists.

**11.16 The frames gated on r40 (b258, b259; 2026-10-15).** Control b258 (r40 against r39) 0 movers. Candidate
b259 (frames as obstacles): 6603 +4 lines in both corpora, to 1.0000; 3955 -2; nothing else; the probes unchanged.
The docx4j session's writer rule for frames text does not wrap around (`w:wrap` notBeside or none): `below` when
the frame's top lies in the page's upper half, `top-and-bottom` in the lower half (6603's letterhead and 5218's
heading frames `below`, 5218's form rows `top-and-bottom`); 5218 is at Word's 4 pages. The cut is the one its table
band reservation measured, a reading of two documents rather than a Word rule it can cite; a probe could settle
it. 3955: the item has no keep and no break in the docx or the FO, and Word leaves the page's last 77pt empty
though the whole three-line item would fit, so the control's break matches Word by the breaker's luck and the
obstacle path's 2+1 split is legal; the element-list comparison is deferred until Jason has decided what to keep.
With this the frames are in phase A's reach too, on docx4j's uncommitted side.

**11.17 Frames reopened (2026-10-15): the clearance lost in a chain of edges.** Jason reopened frames as obstacles
with a Word probe for the writer's rule (`frame-page-bands`, twelve cases, on the share for his run). The docx4j
session found that with every no-wrap frame written `top-and-bottom` (no `below`), r40 laid 6603's body through
the frames (the heading at 109 over the address frame) while the probe's own top-and-bottom cases held. Traced
here from `~/fidelity-cr030/repro/r40-frames-tb-6603.fo`: each edge after the first on a page lands in a list whose
content up to the edge is added by the float part alone (`PageBreaker.addAreasForFloats`), with no ordinary part
before it, and the clearance pending from the previous edge was taken only in the ordinary parts' loop
(`AbstractBreaker.addAreas`), so in a chain of edges, which frames with gaps between them produce, every clearance
after the first was lost: the first clearance (12.6 to 81.8 in the flow) was in the list's heights and not in the
areas, which then ran 69pt above the breaker's coordinates. The float part now takes the pending clearance as an
ordinary part does. With `below` there is one edge and one clearance, which is why that path was right. With the
fix, plain `top-and-bottom` on 6603 lays the heading at 230.8, in the gap below the 187pt frames and above the
241pt ones, the gap layout the probe's cases pin; Word has it at 300.2, below them all, which `below` gives. The
probe decides which Word applies to a no-wrap frame, and `below` stays or goes by its reading.

The probe's golden (Word's run, read by the docx4j session the same day) decided it: cases 1 to 9 follow plain
top-and-bottom to 0.3pt (text above a frame, in a gap between two, below, overlapping and auto-height frames
alike), `w:wrap="none"` gets no band, and an at-least frame's band is its at-least height. So `below` was dropped
(d89ccf85f: `EN_BELOW` gone, `ENUM_COUNT` back to 212, test case 20 rewritten for top-and-bottom), and
`block-progression-dimension.minimum` on an absolutely or fixed positioned container with an auto height is now the
least of its extent (`BlockContainerLayoutManager.getNextKnuthElementsAbsolute`): its viewport and its obstacle are
the greater of the minimum and the content, which is a word processor's "at least" frame. docx4j writes `.minimum`
for those frames from r42.

**11.18 A band's top inside the first line after an edge (2026-10-15): 6603's heading under docx4j's managers.**
With plain top-and-bottom on r41 and r42, 6603's heading sat at 290.25 under docx4j's managers where Word has
300.2, an empty paragraph of 12pt in the 11.35pt gap between the frames' foot at 229.7 and the next frames' top at
241.05 (the docx4j session's labelled FO, `~/fidelity-cr030/repro/r42-6603-labelled.fo`, whose readings a render
through docx4j's own FOP path reproduces here). Traced at the pending-edge decision: the clearance from the upper
foot stopped at 229.7, the lower band not being active there, and the restarted list began directly with that
paragraph's 12pt box, so the first legal break the algorithm considered came after it, at 241.7, past the pending
top. The band's top fell inside the first line after the edge, and nothing tested that line: the §11.4 boundary
element serves a top inside a paragraph's first line on the first reading, not a list that opens with the line.
Under the stock managers the same line is 841 + 10318 + 841 (the leading split around the text), its text bottom
at 240.86, under the top by 0.19pt, so the stock laid the heading in the gap by the §11.3 rule and showed nothing.
Now `PageBreaker.continueBesideObstacles` tests the first line after an edge against the next band's top below the
clearance (`PageBreakingAlgorithm.firstLineTextBottomAfterEdge`: the space-before plus the line height of the
first box after the edge, by the §11.3 rule, or the box itself where it is no line): a band whose top the line's
text crosses is beside that line, and a clearing one extends the clearance to its foot, consecutive bands as
before; a narrowing one starts its float from the clearance's end. The end-edge branch goes through the same
routine for a real float's foot too (its no-obstacle case is what the branch did). Test case 22 (two
top-and-bottom frames 10pt apart, the 16pt line's text 11.1pt: one clearance of 90pt). 6603 under docx4j's
managers: the two empty paragraphs at 276.5 and 288.5, the heading's glyphs at 302.25, from 290.25; the stock
managers unchanged. Retraction (the docx4j session, the same evening): Word's heading glyph top is 302.2 in
real-c2's golden (302.7 in real's), not the 300.2 carried through §11.14 to §11.17 and the first text of this
section without a re-reading of the golden; r43's 302.3 is at Word's, and the lines after it within 0.1pt. There
is no gap left. A labelled copy (PX15 to PX21) is on the share for Jason's Word run, to confirm each empty line's
place. Gated b268 (r43, the frames rule with docx4j's widows and soft-return fixes, 5f584872c): the frame probe
+32, nothing else moved.

**11.21 A paragraph's last line fitted above a band with its after-border and padding (2026-10-16): m1's 42pt.**
With §11.20 m1 kept its tables, and the content after the band was still about 42pt high against Word. The docx4j
session read the cause in the docx: the empty paragraph after the address table carries a bottom border with 30pt
of border space (`w:pBdr`, `w:space`), and its line fits in the gap above the band where the border and space do
not; Word lays the whole paragraph below the table, the fork laid the line above with its padding and border run
into the band. It cut two Word probes to settle the rule, `table-floating-page-border-above` (ten cases) and `-2`
(eight), one case a page, exact 14pt lines, the flow ending at 142pt, a full-width page-anchored table at 158pt,
then P and lines a1 to a4; Word's goldens of 2026-10-16 and readings in `~/fidelity-cr030/repro/r45-border-above-band{,-2}.txt`
(docx4j CR-032 §4.5.3). Word's rule: a paragraph's last line is fitted above the band together with the border and
padding its block closes with, the border's width counted (probe 2 cases 1 to 3: 156 + 3 goes below, 156 + 1.44 +
1 = 158.44 below, 156 + 0.5 + 1 = 157.5 above); where they do not fit, that line alone goes below the band, widow
control on or off (probe 2 cases 4 to 8: two lines split 1+1 and three 2+1, line 1 or lines 1 to 2 above, the rule
below the table); the space after the paragraph does not count (probe 1 case 2), the space before does (case 6,
right since §11.3). r45 had 7 of 10 and 2 of 8 at Word's lines; the rest kept every line above, a1 high by 17 to
46pt. Built: `PageBreakingAlgorithm.textBottomOfBox` is the §11.3 text bottom plus `closingAfterBox`, the border
and padding the space resolver kept at the break after the box (`SpaceResolver.borderAndPaddingBeforeBreak`, the
after-side `BorderOrPaddingElement`s of its first part, a `SpaceElement` never counted; at a list's end, its active
part), 0 where a box with content follows first, so a line that is not its block's last counts nothing; used by
`nextLineCrosses` (the pending top and the next band's top at a foot) and `firstLineTextBottomAfterEdge` (§11.18).
The edge falls on the break before the last line, a §11.4 element where the widows keep it, which the restart
reads again as before; nothing above it moves. Test cases 25 to 27 (a one-line paragraph with padding-after 30pt
and a 1.44pt border below a band that its line alone fits above; the same without the padding, above; a two-line
paragraph whose second line alone goes below). Both probes rendered here through the renderfo harness under
docx4j's managers: every case at Word's lines, a1 within 0.1pt and every rule top within 0.25pt (probe 1 case 1:
P 209.2, the rule 241.9, a1 254.7 to Word's 209.3, 242.0, 254.7; probe 2 case 7: lines 1 and 2 above, the rule
269.9 to 270.1, a1 282.7 to 282.8). Jason's order via the docx4j session: in `.7`, before the push. Gated b273
(r46 against r45's b271, the docx4j session, 2026-10-16): 0 movers on the four corpora, events equal in every class;
the two border probes 0.9876 and 0.9556 to 1.0000; m1's rule at 307.7 to Word's 308.3, its body within 0.8pt, its
remaining offsets (the letterhead's top about 4pt, page 2's start about 22pt) the same on r45, so not this rule's.
Released in `2.11-docx4j.7` (2026-10-16).

**11.20 A sliver beside a page-anchored object, and a block wider than the room (2026-10-15): m1's tables lost.**
Jason found, testing `.7` in the sample, that a letterhead (m1, a user's document, local only) lost both flow tables
after its page-anchored table, under docx4j's managers; under the stock ones the first. Traced here with the
renderfo harness: the container is 18pt from the left, 566.75pt wide with 9pt distances, in a 576pt column from
x=18, so the room at the end side was 0.25pt, and `Obstacle.intrusionsIn` counted it as room (`<= 0` was none).
The band was a narrowing float with a start intrusion of 575750, not a clearing one; the list restarted at the
start edge began with a small block, a 6.1pt container and the "Attn" table, all laid beside the band at 0.25pt,
the table's content gone; the end edge came only before the next text line, which cannot fit beside a float
(float-overflow-below is a rule for lines), so the clearance to the foot was taken after those three boxes. Not a
restart defect: the table's elements were there, and the restart variants were not involved. The probes had tables
after a band's foot (`table-floating-page-after`), never beside one. Two rules: a free side under 1pt beside an
obstacle is no room (`Obstacle.MIN_ROOM`, a numerical margin, not Word's rule), so the band clears the column as
top-and-bottom does; and a block-level box that asks for more width than the room beside a band, by its FO (a
table's inline-progression-dimension when not auto, else the sum of its fixed-layout columns; a block-container's
width when not auto: `PageBreakingAlgorithm.fixedIPDOf`), goes below the object as a word that does not fit does:
the end edge is taken before it (`overflowsBesideFloatAtNextBox`), and when it is the first box after the edge,
where no legal break precedes it (the §11.18 shape), the clearance runs to the band's foot
(`PageBreaker.continueBesideObstacles`, `firstBoxAfterEdgeFixedIPD`). The widths read are the FO's: a paragraph's
laid width is the column's at the first reading, which would have made every band clear. Test cases 23 (a 300pt
fixed-width table first after an edge beside a 100pt room) and 24 (a 0.5pt sliver). m1 under both manager sets:
Attn at 277, Notice Name at 305, Dear at 415. Against Word (319.9, 347.3, 457.7) everything after the band is 43pt
high: the start edge fell inside the 31.4pt glue after the anchor paragraph (the band's top at 80878 in the flow,
the edge at 110126) and the clearance runs from the edge to the foot, so that space is swallowed, where Word keeps
it below the object; the docx4j session has it as a probe to cut, no content lost. r44 (the two rules as first
written) was gated b270 against b268 and lost: the probe `table-floating-pair`, plain `fo:float` with no `fox:wrap`
and at Word's to 0.2pt on r43, -1 line and its page parity to 0.8732; corpus 8985 -7 lines. The second rule had
been written into the end-edge test of every float, so a fixed-width table beside a text-anchored floating table
went below it where Apache FOP's placement had matched Word. It is confined to an obstacle's band
(`handlingObstacle()`); the first (`Obstacle.MIN_ROOM`) never reached a float. Full suite 3927/0, checkstyle and
spotbugs clean; r45.

**11.19 Widows and orphans beside an obstacle (2026-10-15): 3955's list item.** The docx4j session's 3955 split
(§11.15, §11.16: a three-line list item 2+1 at page 1's foot with the frame written as an obstacle, whole on page
2 in its control and in Word) was read here from its element lists under its managers. Both first readings carry
the item as one box of 34497 (three lines of 11499; the stock list-item merge makes one box where the body has no
legal break); the candidate's re-read after page 1's band edge carries it as three boxes with zero penalties
between, and the page's foot takes the split. Every list-item call goes through docx4j's
`WordListItemLayoutManager.getNextKnuthElements` with null restart arguments, so its restart variant is not the
difference: the body's elements are. The FO's blocks carry no widows or orphans, so FOP's default of 2 holds on
the first reading, the body's soft return counted across by docx4j's `linesAcrossSoftReturns`; on the re-read,
`handlingFloat()` relaxes both to 1 and drops that count, which is Apache FOP's own rule beside a side float, in
the stock `LineLayoutManager` at two sites and copied into docx4j's. It exists so a float's edges can be found at
any line. A word processor keeps widow control beside a frame, and for an obstacle the §11.4 elements already mark
the boundaries, so the fork keeps the FO's widows and orphans beside an obstacle: `PageBreaker.obstacleFloat`,
set where an obstacle's band starts a float and cleared where an fo:float does, read as
`PageSequenceLayoutManager.handlingObstacle()`; the stock line manager relaxes only when `handlingFloat()` and not
`handlingObstacle()`, and its changed-elements path (`getChangedKnuthElements`, the re-read beside a band) now
emits the §11.4 element within the widows and orphans as the first-read path does; the page breaker admits that
element at a band's foot as well as at a pending top, where `handleBox` has found the foot at the box across it or
the foot test fires at the element (`handlePenaltyAt`). Without the admission the foot was one line late where it
fell within a paragraph's last two lines (test case 1 narrowed eight lines for seven). The stock managers split
3955's control too, at the soft return, which the stock does not count across; so under the stock managers this
change is measured by the layout tests only, and 3955 moves when docx4j's copy mirrors the two changes, told.

## 12. Phase B reviewed against the current code, 2026-11-11

Jason asked on 2026-11-11 for §4.3 to be re-reviewed against today's code and re-sized. The design of §4.3 is from
2026-10-08, and §10 reviewed it before phase A was built. Since then the context has moved in four ways:
- phase A was built as a virtual float (§11), not with a per-line width;
- the width provider of §10.2 was dropped (§11.10);
- Word mode moved into the fork (`fop/CR-031`);
- `fop/CR-032` to `fop/CR-039` grew the float-edge logic. Since phase A's merge (f98834c2c), `PageBreaker` has grown
  by 377 lines, `PageBreakingAlgorithm` by 722 and `LineLayoutManager` by 428.

Items 10 and 11 are the measure (Enterprise CR-001 §6.6), with item 63, which is phase A's one-piece line failing
between two obstacles.

### 12.1 What phase A built, and what it means for B

A band is handled as a float:
- The page breaker reads the list again from the edge with the column narrowed by a start and an end intrusion
  (`PageSequenceLayoutManager.getCurrentColumnWidth`, the list's reference width; `PageBreaker.updateLayoutContext`).
- The flow shifts each block's area by the start intrusion (`FlowLayoutManager.addChildArea`).

So everything in the band (lines, tables, containers, list items) gets one narrower width. A gap in the middle
cannot be expressed that way. Nothing below the flow knows where the column is, so a line manager cannot tell which
part of its width an obstacle covers.

The band's edges are where the past defects were: CR-020 and CR-022 to CR-039. The code reads the intrusions and
`handlingFloat()` or `handlingObstacle()` at 26 places in `PageBreaker`, 16 in `PageBreakingAlgorithm` and 14 in the
layout managers below them.

### 12.2 The design, changed

**(a) Segments for lines only; the band otherwise as in phase A.** The page breaker publishes the band's free
segments in column coordinates on the page-sequence layout manager, beside the intrusions it sets now. For those
intrusions it takes the widest segment the side rules allow, which is phase A's one-piece line.
- A line manager that reads segments lays its lines across them.
- A table, container or other block in the band is narrowed to the widest segment as now, or goes below by §11.20's
  rule. Word does this (§12.3, 7): a table after the anchor goes in the left gap at the margin, with nothing set in
  the right gap beside it. The gaps were equal, so a tie goes to the first segment. With unequal gaps, whether Word
  takes the first or the wider is unmeasured.
- **Corrected by the second round (§12.3, round 2).** Word sets a block of fixed width in the FIRST segment it fits,
  in reading order, not the widest. If it fits neither, it goes below the object at its foot.
  - A table of 80pt in gaps of 100 and 183pt goes in the left gap. Phase A's one-piece rule, and docx4j's render on
    r73, put it in the right one.
  - A table that fits only the right gap goes there, at the gap's start.
  - A table wider than both gaps (fixed, autofit with an unbreakable word, or 100%) goes below the object, not
    shrunk: §11.20's rule, with the room the widest segment.
  - Nothing is set in the other gap beside the table. The next paragraph starts below the table, in both segments
    while still in the band.
- **The intrusions therefore depend on the block, not only on the band.**
  - At the band's start edge the page breaker takes phase A's widest segment, which serves lines (they read the
    segments) and a block that fits only there.
  - Before a block that fixes its width, inside a both-sides band, the page breaker takes an edge and re-chooses: the
    first segment it fits, or below the object. The existing edge before a table wider than the room (CR-031 §11,
    `wide-block-below-float`) is where that choice goes; today it can only end the band.
  - After the block, the lines need no new intrusions.
  - Several blocks of different widths in one band are each chosen at their own edge.
- The page breaker sees the same element list (one box per visual line) and the same intrusions. The edge rules of
  CR-020 to CR-039 therefore stand unchanged, and none of the 56 reads is touched.

The cost of this choice: a line's area may reach outside its block's rectangle, with a negative start indent when
the widest segment is not the first. Renderers place a line by its start indent and then each inline area in turn
(`AbstractRenderer.renderLineArea`), so it draws correctly. A paragraph's own border or background in the band
covers only the narrowed block.

The alternative, a band at full width with segments for lines and new rules for every other block, reopens all 56
reads and the rules around them. It is not recommended.

**(b) One `LineArea` per visual line, not two.** `addInlineArea` (shared with Word mode) runs its child loop once
per segment, each with that segment's own space and IPD adjustment, so each segment justifies or aligns in its own
width. Between the two it places an `inline.Space` area as wide as the gap. Renderers, the area tree and the
intermediate format need nothing. §4.3's second `LineArea` needed a no-advance flag in `BlockLayoutManager` and in
every renderer's block stacking; that is no longer needed.

Two limits:
- `LineArea.finish` applies one variation factor to the whole line when it re-justifies later, after a page-number
  citation resolves.
- `BidiResolver.reorder` works on the whole line. A right-to-left paragraph therefore keeps phase A's one-piece
  line, documented, unless Word's behaviour is measured.

Word's right-to-left rule is now measured (§12.3, 10): each band line fills its right segment first, and each
segment aligns at its own start. So this limit can go. The line is laid in logical order, so the first segment
filled takes the right segment's width, and the segment's slack goes into the space area after it. The whole-line
reversal then puts each segment's content in its place, with the gap between. This is not yet tried. A run of the
other direction that spans the segment boundary is a limit, and Word's behaviour there is unmeasured. Right to left
is a separate row in §12.4, for Jason to take or leave.

**(c) The element list per visual line.** `postProcessLineBreaks` (shared) merges a visual line's segments into one
box, as tall as the taller segment, with one position holding both ranges. Widows, orphans and keeps then count
visual lines with nothing further. §4.3's line-count map through `LineLayoutPossibilities` is not needed; the merge
holds it.

The same merge is needed in `getChangedKnuthElements`, and in the restart positions between a paragraph's sequences
(`fop/CR-037`).

Word's readings (§12.3, 1 and 2) settle what a visual line holds:
- **A paragraph that ends in a segment ends its visual line.** The next block starts on the next line, so a visual
  line never spans two line managers.
- **A `w:br` goes on to the next segment.** docx4j writes each `w:br` as a zero-height nested block, which divides
  the line manager's paragraph into sequences (CR-037 §1). So the merge must span those sequences: the breaker
  carries its segment across an empty block's sequence, and CR-037's restart positions between sequences must also
  hold the middle of a visual line. A nested block with content is not a `w:br`, and still starts a new line.

**(d) The breaking: Word mode only.**
- **Word mode** (`WordLineLayoutManager`'s greedy `findBreakingPoints`, which is docx4j's path: `WordLayoutCustomizer`,
  on by default with `word-layout`) fills segment by segment. It skips a segment its next word does not fit, Word's
  rule (item 10; CR-032 §3, "any room at all"). Tab stops, the emergency break and CR-023's mark then measure against
  the segment.

  Word's readings (§12.3, 4 and 6) refine this:
  - **Tab stops** keep Word mode's measure from the margin. What is new: the stops the object covers are skipped,
    and a tab whose stop lies in a later segment takes the text there, at the stop. A dotted leader across the object
    is unmeasured.
  - **The skip rule** holds line by line. A word that doesn't fit the left segment goes to the same line's right
    segment, and the next line's left segment is tried again.
  - **A minimum segment width.** A segment narrower than Word's minimum is no segment at all. The minimum is 18pt (a
    quarter inch, 360 twips; §12.3, round 1). It holds for either side and at 10pt and 20pt text alike, and applies to
    the free gap, not to the object's distance from the margin. So it is one constant, beside phase A's `MIN_ROOM`.
  - Phase A's `MIN_ROOM` (1pt, §11.20) is a different case: a sliver that is a line's only room. Whether Word's
    segment minimum also applies there is unmeasured.
- **FOP's own Knuth breaker** would take per-line widths easily. `computeDifference` uses the constant
  `getLineWidth()`, but `BreakingAlgorithm` already keys its active nodes by line (`activeLines`), as
  `PageBreakingAlgorithm` does for pages of different heights. However, a segment narrower than the word total-fit
  puts there gives an overfull line, and Word's skip rule has no total-fit form.

Recommended: segments in Word mode only. FOP's own layout keeps phase A's one-piece line on the widest side, a
documented limit of a `fox:` extension.

**(e) A line manager's x-range.** It comes from its block's resolved start and end indents, plus the start intrusion
the flow shifted the block by. XSL makes those indents relative to the column for blocks in the flow and for list
item bodies. Lines in table cells and block-containers are not segmented: their table or container is narrowed or
cleared whole, as now.

Word's rule is the intersection of the line's own range with the free gaps (§12.3, 3 and 8):
- the left segment starts at the block's start indent, plus the first line's text-indent, and ends at the gap;
- the right segment starts at the gap and ends at the block's end indent;
- an indent never moves a segment's edge at the object.

A list label is in the left segment, at the label's own indent.

FOP's `fo:float` works differently: it adds the indent to the intrusion. docx4j's render of 3a, beside a left
`fo:float`, starts at 441.65, the gap plus both indents. Whether Word adds the indent beside a one-sided object is
not in this probe. That is a phase A question, not B's.

**(f) Which objects: obstacles only.**
- **What docx4j writes today** (`WordLayoutFixups`):
  - a picture anchored to its paragraph with square wrap: an `fo:float`, left or right by its centre (`x + w / 2 >
    col / 2`);
  - an obstacle: only for a picture positioned on the page (`pageY`).
- **The common case of item 10**, a centred picture anchored in its paragraph: docx4j would write it as the
  anchor-relative obstacle phase A already supports (`absolute-position="absolute"`, `fox:wrap="square"`,
  `fox:wrap-sides="both"`). `WordLayoutFixups.positioned` already makes that container.
- **No both-sides `fo:float`.** The fork does not give `fo:float` both sides, so §4.4's `fox:float-x` and
  `fox:wrap-sides` on `fo:float` are withdrawn.
- **The corpus has never exercised the anchor-relative obstacle**, since docx4j writes only fixed ones today, so its
  first gate is part of B.
- **The same lines either way.** The same object positioned on the page gives exactly the lines of the one anchored
  in its paragraph (§12.3, 9). How docx4j anchors the obstacle doesn't change the segments.

**(g) Item 63 is subsumed.** The free segments are computed from the obstacles' rooms: the page's obstacle set
carries each obstacle's room start and end beside its intrusions (`armObstacleHeldBy`). The widest permitted segment
is phase A's intrusions, so a negative room cannot arise. Item 63's interim fix is then not needed.

§10.2's width provider stays dropped: Word mode is the fork's own now, and the shared line manager reads the
segments from the page-sequence layout manager. §10.3's fixed point is not needed either: as in phase A, the band's
lines are real lines in the element list, which the page breaker measures.

### 12.3 Word's rules, measured 2026-11-11

docx4j-cc cut a probe on Jason's word ("let's measure those word rules"): 22 cases, read from Word 16.0.20326's PDF
on 2026-11-11.
- **Its readings** are in docx4j `docs/developer/change-requests/CR-080-notes/bothsides-findings.md`, uncommitted
  there when read. The builder (`build_bothsides.py`) and the case list (`probes-bothsides.tsv`) are beside it.
- **Word's PDF** is bridge set `fop-cr024-bothsides`, file `fb10-bothsides`.
- **The geometry**: A4 with 1in margins (column x 72 to 523.3), Arial 10pt single. The object is 150 by 120pt at
  x 222.65 to 372.65, square on both sides, with distances of 9pt. So each gap is 141.65pt: x 72 to 213.65, and
  381.65 to 523.3.

The answers, with what each means for §12.2:
1. **A paragraph ending in the left segment** leaves that line's right segment empty. The next paragraph starts on
   the next visual line. For §12.2 (c): a visual line belongs to one line manager.
2. **A `w:br` goes to the next segment, not the next line.**
   - From the left gap, the next word starts the same line's right segment (x 381.74).
   - From the right gap, it starts the next line's left segment.
   - For §12.2 (c): the merge must span a line manager's sequences.
3. **Indents.** The left and first-line indents apply to the left segment only, and the right indent to the right
   segment only.
   - With left 36 and first line 24, the first line starts at 132.05 and later left segments at 108.05. The left
     segments run to the gap.
   - The right segments start at the gap (381.74) and end at 486.25, inside the right indent.
   - A hanging indent puts the first line at the margin.
   - For §12.2 (e): a segment is the intersection of the line's own range with the gap.
4. **Tab stops** are measured from the margin, as on any line, and run across the object.
   - A tab whose stop is in the right gap takes the text there, at the stop (x 402.17), not at the segment's start.
   - Default stops under the object are skipped. The next one is the first in the right gap, 396.
   - A tab whose text doesn't fit the right segment starts the next line, at that line's first stop (108.05).
   - For §12.2 (d): tabs keep their measure; the skip and the move to the next segment are new.
5. **Justification is per segment, and a paragraph's last line is its last segment.**
   - On the visual line holding the last word, the left segment is stretched to the gap (213.52) and the right
     segment is set at its natural width.
   - Centred and right-aligned text aligns within its own segment. This was seen only on one-word paragraphs.
   - For §12.2 (b): holds as designed.
6. **A segment has a minimum width, between 15 and 30pt.**
   - A 15pt gap is left empty, even for "a" (5.56pt), "to" and "the" (13.9pt), which fit.
   - Gaps of 30 and 60pt take any word that fits ("the a", 22.24pt; ab006, 27.81pt).
   - A word that doesn't fit goes to the same line's right segment, and the next line's left segment takes the word
     after it.
   - For §12.2 (d): the skip rule holds, plus a minimum.
7. **A table after the anchor paragraph** (auto at 118pt; fixed at 100pt) goes in the band, in the left gap at the
   margin. Its top is just under the anchor's last line.
   - Nothing is set in the right gap beside it.
   - The next paragraph starts below the table, in both segments.
   - For §12.2 (a): holds, with a tie going to the first segment.
8. **A list label** (left 36, hanging 18) is in the left segment at 90.05, with its text at 108.05. The right
   segments start at the gap, with no indent. For §12.2 (e): holds for list item bodies.
9. **The same object positioned on the page** gives exactly the lines of 1a. For §12.2 (f): the anchoring doesn't
   matter.
10. **Right to left** (`w:bidi`, Hebrew, aligned at the start). Each band line fills its right segment first, then
    its left. Each segment aligns at its own start: the right edges are at 523.53 and 213.81. For §12.2 (b): the
    right-to-left limit can go.

Not measured:
- **The minimum's exact value**, and whether it follows the font size. docx4j-cc offers a round for it: gaps of 16
  to 29pt, with 10pt and 20pt text.
- **A table wider than a gap**, and, with unequal gaps, whether Word takes the first or the wider.
- **Alignment on a line that uses both segments.** Justification of a segment that is not the last was seen in one
  case only (5b). Centring and right alignment were seen only on one-word paragraphs.
- **A dotted tab leader across the object.**

docx4j's render of the probe (b412 on r71; b420's jars give the same text positions):
- **3a onwards** are one piece, on the right of the object. docx4j writes the picture as a left `fo:float`: its
  centre is the column's, so `x + w / 2 > col / 2` is false. The left gap therefore stays empty, and 3a's first line
  starts at 441.65. 6a matches Word only because of this.
- **1a to 2b draw no object.** The anchor paragraph's `fo:float` is set in the flow and never drawn, and the lines
  run at full width. This loses a picture, and it is a defect whether or not B is built. Traced the same day, both
  halves:
  - **docx4j's half** (docx4j-cc): `WordLayoutFixups.hoistFloats` (since 17.1.0) moves every `fo:float` that comes
    before the document's last block inside an inline (how a `w:br` in a run is written) up to the flow, before its
    paragraph. It works around a FOP NullPointerException from `TraitSetter.setVisibility`.
  - **FOP's half** (here): a float that is a direct child of `fo:flow` is dropped without a message.
    `FloatLayoutManager` returns a zero-width anchor box, and only `LineLayoutManager` turns anchors into a
    `KnuthBlockBox`'s floats (`FloatContentLayoutManager.checkForFloats`). The flow's list holds the bare inline
    box, so the page breaker never sees the float, and no area is made.
  - **It is Apache's.** Seen on r71 with docx4j's managers and the stock ones, and on an Apache `main` build
    (1301bcf74 plus one unrelated commit). Minimal FOs show it for an SVG and for an external graphic, with and
    without `fox:float-offset`. The same float inside its paragraph is drawn.
  - **The NullPointerException is not reproduced.** With the four floats put back in their paragraphs, which is
    the shape the hoist avoids (2a holds the float and the `w:br` in one paragraph), r71 draws all four, under
    docx4j's managers and the stock ones, and Apache `main` draws them too.
    - The first version of this note said that without naming the reason, which I should have found in §6.6
      before writing it. The NPE is Enterprise item 36, fixed by `fop/CR-011` and on Apache `main` as FOP-3348
      (5be8c69b6, 2026-10-05; it is in the Apache FOP 2.12 release).
    - Item 36's own repro (`docs/developer/repro/float-then-block-in-inline-npe.fo`) passes on both, and its text
      after the break is drawn.
    - The record is items 36 (amended) and 66 (new), Enterprise 2dc4588.
  - Tools: `~/fop-session-tools/2026-11-11-bothsides-lost-float/`.

**Round 2** (2026-11-11, on Jason's order: "it is worth it. do the minimum-width round and the table wider than
either gap measurement").
- docx4j-cc built both cases from fb10's geometry: bridge set `fop-cr024-bothsides-r2`, files fb20-minimum (49
  cases) and fb30-tables (6), one case a page.
- Word 16.0.20326 ran them silently. Readings are in docx4j `CR-080-notes/bothsides-findings.md` §4, uncommitted there
  when read; the case list is `probes-bothsides2.tsv`, its builder `build_bothsides2.py`.

The segment's minimum is 18pt:
- Gaps of 16 and 17pt are left empty in every series:
  - A: left gap, 10pt text, distL and distR 9pt;
  - B: left gap, 20pt text;
  - C: right gap, 10pt text;
  - D: left gap, distL 0.
- From 18pt every case uses the gap, on 11 of the 12 band lines (all six at 20pt).
- An 18pt gap takes two 10pt "a" words (x 72.02 to 86.03; mirrored in C, 505.39 to 519.39), or one 20pt word (72.02
  to 83.10).
- So the minimum follows neither the font size nor the side. It applies to the free gap, not to the object's distance
  from the margin.
- 18pt is a quarter inch (360 twips).

A table in the band takes the first gap it fits, or goes below the object:
- **T1**, equal gaps, a fixed 200pt table: below the object, its top at 227.08, the object's foot (226.97). x 72.02,
  width 200.48.
- **T2**, an autofit table holding one unbreakable word of 190pt: below the object and not shrunk, width 189.92.
- **T3**, gaps of 100 and 183.3pt, a fixed 120pt table: in the right gap, in the band. Top 118.08, x 340.22 (the
  object's right plus distR), width 120.53.
- **T4**, the mirror (gaps of 183 and 100.3pt): in the left gap at the margin. Top 118.08, width 120.53.
- **T5**, gaps of 100 and 183.3pt, a fixed 80pt table, which fits both: the LEFT gap, the first, not the wider. x 72.02,
  width 80.45.
- **T6**, a 100% table: below the object, x 72.02, width 451.40.
- **After the table**, in every case, nothing is set beside it in the other gap. The next paragraph starts below the
  table: full width where the table is below the object (T1, T2, T6, at 272.9), or in both segments while still in
  the band (T3 and T5 at 164.0, 72.0 to 160.2 and 340.2 to 522.0; T4, 72.0 to 207.0 and 423.3 to 511.5).

docx4j's render on b424's jars (r73):
- T1, T3, T4 and T6 are Word's.
- T5's table goes in the right gap, the widest (340.0), where Word takes the left.
- T2's autofit table is 199.78pt wide against Word's 189.92. That is docx4j's autofit width, not the fork's band.
- After T3 to T5, the next paragraph's band lines are one piece in one gap (phase A's), where Word's span both.

Not measured: a both-sides band holding two tables of different widths, and a right-to-left table in the band.

The eight questions as first asked, kept:
1. A paragraph ending in the left segment: does the next one start in the right segment of the same visual line,
   or on the next line?
2. The same for a line break, `w:br` (a nested block in docx4j's FO, a new sequence here).
3. The first line's indent and a hanging indent: in the left segment only? The right indent in the right segment?
4. Tab stops in a segment: measured from what?
5. Justification, and a paragraph's last line, per segment.
6. The narrow segment: kept when one word fits ("any room at all"), or a minimum?
7. A table in a both-sides band: below the object, or beside it in a segment?
8. A list label in the left segment.

### 12.4 Size

| piece | days |
|---|---|
| page breaker: rooms in the page's obstacle set, free segments per band, the widest as the intrusions (item 63), segments published and cleared at the same events; the 18pt minimum; an edge before a fixed-width block in a both-sides band that re-chooses its segment, the first it fits or below (§12.3, round 2) | 2.5 to 3.5 |
| element list: the visual-line merge in `postProcessLineBreaks` and `getChangedKnuthElements`; segmented positions; widows, orphans and keeps per visual line; the restart positions between sequences; a `w:br`'s next segment, the merge across a line manager's sequences (§12.3, 2) | 3 to 4.5 |
| areas: `addInlineArea` per segment with the space area; alignment, justification, first-line indent and last line per segment; change bars | 2 to 3 |
| Word mode's breaker: the segment widths in the greedy loop and `computeDifference`; tab stops from the margin, with the object's stops skipped and the move to the next segment; the emergency break, CR-023's mark, the skip rule and Word's minimum per segment | 2 to 3 |
| a line manager's x-range, the intersection of §12.3's 3 and 8 | 0.5 to 1 |
| right to left, segments in reverse order (§12.3, 10); optional | 0.5 to 1 |
| tests: layout tests (both sides, a sliver, two obstacles, a paragraph across the band's foot, widows at a page's foot), Word-mode tests, the full suite, the Word probe read | 2 to 3 |
| gate rounds with docx4j | 3 to 5 |

That is 15 to 23 working days, plus 0.5 to 1 for right to left, against §6's and §10.6's 2 to 3 weeks.
- It was 13 to 20 before §12.3's readings, and 14 to 21.5 after the first round.
- Most of the readings confirm the design. What changes the size:
  - the `w:br` rule, 1 to 1.5 days;
  - right to left, now possible and optional;
  - the second round's per-block choice of segment, 1 to 1.5 days. The minimum is now one known constant.
- The increase over §6 is §12.1's: the segments must be carried past a flow that only knows one narrowing.

The gate rounds are the least certain row. Phase A went through eighteen drops (r29 to r46) and twenty-one sections
(§11.1 to §11.21). The same work done the §4.3 way, a full-width band, would add a week or more to the page breaker's
row and to the gate rounds, at the place where the past defects lived.

Calibration, for Jason to weigh, not a promise:
- Phase A was sized at 2.5 to 3 weeks; it was ordered, built and merged on 2026-10-15, and its fixes ran to
  2026-10-16 (§11.20, §11.21).
- `fop/CR-034` was sized at five to eight days and built the next day.

The elapsed time has been set by the gates and the Word probes, not by the build.

docx4j's side, not sized here:
- writing a centred picture anchored in its paragraph as an anchor-relative obstacle;
- the capability `line-segments`;
- lifting item 63's 72pt workaround;
- cutting §12.3's probe (done 2026-11-11), and the round for the minimum's value if Jason wants it.

Not built: §4.3's segments in FOP's own Knuth breaker. On Jason's word they would add 3 to 5 days: the per-line
widths, and an approximation of the skip rule.

### 12.5 Recommended order, for Jason

1. docx4j counts corpus pages with a square or both-sides object with room on both sides. That count decides
   whether B is worth its weeks.
2. If it is, docx4j cuts §12.3's Word probe.
3. B on the design of §12.2, in Word mode only.
4. Item 63's interim fix is not built.

As it went:
- Jason went straight to step 2, and step 1 was not asked. The probe was read on 2026-11-11 (§12.3).
- Two steps are new, and neither waits on B:
  - **Trace the picture lost in docx4j's render of 1a to 2b** (§12.3). It is a defect today. Traced the same day:
    docx4j's hoist puts the float in the flow, and FOP drops any float there. The remedy proposed is docx4j's: a
    candidate gate with the hoist off would show across the corpus whether the NullPointerException is gone, and
    how many pictures come back. A fork fix for flow-level floats is needed only if it is not gone.
  - **The minimum's round** (gaps of 16 to 29pt). It must come before B's gate, but not before B's build, since the
    minimum is one constant.
- B itself is not ordered.

Later on 2026-11-11:
- **The lost picture is resolved.** docx4j removed the hoist (docx4j 543601b4d; Enterprise items 36 closed and 66
  added). Its removal exposed two defects of the float's foot, both fixed: `fop/CR-040` and `fop/CR-041` (items 67
  and 68).
- **CR-041 matters to B.** A Word-mode list read again after a float's edge or an obstacle's band is now post-processed
  as a fresh one, with each paragraph's last leading behind its break. B lays its band's lines in such lists. Its
  visual-line merge (§12.2 (c)) must therefore keep one `LeadingGlue` per visual line, not one per segment.
- **Jason judged B worth building** and ordered the two measurements still open ("it is worth it. do the minimum-width
  round and the table wider than either gap measurement"). Both were asked of docx4j-cc the same day:
  - **Round 1: the segment's minimum.**
    - A left gap of 16 to 29pt at 10pt text, and the same at 20pt.
    - The same on the right gap.
    - A left gap with distL 0: does the minimum apply to the free gap or to the object's distance?
  - **Round 2: a table after the anchor.**
    - At equal gaps: a fixed 200pt table, an autofit one of about 200pt, and one at the column's full width.
    - At unequal gaps of 100 and 183pt: a 120pt table that fits one gap only, each way, and an 80pt table that fits
      both (the first gap or the wider?).
- The corpus count of step 1 is not asked: Jason ruled on the worth without it.
- The build follows the readings, which will settle §12.2 (a) and (d).

### 12.6 Design review (Fable), and Jason's decisions, 2026-11-11

Before the build, Jason asked for an independent review of §12 by Fable 5.1. It was given §12, §4.3, §10, §11, the
Enterprise items and the code, not this session's reasoning, and worked read-only. Its verdict: the design is workable;
change it in three places before building; two rows of §12.4 are low. This session checked findings 1, 2, 3 and 5
against the code, and each holds.

**The findings, with what they change:**
1. **The merged visual line's position must be a `LineBreakPosition`.**
   - The page breaker recognises a line only by its position chain's leaf: `PageBreakingAlgorithm.lineOf` requires a
     `LineLayoutManager.LineBreakPosition`.
   - `textBottomOfBox`, `lineBoxTopOffsetOfNextBox`, `overflowsBesideFloatAtNextBox` and `getFloatAnchorLineHeight` all
     go through it. A position of another class would put the band's edges a line off: §11.3's rules lost, silently.
   - So the merged position extends `LineBreakPosition`. It carries the taller segment's height, baseline and
     space-before, and is marked as CR-023's if either segment is. It is made through Word mode's seam
     `makeWordLineBreakPosition`.
   - It also carries the segments as laid, captured at `getNextKnuthElements` time. They are never read back from the
     page-sequence layout manager in `addInlineArea`: areas are added in another pass, after the intrusions are
     cleared. `LineBreakPosition` already keeps `lineWidth` and `startIndent` for that reason.
2. **The per-block segment choice has no trigger.**
   - `blockWiderThanRoomBesideFloat`, and §11.20's test in `continueBesideObstacles`, fire only for a block wider than
     the room. An 80pt table that fits the widest gap is never offered an edge, so T5 stays in the wider gap.
   - A trigger, rooms per obstacle and segment-chosen intrusions would add edges and restarts through
     `handleFloatLayout`, where the past defects lived. Fable sizes that at 2 to 3 days with a gate round of its own.
   - **Jason took cut (a): not built in this version.** A block of fixed width in a both-sides band keeps phase A's
     rule: narrowed to the widest segment, or below the object when it fits none (§11.20).
   - T1, T3, T4 and T6 are already Word's that way (r73). T5, a fixed-width block narrower than both gaps and set in
     the wider where Word takes the first, is a **documented limit**.
   - §12.2 (a)'s "the intrusions therefore depend on the block" is withdrawn for this version.
3. **The `w:br` merge is a breaker change, not post-processing.**
   - `WordLineLayoutManager.findBreakingPoints` runs once per sequence with a fresh first node. To continue a visual
     line into the next sequence, the breaker carries a segment cursor across those calls: the segment index, and
     whether the previous sequence ended in the left segment.
   - `updateData2`'s first-line text-indent and last-line alignment are judged per visual line.
   - `linesAcrossSoftReturns`, which sums `getChosenLineCount()` per sequence, must count visual lines. Otherwise
     widows and orphans across soft returns, and §11.4's boundary elements, land a line off.
   - The breaks between sequences (`positionBetweenSequences`) are no break points where a merge straddles them. A
     restart before such a visual line is the ordinary one and merges again, so CR-037 holds.
   - §12.2 (c)'s "nothing further" is withdrawn.
   - **Jason did not take cut (b): the merge is built.** Its cost moves to the Word-mode breaker's row.
4. **Paragraph shading and borders in the band** would cover only the narrowed block while the text spans both gaps.
   docx4j writes `w:shd` and `w:pBdr` on the `fo:block`. Word's rule is unmeasured. **Jason ordered it measured**
   (round 3).
5. **Word mode's tab origin is the line's start, not the margin.**
   - `tabWidth` and `noStopReachable` measure `tabLeftMpt + x`, with x from the line's start and `tabLeftMpt` the
     left indent. Beside an intrusion that is the intruded edge.
   - Word's rule (§12.3, 4) needs three things:
     - the origin at the segment's start in the column;
     - `nextTabStop`'s default grid skipping the stops inside the object's room;
     - a new segment end: a tab whose stop lies in a later segment ends the current segment and spans the gap.
6. **Areas** (notes).
   - `LineArea.handleIPDVariation` moves a start-, centre- or end-aligned line's indents as a whole when a page-number
     citation resolves, so a citation in the left segment shifts the gap and the right segment. That is rare, and
     documented.
   - `AbstractRenderer.renderLineArea` places a line of odd bidi level by its end indent, and `BidiResolver.reorder`
     gathers runs from every inline area. So right to left needs more than §12.2 (b) says. It stays optional, at 1 to
     1.5 days.
7. **(a) and (e) are otherwise feasible.** A line's column x is the start intrusion plus the block's `start-indent`,
   which XSL makes relative to the reference area for flow blocks and list bodies, as (e) says.
8. **Rules still unmeasured that the design relies on.** Four are ordered for round 3; two are kept as limits:
   - the first-line indent when visual line 1's left segment is skipped (round 3);
   - the 18pt minimum against a gap narrowed by an indent (round 3);
   - centre and right alignment on segments of several words (a limit);
   - a word wider than both gaps but narrower than the column (round 3);
   - item 63's shape with two obstacles of different side rules (a limit);
   - paragraph shading, finding 4 (round 3).
9. **Tests.** FOP's XML layout tests run the stock managers, where B is one piece, so they can only pin that limit.
   B's coverage is the Word-mode JUnit harness (`fop-core/src/test/java/org/apache/fop/layoutmgr/word/`,
   `WordLayoutTestSupport`), reading positions from the area tree.
10. **Widows.** `postProcessLineBreaks` and `getChangedKnuthElements` relax widows and orphans beside a float, not
    beside an obstacle, so B's lines keep the FO's, counted on merged boxes. The merge in `getChangedKnuthElements`
    must mirror the main path's, or the changing-width restart diverges.

**Round 3, ordered by Jason** ("Measure the things Fable identified"). It was asked of docx4j-cc the same day:
- the first-line indent when the left gap is skipped;
- the 18pt minimum when the paragraph's indent narrows the gap;
- a word wider than both gaps but narrower than the column;
- paragraph shading in the band.

It runs alongside the build, and must land before B's gate.

**Round 3, read 2026-11-11.** docx4j-cc built it as bridge set `fop-cr024-bothsides-r3`, file fb40-rules, 14 cases, and
Word ran it silently. The readings are in docx4j `CR-080-notes/bothsides-findings.md` §5, uncommitted there; the case
list is `probes-bothsides3.tsv`.
- The gaps: E1 16pt; E2 to E4 and F1 to F3, 40pt on the left; F4, 40pt on the right; G and H, equal gaps of 141.65pt.
- E3 is as specified, left 36pt with hanging 24pt, so its first line is at 12pt. E4, left 36pt with hanging 36pt, was
  added to put the first line at the margin.

**E. The first-line indent when the first line's left segment is skipped.**
- **A positive first-line indent goes to the first segment used.**
  - E1 (gap 16pt, first line 24pt): the first line starts at 280.20, the right gap's 256.0 plus 24.
  - E2 (gap 40pt, first line 24pt, a first word of 30pt): it starts at 304.20, the right gap's 280.0 plus 24.
  - The next line's right segment has no indent (256.18 and 280.20).
- **A hanging first line carries nothing to the right segment.** E3 leaves 28pt in the left gap, under its 30pt word,
  so the left segment is skipped; the first line starts at the right gap's start, 280.20.
- **E4:** the first line is at the margin in the left segment (72.02). The later lines' left segments, 36pt in with
  4pt left, are skipped by the skip rule.

**F. The 18pt minimum applies to the raw gap, before indents.** A gap narrowed below 18pt by an indent is still used,
on every band line:
- F1 (16pt free): 96.05 to 110.05;
- F2 (20pt free): 91.97 to 105.97;
- F3 (15pt free on the first line only): 97.01 to 111.01, then later lines from 72.02;
- F4 (the right gap, 16pt free): 483.55 to 497.55.
That is what increment 1 does (§13.1): the minimum on the free gap in the column, the indents after it.

**G. A word wider than both gaps goes below the object.**
- In G1, G2 and G3 alike, the band lines after the last word that fits are left empty. The 200pt word starts the first
  line below the object (y 236.5, the object's foot at 226.97), and the text after it continues on that line.
- G3's URL-like token is not broken at "/".
- That is CR-023's mark at the level of the visual line: a word that fits no segment of its visual line ends the band,
  and the line is set at the object's foot (§12.2 (d)).

**H. Shading and borders.**
- **Shading** (`w:shd`): one fill per line per segment, each about 1.4pt beyond its segment's text edges. In the band
  that is 70.6 to 215.1 and 380.3 to 524.9; on the line above the band it is 70.6 to 524.9. Nothing is filled under
  the object.
- **A box border** (`w:pBdr`, 0.5pt): the left and right borders run straight down the paragraph's margins through
  the band (x 69.1 and 525.8), not round the object.
- **The top border** spans only the left segment's width (y 95.0, x 69.6 to 215.1), though the paragraph's first line
  is above the band and full width. Seen in H2 and H3: Word's own oddity.
- **H3's paragraph ends in the band:** its bottom border is split by segment (y 212.4, 69.6 to 215.1 and 380.3 to
  525.8).

docx4j's render on b424's jars (r73):
- E1, E2 and E4's first lines are Word's.
- E3 applies the hanging indent to the right segment (292.0, against Word's 280.2).
- F never uses the left gap, phase A's one piece.
- G is Word's.
- H's band shading is one piece on the right (381.6 to 523.3), and its box runs round the whole narrowed block.

**What round 3 changes in the design:**
- **§12.2 (e), the first line.** The left segment starts at the start indent, plus a positive first-line indent only
  when the first line's first segment used is the left one. Where the left segment is skipped, a positive first-line
  indent goes to the right segment's start. A negative one (hanging) and the start indent never apply at a segment
  that starts at the object.
- **§12.2 (d), the mark.** It is taken per visual line: a word that fits no segment of its visual line, though it fits
  the column, ends the band at the break before it, and the line is set at the object's foot, the band's later lines
  empty.
- **H is new work, not in §12.4.**
  - Shading: per-segment fills on the band's lines, and none from the block over the object's room.
  - Borders: the left and right at the paragraph's margins, through the band, where phase A's narrowed block puts
    them round the widest segment. The top border is the left segment's width, and a bottom border in the band is
    split by segment.
  - Jason's to rule (§12.6 finding 4).
- **Jason ruled 2026-11-11: "option 2", shading and borders both in this version.**
  - Each segment of a band line gets its own fill, and the block's own fill is suppressed over the object's room.
  - The left and right borders run at the paragraph's margins through the band, which keeps the block's area at full
    width there while its lines are segmented.
  - The top border is the left segment's width, and a bottom border in the band is split by segment.
  - About 2.5 days, a row of its own in §12.4: 20.5 to 27.5 working days in all.

**§12.4 re-sized** for cut (a), finding 3's move and finding 5:

| piece | days |
|---|---|
| page breaker: rooms in the page's obstacle set, free segments per band, the widest as the intrusions (item 63), segments published and cleared at the same events, the 18pt minimum | 2 to 2.5 |
| element list: the visual-line merge in `postProcessLineBreaks` and `getChangedKnuthElements` (mirrored); the merged position a `LineBreakPosition`, carrying the segments; widows, orphans and keeps per visual line; the restart positions between sequences | 3 to 4.5 |
| areas: `addInlineArea` per segment with the space area, from the position's segments; alignment, justification, first-line indent and last line per segment; change bars | 2 to 3 |
| Word mode's breaker: the segment widths in the greedy loop and `computeDifference`; the segment cursor across a paragraph's sequences (`w:br`) and the soft-return counts per visual line; tabs from the segment's column start, the object's stops skipped, a tab ending a segment; the emergency break, CR-023's mark, the skip rule and the 18pt minimum per segment | 4 to 6 |
| a line manager's x-range, the intersection of §12.3's 3 and 8 | 0.5 to 1 |
| right to left, optional | 1 to 1.5 |
| shading and borders in the band (§12.6, round 3, H; Jason's "option 2"): fills per segment, the block's fill suppressed over the object, left and right borders at the paragraph's margins, the top border the left segment's width, a bottom border split by segment | 2.5 |
| tests: the Word-mode JUnit harness (both sides, a sliver, two obstacles, a paragraph across the band's foot, widows at a page's foot, a `w:br` in each gap, tabs across the object), the full suite, the probes read | 2 to 3 |
| gate rounds with docx4j | 4 to 5 |

That is 18 to 25 working days without right to left, against 15 to 23 before the review. Fable put the version with the
per-block choice at 18 to 28. With shading and borders (the row above, added after round 3) it is 20.5 to 27.5.

## 13. Phase B as built

Branch `CR-024-phase-b`, cut from `2.12-docx4j.2` at b4973a8e3 on 2026-11-11, after Jason's decisions of §12.6. The
design is §12.2 as corrected by §12.6.

### 13.1 Increment 1: the band's free segments (the page breaker)

**The rows.** A page obstacle's row (§11.8) also carries its room in the column, whether its lines may run on both
sides (square wrap, `fox:wrap-sides="both"`, the default), and the column's width (`Obstacle.row`).

**The calculation.** Where one of the obstacles beside the lines lets them run on both sides,
`PageBreaker.activeObstaclesAt` computes the band's free segments (`Obstacle.freeSegments`):
- the column, less the room of every both-sides obstacle and less the intrusions of every other one;
- each segment at least `Obstacle.MIN_SEGMENT`, 18pt, Word's minimum (§12.3, round 1);
- the intrusions are the widest segment's, the first on a tie, as phase A's one-piece line and the room of a block that
  is no line (cut (a));
- no segment wide enough clears the column.

**Publication.** `continueBesideObstacles` publishes the segments on the page-sequence layout manager
(`getBandSegments`) with the intrusions. Any later change of the intrusions drops them.

Two changes for FOP's own layout, and for Word mode's until increment 2 reads the segments:
- **Item 63's shape:** two obstacles whose rooms leave room only beyond both had their largest intrusions combined
  into a negative room, which cleared the band. The lines now take the segment left over.
- **Narrow gaps:** an obstacle leaving less than 18pt on each side gave a sliver of a line on the wider. Now it clears.

Tests:
- `ObstacleSegmentsTestCase`, 6 cases;
- layout test `block-container_fox-wrap_both-sides.xml`: item 63's shape, 10pt gaps, a centred object. It fails 3 of 4
  checks on r73.
- CI's command: 4134/0, 5 skipped, checkstyle and spotbugs clean. No phase A test moved.

### 13.2 Increment 2: Word mode's lines in segments

**The segments, in the line manager's terms** (`WordLineLayoutManager.lineSegments`). The band's segments are cut to
the line's own range, the block's start and end indents in the column, and each is kept as three values:
- its start's offset from the lines' content start (negative for a segment left of the narrowed block);
- its width;
- whether it starts at the object.

A line manager under anything but blocks and lists (a table, a container), or whose width is not the column's less its
indents and the intrusions, keeps the one piece.

**The breaker** (`WordLineBreakingAlgorithm`):
- `getLineWidth()` is the width of the line's segment.
- Each committed line records its segment and visual line.
- The skip rule: a word that does not fit, with nothing before it on the line, sends the scan back to the last break in
  the next segment, or in the next visual line's first segment. A visual line in which no segment holds the word is
  left overfull, for CR-023's mark to set below the object (round 3, G).
- A hanging first-line indent gives no room at a segment that starts at the object (round 3, E3).

**The merge** (`placeInSegments`):
- Each chosen line is placed in its segment (`LineLayoutManager.placedInSegment`): its start moved by the offset, less
  a hanging indent the segment does not carry, and its width the segment's.
- Each visual line's segments are merged (`mergeSegmentLines`) into a `SegmentedLineBreakPosition`, which extends
  `LineBreakPosition` (§12.6, finding 1). It sits on its segments' lowest baseline, is as tall as that baseline and
  their deepest descent, and is marked if any segment is.
- The chosen lines are replaced by the visual lines (`LineLayoutPossibilities.replaceChosenPositions`). Everything
  downstream counts visual lines: the boxes, footnotes, widows and orphans, and the restart positions.

**The areas** (`addSegmentedInlineArea`):
- Each segment's line is made as a line of its own, at the visual line's height and baseline, so that it aligns and
  justifies in its own width.
- Its inline areas then go into one line area, at the first segment's start, with an `inline.Space` across each gap.
- A page-number citation resolving later re-aligns the whole visual line (a limit).

**Measured** on a centred object (150pt, distances of 9pt, Helvetica 10pt), through the area tree and a PDF: each band
line holds five words in the left gap and five in the right, on one baseline, the right from x 381.6 (Word's 381.74).
r73 laid five words a line on the left alone.

Tests: `WordSegmentsTestCase`, five cases:
- a centred object, with the right segment's text exactly at its 309.65pt offset;
- a gap no 30pt word fits, left empty;
- a positive first-line indent in the right segment when the left is skipped (E2);
- a hanging indent not carried there (E3);
- FOP's own layout one piece.

CI's command: 4139/0, 5 skipped, checkstyle and spotbugs clean.

Not yet:
- the `w:br` merge across sequences (§12.6, finding 3);
- tabs across the object (finding 5);
- shading and borders (round 3, H);
- `getChangedKnuthElements` mirroring the merge (finding 10);
- right to left.

Seen and not traced: in the synthetic FO, the band's lines are 14.3pt tall where the paragraph's are 11.5pt. r73 gives
the same, so it is phase A's, and may be this FO's.

### 13.3 Increment 3: a line break goes on in the next segment

Word's rule (§12.3, 2): a `w:br` in a band moves the text after it to the next segment of the same visual line. docx4j
writes each `w:br` as a nested block, a sequence of its own between two inline ones, which are broken one at a time.
- **The cursor** (`WordLineLayoutManager.continuedSegment`):
  - an inline sequence after one or more soft returns (`isSoftReturn`) starts in the segment after the previous inline
    sequence's last line, one segment on for each soft return;
  - past the visual line's last segment it starts the next visual line.
  - The algorithm's first line starts there (`setStartSegment`), the visual line counted as used.
- **The merge** (`afterLineBreaks`, a new seam called once every sequence is broken):
  - the earlier sequence's last visual line goes into the later one's first, so that the visual line is one box;
  - its footnotes are collected from each segment's own sequence (`postProcessLineBreaks`).
- **The boundaries** (§12.6 finding 3). A page break at a boundary inside the straddling visual line would have read
  on from a sequence's start and lost the moved line.
  - The boundary before the first soft return restarts in the earlier sequence, after its last remaining line
    (`boundaryPosition`), a position of the same kind as the breaks between its lines.
  - The boundaries up to the later sequence are no breaks, and no edges (`noBreakBefore`, a plain infinite penalty).
- Widows and orphans across soft returns (`linesAcrossSoftReturns`) count the chosen lines, which are visual lines from
  here.

**Measured:** a band paragraph whose text before the `w:br` ends in the left segment has the text after it start the
right segment of the same visual line (y 127.2, x 381.6), where increment 2 started it on the next line.

Tests: `WordSegmentsTestCase.lineBreakGoesOnInTheNextSegment`. CI's command: 4140/0, 5 skipped, checkstyle and spotbugs
clean.

Not yet tested:
- a page break falling inside a straddling visual line's restart;
- a footnote cited in a moved line;
- several soft returns in a row.

### 13.4 Increment 4: tab stops across the object

Word's rules (§12.3, 4):
- tab stops are measured from the margin, as on any line, and run across the object;
- a tab whose stop lies in the right gap takes the text there, at the stop;
- default stops under the object are skipped;
- a tab whose text does not fit the right segment starts the next line.

Word mode measured a tab from the paragraph's left indent (`tabLeftMpt`, docx4j's `docx4j:tab-ind`), which is the
line's start only when the line is full width (§12.6 finding 5). Now:
- **`lineOrigin()`:** in a band laid in segments, a line's tab origin is its segment's start in the column, measured
  from the margin. A hanging first line in a segment that starts at the object starts at the segment.
- **`reachBeyondLine()`:** a segment that ends at the object allows no stop past its end, where the line's last
  segment keeps the right indent's allowance.

With these, the existing rule gives Word's three cases without more code. A tab whose stop the line cannot reach
breaks the line before it, and is measured again on the line it lands on, which is the next segment:
- measured from that segment's start, the next default stop is the first in the right gap, so the stops under the
  object are skipped;
- a custom stop in the right gap is reached there;
- a tab that reaches nothing in the right segment breaks again, to the next visual line's first segment.

Tests (`WordSegmentsTestCase`):
- a tab after four 30pt words (138pt), whose next default stop (144pt) is past the 141.65pt gap, puts the text at
  324pt, the first default stop in the right gap (Word's 396 on the page, 324 from the margin);
- a custom stop at 330pt puts it at 330pt, the text before the tab on the same visual line.

Word mode measures tabs only where the block carries `docx4j:tabs`, an empty value included, as docx4j writes it.
CI's command: 4142/0, 5 skipped, checkstyle and spotbugs clean.

### 13.5 Increment 5: shading and borders in the band

Jason's "option 2" (§12.6, round 3, H). docx4j writes a paragraph's `w:shd` as `background-color` on its `fo:block`,
and its `w:pBdr` as `border-*`, with the space as padding.

A paragraph of the flow's own with a fill or borders, laid in a band's segments, keeps the column's position and
width (`LineLayoutManager.keepsColumnPositionInBand`):
- its area is widened by the intrusions and marked (`area.Block.setKeepsColumnPosition`);
- `FlowLayoutManager.addChildArea` does not shift it to the widest segment, phase A's place;
- its lines are placed in the segments from there, each line carrying the band's start intrusion
  (`PlacedLineBreakPosition`, which keeps the segment's start and the band's intrusions from the break for the areas).

Where the paragraph has a fill or a bottom border, each segment of each line is an inline area of its own, holding the
segment's areas:
- **Shading:** the inline area is as wide as the segment and the paragraph's start and end padding, filled with the
  paragraph's background. `BlockLayoutManager.flush` adds no fill to a block that keeps the column's position, so
  nothing is filled under the object.
- **Borders:** the left and right borders are the block's, so they run down the paragraph's margins through the band.
- **The bottom border:** when the paragraph ends in the band, the block's bottom border is taken off and drawn under
  each segment of its last line, with its padding.

**Measured** in Word mode, on a centred object (150 by 60pt) with a paragraph across the band:
- the fill: x 72 to 213.7 and 381.6 to 523.3 on each band line, and 72 to 523.3 above and below the band; r73 drew
  one fill over the left segment;
- with a box border and 1pt padding, the fill is 71.0 to 214.7 and 380.6 to 524.3, as docx4j's fill covers its
  padding elsewhere (71.0 to 524.3), and the right border runs at x 524.5 through the band, where r73 drew it at
  214.9, the narrowed block's edge;
- a bordered paragraph ending in the band: its bottom border is under its last line's segment, x 71.0 to 214.7, not
  across the object.

Limits:
- **The top border.** Word draws it the left segment's width when the paragraph begins above the band (round 3, H2
  and H3); here it is the paragraph's, full width. The top border is drawn by the part above the band, laid before
  the band is known.
- **A segment with no text on the paragraph's last line** gets no bottom border. Word's last line in H3 held text in
  both segments, so this case is unmeasured.
- **Nested paragraphs**, in a list or a block inside a block, keep phase A's narrowing.

Tests (`WordSegmentsTestCase`):
- a shaded paragraph has two filled inline areas per band line, each 141.65pt, and no fill of its own;
- a bordered paragraph's area keeps the column's 451.3pt and no offset;
- a bordered paragraph ending in the band has no bottom border of its own, and its last line's segment has one.

CI's command: 4145/0, 5 skipped, checkstyle and spotbugs clean.

### 13.6 Increment 6: the changed-elements path, and a test of the skip rule

**`getChangedKnuthElements` needs nothing** (§12.6 finding 10). The merge replaces the chosen lines in
`lineLayoutsList` itself (`replaceChosenPositions`), so the changed-elements path's boxes are one per visual line, as
the main path's are. It emits no break between sequences, so it cannot divide a visual line that a soft return
continues. A changing width restarts through `getNextKnuthElements` from a restart position, and breaks and merges
again.

**A test that tells the skip rule from phase A** (`wordThatDoesNotFitTheLeftSegmentGoesToTheRight`, replacing the
increment 2 test, which passed under phase A too):
- a 40pt left gap, and a first word of 42pt: the first line starts in the right segment alone;
- the next line's left segment takes a 30pt word, at -208pt, a gap phase A's one-piece line never used.

CI's command: 4145/0, 5 skipped, checkstyle and spotbugs clean.

### 13.7 The capability, and drop r74

**Capability `line-segments`**, the thirty-fifth (`Docx4jFop.LINE_SEGMENTS`), at d1e0c49c9, with the README's hooks and
changes rows and the release note's entry. A consumer may write a picture anchored in its paragraph with text on both
sides as an anchor-relative obstacle on it (§12.2 (f)). docx4j writes such pictures as side floats today, so the
probes' paragraph-anchored cases do not reach phase B until it does.

**Drop r74** at `~/fop-renderers/r74-CR-024B-d1e0c49c9/`, version `2.12-docx4j.2-SNAPSHOT`.
- core sha256 3004ffc3a1eb825df353d41876b7f83ea9e51f13d9eb612f526cba45da7cc147
- util and events unchanged in code
- CI's command at d1e0c49c9: 4145/0, 5 skipped, checkstyle and spotbugs clean.

**Measured on r74 through docx4j's own path** (RenderFo on round 1's FO). Case 9, the object docx4j writes as a page-fixed
obstacle, matches Word's PDF line for line:
- every band line holds the same words in each segment as Word's, on Word's lines within 0.1pt;
- the right segment starts at x 381.6, against Word's 381.7.

### 13.8 Gate: PASS, b429 on r74 against b428 (docx4j-cc, 2026-11-11)

**The runs.** b428 is b424's jars with only `docx4j-chart-render` rebuilt for docx4j's CR-081; b425 to b428 had no
movers, so it scores as b424. b429 is b428's classpath with r73's three fork jars replaced by r74's. The core sha256
matched, and the renderer line read `2.12-docx4j.2-SNAPSHOT`, 35 hooks, `line-segments` last.

**The movers.** One, toward Word: the picture-page-square probe's page 2, +12 lines, 0.9564 to 1.0000, exact. No
corpus moved.

**The events** are equal: linebig 149, line 8585, clip 1551, bcov 1380, bcovi 660, region 73, body 19, glyph 63, font
8, other 87.

docx4j's register: Enterprise 955b235, outcome "pass (the fork's to merge)".

**What reaches phase B.** docx4j writes a picture anchored in its paragraph as a side float. Phase B reaches the
obstacles docx4j writes for objects anchored to the page or margin, and would reach paragraph-anchored pictures with
text on both sides once docx4j writes those as anchor-relative obstacles on `line-segments`. That is docx4j's change,
which docx4j-cc is putting to Jason.

### 13.9 After the merge: docx4j writes paragraph-anchored obstacles (gate b432), and three faults

**Status: fixes 1 to 6 MERGED to 2.12-docx4j.2 by fast-forward at 90a06d792 (2026-11-11), after docx4j-cc's gates
b440 and b441 on r78 (Enterprise 68e92e1); item 7 MERGED by fast-forward at 8ea20fb4e (2026-11-11), after gates b444
and b445 on r80 (Enterprise 4a71b0d). Unreleased.**

Jason ordered it through docx4j-cc ("docx4j should write paragraph-anchored pictures with text on both sides as
obstacles for the fork's new layout"). docx4j's change, uncommitted there, is gated on r74: on `line-segments`, a
picture anchored in its paragraph with square wrap on both sides, in the body flow, is written as an absolute
container with `fox:wrap="square"`, `fox:wrap-sides="both"` and its distances.

**The probes against Word**, lines matched as Word's:

| probe | b432 | b431 (floats) |
|---|---|---|
| fb10 | 342 of 372 | 105 of 418 |
| fb20 | 976 of 976 | 574 of 980 |
| fb30 | 91 of 91 | 61 of 99 |
| fb40 | 247 of 296 | 92 of 313 |

**Gate b432 against control b431.**
- Toward Word: image-anchored +7, chart-box-floating +11 to 1.0000, corpus 2823 +2; linebig 149 to 125.
- Against: corpus 11741 -68, corpus 719 -33, the probe float-foot-crossing -25.

docx4j-cc read three renderer faults, a fifth at the re-gate and a sixth at the gate after; a fourth, of the same
family, was found here, and a seventh is left open.
Traced here; branch
`CR-024-phase-b-fixes`, cut from 2.12-docx4j.2 at 1e2b1354e.

1. **An obstacle drawn displaced** (719, page 10: figures in consecutive paragraphs, each anchored in the band of the
   one before).
   - The flow shifts a block in a band by the start intrusion (phase A), and an absolute container inside it moved
     with it. But an obstacle's room is registered from the column, and the band's lines are laid beside it there.
   - **Fixed:** `BlockContainerLayoutManager.intrusionLeftOut` takes the shift back for every obstacle (`fox:wrap`),
     as for `fox:x-reference="column"` (CR-038's hook).
   - Page 10's second to fourth figures are now at Word's x exactly: 199.2, 212.45 and 207.4, which were 500.05,
     513.3 and 455.65.
2. **An obstacle crossing the page's foot** (the probe float-foot-crossing: a 240pt picture near page 7's foot, its
   lines run to y 850 on an 841.9pt page). Word moves the picture with its paragraph to the next page, as the side
   float did.
   - **Fixed for an obstacle met first:** phase A's deferral (§11.5, which was for page-relative clearing bands) now
     also takes an obstacle anchored in its paragraph whose band would cross the page's foot. The page breaks before
     the box that holds it, and the band is armed where the box lands, relative to the box (`deferredFromBox`).
   - The probe's pages 7 and 8 are now b431's, which are Word's: page 7 ends at P177, and page 8 opens with the
     anchor beside the picture, every line within 0.1pt.
   - **An obstacle met while another's band is on: fixed.** 719's fifth and sixth figures, each anchored
     beside the one before, were drawn at y 836.9 and 980.8 on page 10, past its foot.
     - The cause was the page's top in a list read again after a foot. That list's widths are the page's flow
       heights (`initialize` starts them at the foot's), so the page's top is its start. Phase A subtracted the
       list's start as for a list beside a float. A page-relative obstacle's band came out right, the start
       cancelling, but an anchored band, measured from its box, lay that far down the page.
     - **Fixed:** `PageBreakingAlgorithm.pageTopInList`, used everywhere the page's top was computed so.
     - 719 is now 29 pages, Word's 29, with 28 page starts as Word's (b431's floats: 28). Page 10's figures are
       at Word's y within 0.1pt (487.97 and 670.01 to Word's 488.04 and 670.07); page 11's within 0.1pt too.
3. **Found here, the same family: an anchored band left where its holder had been.** Two paragraphs, each with
   a picture at its top.
   - The first page's scan (§11.8) takes every obstacle of the page up where its holder lies in the first
     reading, full width. The first band then narrows the first paragraph, which takes more lines, and the second
     holder lies lower. The second band stayed where it was taken up.
   - So the first paragraph's last lines went beside a picture drawn below them, over the full-width lines that
     followed it. Older than these fixes (r74 does it), in both modes. No probe has the shape.
   - **Fixed:**
     - each obstacle keeps its row (`Obstacle.getRow`);
     - at a foot, an anchored band whose holder lies after the edge is put off the page (`deferUnreadAnchoredBands`).
       Its holder is unread, and a band at offset 0 or more cannot begin above it. A top just below the foot was
       tried first and failed: §11.18 takes a top inside the first line after the edge as beside that line;
     - the list after the foot moves such a band to its holder before reading the page's next top
       (`moveAnchoredBands`);
     - a list beside another band moves it when it meets the holder, and ends no later than its top
       (`placeUnreadBand`);
     - anywhere else the obstacle is taken up again where its holder lands.
   - A band that begins above its holder (a negative offset) is left as it was.
4. **A crash: an obstacle inside a list item's body: fixed** (corpus 11741 in docx4j-cc's first render, before
   docx4j left list items as floats). Reproduced here in both modes (`li-*.fo`: an obstacle in the body's
   first block, the item first in its flow, mid-flow, and near the foot).
   - **The crash.** The edge was a break between two children of a block in the body, the holder and the first
     line. Its position is the block's own (`Position@BlockLayoutManager`, the space resolver unwrapping a break to
     its leaf). Apache's `ListItemLayoutManager` makes that block the manager to restart at, and the block-stacking
     manager looks for it among its own children: `NoSuchElementException`. A flow's restart gives the child after
     the break (`PageBreaker.handleFloatLayout`), and Apache's FOP-3098 lookahead covers only a break of the content
     manager itself. **Fixed:** each step records the child after such a break from the next box's chain
     (`childAfterBreak`), and a restart there builds the stack from the block and restarts at the child. Apache's
     defect too, reachable by any restart at a break between a body's block's children (a change of width); not
     sent upstream.
   - **The edge.** With the crash fixed, the body's first line was a line below its label. The item's first step
     holds only the holder, and is of no height, but FOP's stepping puts the label's position range in it and its
     height in the next. The edge fell after that step, the label's line drawn before it, the body read again from
     the step's height. The break before the item had been refused, its next box having no height.
     **Fixed:** `isEmptyContainerBox` reads past a list item's step of no height that carries no float, as it
     reads past a holder (CR-038), so the edge is the break before the item. Label and body's first line now
     share their height, as with no obstacle (221.4 and 219.3, the usual baseline offset).
   - **Limit:** where no legal break precedes the item, because it opens its flow or a keep binds it to what is
     before, the edge is still after the empty step and the body begins a line below its label. Nothing is lost.
     docx4j writes list items' pictures as floats, so the gate does not reach it.

**The re-gate on r75** (docx4j-cc, Enterprise 25c6f79):
- Control b433 (b431's jars on r75, against b431): 0 movers, events equal. r75 alone moves nothing on docx4j's
  HEAD.
- Candidate b434 (b432's jars on r75, against b433): the gains kept (chart-box-floating +11 to 1.0000,
  image-anchored +7, 2823 +2; linebig 149 to 125). 719 and float-foot-crossing equal the control. fb20's picture
  is at Word's x on pages 15 to 28, where r74 drew it 184 to 196pt to the right (fix 1).
- 11741 is +59 against b432 but still -9 against the control, all on page 14: a fifth fault.

5. **An obstacle armed before a side float's edge is lost** (11741's page 14, gate b434).
   - The paragraph "Come indicato all' art. 69" holds an obstacle; above it are a heading, two empty paragraphs and
     a list whose item has a side float (the first-aid cabinet).
   - The first page's scan took the obstacle up before the walk reached the float. The float's edge came first,
     and only an obstacle's own edge (`startObstacle`) moved the armed rows to the page's set. So at the float's
     foot the set was empty, and the obstacle, already taken up, was on no list: no line went beside it.
   - Phase A's own, with an obstacle and a side float on one page.
   - **Fixed:** when a float is placed, the armed rows go to the page's set (`addAreasForFloats`). The list after
     the foot finds the next top there, and fix 3 moves the band to its holder.
   - Page 14 is now the control's line for line (line 1 full width, lines 2 to 5 to x 441.5, the next paragraph's
     lines 1 to 3 to 441.5), and 11741's text is identical to the control's.
   - The layout test has a fifth case (a paragraph before a float, then a paragraph with an obstacle below its
     foot), failing on r74 and r75.

**The gate on r76** (docx4j-cc, Enterprise 2449b26):
- Candidate b436 (b432's jars on r76) against b435: chart-box-floating +11, image-anchored +7, 2823 +2; 11741 0,
  where r75 was -9; linebig 150 to 126.
- Control b435 (b431's jars on r76) against b431 was not 0 movers. 5075 +1 moved toward Word, and docx4j-cc
  accepted it. Two overflow events were new: 5075 line 0 to 1, and 4253 linebig 0 to 1.
- The cause: fix 5 reaches the page-relative floating tables docx4j already writes as obstacles on pages with side
  floats. Their bands, lost on r74, are honoured now; that is 5075's +1. Each document has a blank paragraph of
  tabs beside such a band. docx4j writes the tabs as leaders of spaces at the column's measure (4253: 49.5 and
  51pt in a 20pt segment, the left gap under the minimum; 5075: 195pt), and they overflow the segment.

6. **A line of white space only reports no overflow** (Word mode).
   - Nothing visible moves. 4253's three blank lines beside the table and "Preparada por" below it are at r74's
     heights and Word's (476.9 to Word's 477.3).
   - docx4j-cc proposed treating such a leader as a word, which Word's round-3 rule (§12.3, G) sends below the
     object. That would clear the band for the blank paragraph, and the two after it would follow it below the
     table. "Preparada por" would go about 45pt below Word's.
   - So Word lets the white space hang: Word mode's `reportsOverflow` (a new seam in `LineLayoutManager`'s
     breaking) is false for a line that draws nothing.
   - A leader's width is in its glue, so the test reads a leader's elements by its pattern.
   - The marking of CR-023 §4.2 is unchanged: a line of dots still overflows and is still reported, as on r76.
   - `WordSegmentsTestCase.whiteSpaceWiderThanEverySegmentIsNoOverflow` uses 4253's shape: no event for leaders of
     spaces, one for leaders of dots. The same shape raises the event on r76's code.
   - 5075 and 4253 are line for line as on r76, with no event. None of the 17 probes moves, nor any probe's event
     count. CI's command: 4149/0, 5 skipped, checkstyle and spotbugs clean.
   - **Confined after r77's control** (docx4j-cc's b437 against b431, Enterprise 14a0090). The lines held: 5075 +1,
     no other mover. But the rule as first built covered every Word-mode line, and with it about 1,950 reports of
     blank lines went in documents with no obstacle: line 8585 to 7102, bcovi 660 to 206, linebig 149 to 136; 8985's
     line 294 to 0, beside its side floats. That changes what every gate counts.
     - The rule now holds only for lines narrowed by an obstacle's band: in its segments, or by its intrusions
       (`PageSequenceLayoutManager.narrowedByObstacle`, the breaker's intrusions with `obstacleFloat`).
     - A test of segments alone was not enough. 4253's left gap is under the minimum, so its band has one segment
       and is laid as an intrusion.
     - Checked through RenderFo, every run's exit code read: 14230 12, 8985 297 and 12591 6 reports, as on r76;
       5075 and 4253 none, every line as on r76.
     - An intermediate build that read `handlingObstacle()` threw `NullPointerException` where no page breaker
       exists (a static region). Its zero reports were an aborted render, caught by reading the exit codes.
       `PageSequenceLayoutManager.handlingObstacle` is null-safe now.
     - The 17 probes: unmoved, event counts equal. CI's command: 4149/0, 5 skipped, checkstyle and spotbugs clean.
   - **Proposed, not built:** the rule everywhere in Word mode (Word lets white space hang wherever it falls). It
     would shift the gates' event baseline by about 1,950 reports, so it would be its own item and drop, gated
     alone, with Jason's word first. docx4j-cc agrees.
7. **Open, not built: a first line after a band's edge that fits no segment.**
   - docx4j-cc's concern, measured here: a word after 4253's two leaders (`4253-toc.fo`) makes a line of about
     153pt in the 23.75pt segment. Word mode marks it, but it is the first line after the start edge, so the end
     edge search has no break before it, and it is drawn in place. The word lands at x about 603, past the page's
     edge; on r74, with the band lost, it was drawn under the table.
   - fb40's G2 is the same shape and was already one of its mismatches at b432 on r74 (4 of 20 lines): a 200pt
     word as the first word beside a band, which Word sets below the object.
   - The fix is an end edge at the start of the list beside the band, for a marked first line, the band clearing
     for it. It needs care in the edge machinery, and is proposed to docx4j-cc as the next item.
   - **Built 2026-11-11 on Jason's order ("do §13.9 item 7"),** on branch `CR-024-first-word-below` from
     2.12-docx4j.2. G2 turned out not to be the shape assumed above, so there are two fixes:
     - **G2: the skip rule's restart lost a paragraph's first box.** G2's paragraph B opens with the 200pt word, and
       paragraph A ends in the band's first visual line, so B's word is not the first line after the edge.
       - A paragraph that opens with a box has its start node at that box's own index, 0. Word mode's greedy loop
         restarts after a skip from the node's position, so after skipping the left segment it resumed at
         element 1. The word was never measured in the right segment, the line seemed to fit (+6.55pt in
         141.65pt, though 309pt was drawn), took no mark, and was drawn past the page's edge.
       - **Fixed:** `WordLineLayoutManager`'s `restartFrom` resumes at the box where the restart is from a
         paragraph's start node standing on it. The line is now overfull and marked, and the end edge before it,
         after A's line, sets it below the object.
       - fb40 against Word's PDF, lines within 1.5pt: G2's page 4 of 16 to 16 of 16 (the word at y 238.5 to Word's
         238.6), every other page as before; 314 to 326 of 379. H2 and H3 are the known limits.
     - **The first line after the edge fits no segment.** There is no break before it in the list beside the band.
       - **Fixed** as §11.20 does for a table wider than the room: at the edge, a first line whose first run, no
         break dividing it, is wider than the widest segment and no wider than the column makes the band clear
         (`PageBreaker.firstWordFitsNoRoom`, `PageBreakingAlgorithm.firstRunAfterEdgeWidth`,
         `LineLayoutManager.firstRunWidth`).
       - The run is the line's boxes up to its first legal break. Glue is left out, white space hanging, and so are
         leaders of any pattern: Word's rule is measured for words, and what it does with a tab's leader in a
         narrow gap is not.
       - 4253's blank leader paragraph stays in its 20pt segment, at Word's heights. With a word after the leaders
         (`4253-toc.fo`) the band clears, and the word is drawn on the line below the table (y 383), not past the
         page's edge.
     - **Tests** (`WordSegmentsTestCase`): `paragraphOpeningWithAWordWiderThanEverySegmentGoesBelowTheObject`
       fails without the restart fix, and `bandOpeningWithAWordWiderThanEverySegmentClears` without the edge test.
     - **Measured against r78's code:** 5075 and 4253 line for line, and no event; 14230, 8985 and 12591 the same
       reports (12, 297, 6); 719's text unchanged; 11741 with docx4j's obstacles unchanged.
     - **The 17 probes:** two move, both toward Word, and no event count changes. fb40 moves 25 lines, G2's page.
       fb10 moves 2, its pages 14 and 15 to Word's line for line (510 to 512 of 565): there the restart fix wraps
       a word that had run past the right segment to x 543.
     - **CI's command:** 4151/0, 5 skipped, checkstyle and spotbugs clean.
   - **Gate on r79 failed** (docx4j-cc, Enterprise 429ddde).
     - The control, b442 against b440, was clean.
     - With docx4j's obstacles on (b443), 2823 lost its +2. On page 3 its tabbed labels "Uitgiftedatum" and
       "Geldigheidsduur:" fell out of the page's text, and three overflows of more than 50pt came with them.
     - 719 gained five big overflows (an inline picture 453.75pt wide), and 11256's linebig went 2 to 6.
   - **Traced to the restart fix alone.** Overlays with one fix off at a time: with the restart fix off, 2823, 719
     and 11256 render as on r78; with the edge test off they do not.
     - 2823's paragraphs open with a docx4j leader for a tab (226.8pt, measured against the column), then the
       label. The old restart, after the skip, resumed past the box and the glue after it, so the leader went
       unmeasured and the text sat at x 297.7, which is the margin plus the tab and Word's x.
     - Read again, the leader overflowed the segment, and the label was drawn past the page's edge.
     - 719's picture as wide as the column did the same.
   - **Fixed: the restart reads the paragraph's first box again only when it is a word** (a text box that is no
     space). A paragraph that opens with a tab or an inline object keeps the old restart, which matches Word in
     2823. What Word does with a leading object in a narrow segment is unmeasured.
   - Measured on b443's FOs: 2823 line for line as on r78; 719 and 11256 with r78's text and overflow reports;
     fb40's G2 still 16/16. The 17 probes are as on r79: fb40 +25, fb10 +2 (510 to 512 of 565 against Word), nothing
     else, event counts equal. CI's command: 4151/0, 5 skipped, checkstyle and spotbugs clean.

**Measured.** All on b432's FOs through docx4j's path, and the 17 probes holding obstacles (the four fb probes
in docx4j's obstacle writing among them), against r74:
- `float-foot-crossing` moves 74 lines, to b431's pages 7 and 8, which are Word's;
- 719 as above;
- every other probe line for line unchanged;
- 11741's gate FO (no obstacle in a list item; the same missing images in each render) is 56 pages to Word's 56,
  with 46 page starts as Word's, as b431's floats; b432 on r74 was 54 pages and 34 (the gate's -68). Which of the
  fixes recovers it was not separated.

**Tests.** The layout test `block-container_fox-wrap_anchored.xml` has five cases, one per fix. Each fails on
r74: the picture's x, the move to the next page, the lines beside each band, the crash, and the lines below the
float. CI's command on fixes 1 to 4: 4148/0, 5 skipped (the layout suite 795 to 796), checkstyle and spotbugs
clean; on fix 5 the same (the fifth case is in the same file). Fix 5 moves none of the 17 probes against r75.

### 13.10 Item 8: a leading tab or picture beside a band (Word's fb50-leading probe)

Item 7 left a limit: a paragraph that opens with a tab or an inline picture keeps the old restart. Jason had
docx4j-cc measure it, in round `fop-cr024-bothsides-r4`: one file, `fb50-leading`, 18 cases on fb10's geometry
(docx4j CR-080-notes/bothsides-findings.md §6). The narrow gap is 16pt, so the right segment starts at 256.0, and
default stops are every 36pt from the margin.

**Word's rules.**
- A leading tab, its line starting in a segment, goes to the next stop past the segment's start, counted from the
  margin. Stops under the object are skipped. K1 default stops: 288.1. K2 a left stop at 226.8pt: 298.9, which is
  2823's label. K3 a stop at 120pt, under the object: skipped, 288.1. K4 two tabs: 324.1. K7, the left gap 40pt: the
  tab and first word don't fit it, so the line goes to the right segment, the tab to 288.1.
- A leading inline picture is set as a word: at the start of the first segment it fits (Q1, Q2, Q6, Q7 at 280.0
  with its text after it); wider than every segment but within the column, it clears the band (Q3 to Q5). Q9, a tab
  then a picture: the picture at 288.0.

**r80 with docx4j HEAD:** 10 of the 18 cases within 0.4pt of Word. The other 8, traced here:
- **K1 to K4 and Q9:** the 16pt gap is under the 18pt minimum, so the band is one segment, laid as an intrusion.
  Word mode's tab origin (`lineOrigin`) took the segment's start only in a band laid in segments; under an
  intrusion it was the paragraph's indent, and the stops were counted from the line's start. And docx4j writes a
  leading tab to a left or default stop as a fixed leader, measured against the paragraph's start (its
  `tabToFO`, the one case not a Word-mode tab), which no segment can measure again. Rewriting those leaders as
  Word-mode tabs moved nothing on r80, which is how the origin was found.
- **K7 and Q7:** item 7's limit. After the skip moves the line to the right segment, the restart reads the first
  box again only for a word, so the leading tab or picture went unmeasured there, and the text ran a segment's
  width from after it, to 558.4 and 585.2.

**Jason's decision** ("go with your revised option 1"): confined, so that nothing outside a band can move.
- **docx4j** (docx4j-cc, built on Jason's word there): on the new capability alone, a leading fixed leader is
  marked `docx4j:tab="fixed"`, keeps its `leader-length`, and the block carries `docx4j:tabs`,
  `docx4j:tab-default` and `docx4j:tab-ind`. A renderer without the capability would take any marked leader for a
  Word-mode tab, so on r80 and earlier docx4j writes what it wrote. Gate b446 (its jars on r80) against b445: 0
  movers, events equal, no mark in any FO.
- **The fork:**
  - A `fixed` tab is measured as a Word-mode tab only on a line beside an obstacle in the column, in its segments
    or narrowed by its intrusion; everywhere else its own glue, its `leader-length`, is kept, and put back where a
    pass beside the obstacle replaced it (`WordLineBreakingAlgorithm.handleGlueAt`, `measuredFixedTabs`).
  - In a band laid as an intrusion, the line's tab origin is the paragraph's indent plus the start intrusion
    (`lineOrigin`, `obstacleStartIntrusion`), under the same conditions as `lineSegments`: a block in the flow
    whose lines are the column's less their indents and the intrusions. The stops under the object are then
    skipped as in a segment. This reaches Word-mode tabs in such bands too, which are Word's rule there.
  - The skip rule's restart reads a paragraph's first box again when it is a word, a tab this paragraph measures,
    or an inline picture no wider than the line's range in the column (`readAgain`). An unmarked fixed leader keeps
    the old restart (2823 on today's FOs), and so does a picture wider than the line, which Word's probe does not
    measure (719, a 453.75pt picture).
  - Capability `fixed-tab-beside-obstacle`, the thirty-sixth.

**Measured** through docx4j's path (RenderFo on b444's classpath, r80 against drop r81 at 55315ffe0), every run's
exit code read:
- fb50, docx4j's FO as r80 renders it: Q7 to Word's (342.8 to 477.9, Word's 343.1 to 478.1); every other case as on
  r80.
- fb50 with the six leaders marked as docx4j now writes them: K1 288.0, K2 298.8, K3 288.0, K4 324.0, K7 288.0 to
  469.8, Q9 350.8; all 18 cases within 0.3pt of Word's.
- The 17 probes, and b445's FOs for 2823, 719, 11256, 4253 and 5075 (docx4j writing the obstacles, no mark): line for
  line as on r80, every overflow count equal.
- An overlay of `Docx4jFop` compiled outside Maven reports the renderer's version as `development`, and docx4j then
  turns every hook off as for a mixed classpath. Measure such a change from the built jar.

**Tests** (`WordSegmentsTestCase`): `fixedLeadingTabBesideAOneSegmentBandIsMeasuredFromTheMargin`,
`fixedLeadingTabKeepsItsLengthOutsideTheBand`, `leadingTabAfterTheSkipIsMeasuredInTheNextSegment`,
`leadingPictureAfterTheSkipIsSetInTheNextSegment`. All four fail on r80's code; on it a marked leader outside the
band takes the measured 36pt for its own 50pt, which is why docx4j marks only on the capability.
CI's command: 4155/0, 5 skipped, checkstyle and spotbugs clean.

**Drop r81** at `~/fop-renderers/r81-CR-024-55315ffe0/` (core sha256 be6c6ef9...), to docx4j-cc's gate: the control
(b431's jars on r81) against b444, and the candidate (b446's jars, docx4j marking its leading tabs) against b446 and
b445, with fb50 against Word's PDF and fb10 to fb40.

**Gate: PASS** (docx4j-cc, 2026-11-11, Enterprise 3d73dd6).
- Control b447 (b431's jars on r81) against b444: 0 movers, events equal.
- Candidate b448 (b446's jars on r81, docx4j marking its leading tabs) against b446 and against b445: 0 movers,
  events equal, scoreboard statuses equal in all four corpora. The corpora's FOs carry 2,703 `docx4j:tab="fixed"`
  leaders and none moved a line, so the length stands off the bands. 2823 as in b445, its labels at Word's x.
- fb50 (b446's jars on r81) against Word's PDF: all 18 cases within 0.30pt. fb10 346 of 372, fb20 976 of 976, fb30
  91 of 91, fb40 259 of 292, as on r80.

MERGED to `2.12-docx4j.2` by fast-forward at 66905a8d2 (code 55315ffe0); unreleased, local. **b447 on r81 is the
fork's baseline**, and b448 with docx4j's marking. docx4j's half goes in on Jason's word there.

### 13.11 The white-space rule everywhere in Word mode

§13.9 fix 6 proposed it; Jason ordered it as recommended ("the white-space warning rule as recommended"): a Word-mode
line of nothing but white space reports no overflow wherever it falls, not only beside an obstacle, except white space
that is drawn.

**The check that decided it** (2026-11-11, docx4j-cc's files). The 50 distinct documents whose events fell in b437
(the rule everywhere, on r77) against b431, rendered through RenderFo on b444's classpath, with and without an
overlay of r80 that applied the rule everywhere and logged each line it silenced; all 100 runs exited 0.
- The drop is the gate's, document by document: equal to b437's delta, or exactly half where the gate converts a
  document twice. Here line -999, linebig -12, bcovi -119.
- 1,029 distinct silenced lines. 1,023 hold plain white space: no underline, overline or line-through on their text,
  no background or border on any inline holding them up to the paragraph's block.
- Six are decorated, all in 8985 under `fo:inline`s with `background-color="#FFFFFF"`, a white highlight: a 13.3pt
  leader of spaces and a space, and five lines of a run of six spaces.
- **Corrected.** The check as first run, and the rule as first built (r82, 1d510498b), read 1,028 and one: they found an
  element's object by `getFObj()`, which a `TextLayoutManager` leaves null, so a text space's decoration and the
  inlines holding it were never read; only leaders were. Found when 2823's FO with one silenced space underlined did
  not report on r82. Both now start a text manager's walk at its `getFOText()`; the six are the corrected count.

**As built.** `WordLineBreakingAlgorithm.reportsOverflow` is `holdsMoreThanWhiteSpace || decoratesWhiteSpace`:
- `holdsMoreThanWhiteSpace` as in §13.9 fix 6 (a box of width not a space, or a leader whose pattern is not space);
- `decoratesWhiteSpace`, new: an element's text with a text decoration, or an `InlineLevel` object holding it, up to
  the block, with a background or a border. FOP draws those past the room.
The obstacle test (`besideObstacle`) is gone. Beside an obstacle, decorated white space now reports too, where §13.9
silenced it; nothing in the gates' FOs has the shape, as far as the check shows. As before, a silenced line also tells
an enclosing block-container nothing (`handleOverflow` is not called), so its `viewportIPDOverflow` event goes with
the line's, the `bcovi` class's drop.

**Tests** (`WordSegmentsTestCase`): `whiteSpaceWiderThanTheColumnIsNoOverflow` (a 500pt leader of spaces below the
band, no event; of dots, events) and `decoratedWhiteSpaceStillOverflows` (a leader of spaces under a background, beside
the band and below it, and under a border; and 2823's shape, a block 1.3pt wide holding one preserved space,
underlined and plain). The underlined space fails on r82's code. 2823's own shape is centred, and the test is
start-aligned: with assertions on, the centred shape fails an assertion in `TextLayoutManager.addAreas`, on r81's code
as on this, plain or underlined. Not this change's fault, and silent without assertions.

**Corrected 2026-11-12.** This paragraph first said the fault was a centred preserved space's, with a position that
was not a `LeafPosition`. Both were too narrow. Traced, the fault is Apache's:
- A centred paragraph ends with two elements of its own: a glue with no position, then the forced break.
- When the last line overflows, the breaker breaks at the glue. `LineLayoutManager.makeInlineLineArea` strips the
  paragraph's closing elements only from a line ending at the forced break.
- Under `white-space-treatment` `preserve` or `ignore-if-after-linefeed`, nothing else trims a trailing glue. So
  the line's last child is handed a null position.
- The content can be a space, a word or an inline-container, whose `addAreas` asserts too. Stock FOP and Word mode
  alike; reproduced on Apache `main` 1301bcf74.
- Without assertions the null is skipped and the page is right.

Jason ordered the fix on 2026-11-12, for `2.12-docx4j.2` only: `fop/CR-042`.

**Measured** (drop r83 at `~/fop-renderers/r83-CR-024-74a6d836d/`, core sha256 03365800..., against r81, RenderFo on
b444's classpath, every exit code read):
- The 50 documents and the 17 probes: no line moved, no page count changed.
- Overflow events: each document's equal to the overlay's (the rule everywhere, no exception), but 8985, which keeps
  six (the decorated lines). Summed over the 50, 2,741 on r81 to 1,617 (the overlay 1,611).
- 2823's FO with one silenced space underlined: one event more than the plain FO, the underlined line's.
- CI's command: 4157/0, 5 skipped, checkstyle and spotbugs clean.

**Gate: PASS** (docx4j-cc, 2026-11-12, Enterprise 3b481aa).
- Control b449 (b431's jars on r83) against b447: 0 movers. Events linebig 149 to 136, line 8585 to 7108, bcovi 660 to
  206, every other class equal. Per document against b437's deltas: 68 of the 69 by exactly b437's delta, none
  outside them; 8985 line -288 where b437 had -294, linebig -3, its six decorated lines keeping their reports.
- Candidate b450 (docx4j HEAD with fb58ecf29, on r83) against b448: 0 movers. Events linebig 123 to 112, line 8556 to
  7098, bcovi 660 to 206; the same 68 documents; 8985 line -269, linebig -1, its obstacles' blank lines silent since
  r78.
- Scoreboard statuses equal in all four corpora; no render aborted.

MERGED to `2.12-docx4j.2` by fast-forward at 1406718f4 (code 74a6d836d); unreleased, local. **The event baseline is
b449 (b431's jars) and b450 (docx4j HEAD), both on r83, the fork's baseline.**

