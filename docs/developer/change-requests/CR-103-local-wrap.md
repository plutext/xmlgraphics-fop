# CR-103: a wrapped shape narrows the lines of a header, a footer or a table cell (CR-096 phases 2 and 3)

- **Status:** PROPOSED (design), nothing built. Ordered by Jason on 2026-12-16: "do step 3; have phase 3 join the
  review". The fork's step 3 is the design review of CR-096 phase 2, and phase 3 joins it. This draft is for an
  independent review before any build, as CR-050, CR-081, CR-093 and CR-099 had. The decisions are Jason's (§9).
- **Serves:** Enterprise CR-001 §6.6:
  - item 114 (a cell's text round an object anchored in it; "neither for now", 2026-12-11; §9, decision 4);
  - item 119's remainder (`fop/CR-087` narrows the holder's own block only, sets no line below a band and lays `both`
    as `largest`);
  - item 123, through the region-shape record it shares with `fop/CR-093` (§4.15).

  Also CR-096 phases 2 and 3 ("the local way", CR-096 §4.1 and §4.3), and the bench points of §2.4.
- **Capability (when built):** `region-lines-wrap` (phase 2) and `cell-wrap` (phase 3), the next numbers after
  `.5`'s. docx4j writes the opt-in marker of §4.2 only under them.
- **Upstream:** none. Apache FOP has no obstacles (`fop/CR-024`), and its static content and cells know no wrap.
- **Registry:** `fop/CR-103`, proposed.

Code is cited at 14b4c6b50 on `2.12-docx4j.5`. Paths are under `fop-core/src/main/java/org/apache/fop/`. Bench and
corpus documents are cited by id and measurement only. Nothing was built, rendered through the fork or run for this
draft. Word's PDFs and the docx files were read with `mutool` and a scratch XML reader. Where a claim rests on reading
code and not on a run, it says so.

## 1. Scope

### 1.1 In

- **Phase 2, a region.** In a header or footer (`fo:static-content`), the band of a positioned container marked for
  the local way (§4.2) narrows the lines of every paragraph it meets, not only its holder's block. A line with no room
  beside the band is set below it. Lines run on both sides of a mid-column band, in segments (J, §2.1). The band is
  placed once, from where its holder lies without it (I). The region's extent is its lines as laid, so the body
  follows through `fop/CR-018`. Word mode only.
- **Phase 3, a table cell.** The same lines in a cell's context, plus three things a cell needs:
  - a block-level rule: a nested table or a fixed-width container beside a band fits in the room or goes below;
  - the cell's growth to contain its bands;
  - no break inside a band's span of the cell, so that Word's whole-row move at a page's foot follows.

  The cell driver takes docx4j's placement as its input: a nested floating table's top and its order in the cell are
  docx4j's (round celltable1, §1.3). The fork adds the lines beside it and the cell's growth.
- **One geometry, two drivers** (the review's condition, CR-096 §4.3): the free segments between a top and a foot are
  one class that `PageBreaker` calls too (§4.1).

### 1.2 Out

- **The body.** Its page's way (CR-024, CR-099) is unchanged, but for the geometry's extraction (§4.1), which must
  move nothing.
- **A text box's own text** (the fourth context of CR-096 §4.1). No document in the triage asks for it.
- **A nested floating table that splits** (fz31: 12 rows, 8 on page 1). That is phase 4's shape, or CR-034's inside a
  cell. docx4j keeps today's form for it.
- **Mode 14's move-up inside a cell** (fz117: the row split at the foot, the shape moved up to end there). It is
  docx4j-76's reading from one probe (CR-096 §12). The first build moves the row whole, as mode 15 does (§4.11).
- **Paint order** (phase 5), outlines (phase 6), FOP's own line breaking (§4.13).
- **Frames** keep `fop/CR-087`'s path (§4.2). Whether Word's frame in a header narrows lines beyond its next paragraph
  is unmeasured.

### 1.3 What changed since CR-096 §4.3

CR-096 §4.3 was drafted before phase 0a's rounds were read. Three of them changed it:

- **J, both sides in a region** (fz140, both Words): a header picture mid-column, 150pt free at each side. Word sets
  three lines in two segments, 72 to 213 and from 382.3, then full width. §4.3 had left segments out of phase 2 until
  J was read. Here they are designed and sized (§4.7). The recommendation is to build them in from the start: the one-
  sided line is the one-segment case of the same code (§4.6).
- **I, a band moved by its own wrap** (fz138 in a cell, fz139 in a header, both Words): a picture 40pt above its
  paragraph stays 40pt above where that paragraph would be without it. The paragraph before it takes a line more
  beside it and pushes the holder down, but the band doesn't follow. In fz139 the picture is at 39.35 = 79.35 − 40, and
  its paragraph at 94.0. That is CR-050's rule for a drawing (placed once), and it settles §4.3's open question.
- **Group 3, cells** (fz17 to fz32, fz73, fz74, fz115 to fz117, both Words; B, fz90 to fz97): shapes and nested tables
  wrap a cell's text. `layoutInCell` 0 stays in the cell in mode 15 and leaves it in mode 14. A shape across the foot
  moves the whole row in mode 15. A nested table's page or margin anchor counts from the cell's top.
- **Round celltable1** (fz310 to fz319, Word for Mac, 2026-12-16; docx4j 47a4695f8). It concerns a floating table that
  heads its cell:
  - its top is the cell's top plus `tblpY`, whether it is anchored to the page, the margin or the text;
  - the paragraphs after it that fit wholly above it go above, and the rest go below;
  - a paragraph before it in the cell doesn't change that (fz317, page-anchored);
  - `horzAnchor` page counts from the cell (fz318);
  - with room beside it, a line is set beside it (fz316: 120pt wide in a 214pt cell, line 3 at x 193.22).

  docx4j's interim fs118 (uncommitted; x864 on `.4`, x866 on r161) applies this rule where the room is under 18pt, so
  bench 1d80defeab is now docx4j's, not phase 3's. Phase 3 adds fz316's case: lines beside the table where there is
  room.
  - This agrees with floats1's B. There, a text-anchored table after P1 and P2 counts from its anchor P3's top (fz92,
    278.0 = 239.0 + 39). "Text alike" holds where the table heads its cell, whose top is then its anchor's.

## 2. What Word does

Each rule cites its probes. "Both" means Word for Mac 16.115.3 and Word for Windows 16.0.20326.20440 agree (rounds
floats0 and floats1, CR-096 §12). "Mac" means Word for Mac only. Readings are from docx4j's
`docx4j-layout-fidelity/tools/word_float_probes.py` docstring at 47a4695f8 and its `floats0`, `floats1` and
`celltable1` sections.

### 2.1 In a header or footer

| # | rule | probes | standing |
|---|---|---|---|
| R1 | a header's wrapped shape narrows the lines of every paragraph beside it, not only its own | fz49, fz112; bench 715d3d2b67, 28edf41599 (§2.4) | both; bench Mac |
| R2 | a line is beside the band while its text crosses it: fz49's fourth line, below the shape's foot, is centred in the column | fz49 | both |
| R3 | a centred line centres in its room beside the band | fz49 (x 181 to 523.3); 715d3d2b67 (CR-096 rule 19) | both; Mac |
| R4 | where the band leaves no room, the lines go below its foot, distance included (a 445pt shape with 9pt above and below: the first line's top at 84.4, its baseline 95.8) | fz50 | both |
| R5 | a word wider than the room goes below the band's foot, and the lines after it follow below | fz112 (line 2 at 86.6); 715d3d2b67 (§2.4) | both; Mac |
| R6 | a band above its holder narrows the lines before the holder (a shape 20pt above paragraph 3: lines 1 and 2 beside it) | fz51; 28edf41599 | both; Mac |
| R7 | I: the band stays where its holder would be without it | fz139 | both |
| R8 | J: a mid-column picture sets the lines in two segments | fz140 | both |
| R9 | a shape in a header's table cell wraps that cell's lines: three lines beside it from x 141.7, the shape's right plus 9 | fz52 (VML `w10:wrap`), fz53 (DrawingML); bench 3cccdeb956 | both; Mac |
| R10 | the header grows with its wrapped lines, and the body follows (fz49's body after line 4, at 94.0) | fz49; 715d3d2b67 (+44.7pt), 28edf41599 (+17.5pt), CR-096 rule 19 | both; Mac |

### 2.2 In a cell

| # | rule | probes | standing |
|---|---|---|---|
| C1 | a square shape or a floating table anchored in a cell wraps the cell's text (60pt shape: five lines from x 141.7, its right + 9; a table: four lines) | fz17, fz18, fz20, fz21 | both |
| C2 | a shape anchored in the third paragraph at +20pt: that paragraph's first line full width above it. At −20pt: the second paragraph's lines wrap beside it too | fz22 to fz25 | both |
| C3 | the row ends at the shape's foot, and grows to it (fz26: 297.15, from a shape placed 150pt below the cell's top); no growth for an unwrapped picture, and an exact row stays exact | fz19, fz26; CR-096 rule 17 (anchor-in-cell-row-height, -compat14) | fz19, fz26 both; rule 17's probes both modes (CR-096 §2.1), which Word not read here |
| C4 | `layoutInCell` 0 is placed in the cell in mode 15 and on the page in mode 14, the table below it | fz27, fz29 | both; docx4j's (§4.14) |
| C5 | a row holding a shape across the page's foot moves whole to the next page in mode 15 (fz30: the shape from the row's top; fz32: 80pt below it). Mode 14 does the same for fz30's and fz31's shapes, but fz117 (fz32 at mode 14) splits the row and moves the shape up to end on the foot (689.4 to 769.4) | fz30, fz32, fz115 to fz117 | both |
| C6 | a shape above the foot doesn't stop a split: the row splits below it, five lines beside it | fz74 against fz73 | both |
| C7 | a nested table's page or margin anchor counts from the cell's top (248.6 = 209.7 + 39); a text anchor counts from its anchor paragraph's top (fz92: 278.0 = 239.0 + 39) | fz90 to fz95 | both |
| C8 | a nested table heading its cell: as §1.3 (celltable1) | fz310 to fz319 | Mac |
| C9 | beside a nested table with room, lines are set beside it (fz316, x 193.22); with 11pt, the lines that fit above it go above, the rest below | fz316; fz96, fz97 | Mac; both |
| C10 | an in-flow table after a band in a cell: beside where it fits (x 231.1, the picture's right + 9), below where it doesn't, as in the body | fz102 to fz105 | both |
| C11 | two floating tables in a cell never overlap; left and right stand side by side, the cell's text between them | fz40 to fz42 | both; docx4j's placement |
| C12 | a cell's vertical alignment counts a floating picture's extent | register aligned-cell-floating-picture-extent (cells holding nothing but their pictures) | one round (CR-096 §2.1); with text, unmeasured |

### 2.3 Shared, and what is not measured

- **The least room:** an empty paragraph needs 18pt beside an object, as a word does, whatever its size (D: fz106 to
  fz109, both Words, in the body; `Obstacle.MIN_SEGMENT`'s 18pt). That supersedes CR-096 §4.3's "an empty line takes
  no width", which was written before D was read. **In a cell or a region it is not measured**; taken as the body's.
- **Not measured:**
  - tab stops on a header line beside a start-side band (the body's rule is fb50-leading, CR-024 §13.10);
  - two bands above their holders in one context (Word's order);
  - a row split above a band's holder: fz32's holder opens its row;
  - a cell spanning rows that holds a wrapped shape;
  - alignment with text and a wrapped picture (C12's other half);
  - a shaded or bordered paragraph beside a band in a region or a cell;
  - a table of no fixed width beside a band in a cell;
  - a list item beside a band.

  §8 lists the probes for these.

### 2.4 The bench documents, read here

From the docx (DrawingML `wp:anchor`, VML `w10:wrap`, `w:tblpPr`) and Word for Mac's PDF (`mutool draw -F stext`,
`-F trace`). What each needs:

- **715d3d2b67** (44.8 points; CR-096 §5, phase 2). The default header holds 11 paragraphs. Paragraph 1 holds a
  square, both-sides picture, 81.85 by 86.63pt, at column −45.75 and paragraph +20.63, with distances of 12. Word
  draws it at x 26.3, y 56.6 to 143.2. Its room in the column starts past 120.1, so text has the right side only.
  Paragraphs 1 to 6 are beside it, centred in the room. Paragraph 7 is one unbroken run 437.5pt wide, wider than the
  room, and goes below the band's foot (its glyphs from y 164.6).
  - **Needs:** R1, R3, R5, R10. One side; no segments.
- **28edf41599** (42.6 points). The header is at 57.6pt. Paragraph 1 holds a square, both-sides picture, 101.25 by
  101.33pt, at column −4.42 and paragraph **−35.85**, with side distances of 9. Word draws it at x 67.6, y 21.75 to
  123.05. Paragraphs 1, 2 and 3 are beside it, centred in the room right of 177.8; paragraph 3 takes two lines there.
  Paragraph 4 is at full width (its line from 130.2).
  - **Needs:** R1, R3, R6 (the holder opens the region, so the band above it narrows no earlier line), R10.
  - CR-096 §5 credited it to the fork "only if its lines turn out to be in more than the holder's block". Read here:
    they are, in three paragraphs.
- **3cccdeb956** (8 points). The default header is a two-cell table. The first cell, 306.9pt wide, holds one
  paragraph with a VML picture of 182.15 by 54pt (`w10:wrap` square, side right) at x 67.25, y 38.25. Word sets that
  paragraph's four lines from x 258.5, the picture's right plus 9.
  - **Needs:** R9. The lines are the holder's own paragraph, after the holder.
  - By reading the code, released `static-content-wrap` covers this shape inside a header's cell (§3.1). If so, it
    needs only docx4j's two steps (VML wrap read as a wrap; the picture marked). **Inferred, not run.**
- **689964b1d8** (CR-096 §5: its share of 62 points). 24 outer cells hold nested floating tables, each followed only
  by an empty paragraph. One cell holds two tables 197.25pt wide, the second with `tblpXSpec="right"` and
  `tblpYSpec="center"`. `settings.xml` states no compatibility mode. No text is set beside any of them.
  - **Needs:** the pair side by side (docx4j's placement), the row grown to the lower table's foot, and the empty
    paragraph placed by the 18pt rule.
  - docx4j's positioned containers with its own `growRowToContain` might reach it with no fork work. **Inferred, not
    run.**
- **1d80defeab** (42.8 points). It is docx4j's (celltable1, fs118; median dy from −15.7 to −1.9 locally).
- **real3 5936** (item 114: x673 is 12 pages against Word's 11). A one-cell floating table (a 59.85 by 82.3pt photo)
  in a cell of a nested layout table. Word sets five lines beside it, from x 149.1. Five more square, both-sides
  pictures are in cells (`positionV` relative to the line; one at **−257.45pt**).
  - **Needs:** C1, C3, C8 or C9, and R6's cell form.

**docx4j's prerequisites** for measuring these, on its step-2 list and not started (CR-096 §8):
- marking a header's wrapped picture, which 28edf41599 and 715d3d2b67 both need: docx4j marks frames, not pictures
  (CR-096 §3, rule 19's row);
- reading VML's `w10:wrap` as a wrap (3cccdeb956's first step).

## 3. What the fork does today

### 3.1 A region

- A region's list is collected by `LocalBreaker.getNextKnuthElements` (`layoutmgr/LocalBreaker.java` 93-116). It asks
  each child of the static content's manager once, resolves spaces over the whole list at the end (113), and adds
  every part in one go (`doPhase3`, 139-152). `StaticContentLayoutManager.getNextKnuthElements` throws (79-81).
  `doLayout` (122-160) makes the breaker.
- A region is laid twice a page where its extent is measured. `PageSequenceLayoutManager.measureRegion` (152-179) makes
  a fresh static-content manager on a measuring page, with events muted (135), and takes the extent from the laid block
  (173). `layoutSideRegion` (403-417) makes another when the page is finished.
- `fop/CR-087`'s registration (`BlockContainerLayoutManager.registerObstacle` 770-793, `registerLinesObstacle`
  806-832) applies to a container in static content that meets all of these:
  - it is marked `fox:wrap="square"` (779-780); `top-and-bottom` registers nothing for lines;
  - it is absolute, not fixed (807);
  - its parent is a non-positioned block-container (the holder) whose parent is a block (807-813).

  Such a container is kept on that block (`BlockLayoutManager.addLinesObstacle` 269-285). Only the line manager
  directly after the holder reads it (`getLinesObstacles` 292-298).
- **No exclusion for a cell.** Nothing in either method excludes a cell. A container in a header's cell, held at its
  paragraph's start, takes this path: `BlockContainer.isInStaticContent` (`fo/flow/BlockContainer.java` 147-154) walks
  past the cell. This is what makes 3cccdeb956's shape look reachable on the released capability (§2.4). Read, not run.
- **The lines** (`layoutmgr/inline/WordLineLayoutManager.java`):
  - `linesBands` (4714-4733) makes each band `{top, foot, start, end}` from where the lines begin. It lays `both` as
    `largest` (`Obstacle.intrusionsIn` 368-394), and it drops a band that leaves no room (4727-4729), so those lines
    run under the shape.
  - `bandIntrusions` (414-428) asks for each line whether its text, taken as the block's line box, crosses a band.
  - `getLineWidth` (472-484) narrows the line by the intrusions, and `makeWordLineBreakPosition` (251-263) starts it
    past the start intrusion. So a centred line centres in its room.
  - `linesTopNext` carries the top across the manager's sequences (4646-4651, 4702).
- **No line is set below a band. No segments:** `lineSegments` (4825-4863) reads only the page's published band, and
  returns null inside a table or a container (`inFlowBlocksOnly`, 4866-4879).
- **The tab origin.** `setObstacleTabs` takes the page's start intrusion (4642-4643, `obstacleStartIntrusion`
  4672-4683), which is −1 off the page's obstacles. So a CR-087 line beside a start-side band measures its tab stops
  from the paragraph's indent, while its text starts past the intrusion. Read, not run. Word's rule in the body
  measures from the margin and skips the stops under the object (CR-024 §13.10). In a region it is unmeasured (§8, P1).
- **The region's shapes for the body:** `fop/CR-048` records a marked container while a region is measured
  (`recordRegionShape` 962-979, not in a cell, 965). It places the container afterwards by walking the areas
  (`PageSequenceLayoutManager.addBands` 189-221).

### 3.2 A cell, and the fault CR-096 §4.3 names

- **Collection.** A cell's managers are made again at each reading of its row group:
  - `RowGroupLayoutManager.createElementsForRowGroup` (95-132) calls `createCellLM` (106), which makes a new
    `TableCellLayoutManager` (`fo/flow/table/PrimaryGridUnit.java` 346-349);
  - it sets the table's manager as the cell's parent (107) and collects the cell once at its width (121).

  `TableCellLayoutManager.getNextKnuthElements` (176-252) asks each child once (189-222) and resolves spaces at the
  end (236). The row's height is the content length (`computeRowHeights` 141-216, 176; `PrimaryGridUnit` 252-255).
  Any row is extended to its content (187-190): FOP has no exact rows.
- **The fault, confirmed from the code, not run.** A `fox:wrap` container in a cell in the flow is registered with the
  page's registry: `registerObstacle` (789-792) has no guard for a cell. The registry indexes each obstacle under every
  ancestor of its manager (`ObstacleRegistry.register` 67-74). One of those ancestors is the table's manager, through
  the cell's parent (`RowGroupLayoutManager` 107).
  1. A table's step boxes carry a `TableContentPosition` made with the table's manager (`TableStepper` 226-227). That
     is the innermost manager of the box's chain, so `firstHeldBy` (`ObstacleRegistry` 174-201, `leafOf` at 179)
     returns the cell's obstacle at the first step box the page breaker meets (`PageBreakingAlgorithm` 1076).
  2. `armObstacleHeldBy` then places its band from that box's top plus the container's top (1160). The container's
     top is from its holder in the cell. The band's room is taken from the column's start (1162, 1173), not the
     cell's. The band is wrong on both axes.
  3. Each reading of the row group makes new managers, and `register` dedups on the manager only (62), so each
     re-read adds another obstacle (CR-096 §6.7).
  4. **Not named in CR-096:** at the FO's bind, such a container also flags the whole page-sequence as holding
     obstacles (`fo/flow/BlockContainer.java` 126-140). That switches on CR-024 §11.4's boundary break elements in
     every line manager of the page-sequence.

  docx4j writes no `fox:wrap` in a cell today (§6.6 item 114), so no released output shows the fault.
- **Item 114's sizing note was wrong here.** The note (`~/fop-session-tools/2026-12-11-cell-wrap/README.txt`) expected
  such a container to be "never met, left pending". By the code it is met at the table's first box. This held before
  CR-099's index too: the old scan, kept as the index's check mode (`heldBy` 260-276), walks the obstacle's ancestors
  for the box's innermost manager.
- `markWordBand` (916-954) skips a cell (920), "whose layout managers are made again" (913-915). `recordRegionShape`
  skips one too (965).

### 3.3 The body's geometry

- `PageBreaker`:
  - `continueBesideObstacles` (1716-1805) decides what follows an edge:
    - `clear` (1725-1733);
    - a band's top inside the first line (1734-1743);
    - a first box of fixed width wider than the room (1744-1751; `PageBreakingAlgorithm.fixedIPDOf` 2733-2760,
      `firstBoxAfterEdgeFixedIPD` 2768-2785);
    - a first word wider than every segment (1752-1760, `firstWordFitsNoRoom` 1831-1839).
  - `activeObstaclesAt` (1879-1924) combines the page's rows into intrusions or segments (`Obstacle.freeSegments`
    218-245, the 18pt `MIN_SEGMENT` 168, the 1pt `MIN_ROOM` 161).
  - `nextObstacleEventAfter` (1944-1958) finds the next height where they change.
  - `bodyFoot` (1972-1974) clips a band to the body's foot.
- **The tab origin is not the page breaker's.** It is the line manager's: `WordLineLayoutManager.lineOrigin`
  (500-510) and `obstacleStartIntrusion` (4672-4683).
- **A line laid in segments** (CR-024 phase B):
  - the segments are set once for a paragraph's breaking, from the page (`setSegments` 351-353, called at 4641);
  - `getLineWidth` indexes that one set (478);
  - `skipSegment` (527-544) and `commit` (1475-1508) advance the segment and the visual line;
  - `placeInSegments` (4885-4902) places each line and merges each visual line into a `SegmentedLineBreakPosition`
    (`LineLayoutManager` 318-341);
  - `placedInSegment` reads the page's intrusions (`LineLayoutManager` 353-360, at 355).
- **A line's drop:** a Word line's box is its height plus its `spaceBefore` (`LineLayoutManager` 1677), and its area
  carries `SPACE_BEFORE` (2454). A line moved below a band can carry the move there.

### 3.4 CR-096 §4.3's claims, against the code

| §4.3's claim | holds? |
|---|---|
| `registerObstacle` sends a cell's container to the page (768-791) | yes, now 770-793 |
| it is armed against the table's box (inferred) | yes by the code (§3.2), not run. The page-sequence flag is a second effect it didn't name |
| a cell's managers are made again (the comment at 895) | yes: `PrimaryGridUnit` 348, `RowGroupLayoutManager` 106; the comment is now 913-915 |
| a region's list is `LocalBreaker`'s (93-107); the manager's method throws (79-81) | yes, now 93-116 |
| segments are set once a reading (4627); `getLineWidth` indexes one set (478) | yes in substance: once per paragraph's breaking, from the page (4639-4645, 351); 478 holds |
| neither phase 2 document needs segments | yes: both pictures start left of the column, with room on the right only (§2.4) |
| the geometry's rules are `PageBreaker` 1346-1380 | drifted to 1716-1805 and 1879-1958. The tab origin is the line manager's, not the page breaker's (§3.3) |
| the running height is the lengths of the elements the children returned | **not as stated.** `ElementListUtils.calcContentLength` (143-163) counts boxes and glue only. Spaces stay `SpaceElement`s until `SpaceResolver` runs at the end (`TableCellLayoutManager` 236, `LocalBreaker` 113). A sum taken mid-collection misses them. The review's tree-wide condition stands, and the junctions must be resolved (§4.5) |
| the cell's growth enters through `computeRowHeights` (141-176) | yes (176) |
| "an exact row is unchanged" | **not the fork's to see:** FOP extends every row to its content (187-190). Exactness is docx4j's (`WordLayoutFixups.exactRow` 8090, used by `growRowToContain` 4005). The growth needs docx4j's marker (§4.10) |
| "an empty line takes no width" | superseded by D: 18pt (§2.3) |
| a positioned container with no height takes its content's (556-580) | yes, now 560-582 |
| the region's extent is its lines as laid | yes (`measureRegion` 173: the laid block's extent; an absolute container adds nothing) |

## 4. The design

### 4.1 One geometry, two drivers

**`BandGeometry`** (new, `layoutmgr/`) holds a context's bands as rows, in the context's coordinates: `Obstacle.row`'s
nine values (201-205). It answers two questions over them:

- **`room(top, height, from, to, floor)`:** the free segments of the line `[top, top + height)` within its range
  `[from, to)`. A band counts where the line's text crosses it (CR-024 §11.3). The answer is one segment or more. Or it
  is "none", with the next height at which the bands change.
  - The combination is `Obstacle.freeSegments` and `intrusionsIn`, moved here unchanged.
  - Both-sides bands leave segments of at least `MIN_SEGMENT`. A one-sided band leaves `MIN_ROOM`.
  - `floor` raises the least room. An empty line passes 18pt (§2.3).
- **`active(top, y)` and `nextEvent(top, y)`:** `PageBreaker`'s two queries (1879-1924, 1944-1958), moved here, with
  the body's foot passed in as the clip.

**Decisions about the next box stay with the drivers,** as predicates over a `room` answer:
- `fits(width)` covers the fixed-width box and the first word with no room;
- `clears(clear)` covers `clear`.

`PageBreaker` keeps its edges and restarts and asks the geometry for rows, rooms and events. The tab origin stays with
the line manager (`lineOrigin`), set per line from the answer's first segment (§4.6). So the 18pt floor, the first word
with no room, the fixed-width first box, `clear` and the tab origin have one source each.

**The body moves nothing.** Increment 2.0 is a pure extraction, gated at 0 movers: CI, fs9 layout-identical, and
docx4j-76's control.

### 4.2 The context, and what registers with it

**`WrapContext`** (new) is a context's geometry plus its running height (§4.5) and the bands it settled (§4.8). Two
managers own one:
- the static content's manager, for a region;
- in Word mode, a `TableCellLayoutManager`, for a cell.

A context exists only where its FO holds a marked container. At bind, `BlockContainer` notes such a container on the
nearest `TableCell` or `StaticContent` FO, as it notes the page-sequence today (`fo/flow/BlockContainer.java`
126-140). So a document without the marker takes no new path at all.

**The marker** (decision 6): `docx4j:anchored-band="word"` on the positioned container, as CR-050 marks a word
processor's drawing in the body.
- What it means in the body holds here: the band is placed once, and every line it meets goes below it or beside it.
- docx4j writes it in the body flow only: read at `WordLayoutFixups` 3459 (`inCell == null`, `inBodyFlow(para)`); its
  three other call sites were not read. So it is free in static content and in cells.
- Without it, nothing changes. An unmarked container in static content keeps CR-087's path, frames included, and an
  unmarked one in a cell keeps today's behaviour.

**Registration.** `registerObstacle` looks up the manager tree for the nearest context. The walk stops at a
`BlockContainerLayoutManager` that is not the holder, and at the flow.
- A marked container found that way goes to the context, never to the page's registry.
- A marked container in a cell also no longer flags the page-sequence: the note at bind goes to the cell, not the page.
  That closes §3.2's fault in both modes. In FOP's own mode such a container then narrows nothing (§4.13).
- **The rectangle** is CR-087's: its top from its holder's top, and its left from the holder's reference area plus the
  holder's start-indent (`registerLinesObstacle` 814-828). Its width is the content's where none is stated
  (`contentExtent` 841-870). The context turns it into context coordinates with the holder's top (§4.5).

### 4.3 The region driver

The owner is the static content's manager. Its collection is `StaticContentBreaker` (inner class,
`StaticContentLayoutManager` 170-186), which overrides `LocalBreaker.getNextKnuthElements` to run the context's
passes (§4.8). `LocalBreaker` itself is left as Apache's.

- **The lines:** §4.6, for every line manager whose nearest context is the region's.
- **The extent** follows: CR-018 measures the laid block (`measureRegion` 173). R10 needs no code.
- **Twice a page:** the measuring layout and the page's each make their own manager and context (§3.1). Both reach
  the same bands, unless a line breaks differently by page, as a page number's width can (§6).
- **A header's table** is a block-level box for the region. Its cells are contexts of their own (phase 3; fz52).
  Before phase 3 a band doesn't reach into them, and the block-level rule (§4.9) comes with phase 3 for both contexts.

### 4.4 The cell driver

The owner is the `TableCellLayoutManager` of the reading, in Word mode (§4.13). The passes run inside its
`getNextKnuthElements` (176-252): the existing body becomes a collection that runs once, or twice (§4.8).
After it:
- the band keep (§4.11) and the growth (§4.10) are applied to the resolved list;
- the context stays on that manager for its `addAreas` (§4.12).

A cell in static content (fz52, 3cccdeb956) is a context inside the region's. The nearest one serves its lines.

### 4.5 The running height through the manager tree

A line manager's top in its context must be known when its lines are broken. In a local context it is, since the
context is collected once, in order, from its own top. The question is where to read it.

**The stack of frames.** Each manager that collects children in a context publishes a frame: the partial lists it has
built so far. `BlockStackingLayoutManager.getNextKnuthElements` builds `elements`, its first visible marks, and
`contentList`, the children so far (250-386). A child's top is the sum over the stack: every frame's partial lists, in
document order.
- **The hooks:** `context.enter(this, elements, contentList)` before each child, and `leave` after it. They go in:
  - `BlockStackingLayoutManager`'s child loop (287-361; Apache's, already changed by the fork for CR-020), which serves
    blocks and lists;
  - `TableCellLayoutManager`'s loop (189-222), for a cell's direct children;
  - `StaticContentBreaker`'s loop, for a region's;
  - `ListItemLayoutManager` (Apache's): one frame after its own marks (272), so that the label and the body share the
    item's top. The label's height is never added to the body's.

  Each hook is a no-op where the manager has no context.
- **Borders, padding and spaces.** Where two blocks meet, their space-after, space-before, borders and padding are one
  run of unresolved elements. By the time the next box starts, that run is in the frames, and the in-between penalty
  (318) adds no height.
  - The context resolves each run once, as `SpaceResolver` will: a list of the run between two sentinel boxes, resolved
    with the resolver's own rule. It keeps the sum.
  - A run at the context's start is resolved as the first in its reference area, so a conditional space is dropped.
- **What stops the walk:** a block-container, which is its own reference area. A table's cells are contexts of their
  own. A nested table is a block-level box (§4.9).
- **The check mode.** A system property, like CR-099's. At the end of a context's collection, each line manager's
  running top is compared with the height before its first box in the resolved list, and a difference throws. It runs
  in the tests and in one fs9 run. It is the defence against CR-096 §6.3's "a band placed a space out".

The alternative considered is a measured first pass (§4.16).

### 4.6 The lines: visual lines of one segment or more

The local driver works in Word mode's greedy breaker (`WordLineBreakingAlgorithm`). It doesn't use CR-087's
one-piece intrusion path, so the one-sided line and J's two segments are the same code.

- **The paragraph's frame.** At `findOptimalBreakingPoints` (4606-4657) the line manager gets from its context:
  - its top, from the running height;
  - its range, the block's start and end indents in the context: XSL's indents are the reference area's, the cell's
    or the region's;
  - the context's geometry, translated into its own frame.
- **A visual line's room.** At the start of each visual line, its top is the previous visual line's foot. The
  breaker asks `room(top, lineBox, from, to, floor)`, taking the line box as `bandIntrusions` does (421), and keeps
  the answer's segments for that visual line.
  - Phase B's state (`segments`, `segment`, `visualLine`, `lineSegment`; 340-353) becomes per visual line:
    `getLineWidth` (478) reads the current visual line's set, and `commit` (1485-1494) starts the next visual line
    with a fresh answer.
  - With one segment, the line is narrowed and started past the start intrusion, as `makeWordLineBreakPosition`
    does (257-259). A centred line centres in its room (R3).
- **A visual line's foot** is its top plus its merged height: the lowest baseline of its segments plus their deepest
  descent, as `mergeSegmentLines` makes it. Then comes the leading below. `lineFootOf` (393-406) steps by visual line,
  not by line.
- **No room** is when the answer is "none", or when the visual line's first word fits no segment and phase B's
  `skipSegment` (527-544) finds no segment for it.
  - The visual line's top moves to the answer's next event: the band's foot, its distance included, or the next
    height where the bands change. The scan restarts there.
  - The move is the first line's `spaceBefore`, so it is in the line's box (`LineLayoutManager` 1677) and in its area.
  - This gives R4 and R5. In the body the same is the page breaker's `firstWordFitsNoRoom` and CR-023's mark.
- **An empty line** asks with an 18pt floor (§2.3). Below it, the line moves down too.
- **The tab origin** is per visual line: the segment's start, or the start intrusion of a one-segment band, set where
  `setObstacleTabs` is set now (4642-4643). The body's rule (CR-024 §13.10) is applied here unmeasured (§8, P1).
- **Placement** passes the context's own values. The block isn't narrowed in a local context, so the band intrusions
  that `placedInSegment` records are 0, not the page's (`LineLayoutManager` 355). The page's intrusions may be nonzero
  while a region is laid at the page's end: read, not run.
- **A soft return's next segment** (`continuedSegment`, 4750-4766) reads the visual line's own set.
- **The body is unchanged:** it passes the same set for every visual line, as now. The control gate checks this.

**Limits of the first build:**
- a shaded or bordered paragraph beside a band keeps its fill and borders whole (§8, P2), where CR-024 §13.5 fills
  segments in the body;
- right to left, as CR-096 §6.7.

### 4.7 Lines in two segments in a region: J's case, sized

J (fz140) needs two segments where the band allows both sides, which §4.6 gives. What is new against phase B:
- the set per visual line, and the foot per visual line (§4.6);
- the drop to the next event in place of the overfull line;
- placement with the context's values;
- a context's own geometry in place of the page's published band.

Phase B's merge, areas, tabs and `w:br` rule (CR-024 §13.2 to §13.4) are reused.

**Size:** building the line driver on visual lines from the start is 3 to 4.5 days, against 2 to 2.5 for one-sided
lines extended from CR-087's path. So segments add 1 to 2 days when built in. Added after a one-sided build, they
would cost 3 to 4: the one-piece path would be replaced, not extended. No bench document needs them, but J shows that
Word does it, and decision 3 asks whether to build them now.

### 4.8 A band above its holder, and I's rule

A line before the holder is broken before the holder is met. Two cases:

- **No marked container in the context's FO has a negative top.** Then no band can reach a line before its holder,
  since docx4j's holder is its paragraph's first child. One pass: each band is placed when its holder is met, from the
  running height there. Earlier bands then apply and its own doesn't, which is Word's in-turn rule (CR-050) and I's.
- **Some container has a negative top** (fz51, 28edf41599, fz23, 5936's −257.45pt). Two passes:
  - Pass 1 runs on managers made for it (`AbstractLayoutManager.recreateChildrenLMs` 511-; for a region, a fresh
    static-content manager, as CR-018 makes one, 164). Events are muted, as CR-018's measuring is (135). Pass 1
    records each band where pass 1 placed it, keyed by the container's FO node, which stays the same across managers.
  - Pass 2 is the real collection, with every band settled from the start. A holder met in pass 2 doesn't place its
    band again, so the band doesn't follow a holder its own wrap moved down (I; fz139: 39.35 against a holder at
    94.0).
  - With one such band, pass 1's place is Word's. With several, each is placed from its holder's pass-1 top, where
    earlier bands narrowed only the lines after their own holders. Word's order there is unmeasured (§8, P3); it is a
    limit.
  - The pass is chosen from the FO before collection, so pass 1 can be muted without losing an event that pass 2
    would not repeat.
- **The drawing:** a container whose holder moved between the settled place and pass 2 is drawn at the settled place.
  Its `addAreas` asks the context for the shift (the holder's settled top less its laid top), as `settledDrawing`
  (878-888) draws a word band in the body. CR-048's walk of the areas then sees where Word draws it (§4.15).

### 4.9 The block-level rule in a cell

A block-level child whose FO fixes its width (`PageBreakingAlgorithm.fixedIPDOf` 2733-2760: a table's
`inline-progression-dimension`, or its columns' sum under fixed layout; a block-container's width) is checked against
the bands over its height, once its elements are made:
- **It fits the room:** it is laid beside the band. Its area is moved to the room's start when it is added, as
  `FlowLayoutManager.addChildArea` moves a block in the body (514-522). Example: C10's fz102, at x 231.1.
- **It doesn't:** a box of the gap is put before its elements, so that it starts at the band's foot, its distance
  included (fz103, fz105). Moved down, it is checked again against any band it then meets.
- **Its FO fixes no width:** it keeps its place, and its lines run under the band as today. In the body such a box is
  never wider than the room, but the body narrows the column for it, and the local way narrows lines, not blocks. Word
  is unmeasured here (§8, P8).
- **A holder** (zero height) is never moved; its top is just its top.
- **A nested floating table** is docx4j's container at docx4j's place (C7, C8). The lines beside it are §4.6's
  (fz316). Two in one cell are two bands of one context (fz40), at the places docx4j gives them, which never overlap
  (fz41).

The rule is the body's (CR-024 §11.20, CR-031 §11), with the predicate from §4.1. It serves a region too once built.

### 4.10 The cell's growth

**The marker** (decision 8): `docx4j:cell-extent` on a marked container in a cell, with values `band`, `box` or `none`.
- `band` grows the row to the band's foot, its distance after included (mode 15, rule 17).
- `box` grows it to the drawn box's foot (below mode 15).
- `none` gives no growth, for an exact row, or a container that grows no row.
- Absent means `none`.

The mode's rules and exact rows stay docx4j's (CR-096 §8). The fork can't see an exact row (§3.4).

**The growth:** after the resolved list is made, a box of the lowest foot less the content length is added at its end,
where that is positive.
- **Rows and row spans:** `computeRowHeights` (141-216) and the stepper take it as content. A spanned cell's growth
  goes to the span's last row, by FOP's own rule (184-186). Word's rule there is unmeasured (§8, P6).
- **`display-align`:** the cell aligns its content, the box included. That is C12's reading for a cell of pictures;
  with text, it is unmeasured (§8, P7). docx4j's `alignCellsOnAnchoredExtent` and `growRowToContain` go under the
  capability.
- **Added after resolution,** so that it doesn't keep a trailing conditional space-after.
- **A row taller than a page:** where the growth would make the cell taller than the flow's height, it is capped there
  with an event, as `floatFitsAnEmptyPage` escapes for a float. The height is the page breaker's stack limit
  (`AbstractBreaker` 405), which the row group passes to its cells (`RowGroupLayoutManager` 117). That it arrives
  unchanged through `TableLayoutManager` is to be checked in the build.

### 4.11 A row at the page's foot: the band keep

Word moves a row whole where a shape in it crosses the page's foot (C5, mode 15). It splits a row below a shape that
fits (C6). In the cell's resolved list, every legal break between the band's span start and its foot is made
infinite: a penalty set to infinite, and an infinite penalty put before a glue that follows a box. The span starts at
the earlier of the holder's top and the band's top.
- fz30 and fz32 have their holders at the row's top, so the row's first legal break is past the band's foot, and the
  stepper moves the row whole.
- fz74's band ends above the foot, so its row splits below it.
- The keep is capped with the growth (§4.10): a span taller than the flow keeps its breaks.
- **Not measured:** a holder mid-cell after splittable lines (§8, P4).
- **Mode 14's fz117** (the row split, the shape moved up) is out of the first build (§1.2). docx4j may mark mode 14's
  containers as mode 15's until a probe settles docx4j-76's guess (§8, P5).

### 4.12 The cell's context, and managers made again

CR-096 §4.3 and the review asked how a cell's context survives its managers being made again. **It doesn't need to.**
Each reading of a row group makes its own cell managers (§3.2). In this design each such manager makes its own context
and runs both passes within its own `getNextKnuthElements` (§4.4, §4.8).
- The areas are added from the positions of the last reading, whose managers are that reading's. A container finds
  its settled shift through its own tree.
- Nothing is kept on `PrimaryGridUnit`, so CR-065's trial state is untouched. A balancing trial, or a reading at
  another width, makes its own context.
- The review asked for the bands "keyed by width". That isn't needed when nothing outlives a reading.
- The page registry's duplicate entries (CR-096 §6.7) don't arise, since a cell's container no longer goes there.

**Excluded in the first build:** a cell whose areas are laid again for a `retrieve-table-marker`
(`TableCellLayoutManager` 556-578, a `TableCellBreaker` made at area time). Such a cell takes no context.

### 4.13 Word mode only

The local way needs a line's top as the line is built, which Word mode's greedy breaker gives and Knuth's doesn't
(CR-087 made the same cut; CR-096 decision 6). In FOP's own mode:
- no context is made, and the hooks are no-ops;
- a marked container in a cell still stays off the page's registry and the page-sequence's flag (§4.2), so it narrows
  nothing;
- a marked container in static content takes CR-087's path, which is Word mode's anyway.

### 4.14 What docx4j writes, and what stays docx4j's

- **Under `region-lines-wrap`:** a wrapped drawing in a header or footer, written as CR-087's frames are: an absolute
  container with `fox:wrap`, `fox:wrap-sides` and `fox:wrap-distances`, in a zero-height holder that is its anchor
  paragraph's first child. To that it adds `docx4j:anchored-band="word"`.
  - This covers square, tight and through as the box (`square`), and top-and-bottom.
  - Its two prerequisite steps are §2.4's: marking pictures, and VML's `w10:wrap`.
- **Under `cell-wrap`:** the same in a cell, with `docx4j:cell-extent` (§4.10).
  - A nested floating table goes in such a container at docx4j's place: the cell's top plus `tblpY` where it heads
    the cell, or where it is page- or margin-anchored (celltable1, C7). For a text anchor after other paragraphs, the
    top is its anchor's (fz92).
  - docx4j's interim reorder (`inCellFloatingTables`, fs118: the paragraphs that fit above placed first) gives the
    same layout as the obstacle where the room is under 18pt. Whether to keep it under the capability is docx4j's.
- **Stays docx4j's** (CR-096 §8):
  - reading the anchor and the mode's rules (`layoutInCell`, the distance below in mode 15, `tblpX` below mode 15);
  - mode 14's `layoutInCell` 0 placed on the page (C4);
  - non-overlap in a cell (C11);
  - exact rows (§4.10);
  - the effect extent and distances;
  - which form to write per capability, and every form for Apache FOP.

### 4.15 The record shared with CR-093

The record of a region's shapes is `fop/CR-048`'s `RegionShapes`. It is filled while a region is measured
(`PageSequenceLayoutManager` 112-113, 165-172; `recordRegionShape` 962-979) and placed by walking the areas (`addBands`
189-221). CR-093 keeps the rectangles `addBands` discards (its §4, step 1).

Phase 2 needs nothing from the record. Its context holds its bands. The one requirement runs the other way: the
measuring layout must draw each container at its settled place (§4.8) before its areas are walked, which its passes
do. So CR-048 and CR-093 read the place Word draws, the shift included. The record needs no change in phase 2.

One marked container has two effects, as in Word:
- the region's own lines wrap it (this CR);
- the body sees it where it reaches: CR-048's edge now, CR-093's obstacle later (rule 20, fz49, fz50, fz112).

### 4.16 Considered, not recommended

- **A measured first pass for every context with a band** (decision 7's alternative). Pass 1 lays the context without
  bands, and each paragraph's top is read from pass 1's resolved list. Pass 2 uses that top plus the height changes of
  the paragraphs before it.
  - It touches no loop of Apache's, and its spaces are resolved exactly.
  - But it costs two passes always. A list item's lines are hidden in `ListItemPosition`s, so their tops can't be read
    from the list. And the item's height changes by the larger of its label's and its body's, not their sum.
  - The check mode of §4.5 keeps its comparison.
- **CR-096 §4.3's sum of what the children returned:** see §3.4.
- **Extending CR-087's one-block map paragraph by paragraph:** it has no top for a paragraph that isn't the holder's
  block, and it would need §4.5 anyway.

## 5. Increments, in build order

The sizes are the fork's working days, as CR-024 §12.4 counts them. Elapsed time has been set by the gates and the
Word probes, not the build: phase B was sized at 15 to 23 days and built in one (CR-024 §12.4).

**Phase 2** (`region-lines-wrap`):

| # | what | measured on | days |
|---|---|---|---|
| 2.0 | `BandGeometry` extracted; `PageBreaker` and CR-087's `linesBands` on it | CI; fs9 layout-identical; docx4j-76's control, 0 movers | 1 to 1.5 |
| 2.1 | `WrapContext`; the FO's note at bind; registration to the nearest context; a cell's container off the page's registry and flag; the marker read | a test that a cell's container registers nothing on the page; StaticContentWrapTestCase unchanged | 1 to 1.5 |
| 2.2 | the running height: frames, junctions resolved, the check mode | the check mode on the tests and on fs9 | 2 to 3 |
| 2.3 | the line driver on visual lines: segments, drops, the 18pt floor, the tab origin, placement with local values | floats0 group 6, fz112, fz140 as plain XSL | 3 to 4.5 (one side only: 2 to 2.5) |
| 2.4 | a band above its holder: two passes, settled bands, the drawn shift | fz51, fz139; 28edf41599's shape | 1 to 1.5 |
| 2.5 | capability, README rows, release note, tests in both modes | §7 | 1.5 to 2 |
| 2.6 | CI, drops, fs9, the gate (control, then candidate), corrections | §7 | 2 to 4 |

**Phase 2: 11.5 to 18 days with segments built in, or 10.5 to 16 one-sided.** CR-096 §5 had 6 to 9. Like for like
(the context, the tree-wide top, one-sided lines, the drop and the two passes, with tests: 2.1 to 2.5 one-sided), this
is 7.5 to 10.5. What CR-096's figure didn't itemise (inferred from its §4.3 and §5) is the geometry's extraction (2.0),
segments (+1 to 2) and the gate rounds (2.6).

**Phase 3** (`cell-wrap`), on phase 2's code:

| # | what | measured on | days |
|---|---|---|---|
| 3.1 | the cell's context: passes inside its collection, its loop's hook, the drawn shift | fz17 to fz25, fz138 as plain XSL | 1 to 1.5 |
| 3.2 | the block-level rule: fits beside (area moved) or below (gap box) | fz102 to fz105; fz316 | 1.5 to 2.5 |
| 3.3 | the growth: `docx4j:cell-extent`, the trailing box, spans, alignment, the cap | fz19, fz26; anchor-in-cell-row-height | 1 to 2 |
| 3.4 | the band keep | fz30, fz32 against fz73, fz74 | 0.5 to 1 |
| 3.5 | nesting (a cell in a header; a nested table's cells); the `retrieve-table-marker` exclusion | fz52, fz53 | 0.5 |
| 3.6 | tests in both modes | §7 | 1.5 to 2 |
| 3.7 | CI, drops, fs9, the gate | §7 | 2 to 4 |

**Phase 3: 8 to 13.5 days**, against CR-096 §5's 8 to 12. It needs nothing for segments: §4.6 serves a cell as it
serves a region.

**Points**, by CR-096 §5's ledgers and §2.4's reading:
- **Phase 2:** 715d3d2b67 (44.8) and 28edf41599 (42.6), about 87. Both are the fork's (§2.4), and both wait on
  docx4j's marking of header pictures.
- **Phase 3:** 5936's page (item 114). 689964b1d8's share of 62 and 3cccdeb956's 8 may be docx4j's on released
  capabilities (§2.4, inferred). 1d80defeab's 42.8 is docx4j's (celltable1). fz316's shape has no bench document.
  Firm today: one corpus page.

## 6. Risks

- **The running height** (§4.5; CR-096 §6.3):
  - a junction resolved unlike `SpaceResolver` places a band a space out;
  - a frame missed (a manager type that collects children outside the four hooks) places a band a block out.

  The check mode is the defence. The corpus shows only what it reaches: no corpus FO carries the marker until docx4j
  writes it.
- **Apache's classes** (CR-096 §6.4): `BlockStackingLayoutManager`, `TableCellLayoutManager`,
  `ListItemLayoutManager` and `StaticContentLayoutManager` get a hook each, and `fo/flow/BlockContainer` a note. Every
  merge from Apache's main meets them. The rules live in new classes and in `WordLineLayoutManager`, which is the
  fork's own.
- **Two passes** (§4.8): pass 1's managers are discarded and its events muted. What collection does besides making
  elements must be checked in the build:
  - ids and markers are registered at area time;
  - hyphenation is done again on the new managers;
  - images and fonts are cached.
- **The geometry's extraction** (§4.1) touches the body's path, where items 90, 91, 98, 99, 110, 113 and 124 came
  from. It must be a move, gated at 0 movers.
- **Phase B's segment code, shared** (§4.6): the body must see a constant set. A slip would move every both-sides band
  in the body. The control gate is on documents with `line-segments` bands.
- **A region laid twice a page** (CR-096 §6.7): CR-018 measures once per master but lays the region per page. A line
  that breaks differently on a page (a page number's width) can go below a band on one page and not on another, so
  the measured extent is wrong for that page. The risk exists today for any measured header. The wrap makes the
  difference a band's height, not a line's.
- **The band keep and the cap** (§4.10, §4.11): a cell whose bands keep more than a page has its keep dropped. A wrong
  cap leaves a row unbreakable and taller than the page.
- **The marker reused** (decision 6): if docx4j writes `anchored-band` in static content or a cell before the
  capability, released renderers do CR-050's body path with it. In static content, `registerObstacle` returns before
  `markWordBand` (772-782); in a cell, `markWordBand` skips it (920). Read, not run.
- **Right to left:** `Obstacle` is left-based (CR-096 §6.7).

## 7. Tests and measures

**The fork's tests** (`LocalWrapTestCase`, Word mode; plain XSL with `fox:wrap` and the marker, Courier as
`StaticContentWrapTestCase` uses it):
- **A region:**
  - fz49's shape: lines centred in the room, the fourth full width;
  - fz50: no room, so the lines go below;
  - fz112: a wide word below, the lines after following;
  - fz51: a band above its holder, lines 1 and 2 beside it;
  - fz139: I, the band staying when its holder moves;
  - fz140: J, two segments;
  - an empty paragraph with 12 and 20pt of room;
  - a tab after a start-side band (pins §4.6's origin until P1 is read);
  - the region's extent grown by the wrapped lines.
- **A cell:**
  - fz17's five lines from the band's room;
  - fz22 and fz23 (±20pt);
  - fz19 and fz26: growth to the foot, for `band`, `box` and `none`;
  - fz102 and fz103: a table beside, and one below;
  - fz316: a nested table with lines beside it;
  - fz30 and fz32 against fz73 and fz74: the row moved whole, or split below the band;
  - a cell in a header (fz52);
  - a nested table's cell as its own context.
- **The guards:**
  - FOP's own mode unchanged;
  - an unmarked container in static content keeps CR-087's lines (`StaticContentWrapTestCase` unchanged);
  - a cell's marked container registers nothing on the page and doesn't flag the page-sequence;
  - a document with no marker takes no new path;
  - `Docx4jHooksTestCase`'s count.
- **The check mode** on every test above. CI's command, checkstyle and spotbugs.

**Both modes** where the mode applies: the guards in FOP's own mode; the rest is Word mode's by design (§4.13).

**The corpus:** fs9 on r7910, each drop against the one before, layout-identical. No corpus FO carries the marker. The
geometry's extraction (2.0) gets its own fs9 run and drop.

**The bench and probes,** through docx4j's FOP path (RenderFo on docx4j-76's FOs, with its marking on):
- floats0 group 6 (fz49 to fz53) and floats1's fz112, fz139 and fz140 for phase 2;
- group 3 (fz17 to fz32, fz73, fz74, fz115, fz116), B (fz90 to fz97), C in a cell (fz102 to fz105), I (fz138) and
  celltable1's fz316 for phase 3.

The target is each line on Word's page within 0.5pt (CR-096 §6.3), measured with `pagecheck.py` and `gapcheck.py`
(`~/fop-session-tools/2026-12-13-cr086-build/`).

**The gate, docx4j-76's,** against the fork's baselines at the time of the drop: today x856/x857 (default) and
x858/x859 (narrow), on drop r162.
- **The control:** docx4j writing nothing new. 0 movers in every set, events equal. This covers the geometry's
  extraction and the constant segment sets in the body.
- **The candidate:** docx4j writing the marker under the capability (and `docx4j:cell-extent` for phase 3).
  - Nothing down.
  - Phase 2: 715d3d2b67 and 28edf41599 toward Word, once docx4j's picture marking is in.
  - Phase 3: 5936 toward Word's 11 pages.
  - The probes above at Word's lines.
  - Each mover read, as CR-075's content-loss check reads a candidate.

## 8. Probes still wanted

| | question | for |
|---|---|---|
| P1 | A header line with a centre and a right tab stop, beside a start-side square picture: does Word measure the stops from the margin and skip those under the picture, as fb50-leading does in the body? | phase 2, before the build: §4.6's tab origin |
| P2 | A shaded and a bordered header paragraph beside a mid-column picture: is the fill drawn per segment, as in the body (CR-024 §13.5), or across? | phase 2's limit (§4.6) |
| P3 | Two pictures above their holders in one header or cell, the second's holder after the first's: is the second placed from where its paragraph lies with the first's wrap? | §4.8's limit |
| P4 | A cell whose holder comes after ten lines, its band crossing the page's foot: does Word split the row above the holder, or move it whole? | §4.11 |
| P5 | fz117 with the shape taller than the room between the row's top and the foot (docx4j-76's, CR-096 §12) | mode 14's form (§1.2) |
| P6 | A cell spanning two rows, holding a wrapped picture whose foot passes the first row: which row grows? | §4.10 |
| P7 | A cell aligned centre, and one aligned bottom, holding text and a wrapped picture | C12's other half (§4.10) |
| P8 | A nested table of auto and of 100% width after a picture in a cell: narrowed beside it, or below? | §4.9's unfixed width |

P1 is the one to read before phase 2's build. P3 to P8 can be read before phase 3's.

## 9. Decisions for Jason

1. **File this as PROPOSED, and review it before any build** by an agent that didn't write it, read-only, as CR-050,
   CR-081, CR-093 and CR-099 had. **Recommended: yes.**
2. **The build order and the split.** **Recommended:**
   - phase 2 first, built under this CR as increments 2.0 to 2.6, its own drop and gate;
   - phase 3 a fork CR of its own when ordered, citing this design, after phase 2's gate.

   2.0 (the extraction) could go out alone first, gated at 0 movers, since it carries the risk to the body.
3. **Segments on both sides: in phase 2, or after.** **Recommended: in phase 2, built in from the start** (§4.7). That
   costs 1 to 2 days now, against 3 to 4 added later. J shows Word does it. No bench point depends on it.
4. **Item 114** ("neither for now", 2026-12-11). Phase 3 reopens it. **Recommended: not yet.**
   - First, docx4j trials two documents on released capabilities: 3cccdeb956 on `static-content-wrap` after its VML
     and picture steps, and 689964b1d8 with positioned containers and `growRowToContain`.
   - If those move, phase 3's firm value is 5936's page and fz316's shape, against 8 to 13.5 days. Decide then.
5. **The release line.** Jason's plan releases `2.12-docx4j.5` after this review. **Recommended:** release `.5` as
   planned, without this CR, and build phase 2 on `2.12-docx4j.6`.
6. **The names.** **Recommended:**
   - capabilities `region-lines-wrap` (phase 2, segments included) and `cell-wrap` (phase 3);
   - the opt-in marker: `docx4j:anchored-band="word"` reused in static content and cells (§4.2), not a new attribute.
     It is free there today (read at one call site of four).
7. **The running height.** **Recommended:** frames through the tree with the junctions resolved and a check mode
   (§4.5), the review's condition. The alternative is a measured first pass (§4.16).
8. **The cell's growth marker,** `docx4j:cell-extent` (`band`, `box`, `none`), which keeps the mode's rules and exact
   rows docx4j's (§4.10). **Recommended: yes.**
9. **Word mode only** (CR-096 decision 6), with a cell's marked container kept off the page's registry in both modes.
   **Recommended: yes.**
10. **The empty line's 18pt floor** (D) in the local contexts only. The body keeps its rule until phase 4 takes rule
    8 there. **Recommended: yes.**
11. **The probes:** order P1 before phase 2's build, and P3 to P8 before phase 3's. **Recommended: P1 now.**

## 10. Sources read for this draft

- **Fork:** CR-096 (all), CR-087, CR-099 (as the form), CR-024 §12.4 and §13, CR-093 §4, and CR-048, CR-050 and CR-018
  where cited. The code at 14b4c6b50:
  - `StaticContentLayoutManager`, `LocalBreaker`, `BlockContainerLayoutManager`, `BlockLayoutManager`,
    `BlockStackingLayoutManager` and `AbstractLayoutManager`;
  - `PageBreaker`, `PageBreakingAlgorithm`, `Obstacle`, `ObstacleRegistry`, `PageSequenceLayoutManager`,
    `RegionShapes`, `ElementListUtils` and `FlowLayoutManager`;
  - `inline/WordLineLayoutManager` and `inline/LineLayoutManager`;
  - `table/TableCellLayoutManager`, `table/RowGroupLayoutManager` and `table/TableStepper`;
  - `list/ListItemLayoutManager` and `list/WordListItemLayoutManager`;
  - `fo/flow/BlockContainer` and `fo/flow/table/PrimaryGridUnit`.
- **Enterprise CR-001 §6.6:** items 114, 119, 123 and 124. Item 114's sizing note,
  `~/fop-session-tools/2026-12-11-cell-wrap/README.txt`.
- **docx4j:**
  - `docx4j-layout-fidelity/tools/word_float_probes.py`'s docstring at 47a4695f8 (floats0, floats1, celltable1);
  - `WordLayoutFixups`' `growRowToContain` (4001-4012), `exactRow` (8090-8092), and the `anchored-band` call site at
    3459.
- **The bench,** read with `mutool` and a scratch reader: 715d3d2b67, 28edf41599, 3cccdeb956 and 689964b1d8 (docx and
  Word's PDF, `~/ndb_upstream_2612/corpus/word/clean/`); real3 5936's docx.
- **The coordinator's relay of docx4j-76's round celltable1** and its fs118 interim, 2026-12-16.
- Nothing was built, rendered through the fork, or run.
