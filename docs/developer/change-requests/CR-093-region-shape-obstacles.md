# CR-093: a header's or footer's wrapped shape as an obstacle to the body on every page

- **Status:** PROPOSED, not built. This is `fop/CR-048`'s design B (its §6 and §8.7: "B is a follow-up CR if the
  corpus calls for it"). Filed 2026-12-14 from docx4j-76's spec. Jason, in docx4j-76's session, said "yes to all
  three" to "Send the region-shape-obstacles spec to the fork?". Building it is Jason's word in this session (§8).
- **Serves:** docx4j's round regionshape, its open item "rf06: a footer shape wholly above the body foot = a body
  obstacle, not built"; Enterprise CR-001 §6.6 item 123 (the rest of item 76). docx4j's side is merged on
  VERSION_17_3_9 at c0417df9c (unpushed), behind the capability, so it changes no output today.
- **Capability (when built):** `region-shape-obstacles`, the 53rd or 54th. The name is docx4j-76's proposal, which
  docx4j's `FopCapabilities.Capability.REGION_SHAPE_OBSTACLES` reads.
- **Upstream:** none. A docx4j hook on docx4j hooks (`fop/CR-018`, `fop/CR-048`, `fop/CR-024`).
- **Registry:** `fop/CR-093`, proposed.

The spec is `~/claude-scratch-archive/docx4j/rf06-20261214/fork-spec-region-shape-obstacles.md` (docx4j-76,
2026-12-14). The measurements below are its own. Neither the spec nor its probes go into this repository.

## 1. What Word does

A4, margins 72, header and footer at 35.4. The footer's foot is at 806.5, and the body runs from 72 to 769.9. The
text is Aptos 12 single: 14.65pt lines, each baseline 11.28 below its line's top. The shape is a filled rectangle,
placed on the page unless stated otherwise.

**Round regionshape, rf06.** Word for Mac 16.115 and Word for Windows on the C2255 behave alike. A footer's shape
runs from 720 to 750, the column's width (451.3), wrapped square. Each page from the second holds one test line,
whose foot is stepped 0.4pt a page.
- With its foot at 716.0 to 720.0 (eleven pages), the line is set where it falls.
- With its foot at 720.4 to 722.4 (six pages), it is set below the shape, its top at 750.0 (baseline 761.28).
- The footer's own line is at 803.04 on every page, as with no shape.
- A spacer line taller than the room above and below the band is given a page of its own, and the test line goes on
  the next.

**rf09** (both Words): a footer's square shape 100 wide runs from 760 to the footer's foot. The body's lines whose
foot lies between 765.9 and 769.9 are set beside it, from x 181.0, down to the margin's foot.

**Round regionobst** (Word for Mac; Word 365 for Windows on Microsoft Print to PDF the same, below). The body is twenty
three-line paragraphs, and the shape runs from 400 to 450.

| probe | shape | the body's lines about the band |
|---|---|---|
| ro05 | footer's, not wrapped | under the shape |
| ro01, ro02 | footer's, square at 451.3 wide; top and bottom | 386.64, then 461.28 (top 450.0) |
| ro04 | footer's, top and bottom, 100 wide | as ro01 |
| ro08 | ro01 with 9pt distances above and below | 386.64, then 470.40 |
| ro03, ro06, ro07 | footer's, 100 wide at x 72: square, tight, through | beside it from x 181.0, then from 72 again |
| ro16 | footer's, square, 100 wide at x 250 | two segments: 72 to at most 241, and from 359.0 |
| ro09, ro10, ro19 | ro01's, ro03's and ro16's shapes anchored in the body | as ro01, ro03, ro16, to 0.01pt |
| ro11, ro12, ro20 | a header's: square wide, square narrow, top and bottom narrow | as ro01, ro03, ro01 |
| ro13 | footer's, square, placed 391.85 above its paragraph | as ro01 (the band at 400 to 450) |
| ro14 | header's, square, 364.6 below its paragraph | as ro01 |
| ro15 | footer's, square, 328 below the top margin | as ro01 |
| ro17 | ro01 in mode 14 | as ro01 |
| ro18 | footer's, square, 100 wide, 750 to 790, across the body's foot | see below |

- In every probe the header's or footer's own line stays where it is without the shape.
- A line meets the band when its box does. A line from 375.35 to 390.0 is set above a band from 400, and from 391
  with a 9pt distance. The next line, 390.0 to 404.65, is not. Single-spaced Aptos can't tell the font's line from
  the line's spacing.
- **ro18:** the body's last paragraph on page 1 is three lines. Its third line would be beside the shape, where the
  paragraph takes four lines. Word sets two and carries the rest, and on page 2 the carried text is one full-width
  line. So Word decided the break on the narrowed lines: the fourth doesn't fit, and widow control takes the third
  with it. It hasn't been checked against the same shape anchored in the body.
- **Word for Windows** (Word 365 on Microsoft Print to PDF, 600 dpi, docx4j-76, 2026-12-14): all 20 probes as Word
  for Mac, with the same page counts and the same lines on each page, every baseline and line start within 0.22pt.
  Readings `ptopdf-regionobst.txt` against `mac-regionobst.txt`, in the spec's folder. On the C2255 (300 dpi) the
  same: all 20 as the Mac's, within 0.22pt (`c2255-regionobst.txt`).
- `fop/CR-048` §10 (Windows, mode 12) agrees:
  - p4b-08, a header's box at 300 to 354: the lines end 286.89 and resume 354.83;
  - p4b-04 to 07 and 20: the body below a header's box just below the margin;
  - p4b-01 and 02: the body beside a narrow square box at the header's top.

**The rule.** A header's or footer's wrapped shape (top and bottom, square, tight, through) is an obstacle to the
body's lines, in the body's area, on every page with that header or footer. This holds whether it is placed against
the page, the margin or its paragraph, and in modes 12, 14 and 15. It acts exactly as the same shape anchored in the
body, at the same spot, acts on its page: CR-024's rule, its distances, and segments beside a square shape. A shape
that isn't wrapped has no effect.

## 2. What the fork does

- `fop/CR-048` (design A, capability `region-wrapped-shapes`) records a marked container while the region is
  measured. A walk places it, and a band that reaches the body's edge moves the edge (`MeasuredExtents.reach`).
  - **A band that doesn't reach the edge is ignored.** That covers rf06, ro01 to ro20 and p4b-04 to 08.
  - **So is a square band that leaves room beside it** (`PageSequenceLayoutManager.hasRoomBeside`), which covers
    rf09, ro03, ro16 and p4b-01 and 02.
  - In both cases the body runs under the shape.
- Outside the measurement, a marked container in static content registers no obstacle, and `fox:wrap` there doesn't
  mark the page-sequence as holding obstacles (CR-048 §3.5's guards).
- docx4j-76 rendered docx4j's marker forced on with r147:
  - rf06, ro01, ro03, ro13 and ro18 lay out exactly as without it, with no error;
  - rf06's test lines with feet from 720.4 to 722.4 are set under the shape (from 717.02), where Word sets them at
    761.28.

## 3. What docx4j writes

This is `WordLayoutFixups.regionObstacle`, docx4j c0417df9c, written only where the renderer reports the capability
and measures the regions' extents. A header's or footer's wrapped shape (a picture, DrawingML shape, VML box or group;
not in a table cell; in a region holding only paragraphs) is positioned where Word puts it. It takes no room in its
region, and it carries the body's markers:

```xml
<fo:static-content flow-name="xsl-region-after-default">
  <fo:block ...>                                   <!-- the shape's anchor paragraph -->
    <fo:block-container height="0pt" overflow="visible" start-indent="0pt" end-indent="0pt">   <!-- holder -->
      <fo:block-container absolute-position="fixed" left="72pt" top="720pt" width="451.3pt" height="30pt"
          fox:wrap="square" fox:wrap-sides="both" fox:wrap-distances="0pt 0pt 9pt 9pt">
        ... the drawing ...
      </fo:block-container>
    </fo:block-container>
    Footer line 1
  </fo:block>
</fo:static-content>
```

- **Placement:**
  - `absolute-position="fixed"`, in page coordinates, for a shape placed on the page or against the margin. One
    placed against the margin also carries `docx4j:margin-y` and `docx4j:margin-box` (`fop/CR-045`).
  - `absolute-position="absolute"` for one placed against its paragraph, with `top` measured from the holder. That
    is negative for a footer's shape above its paragraph.
- **The wrap:**
  - `fox:wrap` is `square` (for Word's square, tight and through) or `top-and-bottom`;
  - `fox:wrap-sides` comes only with square;
  - `fox:wrap-distances` is before, after, start, end.
- **Marked under this capability:** the shapes docx4j doesn't account for in the region's own height.
  1. A header's whose band begins at or below the body's top, or a footer's whose band ends at or above the body's
     foot, of any width, in any mode.
  2. A square one narrow enough for text beside it (under 0.6 of the column), lying across that edge, which docx4j's
     own band rules (`regionPlace` below mode 15, `regionBand` from it) don't take.
- **Unchanged:** below mode 15, a band reaching the body's edge is marked as for design A. From mode 15, a wide band
  across the edge isn't marked: docx4j gives the region the height that ends the body.
- **Changed in docx4j under the capability:** from mode 15, a header's shape below the header's lines had its band
  reserved in the header, putting the whole body below it. That is wrong mid-page: ro11 renders three pages of
  half-empty body where Word has two. Under the capability docx4j stops reserving it and relies on the obstacle.

## 4. The change

**The marker.** A positioned (`absolute` or `fixed`) `fo:block-container` marked with `fox:wrap` other than `none`,
in the `fo:static-content` of a measured region-before or region-after, under the capability. It becomes an obstacle
to the body's lines on every page whose master lays out that static content. Its band is the rectangle it is painted
at on that page, grown by `fox:wrap-distances`, and it behaves as CR-024's page-anchored obstacle does in the body:
- **No room beside it** (`top-and-bottom`, or `square` with no room): a line whose box meets the band is set below it.
- **Room beside it** (`square`): the lines are narrowed on the sides `fox:wrap-sides` allows. Where `both` allows,
  the lines run in segments on both sides (CR-024 phase B, `Obstacle.MIN_SEGMENT`).
- **From the page's top:** the band has no anchor in the flow, so the lines above it on the page are laid as they
  would be beside or below a body obstacle armed at the page's start. CR-081's page-top edge sends a first line under
  the band below it.
- **In page coordinates,** in every column of the page.

**A design sketch** (to be reviewed before the build, §8):
1. **The shapes, kept per master.** CR-048's walk (`PageSequenceLayoutManager.addBands`) already places each marked
   shape on the measuring page in page coordinates. It keeps the rectangles it now discards, with their wrap, sides
   and distances, on the master's `MeasuredExtents`. These are the bands A doesn't count: one that doesn't reach the
   edge, and a square one with room beside it. CR-018 measures once per master, and the shapes come with that
   measurement.
2. **Seeding each page.** When the page breaker begins a page, it arms that page's master's shapes as page-relative
   obstacles held by the page's first box. This happens in the place where `scanObstaclesOfFirstPage` and
   `armObstaclesOfPageAfter` arm the page's body obstacles. A first, odd, even or blank page takes its own master's
   static content's shapes.
   - **Identity per page:** `ObstacleRegistry` keys an obstacle on its layout manager. A region shape has one record
     per master, so its obstacle on page N is a fresh `Obstacle` for (shape, page). The registry's `register` and
     `firstHeldBy` would otherwise take the second page's for the first's.
   - **Seeded again after a forced break:** a fresh element list drops the page's obstacle set (`pageObstacles.clear()`
     in `PageBreaker`, CR-024 §11.11), so the page the list opens on is seeded again.
   - **CR-024's restart and edge rules at the page's top** (§10.1, CR-081) apply as to a body obstacle armed there.
3. **Placement.** A `fixed` container is in page coordinates already. An `absolute` one hangs from its holder in the
   region, whose place depends on the measured extent: a footer is set up from its foot (ro13 lands at 791.85 −
   391.85). A container with `docx4j:margin-y` is placed where CR-045 paints it: the body's edge as laid out, less the
   box docx4j aligned to.
4. **Painting is unchanged.** The static content is laid out and drawn on each page as now, and the guards of CR-048
   §3.5 stay. The obstacle comes from the measurement's record, not from the static content's layout on the page.

**With design A.** A band that reaches the body's edge keeps moving the edge, as A does (§8, decision 3). Under B, A's
"not counted" cases become obstacles instead of being ignored: a band below the edge, and a square band with room
beside it (rf09, ro18, p4b-01 and 02). A band counted by A needs no obstacle, since the body no longer meets it.

**Still not counted:** a container in an `fo:table-cell` (Word doesn't clear it: CR-048 §10, p4b-18 and 19).

**The region's own lines** don't wrap round it here. That is `static-content-wrap` (`fop/CR-087`) for the holder's
own block, and in every probe the region's lines are clear of the band.

**A line taller than the room** above and below a band on its page (rf06's 660pt spacer): Word gives it a page to
itself, then goes on. The fork must not loop. Any behaviour that ends will do; CR-024 §11.5's rule, that a band no
page holds with a line below it is given up, is the likely route.

**Without the capability's marker**, nothing changes. docx4j writes these markers only under the capability, so the
control gate is "docx4j writing no new marker: 0 movers".

## 5. Tests

- A unit test of the walk's kept rectangles: a header's and a footer's shape, fixed and absolute, below the edge and
  across it, square and top-and-bottom, with distances.
- Layout tests (Word mode and FOP's own), one page-sequence each:
  - rf06's shape, with lines stepped across the band's top;
  - ro03 and ro16's narrow square shapes, lines beside on one side and in two segments;
  - ro13's paragraph-relative footer shape;
  - a header's shape mid-page (ro11), on three pages of one master;
  - a first-page master with a shape and a rest master without;
  - a forced page break, the next page seeded again;
  - a line taller than the room, which must end;
  - a shape in a table cell, still not counted.
- Docx4jHooksTestCase's capability count.

## 6. The gate (docx4j-76)

- **Control:** docx4j writing no new marker, against x778/x779 on r147 (or the merged head's baselines then): 0
  movers, events equal.
- **Candidate:**
  - rf06: on each page the test line with its foot at or under 720.0 set where it falls, and over 720.0 at
    750 + 11.28;
  - ro01 to ro20 at Word for Mac's baselines and x (§1). ro09, ro10 and ro19, anchored in the body, are unchanged:
    docx4j at 7acd34e4f on r147 already matches them within 0.12pt and x within 0.1;
  - rf01 to rf05, rf07, rf08, rf10 and rh01 to rh06 unchanged, since docx4j writes no new marker in them;
  - rf09: the body's last lines beside the shape, at x 181;
  - the corpus: movers only among documents with a wrapped header or footer shape in the body's area, each read.

## 7. Not measured

- Windows for the round regionobst2 (§10; the Mac only).
- A header's shape across the body's foot, and a footer's across the body's top.
- Whether "meets" in the body is the ink or the line's spacing (single-spaced Aptos can't tell them apart).
- ro18's break against the same shape anchored in the body.
- A region shape in a multi-column section, or on a first-page or even-page master that differs from the default's.
- A shape in a header's table cell from mode 15.
- Tight and through round a polygon that isn't its rectangle.
- How many corpus documents have such a shape. CR-048 §8.7 offered a count; it wasn't run.

## 8. Decisions for Jason

1. **Whether to build it now.** The value is in documents with a wrapped header or footer shape in the body's area.
   - rf06 shows a footer shape over the body.
   - ro11 shows the worst error docx4j makes today: a mode-15 header's shape mid-page reserved in the header, three
     pages where Word has two.
   - Size: six to nine working days to a drop. A's recording and walk are built; the seeding, the per-page
     identity and the placement of absolute and margin-relative shapes are new, and CR-024's edge rules at a page's
     top have taken several gate rounds before.
2. **The capability's name:** `region-shape-obstacles`, as docx4j reads it. Recommended as is.
3. **With A's reach:** recommended to keep A for a band that reaches the body's edge and add B for the rest, as
   docx4j-76's spec proposes. A is gated and released (`2.12-docx4j.2`). Replacing it with an obstacle at the edge
   would be equivalent in Word's probes but go through CR-024's edges at every page's top. The alternative (B for
   every band, A's reach retired) is one mechanism, not two, and would need A's gate again.
4. **A Fable review of §4's design before the build,** as CR-048 had (§9 there). Recommended: the per-page seeding
   meets CR-024's restart and edge rules, where slips have been silent before (items 110 and 113).
5. **Wait for Windows' regionobst reading?** Recommended: no. rf06 and rf09 are both Words, and CR-048 §10's Windows
   probes agree with the Mac. The reading joins this CR when it comes. Since answered: on Print to PDF all 20 probes
   are as the Mac's (§1).

### 8.1 Decided so far

- **Decision 4:** Jason, in docx4j-76's session, 2026-12-14: "have fable review the design". The review is §9.
- **Decision 1, for now:** Jason, in docx4j-76's session, 2026-12-14, after §9: "CR-093 we won't build immediately but
  you can do the fork's two quick checks, and your four Mac probes." docx4j-76 runs both r147 checks (the timing at 100,
  200 and 300 pages with and without a body obstacle a page; ro18's shape anchored in the body, page 2) and the Mac
  probes 1, 2, 3 and 6 as round regionobst2. Their readings go in here.
- Decisions 2, 3 and 5 are open.

## 9. Fable's review, 2026-12-14

A Fable session started by docx4j-76 read this CR at cc23cb288 and the code through `git show`, read-only, and ran
nothing. Its verdict: **build with changes**. The full text is
`~/claude-scratch-archive/docx4j/rf06-20261214/cr093-fable-review.md`. Code paths below are under
`fop-core/src/main/java/org/apache/fop/`.

**High:**
1. **A page's start is provisional while the list is walked.** `armObstacleHeldBy` arms an obstacle against
   `currentPageStart()`. A body obstacle whose page later turns out different is repaired through its holder
   (`takeUpOnLaterPage`); a region shape has no holder, so it can't be. And under `fop/CR-017` the page's master
   depends on the decided break. It fails where:
   - a continuous section changes mid-page;
   - section 1 alone has a header band;
   - a keep-with-next moves the break.

   In each, the wrong master's shapes are seeded. The review rates this the riskiest part (CR-081 took three drops).
2. **The cost can grow with the square of the pages.**
   - Each band takes two edges, and each edge restarts and reads the rest of the flow again
     (`PageBreaker.handleFloatLayout`, `getNextBlockList`). A 300-page letterhead document would make about 600
     re-collections.
   - `ObstacleRegistry`'s `register`, `hasPending` and `firstHeldBy` are linear in shapes times pages.

   To be measured on r147 before a build.
3. **ro18's carried lines may stay narrowed on page 2.** No rule reads them again at full width once they cross the
   page's foot. To be checked on r147.

**Medium:**
4. **Several columns, or balancing.**
   - CR-081 §6's limits would meet every page.
   - `redoLayout` makes a fresh `BalancingColumnBreakingAlgorithm`, and an obstacle's "started" is set once.
   - A's `hasRoomBeside` measures against the body's width, not a column's.

   So the first build should take single-column pages only.
5. **§4 misdescribes the split with design A.** `addBands` drops only a square band with room beside it. The rest
   are recorded, and `MeasuredExtents.reach` absorbs only the chain that reaches the edge. B's list must be what
   `reach` left, or a band is cleared twice.
6. **Deferral and termination.** CR-024 §11.5 and §13.9 defer a band that crosses the page's foot, so a region
   obstacle would be deferred on every page. That would hit rf09's and ro18's bands, which pass the body's foot. Clip
   the band to the body, and switch off the deferral and `takeUpOnLaterPage` for region shapes.
7. **Tables.** `TableLayoutManager` has no restart variant. A letterhead's band over a table running across pages is
   either ignored or the table is read again whole. There is no test and no Word reading.

**Low:**
8. **Shapes outside the column.** docx4j's `regionObstacle` tests the vertical band alone, so a shape in a side
   margin is marked. Filter at seeding once Word is read.
9. **`fop/CR-087`.** An absolute square container in its holder is also `registerLinesObstacle`'s: the region's own
   lines after the holder wrap round it where they cross its band. One container then feeds three hooks. §4's
   sentence on the region's lines is too strong; a test is wanted.
10. **The registry's identity** must be (shape, page), since `register` deduplicates on the layout manager. §4 says
    so; the review confirms the need.

**A simpler route, suggested.** No registry entry and no holder:
- On a master with kept shapes, make each page's start an edge (the `takePageTopEdge` path), so each page opens a
  fresh list. Its page and master are made by then, which settles finding 1 under CR-017.
- Put the shapes straight into `PageBreaker.pageObstacles` where it is cleared now. Read the pending top through
  `initialize`'s path.
- It still pays finding 2, one restart a page, so the re-read needs a bound.

**Changes asked:**
- Seed from fresh per-page lists, or settle finding 1 another way.
- Measure the cost, then bound the re-read.
- B's list is what `reach` left.
- Clip the band to the body, with no deferral.
- The first build: single-column pages, and shapes meeting the column.
- Tests for CR-017's parts, tables and ro18's carry.

**Before building:**
- **On r147, no Word needed:**
  - time a 300-page FO with a body-anchored obstacle on each page, against the same without;
  - lay out ro18's shape as a body obstacle at the page's foot, and read page 2.
- **Word for Mac probes, priority 1, 2, 3, 6** (of nine in the file):
  1. ro18 with the shape anchored in the body, and with widow control off;
  2. a header's shape wholly in the side margin, and one straddling the column's edge, each square and top-and-bottom;
  3. ro01 and ro03 over a table running across pages;
  6. a continuous section change mid-page, with different headers.

**Size, revised:**
- 6 to 9 days for single-column pages, one master and paragraphs;
- 9 to 14 days with CR-017's parts, columns, tables and the cost bound.

**Read here.** Findings 5, 9 and 10 correct or confirm §4's text from the code, and stand. Findings 1, 2, 3 and 6 are
the design's open risks; the suggested route answers 1 and 6 by construction and leaves 2 to measure. For decision 1,
the recommendation becomes: the two r147 checks and the four probes first, then the simpler route, scoped to
single-column pages. The checks and probes are docx4j-76's to run (Word) or this session's (r147), on Jason's word.

## 10. The checks before a build: docx4j-76, 2026-12-14

Asked by §9 and run on Jason's word (§8.1), by docx4j-76: local renders of docx4j c0417df9c on r147 with the
vm-common fonts, and Word for Mac's round regionobst2 (21 probes; docx4j's generator 13565177f). Scratch:
`~/claude-scratch-archive/docx4j/regionobst2-20261214/` (`mac-final` Word's, `head-final` docx4j's). Nothing built.

**The cost (§9, finding 2): it grows with the square of the pages.** A body obstacle on every page, docx to PDF, the
median of three:

| pages | plain | a wide shape a page | a narrow shape a page |
|---|---|---|---|
| 100 | 0.99s | 2.49s | 3.92s |
| 200 | 1.94s | 7.09s | 13.48s |
| 300 | 3.15s | 14.64s | 29.47s |

The extra is about 0.13 and 0.29 ms times the pages squared: two to five minutes at 1,000 pages. A region shape
would put a band on every page, so a bounded re-read comes before any build.

**ro18 carried (finding 3): not real.** ro18's shape anchored in the body: page 2 opens at full width.

**A defect in released renderers, found on the way** (Enterprise §6.6 item 124). A body obstacle whose band crosses
the body's foot has the lines beside it run past the foot:
- rq01 (widow control on): lines at x 181 ending 769.90, 784.56 and 799.21, against the body's foot at 769.9; Word
  stops at 738.24 and carries the paragraph;
- rq03 (widow control off): one page, the lines running to 842.28, off the page; P17 to P20 on no page, and nothing
  logged. Text is lost silently.

Read here from docx4j-76's PDFs (mutool). The mechanism is not traced. §9's finding 6 (clip the band to the body)
would answer it for body obstacles as well.

**Word's rules (Mac):**
1. **At the body's foot** (rq01 to rq03, rq20, rq21): the break is decided on the narrowed lines, and a carried line
   takes its own page's width. A footer's shape acts as the body's in all three pairs.
2. **The margin** (rq04 to rq11): a shape wholly in the side margin has no effect, top and bottom included. One
   straddling the column's edge acts from that edge: square, the lines from x 149; top and bottom, the lines below it.
   docx4j's body-anchored renders match within 0.1pt.
3. **A table** (rq12 to rq15): the table's part on a page is one block. Where it would meet the band, it starts at the
   band's foot (four rows a page, the page empty above). A narrow shape acts as a wide one, with no rows beside it. A
   body-anchored shape does the same. r147's tables ignore body obstacles entirely (nine rows through the band).
6. **A continuous section change** (rq16 to rq19): the shapes that act on a page are those of the header the page
   shows, that of the section the page begins in, on every line of the page.

"Acts exactly as the body-anchored shape" held in every pair.

**What it settles in §9:**
- **Finding 1:** seed from the made page's master. That is the page-start-edge route.
- **Finding 3:** withdrawn.
- **Finding 7:** leave tables out of a first build, or add the one-block rule.
- **Finding 8:** leave out a shape whose rectangle and distances miss the column.

**docx4j's side** (docx4j-76's, to Jason): from mode 15 docx4j reserves a margin-only header shape too, where Word
does nothing (rq05 and rq07 there: three pages for two).
