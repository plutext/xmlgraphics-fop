# CR-103: a wrapped shape narrows the lines of a header, a footer or a table cell (CR-096 phases 2 and 3)

- **Status:** Phase 2 MERGED to `2.12-docx4j.5` at f6f72e5cd on 2026-12-16 (a merge commit), on Jason's word here
  ("merge CR-103 phase 2"), after docx4j-76's gate on drop r166 (§12.1). Unreleased. Ordered the same day ("decision
  5: .5 will include this, and possibly phase 3 as well. other decisions as recommended"; §9.1), after the design
  ("do step 3; have phase 3 join the review"), reviewed independently before any build (§11). Built on branch
  `CR-103-local-wrap`, cut from `.5` at e2f9841dc (§12). Phase 3 is not built: a fork CR of its own if ordered.
- **Serves:** Enterprise CR-001 §6.6:
  - item 114 (a cell's text round an object anchored in it; "neither for now", 2026-12-11; §9, decision 4);
  - item 119's remainder (`fop/CR-087` narrows the holder's own block only, sets no line below a band and lays `both`
    as `largest`);
  - item 123, through the region-shape record it shares with `fop/CR-093` (§4.15).

  Also CR-096 phases 2 and 3 ("the local way", CR-096 §4.1 and §4.3), and the bench points of §2.4.
- **Capability:** `region-lines-wrap` (phase 2, the 55th); `cell-wrap` proposed for phase 3. docx4j writes the opt-in
  marker of §4.2 only under them.
- **Upstream:** none. Apache FOP has no obstacles (`fop/CR-024`), and its static content and cells know no wrap.
- **Registry:** `fop/CR-103`, done (phase 2).

**Revised 2026-12-16 after the independent review** (§11; a Fable agent that didn't write the design, read-only).
Each finding was checked against the code before it was taken. What changed:
- **The registration walk stops at a table cell** (§4.2, §4.3). In phase 2, a marked container in a header's cell
  takes CR-087's path, as it does today.
- **Every `fox:wrap` container in a cell** is kept off the page's registry and the page-sequence's flag, marked or
  not (§4.2). The marker's risk is restated as a risk on a renderer without `cell-wrap` (§6).
- **The cap's page height** comes from the page-sequence's current page, never from a cell's stack limit, which
  Apache's cell sets to 0 for its children (§4.10, §4.11).
- **Page-anchored (`fixed`) shapes in a region** are out of the first build, said so, with a probe and a decision
  (§1.2, §4.14, §8, §9).
- **Pass 1** is a collection on recreated managers inside the owner's own collection, never CR-018's layout. The
  drawn shift moves the container's absolute offset; it never makes a fixed viewport (§4.8, §4.15).
- **Smaller changes:**
  - the two-pass trigger reads the band's top and skips a holder that opens its context (§4.8);
  - the drop is carried into the breaker's own heights (§4.6);
  - the growth box has a position and lies inside the keep (§4.10);
  - the keep's mechanism through the stepper is stated, and it is per cell (§4.11);
  - corrections in §2.1, §2.4 and §4.5.
- **Sizes, probes and decisions** revised (§5, §8, §9), with three decisions added: fixed shapes, docx4j's fs118
  rule under `cell-wrap`, and the cap's page height.

Code is cited at 14b4c6b50 on `2.12-docx4j.5`. Paths are under `fop-core/src/main/java/org/apache/fop/`. Bench and
corpus documents are cited by id and measurement only. Nothing was built, rendered through the fork or run for this
draft. Word's PDFs and the docx files were read with `mutool` and a scratch XML reader. Where a claim rests on reading
code and not on a run, it says so.

## 1. Scope

### 1.1 In

- **Phase 2, a region.** In a header or footer (`fo:static-content`), the band of an absolutely positioned container
  marked for the local way (§4.2) narrows the lines of every paragraph it meets, not only its holder's block. A line
  with no room beside the band is set below it. Lines run on both sides of a mid-column band, in segments (J, §2.1).
  The band is placed once, from where its holder lies without it (I). The region's extent is its lines as laid, so
  the body follows through `fop/CR-018`. Word mode only.
- **Phase 3, a table cell.** The same lines in a cell's context, plus three things a cell needs:
  - a block-level rule: a nested table or a fixed-width container beside a band fits in the room or goes below;
  - the cell's growth to contain its bands;
  - no break inside a band's span of the cell, so that Word's whole-row move at a page's foot follows.

  The cell driver takes docx4j's placement as its input: a nested floating table's top and its order in the cell are
  docx4j's (round celltable1, §1.3). The fork adds the lines beside it and the cell's growth.
- **One geometry, two drivers** (CR-096's review's condition, its §4.3): the free segments between a top and a foot are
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
- **A page-anchored (`fixed`) shape in a header or footer** (review finding 4; decision 12). docx4j writes a picture
  positioned against the page as a fixed container. CR-087 refuses one (`registerLinesObstacle`, 807), and this design
  takes only absolute containers into a context, so a fixed shape's lines stay as today, running under it.
  - The phase 2 probes read as paragraph-relative, though their readings don't state the anchor (fz49 to fz53, fz112,
    fz139, fz140). The two bench documents are column- and paragraph-relative (§2.4). So the rules here are measured
    for absolute containers only.
  - Bringing them in needs the page-to-region translation per layout. CR-048's walk takes region-before's top as its
    anchored edge, and region-after's as its foot less its extent (`PageSequenceLayoutManager.addBands` 200-201).
    - A header's translation is therefore the same on the measuring page and the real one: read, not run.
    - A footer's depends on its extent, which depends on the lines the shape narrows: a circle.

    §8's P9 asks Word first.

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
| R5 | a word wider than the room goes below the band's foot. fz112's later lines are below the band whatever the rule, so it measures the drop alone (review finding 16) | fz112 (line 2 at 86.6); 715d3d2b67 (§2.4) | both; Mac |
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
  Paragraphs 1 to 6 are beside it:
  - paragraphs 1 and 3 to 6 are centred, with indents of −9 and −31.5pt, a range of 63 to 571.5pt; they centre in the
    room from 120.1 to 571.5 (the room's centre 345.8; measured 347.6 to 352.8, trailing spaces included);
  - paragraph 2 is not centred: its left indent of 243pt puts it in the room (x 315.0), clear of the band. It tests a
    paragraph whose own range the band doesn't reach (review finding 7).

  Paragraph 7 is one unbroken run 437.5pt wide, wider than the room, and goes below the band's foot (its glyphs from
  y 164.6).
  - **Needs:** R1, R3, R5, R10. One side; no segments.
- **28edf41599** (42.6 points). The header is at 57.6pt. Paragraph 1 holds a square, both-sides picture, 101.25 by
  101.33pt, at column −4.42 and paragraph **−35.85**, with side distances of 9. Word draws it at x 67.6, y 21.75 to
  123.05. Paragraphs 1, 2 and 3 are beside it, centred in the room right of 177.8; paragraph 3 takes two lines there.
  Paragraph 4 is at the full width of its own range: its left indent of 99pt makes that 171 to 540, and it centres
  there at 357 (its line from 130.25). Its distances above and below are 0, so the band's foot is 123.05 and that line
  is below it (R2).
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
  `tblpYSpec="center"`. `settings.xml` states no compatibility mode (corrected by docx4j-76's celltable2: the original
  and the re-save are mode 15). No text is set beside any of them.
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
| the running height is the lengths of the elements the children returned | **not as stated.** `ElementListUtils.calcContentLength` (143-163) counts boxes and glue only. Spaces stay `SpaceElement`s until `SpaceResolver` runs at the end (`TableCellLayoutManager` 236, `LocalBreaker` 113). A sum taken mid-collection misses them. CR-096's review's tree-wide condition stands, and the junctions must be resolved (§4.5) |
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
- docx4j writes it in the body's flow only, outside cells and list items. All four call sites are read
  (`WordLayoutFixups` 3474, 3631, 6831 and 6871, under the conditions at 3459, 3627-3628, 6676-6680 and 6747-6752), by
  the review (§11, finding 8) and again here at docx4j 9c04fd8cd. So it is free in static content and in cells.
- Without it, nothing changes in static content: an unmarked container keeps CR-087's path, frames included, a
  header's cells too. In a cell in the body's flow, an unmarked `fox:wrap` container now narrows nothing, where today
  it is armed on the page in the wrong place (§3.2; below).
- **The marker is written only under the capability, and so is the whole cell form** (`fox:wrap`, the marker and
  `docx4j:cell-extent`): a renderer without `cell-wrap` would arm a cell's `fox:wrap` container on the page (§6).

**Registration.** `registerObstacle` looks up the manager tree for the nearest context. The walk stops:
- at a `TableCellLayoutManager` (review finding 1). In phase 3 the cell is the context. In phase 2 a cell has none, so
  a marked container whose walk stops at a cell takes CR-087's path (`registerLinesObstacle` 806-832) where it is in
  static content, as an unmarked one does. That keeps 3cccdeb956's and fz52's shape where released
  `static-content-wrap` puts it (§3.1). Without the stop, the region's context would place the band from a holder its
  frames never see: the table reaches the region as step boxes (`TableStepper` 226), and the cell's children are
  collected by the cell's own loop (`TableCellLayoutManager` 189-222).
- at a `BlockContainerLayoutManager` that is not the holder: a text box's container, its own reference area. With no
  context below it, the container takes today's path: CR-087's in static content, the page's registry in the body
  (789-792).
- at the flow.

What the registration does:
- A marked container that finds a context goes to it, never to the page's registry.
- **Every `fox:wrap` container in a cell, marked or not**, stays off the page's registry and off the page-sequence's
  flag. In `registerObstacle` a container in a cell (`BlockContainer.isInTableCell`, `fo/flow/BlockContainer.java`
  161-171) never reaches 789-792. At bind, the walk that flags the page-sequence (131-139) stops at `TableCell` as it
  stops at `StaticContent`. That closes §3.2's fault in both modes and for both kinds of container (review finding 3).
  In the body's flow an unmarked one, and any one in FOP's own mode, then narrows nothing (§4.13). In static content,
  where `registerObstacle` never reached the page's registry (772-782), CR-087's path is unchanged.
- **The rectangle** is CR-087's: its top from its holder's top, and its left from the holder's reference area plus the
  holder's start-indent (`registerLinesObstacle` 814-828). Its width is the content's where none is stated
  (`contentExtent` 841-870). The context turns it into context coordinates with the holder's top (§4.5).
- **A fixed container** finds no context. It stays as today: refused by CR-087 (807), so its lines run under it in a
  region (§1.2; decision 12).

### 4.3 The region driver

The owner is the static content's manager. Its collection is `StaticContentBreaker` (inner class,
`StaticContentLayoutManager` 170-186), which overrides `LocalBreaker.getNextKnuthElements` to run the context's
passes (§4.8). `LocalBreaker` itself is left as Apache's.

- **The lines:** §4.6, for every line manager whose nearest context is the region's.
- **The extent** follows: CR-018 measures the laid block (`measureRegion` 173). R10 needs no code.
- **Twice a page:** the measuring layout and the page's each make their own manager and context (§3.1). Both reach
  the same bands, unless a line breaks differently by page, as a page number's width can (§6).
- **A header's table** is a block-level box for the region. Its cells are contexts of their own (phase 3; fz52).
  Before phase 3, a band anchored outside the table doesn't reach into its cells, and a container anchored in a cell
  stops at the cell and keeps CR-087's path (§4.2). The block-level rule (§4.9) comes with phase 3 for both contexts.
  Whether Word narrows a header table's cells for a shape anchored outside the table, or sets the table beside or below
  it, is unmeasured (§8, P11).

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
  - `BlockStackingLayoutManager`'s child loop (287-361), which serves blocks and lists. The loop is Apache's,
    unchanged against Apache 2.12 (69e912b39). The fork's CR-020 change in that class is in `addFirstVisibleMarks`
    (409-420), so this hook is the first fork change to the loop itself (review finding 13);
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
  - With two or more, each segment's line aligns in its own width, as phase B's areas do (CR-024 §13.2). Whether
    Word centres a centred paragraph's text in each segment is unmeasured: R3 is one-sided, and fz140's text starts at
    each segment's start (§8, P10).
- **A visual line's foot** is its top plus its merged height: the lowest baseline of its segments plus their deepest
  descent, as `mergeSegmentLines` makes it. Then comes the leading below. `lineFootOf` (393-406) steps by visual line,
  not by line.
- **No room** is when the answer is "none", or when the visual line's first word fits no segment and phase B's
  `skipSegment` (527-544) finds no segment for it.
  - The visual line's top moves to the answer's next event: the band's foot, its distance included, or the next
    height where the bands change. The scan restarts there.
  - The move is the first line's `spaceBefore`, so it is in the line's box (`LineLayoutManager` 1677) and in its area
    (2454). Word mode's "atLeast" rule already carries a shortfall there.
  - **The breaker's own heights carry it too** (review finding 11). `lineFootOf` sums `wordLine`'s box and leading
    (393-406), and the crossing test reads `top + wordLineBox` (421). The drop is kept in the visual line's state and
    added to its foot, or the next visual line would start a band short.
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

A line before the holder is broken before the holder is met, so a band that reaches above its holder needs a second
pass.

**The trigger** is read from the FO before collection (review finding 6). Two passes run where some marked container
in the context has a **band top** above its holder, its `top` less its distance before (`Obstacle.getBandTop` 126-128),
and its holder doesn't open the context. A holder opens the context where its paragraph is the context's first
block-level descendant and the holder is that paragraph's first child.
- **Without such a container,** no band can reach a line before its holder, since docx4j's holder is its paragraph's
  first child and the paragraph's space-before lies above it. One pass: each band is placed when its holder is met,
  from the running height there. Earlier bands then apply and its own doesn't, which is Word's in-turn rule (CR-050)
  and I's.
  - A container at +5pt with a 12pt distance before has a band top at −7pt, which a test on `top` alone would miss.
    715d3d2b67's picture, at +20.63 with 12 before, has its band top at +8.63.
  - 28edf41599's holder opens its header, so its −35.85pt band meets no earlier line. One pass serves it, as CR-096
    §4.3 had it.
- **With one** (fz51, fz23, 5936's −257.45pt), two passes:
  - **Pass 1 is a collection only, inside the owner's own collection** (review finding 5): `recreateChildrenLMs`
    (`AbstractLayoutManager` 511-530) on the owner, then its children's elements, and no areas. This is how a cell
    already relays itself at area time (`TableCellLayoutManager` 563). For a region it runs within
    `StaticContentBreaker`'s collection.
    - It is never CR-018's fresh manager with `doLayout`: that adds areas (`LocalBreaker.doPhase3` 139-152), which
      would register ids and markers and record each shape in `RegionShapes` twice (`recordRegionShape` 962-979, from
      the container's `addAreas`).
    - Events are muted in pass 1, as CR-018's measuring is (`PageSequenceLayoutManager` 135).
    - Pass 1 records each band where it placed it, keyed by the container's FO node, which stays the same across the
      recreated managers.
  - **Pass 2** is the real collection, on managers recreated again, with every band settled from the start. A holder
    met in pass 2 doesn't place its band again, so the band doesn't follow a holder its own wrap moved down (I; fz139:
    39.35 against a holder at 94.0).
  - With one such band, pass 1's place is Word's. With several, each is placed from its holder's pass-1 top, where
    earlier bands narrowed only the lines after their own holders. Word's order there is unmeasured (§8, P3); it is a
    limit.
  - Since the trigger is read before collection, pass 1 can be muted without losing an event that pass 2 would not
    repeat.
- **The drawing:** a container whose holder moved between the settled place and pass 2 is drawn at the settled place.
  Its `addAreas` asks the context for the shift (the holder's settled top less its laid top) and **subtracts it from
  its absolute offset**, the viewport's `top` from its holder. It does **not** take `settledDrawing`'s form (878-888,
  used at 1260-1267), which makes the viewport fixed in page coordinates. In a region that form would break two
  readers:
  - CR-048's `addBands` reads a fixed shape's place as page coordinates and an absolute one's as the region's
    (`PageSequenceLayoutManager` 207-208);
  - region-after's block is placed up from the page's foot by its measured extent (201).

  With the shift in the absolute offset, the measuring page's walk and the real page's placement both read where Word
  draws it (§4.15).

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
where that is positive (review finding 12).
- **The box carries the cell's position and is auxiliary,** as the box an empty cell gets (`TableCellLayoutManager`
  233). `AreaAdditionUtil` skips only a null position (59), and the stepper reads widths alone.
- **It lies inside the band keep** (§4.11): the keep's span runs to the growth's end, so the stepper can't end the
  row's part between the last line and the box.
- **Rows and row spans:** `computeRowHeights` (141-216) and the stepper take it as content. A spanned cell's growth
  goes to the span's last row, by FOP's own rule (184-186). Word's rule there is unmeasured (§8, P6).
- **`display-align`:** the cell aligns its content, the box included. That is C12's reading for a cell of pictures;
  with text, it is unmeasured (§8, P7). docx4j's `alignCellsOnAnchoredExtent` and `growRowToContain` go under the
  capability.
- **Added after resolution,** so that it doesn't keep a trailing conditional space-after.
- **A row taller than a page:** where the growth would make the cell taller than the page's body, it is capped there
  with an event, as `floatFitsAnEmptyPage` escapes for a float.
  - **The height's source** (review finding 2; decision 14): the page-sequence's current page, its body region's height
    (`getCurrentPV().getBodyRegion().getBPD()`), as `PageBreaker.bodyFoot` reads it (1972-1974). It is never the
    cell's own stack limit.
  - **Why not the stack limit:** the first draft read the page breaker's (`AbstractBreaker` 405), which the row group
    passes on (`RowGroupLayoutManager` 117). But Apache's cell hands each child `x − x`, a limit of 0
    (`TableCellLayoutManager` 177, 192). A nested table then reads `availableBPD` 0 (`TableLayoutManager` 275), and its
    row group gives its cells 0. Only an outer table's cells see the page's limit.
  - 5936's photo, the one firm phase-3 point, is in a nested table's cell (§2.4). Capped at 0, it would neither grow
    nor keep.
  - The current page is the one being filled when the cell is collected. A row that lands on a later page of another
    master gets that page's cap, which is close enough for an escape.
- **In a region,** a header's cell is capped by the region's height only where that height is fixed. A measured region
  (`fop/CR-018`) has no cap. No page break falls inside a region, so its cells need no keep.

### 4.11 A row at the page's foot: the band keep

Word moves a row whole where a shape in it crosses the page's foot (C5, mode 15). It splits a row below a shape that
fits (C6). In the cell's resolved list, every legal break between the band's span start and its foot is made
infinite: a penalty set to infinite, and an infinite penalty put before a glue that follows a box. The span starts at
the earlier of the holder's top and the band's top. It ends at the later of the band's foot and the growth's end
(§4.10).

**How the stepper takes it** (review finding 10):
- A row's first step is the largest of its cells' first legal breaks (`TableStepper.computeRowFirstStep` 386-391,
  `ActiveCell.getFirstStep` 378-381). fz30 and fz32 have their holders at the row's top, so the kept cell's first
  legal break is past the band's foot, the row's first step is too, and the stepper moves the row whole.
- After the first step, a step's penalty is the largest over the active cells (`TableStepper` 273-278, 299). A cell
  not included in a step gives the penalty of the break its part ended at (`ActiveCell.getPenaltyValue` 602-608).
- **So the keep is per cell, not per row.** With the holder mid-cell after splittable lines, another cell's legal
  break can split the row above the kept span. The kept cell's part then ends at its last legal break above the holder,
  and the holder, the band and the lines beside it go to the next page together. That may be Word's rule too: P4
  (§8) asks. The build tests a two-cell row, one cell kept and one of splittable lines.

What follows:
- fz74's band ends above the foot, so its row splits below it.
- The keep is capped with the growth (§4.10): a span taller than the page's body keeps its breaks.
- **Not measured:** a holder mid-cell after splittable lines (§8, P4).
- **Mode 14's fz117** (the row split, the shape moved up) is out of the first build (§1.2). docx4j may mark mode 14's
  containers as mode 15's until a probe settles docx4j-76's guess (§8, P5).

### 4.12 The cell's context, and managers made again

CR-096 §4.3 and its review asked how a cell's context survives its managers being made again. **It doesn't need to.**
Each reading of a row group makes its own cell managers (§3.2). In this design each such manager makes its own context
and runs both passes within its own `getNextKnuthElements` (§4.4, §4.8).
- The areas are added from the positions of the last reading, whose managers are that reading's. A container finds
  its settled shift through its own tree.
- Nothing is kept on `PrimaryGridUnit`, so CR-065's trial state is untouched. A balancing trial, or a reading at
  another width, makes its own context.
- CR-096's review asked for the bands "keyed by width". That isn't needed when nothing outlives a reading.
- The page registry's duplicate entries (CR-096 §6.7) don't arise, since a cell's container no longer goes there.

**Excluded in the first build:** a cell whose areas are laid again for a `retrieve-table-marker`
(`TableCellLayoutManager` 556-578, a `TableCellBreaker` made at area time). Such a cell takes no context.

### 4.13 Word mode only

The local way needs a line's top as the line is built, which Word mode's greedy breaker gives and Knuth's doesn't
(CR-087 made the same cut; CR-096 decision 6). In FOP's own mode:
- no context is made, and the hooks are no-ops;
- every `fox:wrap` container in a cell, marked or not, still stays off the page's registry and the page-sequence's
  flag (§4.2), so it narrows nothing;
- a marked container in static content takes CR-087's path, which is Word mode's anyway. `linesBands` needs
  `wordLineBox > 0` (4715).

### 4.14 What docx4j writes, and what stays docx4j's

- **Under `region-lines-wrap`:** a wrapped drawing in a header or footer, written as CR-087's frames are: an absolute
  container with `fox:wrap`, `fox:wrap-sides` and `fox:wrap-distances`, in a zero-height holder that is its anchor
  paragraph's first child. To that it adds `docx4j:anchored-band="word"`.
  - This covers square, tight and through as the box (`square`), and top-and-bottom.
  - Its two prerequisite steps are §2.4's: marking pictures, and VML's `w10:wrap`.
  - **Not a page-anchored shape:** docx4j keeps writing a header or footer picture positioned against the page as it
    does today, a fixed container with its lines under it (§1.2; decision 12).
- **Under `cell-wrap` alone:** the same in a cell, with `docx4j:cell-extent` (§4.10). The whole cell form, `fox:wrap`
  included, is written only under this capability (§4.2, §6).
  - A nested floating table goes in such a container at docx4j's place: the cell's top plus `tblpY` where it heads
    the cell, or where it is page- or margin-anchored (celltable1, C7). For a text anchor after other paragraphs, the
    top is its anchor's (fz92).
  - **docx4j's fs118 rule under `cell-wrap`** (decision 13). fs118 is docx4j's interim reorder
    (`inCellFloatingTables`): where the room beside is under 18pt, it writes first the paragraphs that fit above the
    table. The obstacle form gives the same layout there: the lines above the band stay above, and those that meet it
    go below, line by line, as fz96 and fz97 show Word does. Recommended:
    - under `cell-wrap` docx4j writes the obstacle form for every in-cell floating table and drops fs118's reorder,
      so that one mechanism serves both widths (CR-096 §6.5's weak point is two mechanisms for one float);
    - fs118 stays for renderers without `cell-wrap`;
    - the candidate gate holds 1d80defeab at fs118's reading (locally parity 0.9922, median dy −1.9) as a check that
      the obstacle form matches it.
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
do. The shift goes into the container's absolute offset, not into a fixed viewport, so `addBands` reads it in the
region's coordinates as it reads any absolute shape (207-208). So CR-048 and CR-093 read the place Word draws, the
shift included. Pass 1 adds no areas (§4.8), so no shape is recorded twice. The record needs no change in phase 2.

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
| 2.1 | `WrapContext`; the FO's note at bind; registration to the nearest context, the walk stopping at a cell and at a text box's container; every `fox:wrap` container in a cell off the page's registry and flag; the marker read | a cell's container, marked or not, registers nothing on the page; a marked container in a header's cell keeps `StaticContentWrapTestCase`'s lines; StaticContentWrapTestCase unchanged | 1.5 to 2 |
| 2.2 | the running height: frames, junctions resolved, the check mode | the check mode on the tests and on fs9 | 2 to 3 |
| 2.3 | the line driver on visual lines: segments, drops carried into the foot, the 18pt floor, the tab origin, placement with local values | floats0 group 6, fz112, fz140 as plain XSL | 3 to 4.5 (one side only: 2 to 2.5) |
| 2.4 | a band above its holder: the trigger on the band's top, pass 1 a muted collection on recreated managers, FO-keyed settled bands, the shift in the absolute offset | fz51, fz139; a +5pt container with 12pt before | 2 to 3 |
| 2.5 | capability, README rows, release note, tests in both modes | §7 | 1.5 to 2 |
| 2.6 | CI, drops, fs9, the gate (control, then candidate), corrections | §7 | 2 to 4 |

**Phase 2: 13 to 20 days with segments built in, or 12 to 18 one-sided.** The review (§11, finding 14) raised 2.1 by
0.5 and 2.4 to 2 to 3, which are taken. Its own total, 12.5 to 19.5, is half a day under the sum of its figures.
- CR-096 §5 had 6 to 9. Like for like (2.1 to 2.5 one-sided: the context, the tree-wide top, one-sided lines, the drop
  and the two passes, with tests), this is 9 to 12.5.
- What CR-096's figure didn't itemise (inferred from its §4.3 and §5) is the geometry's extraction (2.0), segments
  (+1 to 2) and the gate rounds (2.6).
- Page-anchored shapes in a header (decision 12's option (b)) would add 1 to 1.5 days and a probe. They are not in
  these totals.

**Phase 3** (`cell-wrap`), on phase 2's code:

| # | what | measured on | days |
|---|---|---|---|
| 3.1 | the cell's context: passes inside its collection, its loop's hook, the drawn shift | fz17 to fz25, fz138 as plain XSL | 1 to 1.5 |
| 3.2 | the block-level rule: fits beside (area moved) or below (gap box) | fz102 to fz105; fz316 | 1.5 to 2.5 |
| 3.3 | the growth: `docx4j:cell-extent`, the trailing box with its position, spans, alignment, the cap from the page-sequence's body height | fz19, fz26; anchor-in-cell-row-height; a band in a nested table's cell growing its row and keeping it | 1.5 to 2.5 |
| 3.4 | the band keep, per cell | fz30, fz32 against fz73, fz74; a two-cell row, one cell kept and one of splittable lines | 0.5 to 1 |
| 3.5 | nesting (a cell in a header; a nested table's cells); the `retrieve-table-marker` exclusion | fz52, fz53 | 0.5 |
| 3.6 | tests in both modes | §7 | 1.5 to 2 |
| 3.7 | CI, drops, fs9, the gate | §7 | 2 to 4 |

**Phase 3: 8.5 to 14 days** (the review's figure; 3.3 raised by 0.5 for the nested cell's cap), against CR-096 §5's
8 to 12. It needs nothing for segments: §4.6 serves a cell as it serves a region.

**Points**, by CR-096 §5's ledgers and §2.4's reading:
- **Phase 2:** 715d3d2b67 (44.8) and 28edf41599 (42.6), about 87. Both are the fork's (§2.4), and both wait on
  docx4j's marking of header pictures.
- **Phase 3:** 5936's page (item 114). 689964b1d8's share of 62 and 3cccdeb956's 8 may be docx4j's on released
  capabilities (§2.4, inferred). 1d80defeab's 42.8 is docx4j's (celltable1). fz316's shape has no bench document.
  Firm today: one corpus page. It sits in a nested table's cell, so it depends on the nested case being right (§4.10).

## 6. Risks

- **The running height** (§4.5; CR-096 §6.3):
  - a junction resolved unlike `SpaceResolver` places a band a space out;
  - a frame missed (a manager type that collects children outside the four hooks) places a band a block out.

  The check mode is the defence. The corpus shows only what it reaches: no corpus FO carries the marker until docx4j
  writes it.
- **Apache's classes** (CR-096 §6.4): `BlockStackingLayoutManager`, `TableCellLayoutManager`,
  `ListItemLayoutManager` and `StaticContentLayoutManager` get a hook each, and `fo/flow/BlockContainer` a note.
  `BlockStackingLayoutManager`'s child loop is Apache's unchanged until now (§4.5). Every merge from Apache's main meets
  them. The rules live in new classes and in `WordLineLayoutManager`, which is the fork's own.
- **Two passes** (§4.8): pass 1 is a collection on recreated managers, muted, and adds no areas. What collection does
  besides making elements must be checked in the build:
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
  cap leaves a row unbreakable and taller than the page. The cap reads the page-sequence's body height, never a cell's
  stack limit, which is 0 inside a cell (§4.10). A wrong source would cap every nested cell at 0.
- **`fox:wrap` in a cell on a renderer without `cell-wrap`** (review finding 3). Released renderers send a cell's
  `fox:wrap` container to the page's registry, armed at the table's first step box, wrong on both axes, the
  page-sequence flagged (§3.2). The marker doesn't help: `markWordBand` skips a cell (920), and the container is
  registered all the same (789-792).
  - What prevents it is docx4j's gate: the whole cell form is written under `cell-wrap` alone (§4.14).
  - In static content the marker is harmless on a released renderer: `registerObstacle` returns before `markWordBand`
    (772-782), and the container takes CR-087's path.
  - Read, not run.
- **Page-anchored shapes left out** (§1.2): a header picture anchored to the page keeps its lines under it. If P9
  shows Word wraps them, phase 2 leaves that bench shape where it is today.
- **Right to left:** `Obstacle` is left-based (CR-096 §6.7).

## 7. Tests and measures

**The fork's tests** (`LocalWrapTestCase`, Word mode; plain XSL with `fox:wrap` and the marker, Courier as
`StaticContentWrapTestCase` uses it):
- **A region:**
  - fz49's shape: lines centred in the room, the fourth full width;
  - 715d3d2b67's paragraph 2: a left-aligned paragraph whose own indent puts it clear of the band, unchanged;
  - fz50: no room, so the lines go below;
  - fz112: a wide word below;
  - a dropped line followed by a line that meets a second band (the drop in the breaker's foot, §4.6);
  - fz51: a band above its holder, lines 1 and 2 beside it;
  - fz139: I, the band staying when its holder moves;
  - a container at +5pt with 12pt before: two passes (the trigger on the band's top, §4.8);
  - 28edf41599's shape: a holder opening the region, one pass;
  - fz140: J, two segments;
  - an empty paragraph with 12 and 20pt of room;
  - a tab after a start-side band (pins §4.6's origin until P1 is read);
  - the region's extent grown by the wrapped lines;
  - the measuring layout records each shape once in `RegionShapes`, at its settled place, as an absolute shape;
  - a fixed container in a header unchanged (§1.2).
- **A cell:**
  - fz17's five lines from the band's room;
  - fz22 and fz23 (±20pt);
  - fz19 and fz26: growth to the foot, for `band`, `box` and `none`;
  - a band in a nested table's cell: the row grows and keeps (the cap from the page-sequence, §4.10);
  - fz102 and fz103: a table beside, and one below;
  - fz316: a nested table with lines beside it;
  - fz30 and fz32 against fz73 and fz74: the row moved whole, or split below the band;
  - a two-cell row, one cell kept and one of splittable lines (§4.11);
  - a cell in a header (fz52), in phase 3 as the cell's context;
  - a nested table's cell as its own context.
- **The guards:**
  - FOP's own mode unchanged;
  - an unmarked container in static content keeps CR-087's lines (`StaticContentWrapTestCase` unchanged);
  - in phase 2, a marked container in a header's cell keeps CR-087's lines (the walk stops at the cell, §4.2);
  - a cell's `fox:wrap` container, marked or not, registers nothing on the page and doesn't flag the page-sequence;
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
  - Phase 3: 5936 toward Word's 11 pages; 1d80defeab held at fs118's reading where docx4j drops fs118 under the
    capability (decision 13).
  - The probes above at Word's lines.
  - Each mover read, as CR-075's content-loss check reads a candidate.

## 8. Probes still wanted

| | question | for |
|---|---|---|
| P1 | A header line with a centre and a right tab stop, beside a start-side square picture: does Word measure the stops from the margin and skip those under the picture, as fb50-leading does in the body? | phase 2, before the build: §4.6's tab origin |
| P2 | A shaded and a bordered header paragraph beside a mid-column picture: is the fill drawn per segment, as in the body (CR-024 §13.5), or across? | phase 2's limit (§4.6); changes no decision, so it can wait (review finding 15) |
| P3 | Two pictures above their holders in one header or cell, the second's holder after the first's: is the second placed from where its paragraph lies with the first's wrap? | §4.8's limit |
| P4 | A cell whose holder comes after ten lines, its band crossing the page's foot, in a one-cell row and beside a cell of splittable lines: does Word split the row above the holder, or move it whole? | §4.11 |
| P5 | fz117 with the shape taller than the room between the row's top and the foot (docx4j-76's, CR-096 §12) | mode 14's form (§1.2) |
| P6 | A cell spanning two rows, holding a wrapped picture whose foot passes the first row: which row grows? | §4.10 |
| P7 | A cell aligned centre, and one aligned bottom, holding text and a wrapped picture | C12's other half (§4.10) |
| P8 | A nested table of auto and of 100% width after a picture in a cell: narrowed beside it, or below? With an empty paragraph beside the picture, leaving 12 and 20pt of room | §4.9's unfixed width; the 18pt floor in a cell (decision 10) |
| P9 | A header picture anchored to the page (`relativeFrom="page"` both ways) over the header's paragraphs, room beside it; and the same in a footer: does the header's text wrap round it? | phase 2, before the build: decision 12 (review finding 4) |
| P10 | A header of centred paragraphs round a mid-column picture with room on both sides: does each segment centre its own text, or do the segments hold one centred line? | phase 2, before the build: §4.6's alignment in segments (review finding 15) |
| P11 | A header shape anchored outside a header table, its band crossing the table's cells: does Word narrow the cells' lines, or set the table beside or below the band? | phase 3, before the build: §4.3's "block-level box" reading for a region's table (review finding 15) |

P1, P9 and P10 are the ones to read before phase 2's build. P3 to P8 and P11 can be read before phase 3's. P2 can
wait.

## 9. Decisions for Jason

1. **File this as PROPOSED, and review it before any build** by an agent that didn't write it, read-only, as CR-050,
   CR-081, CR-093 and CR-099 had. **Done 2026-12-16** (§11): build with changes, taken here.
2. **The build order and the split.** **Recommended:**
   - phase 2 first, built under this CR as increments 2.0 to 2.6, its own drop and gate;
   - phase 3 a fork CR of its own when ordered, citing this design, after phase 2's gate.

   2.0 (the extraction) could go out alone first, gated at 0 movers, since it carries the risk to the body and
   nothing else. The review agrees.
3. **Segments on both sides: in phase 2, or after.** **Recommended: in phase 2, built in from the start** (§4.7). That
   costs 1 to 2 days now, against 3 to 4 added later. J shows Word does it. No bench point depends on it. The review
   finds the delta right.
4. **Item 114** ("neither for now", 2026-12-11). Phase 3 reopens it. **Recommended: not yet.**
   - First, docx4j trials two documents on released capabilities: 3cccdeb956 on `static-content-wrap` after its VML
     and picture steps, and 689964b1d8 with positioned containers and `growRowToContain`.
   - If those move, phase 3's firm value is 5936's page and fz316's shape, against 8.5 to 14 days. 5936 sits in a
     nested table, so that value depends on the nested cell's cap (§4.10). Decide then.
5. **The release line.** Jason's plan releases `2.12-docx4j.5` after this review. **Recommended:** release `.5` as
   planned, without this CR, and build phase 2 on `2.12-docx4j.6`.
6. **The names.** **Recommended:**
   - capabilities `region-lines-wrap` (phase 2, segments included) and `cell-wrap` (phase 3);
   - the opt-in marker: `docx4j:anchored-band="word"` reused in static content and cells (§4.2), not a new attribute.
     It is free there today: all four of docx4j's call sites are in the body's flow, outside cells.
   - The marker protects nothing in a cell on a released renderer. What does is docx4j writing the whole cell form,
     `fox:wrap` included, under `cell-wrap` alone (§6).
7. **The running height.** **Recommended:** frames through the tree with the junctions resolved and a check mode
   (§4.5), CR-096's review's condition. The alternative is a measured first pass (§4.16). This CR's review agrees,
   and the list-item objection to the alternative stands.
8. **The cell's growth marker,** `docx4j:cell-extent` (`band`, `box`, `none`), which keeps the mode's rules and exact
   rows docx4j's (§4.10). **Recommended: yes.**
9. **Word mode only** (CR-096 decision 6), with every `fox:wrap` container in a cell, marked or not, kept off the
   page's registry and the page-sequence's flag in both modes (§4.2). **Recommended: yes.**
10. **The empty line's 18pt floor** (D) in the local contexts. **Recommended: yes**, named for what it is:
    - D was measured in the body, beside a table and a picture, on both Words (fz106 to fz109);
    - this extends that body rule into a region and a cell, where it is unmeasured (P8 carries a cell case);
    - meanwhile the body itself keeps its present rule, not the measured one, until phase 4 takes rule 8 there as a
      gate of its own on the restart path.
11. **The probes:** order P1, P9 and P10 before phase 2's build, and P3 to P8 and P11 before phase 3's; P2 can wait.
    **Recommended: P1, P9 and P10 now.**
12. **Page-anchored (`fixed`) shapes in a header or footer: in or out** (review finding 4; §1.2). **Recommended:**
    - out of phase 2's first build, stated as a limit: docx4j keeps them as today, the lines under them;
    - P9 read before the build;
    - if Word wraps a header's text round them, region-before's fixed shapes come in as a follow-up increment (1 to
      1.5 days). Region-before's top doesn't depend on its extent, so the page-to-region translation is the same on
      the measuring page and the real one;
    - region-after's stay out: its place depends on its extent, which the wrapped lines would change.
13. **docx4j's fs118 rule under `cell-wrap`** (§4.14). **Recommended:** under the capability docx4j writes the
    obstacle form for every in-cell floating table and drops fs118's reorder. fs118 stays for renderers without
    `cell-wrap`. The candidate gate holds 1d80defeab at fs118's reading. The alternative, keeping fs118 where the
    room is under 18pt and the obstacle above it, is two mechanisms for one float (CR-096 §6.5).
14. **The cap's page height** (§4.10). **Recommended:** the page-sequence's current page, its body region's height,
    as `PageBreaker.bodyFoot` reads it; never a cell's stack limit, which Apache's cell sets to 0 for its children.
    In a region, the region's height where it is fixed, and no cap where it is measured.

### 9.1 Decided, 2026-12-16

Jason, here: "decision 5: .5 will include this, and possibly phase 3 as well. other decisions as recommended".
- **5, changed:** phase 2 is built on `2.12-docx4j.5`, which is released after it; phase 3 possibly in `.5` too. Jason's
  plan's step 4 (`.5`'s release) moves after this build.
- **2:** phase 2 under this CR, increments 2.0 to 2.6, its own drops and gate; phase 3 a fork CR of its own after phase
  2's gate.
- **3:** segments on both sides in phase 2, from the start.
- **4:** item 114 not reopened yet; docx4j first trials 3cccdeb956 and 689964b1d8 on released capabilities.
- **6:** capabilities `region-lines-wrap` and `cell-wrap`; the marker `docx4j:anchored-band="word"` reused.
- **7:** the running height as frames through the tree, junctions resolved, with a check mode.
- **8:** `docx4j:cell-extent` (phase 3).
- **9:** Word mode only; every `fox:wrap` container in a cell kept off the page's registry and flag, in both modes.
- **10:** the 18pt empty-line floor in the local contexts.
- **11:** probes P1, P9 and P10 now, before phase 2's build (docx4j-76's); P3 to P8 and P11 before phase 3's.
- **12:** page-anchored shapes in a header or footer out of the first build; P9 read first.
- **13:** under `cell-wrap` docx4j writes the obstacle form for every in-cell floating table (phase 3).
- **14:** the cap's page height from the page-sequence's current body region (phase 3).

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
  - `WordLayoutFixups`' `growRowToContain` (4001-4012), `exactRow` (8090-8092), and the four `anchored-band` call
    sites (3474, 3631, 6831, 6871, with their conditions at 3459, 3627-3628, 6676-6680, 6747-6752; at 9c04fd8cd).
- **The bench,** read with `mutool` and a scratch reader: 715d3d2b67, 28edf41599, 3cccdeb956 and 689964b1d8 (docx and
  Word's PDF, `~/ndb_upstream_2612/corpus/word/clean/`); real3 5936's docx.
- **The coordinator's relay of docx4j-76's round celltable1** and its fs118 interim, 2026-12-16.
- **For the revision:** the independent review (§11), and against it `TableCellLayoutManager` 170-252 and 556-565,
  `TableLayoutManager` 270-278, `TableStepper` 270-300 and 380-391, `ActiveCell` 372-384 and 595-612,
  `AbstractLayoutManager` 485-530, `AreaAdditionUtil` 55-62, `BlockContainerLayoutManager` 1255-1280, and
  `BlockStackingLayoutManager`'s diff against Apache 2.12 (69e912b39).
- Nothing was built, rendered through the fork, or run.

## 11. Independent review, 2026-12-16

A Fable 5.1 agent that didn't write this design reviewed it read-only, at aa93c473d. Its file is
`CR-103-review-fable.md` beside this one. It checked every `file:line` cite of §3 and §4 against the code ("all of them
hold"), the mechanisms the brief named, the probe readings, and Word's PDFs and header XML of 715d3d2b67 and
28edf41599. It ran nothing.

**Verdict: build with changes.** 0 blockers, 5 major, 11 minor, and a record of interactions found clean. Each finding
was checked against the code here before it was taken.

**Major:**

| # | finding | response |
|---|---|---|
| 1 | the registration walk doesn't stop at a cell, so in phase 2 a marked container in a header's cell would be placed by the region's context from a holder its frames never see | **taken.** The walk stops at a `TableCellLayoutManager`. In phase 2 such a container takes CR-087's path. The walk's stop at a text box's container is said, with today's path as its fallback. §4.2, §4.3, §5 (2.1), §7 |
| 2 | the cap has no page height in a nested table: `TableCellLayoutManager` 177 and 192 give children a stack limit of `x − x` | **taken.** Checked: 177, 192; `TableLayoutManager` 275; `RowGroupLayoutManager` 117. The height comes from the page-sequence's body region, never a cell's stack limit; a region's only where it is fixed. Decision 14. §4.10, §4.11, §5 (3.3), §6, §7 |
| 3 | the marker protects nothing in a cell on a released renderer, and §4.2 closed §3.2's fault for marked containers only | **taken.** Checked: `markWordBand` returns at 920 and the container still reaches 789-792. Every `fox:wrap` container in a cell, marked or not, is kept off the registry and the flag (the bind walk at `BlockContainer` 131-139 stops at `TableCell`). The risk is restated as `fox:wrap` in a cell without `cell-wrap`, prevented by docx4j's gate. §4.2, §4.13, §4.14, §6, decisions 6 and 9 |
| 4 | page-anchored (`fixed`) header shapes are out without being said | **taken.** Checked: `registerLinesObstacle` returns on `isFixed()` at 807. Out of the first build, stated, with P9 and decision 12. Region-before's fixed shapes can come in after P9, since its top doesn't depend on its extent; region-after's stay out. §1.2, §4.2, §4.14, §6, §8, §9 |
| 5 | pass 1 must be a collection, not CR-018's `doLayout`; the drawn shift must be an absolute offset, not `settledDrawing`'s fixed viewport | **taken.** Checked: `measureRegion` 164-169 calls `doLayout`, whose `doPhase3` adds areas (`LocalBreaker` 139-152); `settledDrawing` is applied by making the viewport fixed (1260-1267); `addBands` reads fixed and absolute shapes differently (207-208). §4.8, §4.15, §5 (2.4) |

**Minor:**

| # | finding | response |
|---|---|---|
| 6 | trigger the two passes on the band's top, not the container's; a holder opening its context needs one pass (28edf41599) | **taken.** §4.8, §7 |
| 7 | 715d3d2b67's paragraph 2 is placed by its 243pt indent, not centred; 28edf41599's paragraph 4 centres in its own indented range | **taken.** Checked in `header1.xml`. §2.4, §7 |
| 8 | the three unread `anchored-band` call sites are all in the body's flow | **taken**, and read again here at 9c04fd8cd. §4.2, decision 6, §10 |
| 9 | decision 10 extends a body measurement into unmeasured contexts while the body keeps its old rule | **taken.** Decision 10 says so; P8 carries an empty paragraph in a cell |
| 10 | the band keep works through the stepper's first step; after it, the keep is per cell | **taken.** Checked: `TableStepper` 386-391, 273-278, 299; `ActiveCell` 378-381, 602-608. §4.11, §5 (3.4), §7, P4 |
| 11 | the drop must also enter the breaker's own heights, `lineFootOf` and the crossing test | **taken.** Checked: 393-406, 421. §4.6, §7 |
| 12 | the growth box needs a position and must lie inside the keep | **taken.** Checked: `AreaAdditionUtil` 59; `TableCellLayoutManager` 233. §4.10, §4.11 |
| 13 | `BlockStackingLayoutManager`'s child loop is Apache's; the fork's CR-020 change is in `addFirstVisibleMarks` (409-420) | **taken.** Checked against Apache 2.12 (69e912b39): the fork's only hunk past the header is at 409. §4.5, §6 |
| 14 | sizes: 2.1 +0.5, 2.4 to 2 to 3, 3.3 +0.5 | **taken in part.** The items are taken. The review's phase 2 total, 12.5 to 19.5, is half a day under the sum of its own figures; the sum, 13 to 20, is used. Phase 3 is the review's 8.5 to 14. §5 |
| 15 | probes: add a page-anchored header picture and centred text in two segments before phase 2, and a header shape over a header table before phase 3; P2 can wait | **taken.** P9, P10, P11; P2 marked as able to wait. §8, decision 11 |
| 16 | R5's "the lines after it follow below" is trivially true in fz112 | **taken.** R5 cites the drop alone. §2.1, §7 |

**Interactions found clean** (the review's record, finding 17): CR-087's path for unmarked containers, CR-048 and
CR-018, CR-093's record, the body's obstacles (`markWordBand` and `paragraphOrigin` skip a cell; a cell's lines never
read the page's segments), footnotes in a cell's boxes, FOP's own layout (`wordLineBox > 0`), two passes in a cell
against CR-065's trial state, and the junction resolution against `SpaceResolver` (Word mode's
`[INFINITE penalty][LeadingGlue][aux box]` is moved by no manager in a cell or a region). No change.

**The review's view of the decisions:** it agrees with 1 to 3 and 5 to 10 as recommended. On 4 it adds that 5936 sits
in a nested table, now in decision 4. On 6 and 9 it asks for finding 3's wording, now there. It named three missing
decisions: fixed shapes, fs118 under `cell-wrap`, and the cap's page height. They are decisions 12, 13 and 14.

**Disputed:** nothing. One finding is taken in part (14, the arithmetic of its total).

## 12. As built, phase 2

On branch `CR-103-local-wrap`, cut from `2.12-docx4j.5` at e2f9841dc. Each increment was built by an agent from this
design and checked here (its diff read, CI's command on r7910). The drops are this session's.

**Increment 2.0, `BandGeometry`** (151ccb640): `PageBreaker`'s active-bands and next-event queries, `Obstacle`'s
free-segments combination and CR-087's band reading moved into one class, verbatim. The only rewritten line is
`nextEvent`'s fallback, which now takes the foot passed in: the same expression `bodyFoot()` returns.
- CI's command: 4568/0, checkstyle 0, spotbugs 0.
- Drop r163 (core sha256 5715531a...).
- Pre-check, fs115 on r162 against r163 over the four corpora: 555 of 556 the same in both forms, 11875 by its time.
- **Gated by docx4j-76:** control x876/x877 against x856/x857 and candidate x878/x879 against x858/x859. Each was 0
  changed, apart from ndb's three date-field documents by the UTC day; events equal.

**Increment 2.1, the context and registration** (a98f0cf78):
- `WrapContext`;
- the marker noted at bind on the nearest `TableCell` or `StaticContent`;
- the registration walk stopping at a cell and at a text box's container;
- every `fox:wrap` container in a cell kept off the page's registry and flag, in both modes (§3.2's fault). The eight
  `LocalWrapTestCase` cell cases fail on the old code.
- CI 4571/0.

**Increment 2.2, the running height** (669679502): frames through `BlockStackingLayoutManager`, the region's loop and
`ListItemLayoutManager`, guarded on a field, so every document without a context takes today's path. Each junction
is resolved by `SpaceResolver` itself on a copy of the frames' lists. A check mode
(`-Dorg.apache.fop.layoutmgr.wrapContextCheck=true|all`) compares each predicted top with the resolved list.
- CI 4579/0.
- Drop r164 (core sha256 0df0fcdd...). With the check at `all` (a context for every Word-mode region), fs115 over the
  four corpora was layout-identical to r163, apart from 5361 and 11875 by their times. No predicted top differed.
- **The check's 191 "no predicted top" warnings** were traced to real's 1660 and 10905: every one is docx4j's soft
  return in a header, an empty block of no height inside an inline. 2.3 exempts them.

**Increment 2.3, the line driver** (724c5326c):
- a region's lines in visual lines of one segment or more beside its bands;
- the 18pt floor for a paragraph of white space;
- a line with no room, or whose first word fits no segment, dropped to the band's foot, the drop in its box;
- each visual line's foot the next one's top;
- no emergency break beside a band;
- soft returns continuing the visual line's set;
- the tab origin and the segments' alignment as Word's round regionwrap1 has them.
- `RegionLinesWrapTestCase`: 17 tests, 14 of which fail with the driver off. Every probe line within 0.5pt of Word's:
  fz49, fz50, fz112, fz140, fz321, fz322, fz327 to fz329.
- CI 4596/0.
- Drop r165 (core sha256 6a27b9da...). Pre-check, fs115 on r163 against r165 over the four corpora: 555 of 556 the same
  in both forms, 11875 by its time.
- **Limits as built:**
  - a paragraph holding both a CR-087 container and a marked band keeps CR-087's path;
  - room is asked with the block's line box;
  - blocks of height inside inlines get no top;
  - a holder with its own spacing is placed a space out;
  - shading and borders beside a band stay whole (P2);
  - right to left is not handled.

**Increment 2.4, a band above its holder** (30c3c9bd9):
- **The trigger,** read from the FO before collecting: a registering marked container whose band top lies above its
  holder, where the holder doesn't open the region. 28edf41599's shape takes one pass.
- **Pass 1** is muted and adds no areas, so nothing is recorded in `RegionShapes`. Its bands are settled by the
  container's FO node, with the holder's top.
- **Pass 2** runs on remade managers, with the settled bands in the rows from the start. The drawn shift (laid top
  less settled top) is subtracted from the absolute offset; the viewport stays absolute.
- **Departures from §4.8:**
  - not `recreateChildrenLMs`, which makes a line manager read its block's children as its own and throws on docx4j's
    holder plus text. The owner's child list and iterators are reset instead, as a fresh manager has them.
  - §4.8's shift is the other sign.
  - Containers in a retrieved marker are never settled: their FO nodes are cloned at each retrieval.
- fz51 and fz139 within 0.5pt; fz139's picture at 39.32, Word's 39.35, not following its holder.
- CI 4605/0.

**Increment 2.4b, page-anchored shapes in a header** (afd40c8f7), decision 12's follow-up after P9:
- a marked fixed container with square wrap, in region-before, is noted at bind;
- its band is read from the FO (top, left, width and height in absolute lengths) less region-before's origin, which
  doesn't depend on its measured extent, and settled before collection, so no second pass is needed;
- it is drawn where it is fixed;
- a footer's, a cell's, an unmarked one or one with `docx4j:margin-y` keeps today's lines.
- fz323 within 0.28pt of Word's, with the right segment at Word's 369.0, and identical to the fz324 form.
- CI 4610/0.

**Increment 2.5, the capability** (250c885bd):
- `region-lines-wrap`, the 55th;
- the README's change and hooks rows;
- the `.5` release note's entry;
- FOP's-own-mode guards for a band above its holder and a page-anchored shape.
- CI 4611/0.
- Drop r166 (core sha256 5a305320...). Pre-check, fs115 on r163 against r166 over the four corpora: 555 of 556 the
  same in both forms, 11875 by its time.

### 12.1 The gate, 2026-12-16

docx4j-76 on r7910, drop r166. The writer side is fs123 (docx4j 33f1cc251, committed after the gate, unpushed): under
`region-lines-wrap`, from mode 15, a header's or footer's narrow square DrawingML picture or shape is marked; a footer's
page-anchored one, a cell's, a `margin-y` one and text boxes are not.
- **Control** x888/x889 (fs122 on r166 against x886/x887 on r161): 0 changed in every set; events equal.
- **Candidate** x890/x891 (fs123 on r166 against x888/x889): nothing down, events equal.
  - 28edf41599: 0.9412 to 1.0, median dy -17.27 to -0.18.
  - 715d3d2b67: median dy -45.63 to -1.11, max 45.92 to 1.40 (line parity 1.0 both).
  - 0800162a66: 0.93 to 0.96, page parity 0.58 to 0.90, 3 pages to Word's 4.
  - d9321981c0: its pitch alone.
- **Probes** (locally on r166 with the writer side):
  - fz139: 0.75 to 1.0;
  - fz323 and fz324: 0.667 to 0.867, dy -14.63 to -0.07;
  - fz140 and fz327: each segment centred on its own as Word's (142.5, 452.8). Their line parity stays 0.5 by
    docx4j's glyph widths (a word more fits a segment), as does fz329's.
  - fz49 to fz51 and fz328: 1.0 before and after.
- **x888/x889 and x890/x891 on r166 are the branch's baselines.** The merge is Jason's.

### 12.2 The merge, 2026-12-16

- Merged to `2.12-docx4j.5` at f6f72e5cd (a merge commit) on Jason's word here ("merge CR-103 phase 2"). The merged
  code is the branch's byte for byte.
- The merged head on r7910: CI's command 4611 tests, 0 failures, checkstyle 0, spotbugs 0. Its core jar is r166's in
  all 2857 entries, so docx4j-76's gates on r166 are the head's.
- **x888/x889 and x890/x891 on r166 are the fork's baselines.**
- The worktree `../fop-cr103-wt` is removed; the branch is kept, local.
- Open, not ordered:
  - phase 3, the cell wrap (real3 5936, item 114; fz316, fz336); its case for `.5` is Jason's;
  - P2 (fills and borders per segment);
  - P3 (several bands above their holders);
  - text boxes and VML in docx4j's writer side;
  - right to left.

**Word's rounds since §8** (docx4j-76; Word for Mac, then Windows on the bridge, the two agreeing within 0.3pt):
- **regionwrap1** (fz320 to fz330):
  - **P1:** a header's tab stops are measured from the margin, those under the picture are skipped, and a tab with no
    stop left on its line wraps (fz320 to fz322), as fb50-leading in the body.
  - **P9:** a page-anchored shape in a header or a footer wraps the region's text exactly as a paragraph-anchored one
    at the same place (fz323 to fz326). Under decision 12, region-before's page-anchored shapes come in as a
    follow-up increment; region-after's stay out.
  - **P10:** each segment centres its own text, and a visual line fills its segments in order (fz327 to fz330).
- **celltable2** (fz331 to fz339), for phase 3: two floating tables nested in a cell sit side by side at the anchor's
  top, `tblpYSpec` is ignored there, the row grows to the taller, and text after them is set in the gap between.

**Decision 4's trials, on released capabilities** (docx4j-76, gated):
- 3cccdeb956's header cell lines, from x 72 to 258.40 (Word 258.82), on `static-content-wrap` (docx4j 08ceb7c88);
- 689964b1d8's pair as one row of a layout table, its max dy 62.81 to 2.62pt (docx4j e2807baac).

Phase 3's cell wrap would add text beside a float in a cell: 5936's lines beside its photo (item 114), fz316 and
fz336.

## 13. Phase 3 left out of `.5`, 2026-12-16

Jason asked here, once phase 2 was merged, "what is your thinking about phase 3?". The answer recommended leaving it
out of `2.12-docx4j.5`. He agreed: "i agree, we leave phase 3 out. add this reasoning to the CR."

**What phase 3 would buy now.** Its measured value has mostly gone to docx4j, on released capabilities:
- 1d80defeab: docx4j's fs118 rule (in-cell floating tables with under 18pt beside them, Word's round celltable1);
- 3cccdeb956: docx4j 08ceb7c88 (`static-content-wrap` in a header's cell);
- 689964b1d8: docx4j e2807baac (the pair as one row of a layout table).

What is left:
- real3 5936's one page: five lines Word sets beside a photo in a cell (§6.6 item 114);
- two probe shapes that no corpus document is known to need: fz316, a narrow nested table with text beside it, and
  fz336, text in the gap between a pair.

5936 sits in a nested table's cell, the case §11's finding 2 found the fork can't size today (a cell's children get a
stack limit of 0). So even that page depends on the hardest part of phase 3 coming out right.

**What it would cost:**
- 8.5 to 14 days of build (§5), and a gate round or two;
- probes P3 to P8 and P11 first (§8), none of them run;
- a wider regression surface than phase 2's: cell layout and `computeRowHeights`, which every Word-mode table goes
  through, though only behind the marker.

**What waiting would cost.** Jason's plan holds `.5`'s release (step 4) until this step, and docx4j 17.3.9 waits on
`.5`. Everything below is gated and merged, and would wait two to three weeks for one page:
- `fop/CR-100` to `fop/CR-102`: keep-on-page, which lets docx4j turn `narrowBoxAsObstacle` on with no down;
- this CR's phase 2: header and footer wrap;
- `fop/CR-104`: the foot test.

**Recommended instead, and agreed:**
1. Release `.5` once r168's gate is in and Jason has pushed (step 4). docx4j then moves to `.5` and turns
   `narrowBoxAsObstacle` on (step 5).
2. A census on docx4j's side, cheap and read-only. It counts the documents across the four corpora and the ndb bench
   with a square-wrapped drawing in a table cell that has text beside it, and the points at stake. It also checks
   whether a docx4j-only approximation, like its layout table for 689964b1d8, reaches 5936.
3. If the census finds real reach: probes P3 to P8 and P11, then phase 3 built on `2.12-docx4j.6` from this reviewed
   design, as a fork CR of its own (`cell-wrap`, §9 decisions 8, 13, 14). If it doesn't, item 114 stays open with the
   census recorded.

Phase 3's design (§4.4, §4.9 to §4.12, §5's rows 3.1 to 3.7) stands, reviewed (§11), for that build.
