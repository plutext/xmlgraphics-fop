# CR-096: a positioned float as Word lays it: an exact offset, text on both sides, in cells and regions too

- **Status:** IN PROGRESS. Phases 0a (Word's rounds, §12, §15), 0b (the profile, §13), 0c (`fop/CR-099`) and 1
  (`fop/CR-100`) are done, the last two merged to `2.12-docx4j.5` on 2026-12-15 (becbdd9e5, ea5e8a1eb) on Jason's word
  ("do the merges"); phases 2 to 6 are not ordered, their decisions (§9) Jason's. Filed 2026-12-15 by the fork session
  from docx4j-76's draft, which a Fable 5.2 agent wrote in docx4j-76's session and revised twice the same day (the
  notes below), with an independent review (§11). Jason, in docx4j-76's session: "file it, do the phase 0 Word probes
  and a review by an agent that didn't write it". Phase 0b was ordered here ("do CR-096 phase 0b"), 0c as CR-099
  ("CR-099 decisions 1 to 6 as recommended"), phase 1 under his standing order of 2026-12-15.
- **Serves:** the floating-object causes of docx4j's bench triage on r151 (§1), about 840 of its 3312 points; and
  Enterprise CR-001 §6.6 items 8, 10, 12, 63, 114 and 123, with docx4j CR-032's known limits (§4.3, §4.6).
- **Capability (when built):** one per phase, names proposed in §5. docx4j writes nothing new without them.
- **Upstream:** none. Apache FOP has no obstacles (`fop/CR-024`), and `fo:float` there is start and end only.
- **Registry:** `fop/CR-096`, in_progress.

**Revised 2026-12-15, 06:05 AEDT, after the independent review** (§11; a fresh Fable agent, at Jason's request for "a
review by an agent that didn't write it"; `review-independent.md` beside this file). Each of its points was checked
against the code or its source before it was taken. What changed:
- **§2.1 is new:** each rule marked measured, single-document, contradicted or one Word only. Rules 4, 6, 8 and 24
  are contradicted as first written; rule 13 is kept for shapes and scoped (the one point taken in part, §11).
- **The points are restated** (§5) from the ledgers' fix layers and docx4j 39c946e1b, committed today, which moved
  1fac2eb255, e11fc429b2 and 9696c5a86b. The fork's firm share is about 120 to 150 points, not 560; 124 more hang on
  probe A; phase 4's 184 are credited to no fork work.
- **Corrected:** §1's cell row, §3's rule-7 row and §4.4 (`FLOAT_MIN_ROOM` is already off on the fork), §4.6 (tight
  has gaps too), §6.1 (the column-width restart is no precedent for a bound).
- **The plan** (§5): phase 0 split into 0a, 0b and 0c; phases 2 and 3 not waiting for the bound; phase 1's
  preconditions; phase 4 "design open"; segments out of phase 2; CR-093 as a phase of this design in its own CR.
  These are recommendations; the decisions are Jason's (§9).
- **§4.3 gains the review's design conditions,** §6.7 the risks it found missing, §7 its map of probes to phases with
  additions A to J, and §9 item 114's decision of 2026-12-11 and what has changed since.

**Revised 2026-12-15, 05:40 AEDT, after tracing the fork's method bodies** (Jason's follow-up: build on the obstacle
code or replace it). The first draft read the code by name only. What changed, and why:
- **The verdict is a hybrid, now stated (§4.1):** extend the page's way in the body; build the local context as a new
  part for cells, regions and text boxes. Nothing is replaced but CR-087's one-block list, which becomes its client.
- **§4.1's open question is answered: no.** In the body a line never asks for its width. The width is one state on the
  page-sequence for a whole reading of the list (`PageSequenceLayoutManager` 584-605, `WordLineLayoutManager`
  4813-4826), and every obstacle event is an edge and a restart (`PageBreaker` 1385-1422, 1993).
- **Phase 1's rule 6 conflicts with a rule the fork built from a Word probe:** an anchored band that would cross the
  foot goes to the next page with its paragraph (`PageBreakingAlgorithm` 1118-1140, probe float-foot-crossing). §4.2.
- **Phase 4's "measured height" exists already** (`BlockContainerLayoutManager` 556-580, CR-024 §11.18), and its
  "laid as flow content from the next page" doesn't fit a positioned container, which is one box of no height (583).
  §4.4.
- **An outline fits the local way only** (§4.6), and a `fox:wrap` container in a cell is registered with the page
  today (§4.3).
- The cost's source is named in §6.1. Phases, points and days are unchanged but for phases 4 and 6 (§5).

This is a design to be reviewed, in the manner of `fop/CR-093` §4: a sketch, its phases, and what must be measured
first. It builds on the fork's obstacles (`fop/CR-024`, CR-050, CR-077 to CR-081, CR-087, CR-094) and replaces none.
Corpus documents are cited by id and measurement only. The bench's facts are used; none of its code is.

## 1. The case

**The triage.** docx4j on r151 against Word for Mac, neurotic_docx_bench convert_1000. Of the clean documents, 108 are
those where another renderer beats docx4j by more than 15 points; their causes are in
`~/claude-scratch-archive/docx4j/bench-r151/merged-causes.tsv` (3312 points). A document's points are its gap to the
best other renderer, so they bound what a fix can recover; several documents have a second cause.

| cause | points | documents | whose |
|---|---|---|---|
| floating-table-offset-and-sides | 326 | 1587a40694 1d80defeab 1fac2eb255 689964b1d8 95505e5cea 9696c5a86b d9b54326f3 e11fc429b2 | both |
| wide-box-offset-reserved-in-flow | 124 | 49fe5bd42a 63db0bebfc 854e54d0d4 | docx4j, then the fork |
| picture-line-height-on-wrapped-line | 54 | d5f6c20be1 | docx4j (an inline picture, not a float: §8) |
| wrap-tight-polygon-as-bounding-box | 49 | 559dcf675c | both |
| anchored-picture-wrap-geometry | 47 | 0354a8143c d94268aa8a | both |
| frame-leading-empty-paragraphs-left-in-flow | 47 | 584d80b6b1 | docx4j (§8) |
| header-float-wraps-header-text | 45 | 715d3d2b67 | both |
| header-own-float-no-wrap-in-header | 43 | 28edf41599 | docx4j, then the fork |
| front-float-under-later-cell-shading | 34 | 83a0cec5ca | both |
| side-float-lost-and-outside-column-float-takes-room | 18 | 3cb3ce78a0 | both |
| header-behinddoc-shapes-z-order-reversed | 18 | 42148810f2 | docx4j (§8) |
| vml-picture-wrap-not-applied | 8 | 3cccdeb956 | both |
| page-foot obstacle | 24 | 4792f8c6c1 | fixed, `fop/CR-094` |

That is 837 points. Per-document notes: `bench-r151/triage52/ledger1-4.tsv`, `bench-c48cc4dec/triage168/` and
`bench-c48cc4dec/rules-pass/rules*.tsv`.

**The common root.** Word positions a floating object at an exact offset from its anchor paragraph, the page, the
margin or a table cell. It sets text on both sides, in any room at all. It stacks or overlaps floats by their own
flags. It does all of this in a table cell and in a header or footer as in the body. The fork has each of these in
part, each through a different mechanism, and three places have none:

| where the lines are | what the fork has | what narrows the lines |
|---|---|---|
| the body, a side float | `fo:float` with `fox:float-offset` (CR-023, CR-033, CR-034, CR-072) | the page breaker's float rules; one side |
| the body, an obstacle | `fox:wrap` on a positioned container (CR-024 A and B, CR-050, CR-077 to CR-081) | the page breaker's edges and restarts; both sides |
| a header or footer, its own lines | `static-content-wrap` (CR-087) | the holder's block alone, as its lines are built; one side |
| a header's shape over the body | `region-wrapped-shapes` (CR-048); CR-093 proposed | the body's edge moved; no lines narrowed |
| a table cell | nothing (`Float.processNode` turns `fo:float` off under `fo:table`; a `fox:wrap` container in a cell is registered with the page and would be armed against the table's box, §4.3) | nothing |
| a text box's own text | nothing | nothing |

## 2. What Word does

Each rule with where it was measured. "Register" is Enterprise's
`docs/developer/fidelity-register/causes/`; the probe names are docx4j's.

**Position.**
1. A text-anchored table's top is its anchor paragraph's top, the space before included, plus `tblpY`. The lines that
   fit in the gap above are laid there at full width (register floating-table-offset-and-sides, mechanism 2; probes
   table-floating-* of 2026-10-08).
2. A negative `tblpY` raises the table into the paragraph before, whose lines wrap below it, and into the top margin
   on a page's first paragraph (mechanism 4; probe -negative 316.3 and 190.0). Bench: 9696c5a86b, a full-width table
   at -59.25pt, Word's first line at 27.3 where docx4j's is at 86.6; 1fac2eb255 at -35.9pt, 103.9 against 141.9.
3. A drawing's origin is its paragraph's top before the paragraph's share of the space between; a wrapped,
   paragraph-relative drawing is kept below the body's top as laid out (register anchored-picture-wrap-geometry;
   rounds anchor-top, cr050-probes, cr050-space, cr050-share).
4. A page-anchored table is at its `tblpY` in the page, whatever the header's measured height did to the body's top.
   Bench e11fc429b2: Word's row top at 99.25; docx4j's spacer is counted from the stated margin and is 17.1pt too
   tall where the header moved the body to 53.1.
5. A full-width square box at a paragraph offset is drawn at that offset, on its anchor's page; the flow isn't held
   for it. Bench 63db0bebfc (offset 360.5pt, 129.35pt tall: Word's on page 1 at 668), 49fe5bd42a (nine boxes at
   offsets of 22 to 503pt: Word's 5 pages, docx4j's 9). Register wide-box-offset-reserved-in-flow (2b479f55f8).
6. **Read from one document each, not probed:** a box whose offset would carry it past the body's foot is moved up to
   end at the foot (854e54d0d4: 521.5 to 662.5, the body's foot at 662.5); a page-anchored frame taller than the room
   below it moves up to the paper's top and is cut (register frame-taller-than-room-shifts-up, 61e3967518).

**Wrap.**
7. Text is set on both sides of a float and takes any room: single words in a 41pt sliver, an anchor's text beside a
   75% table (mechanism 3; probes -offset-sides, -wide-anchor-text). The both-sides rules for a picture are measured
   in probe fb10-bothsides (22 cases; `fop/CR-024` §12.3) and built as `line-segments`.
8. An empty paragraph beside a float takes no width: it sits beside a table with room for no word (register finding
   2026-12-11 on 6705, 13.45pt of room). Bench 95505e5cea: ten empties after a table 468.25pt wide in a 544.6pt
   column; Word lays about 7.6 of them beside it, docx4j all ten below (111.6pt low to the page's foot).
9. A line of the paragraph before a band meets it and goes below or beside it (round anchor-top; `fop/CR-050`).
10. Tight and through follow the polygon over the line's band, not its box (register anchored-picture-wrap-geometry,
    round cr082-phase3, sa72: text on both sides and in the gaps). Bench 559dcf675c: a title needs 318.3pt, docx4j's
    band beside the logo's box leaves 318.9 less rounding and breaks it; Word has about 22pt more at the polygon's
    foot.
11. `behindDoc` decides paint order only; the wrap stands (the same register entry; bench 0354a8143c, d94268aa8a).
12. A shape wholly in a side margin has no effect; one straddling the column's edge acts from that edge (`fop/CR-093`
    §10, rq04 to rq11). Bench 3cb3ce78a0 and d94268aa8a: a picture wholly left of the column indents a title 39pt in
    docx4j.
13. A table's part on a page is one block against a band: it starts at the band's foot, with no rows beside a narrow
    shape (CR-093 §10, rq12 to rq15).
14. Lines beside a band that crosses the body's foot stop at the foot, and the break is decided on the narrowed lines
    (CR-093 §10, rq01 to rq03; `fop/CR-094`).

**In a cell.**
15. An object anchored in a cell is laid out in the cell: `page` from the cell's left edge and top, `margin` and
    `column` from its text (register anchor-in-cell-from-page). A nested floating table's `vertAnchor="page"` is from
    the cell too: bench 1d80defeab, the table's top at the cell's top + 39pt, the cell's following paragraph in the gap
    above it.
16. A cell's text wraps round a floating table or a square- or tight-wrapped picture anchored in it (§6.6 item 114;
    real3 5936: five lines beside a 59.85pt photo from x 149.1). Two floating tables in one cell stand side by side
    (bench 689964b1d8: 34 nested floating tables, one pair with `tblpXSpec="right"` and `tblpYSpec="center"`).
17. The row grows to a wrapped object's foot (square, tight, square behind the text; in mode 15 with the distance
    below), not for one with no wrap, and an exact row stays exact (probes anchor-in-cell-row-height and -compat14).
18. A cell's vertical alignment counts a floating picture's extent (register aligned-cell-floating-picture-extent).

**In a header or footer.**
19. The region's own lines wrap round its own shape. Bench 715d3d2b67: centred lines centre in the room beside a
    square picture (x 129 to 571), and a line with no room goes below its foot plus the distance (166.8, docx4j's at
    122.2); the header is 44.7pt taller. Bench 28edf41599: a picture starting 35.85pt above its paragraph; Word centres
    the lines in the room right of it and takes a line more; the body starts 17.5pt lower. Probe fs06 (`fop/CR-087`).
20. A header's or footer's wrapped shape in the body's area is an obstacle to the body on every page with it
    (`fop/CR-093` §1: rf06, rf09, ro01 to ro20; register header-float-wraps-body, 2319b00645).

**Several floats.**
21. Two floats on one anchor at different sides stand side by side with text between (mechanism 3; probe -pair).
22. Page-anchored tables at one position overlap, the later over the earlier (gold-w21 chain2-apart; gold-w24).
23. Two overlapping drawings in one paragraph are placed at their offsets, the later over the earlier; where either
    says `allowOverlap="0"` the later moves right, left or below (`fop/CR-050` §16 and §17, round cr050-overlap2).
24. **Contradictory as read:** same-side text-anchored tables on one anchor were "stacked, not overlapped" on
    2026-10-08 (mechanism 4) and overlap at their position in gold-w24 (compare-text, parts-text). `w:tblOverlap` is
    unmeasured.

**This page or the next** (gold-w21; docx4j CR-032 §4.6).
25. (a) A page-anchored table that fits below its `tblpY` on its anchor's page goes there, even above the point the
    flow has reached, and that page's text wraps below it.
26. (b) One that doesn't fit goes to the next page at its `tblpY` and runs on. The text before it stays on its page
    and the text after follows its end. A later part lands at its position on the page the earlier part ends on.
27. A text-anchored table taller than its page splits where FOP splits it (mechanism 5); the anchor's keeps don't
    hold it (probes float-anchor-keeplines-*).

### 2.1 How far each rule is measured (added after the review, §11)

Phase 0a's rounds, read on both Words (§12), settle rules 6, 8, 13 and 21 to 24, and part of rule 4. The table below
is as it stood before them.

| rule | standing | why |
|---|---|---|
| 1, 2, 3, 9, 11, 21, 25, 26, 27 | measured | probes as cited; the table probes of October are Windows |
| 12, 14, 20 | measured, Mac only for regionobst2 | CR-093 §10; rf06, rf09 and the 20 regionobst probes are both Words |
| 4 | **contradicted in its own document** | e11fc429b2's other tables, at `tblpY` 46.4 and 31.2pt, above the measured body top (53.1), are set at 67.7 to 68.2, a line below the body's top. Probe E |
| 5 | bench documents only (Mac) | 63db0bebfc, 49fe5bd42a, ndb 2b479f55f8; no probe |
| 6 | **contradicted; three single cases** | 2b479f55f8 (63db0bebfc's template): the box ends at 770, past the foot, not moved. 854e54d0d4: moved up to the foot (662.5). float-foot-crossing (`fop/CR-033` §1): a 240pt picture goes to the next page with its anchor. Unmeasured: whether the stated bottom margin or the measured foot stops it. Probe A |
| 7 | measured to 41pt for text | `MIN_SEGMENT`'s 18pt is a picture's (fb10); a table's floor is unmeasured |
| 8 | **contradicted** | 6705: empties beside a table with 13.45pt. 44b94a5161: no empty paragraph in a 6.7pt slot beside a square picture (register no-line-in-narrow-wrap-gap). A threshold, or tables differ from pictures. Probe D |
| 10 | one probe and one document | sa72 was tight, with text in the gaps; 559dcf675c's 22pt is inferred from a line that misses by 0.6pt |
| 13 | measured for a shape, Mac only; **not a floating table's rule** | rq12 to rq15. Beside a floating table Word sets a 100pt in-flow table in 144pt of room and a 200pt one below (float-gap-tables, Windows, 2026-11-02; rules §6.8), which the fork has for obstacles (`PageBreaker` 1362-1369). Shape against table, or Mac against Windows: probe C |
| 15 | first sentence measured; second one document, two readings | 1d80defeab's table is first in its cell. Mode 14 with `layoutInCell="0"`: the picture leaves the cell and the table goes below it. Probe B |
| 16 | a floating table only (5936) | of 13 documents with wrapped pictures in cells, none shows narrowed lines (item 114); side by side is 689964b1d8 alone |
| 17 | measured | both modes |
| 18 | measured for a cell with nothing but its pictures | text in the cell and wrapped pictures unmeasured (the register's "Open") |
| 19 | bench documents (Mac) and fs06 | "below the foot" is 715d3d2b67 alone. Probes 6, I, J |
| 22, 23 | measured | |
| 24 | **restated: overlap is what was measured twice** | gold-w24, and float-gap-tables (a second text-anchored table drawn over the first, no `w:tblOverlap`). The stacking of 2026-10-08 (pair, case 2) is the outlier; width, tracked rows and adjacency differ. Probe 4 with G |

1587a40694's 23.4pt (probe 9) may be a Mac difference: gold-w24 on Windows has the same shape at its position. Not
borne out (§12): no probe of phase 0a differs between the two Words, and 1587a40694 stays unexplained on either.

## 3. What docx4j and the fork do, and where it falls short

| rule (§2) | today | short by |
|---|---|---|
| 1 | narrow table: `fo:float` + `fox:float-offset`; wide: in the flow with a spacer block (`inFlowOffset`) | the spacer is docx4j's estimate; a text anchor keeps the gap modulo its pitch |
| 2 | a negative `tblpY` up to a line and a half as a negative space-before; a larger one dropped; `fox:float-offset` takes values above 0 only | 9696c5a86b, 1fac2eb255, real 9775 |
| 4 | opener: in the flow, a spacer of `tblpY` less the stated body top; after content: a fixed `fox:wrap` container | e11fc429b2; a fixed container can't split |
| 5, 6 | a wide box reserves offset + height in the flow | 124 points; nothing moves a box up at the foot |
| 7 | pictures: `line-segments` under `fox:wrap-sides="both"`. Tables: one side. On the fork a table floats on 1pt of room (`WORD_MIN_ROOM`, `TableWriter` 379 and 663, under `floatsOnAnyRoom`); the 2in bound is Apache FOP's | tables of 60 to 99%, slivers; 8985, 11092 |
| 8 | a zero-height wrapper for empties beside an in-flow table (docx4j 5d8668670); none for an `fo:float` | 95505e5cea: indented empties find no room and clear the float |
| 10 | tight and through written as `square` on the extent's box | 559dcf675c |
| 11, 12 | a `behindDoc` square picture as an absolute container plus an `fo:float` spacer in its paragraph; a margin-only picture gets a float too | the spacer doesn't narrow the next paragraph; the margin float takes room (0354a8143c, d94268aa8a, 3cb3ce78a0) |
| 13 | tables ignore body obstacles (CR-093 §10: nine rows through the band) | unmeasured in the corpus |
| 15 to 18 | a floating table in a cell stays in the flow; a wrapped picture hangs in a zero-height wrapper and `growRowToContain` gives the row the picture's height | no wrap in a cell at all (item 114); 1d80defeab, 689964b1d8, 5936's page |
| 19 | `static-content-wrap`: the lines after the holder in the holder's own block, `both` as `largest`, no line set below a band without room; docx4j marks frames, not pictures | 715d3d2b67, 28edf41599, 3cccdeb956 |
| 20 | `region-wrapped-shapes` moves the body's edge; the rest is CR-093, proposed | CR-093's own |
| 22, 23 | drawings: built (CR-050 §16, `docx4j:allow-overlap`). Tables: fixed containers overlap by accident; side floats stack | gold-w24's text-anchored parts |
| 25, 26 | (a) the obstacle with CR-081's page-top edge; (b) docx4j's `tallToTheNextPage`, on a lower bound of the table's height, an estimate of the flow's place and an 80% guard | the guard declines 4 ndb documents (CR-032 §4.6, "Rule (b)'s census"); 1587a40694 unexplained (§7) |

**The faults behind the table:**
- **docx4j decides at writing time what only layout knows:** a table's height, where the flow has reached, the body's
  real top, whether an anchor opens its page. Each is an estimate with a guard (`tableHeightAtLeastPt`,
  `flowSurelyPast`, `reservesItsBand`, `opensThePage`), and each guard is a known limit.
- **An obstacle's height is already the laid-out content's** where the container states none
  (`BlockContainerLayoutManager` 556-580), so a table can be an obstacle today. What the fork can't do is split it or
  move it to the next page as flow content: a positioned container is one box.
- **The page breaker is the only one that narrows lines,** but for CR-087. A cell and a region are laid outside it.
- **Paint order is document order** (§6.6 item 12). `z-index` is parsed and read by nothing.

## 4. The change

### 4.1 One object, two ways to the lines

**The object** is the one the fork has: `Obstacle`, a rectangle with its wrap, side rule, distances, overlap flag and
holder. It gains, phase by phase: a height taken from its laid-out content (§4.3), an outline (§4.6), and a paint
layer (§4.7). The FO form stays docx4j's positioned `fo:block-container` with `fox:wrap` in a holder of no height.

**An exclusion context** is new: whatever lays a stack of lines in a box of its own keeps its obstacles and answers
"which segments are free between this top and this foot". Four things are such a box: a page's body, a table cell,
a region's static content, a text box. Today only the first has one (`PageSequenceLayoutManager`'s intrusions and band
segments, set by `PageBreaker`), and CR-087 keeps a list on one `BlockLayoutManager`. `Obstacle.freeSegments` and
`intrusionsIn` are already independent of who asks.

**Two ways a context serves its lines:**
- **The local way,** CR-087's, made general. Where a paragraph's top in its box is known while its lines are built,
  Word mode's greedy breaker asks the context for each line's segments as it commits the line before
  (`WordLineLayoutManager.getLineWidth`, `makeWordLineBreakPosition`). No restart, no second reading, the cost linear.
  A cell, a region and a text box are laid from their own top, so they take this way.
- **The page's way,** CR-024's, as built. A paragraph's place on its page isn't known when its lines are first
  broken, so the breaker finds an edge and reads again from it. It stays for the body, with its cost bounded (§6.1).

**Read from the code, 2026-12-15: the two ways don't meet in the body.** The lines of the flow take their width from
the block's `ipd`, set from the column less the page-sequence's two intrusions when the list is read; a band's
segments are used only where that sum holds (`WordLineLayoutManager.lineSegments`, 4813-4826). The local lookup runs
only where the page published no segments (4635), and its tops are counted from one line manager's first line
(`linesTopNext`). So in the body each change of width is an edge (`PageBreaker.continueBesideObstacles`, 1385-1422)
and a restart that resets every following block (`FlowLayoutManager` 143-146). That is Apache's side-float design,
kept by CR-024. The hybrid follows from it: the body keeps the page's way, bounded (§6.1); the local way is a new
part for the boxes laid from their own top.

**The local way's interface to the lines exists:** `WordLineBreakingAlgorithm.setLinesBands(bands, top)`, each band
`{top, foot, start intrusion, end intrusion}`, read by `getLineWidth` through `bandIntrusions` (357-427, 472-475). The
context supplies the bands and the paragraph's top. To add: segments on both sides, a line moved below a band with
no room, and bands from a holder that isn't the line manager's sibling directly before it
(`BlockLayoutManager.getLinesObstacles`, 292-298).

### 4.2 A box at its offset (phase 1)

For rule 5, docx4j writes the wide box as it writes a narrow one: an anchored `fox:wrap` obstacle at its offset,
nothing reserved. CR-024's rule for a band with no room already sets the lines it meets below it, and the lines of
the gap above stay where they fall. The fork's part is what a docx4j trial on r151 shows missing. Expected:
- **Kept on its page** (rule 6): an anchored obstacle whose foot would pass the body's foot is moved up to end
  there, marked by docx4j (`docx4j:keep-on-page="shift-up"`, proposed) so that nothing else moves. Its mirror is
  CR-050's clamp at the body's top. Word's rule needs the probe of §7 first.
- **Conflict, found 2026-12-15:** the fork already sends an anchored band that would cross the foot to the next page
  with its paragraph (`PageBreakingAlgorithm` 1118-1140), built on Word's probe float-foot-crossing, a 240pt picture.
  Rule 6 is one bench document's box. Until probe 1 of §7 separates the two (a box against a picture, a full-width
  band against a narrow one), docx4j writing the obstacle form would move 854e54d0d4's and 63db0bebfc's boxes to the
  next page, as now.
- **No held space:** the holder takes no height, so the paragraph and its box no longer move to the next page
  together (63db0bebfc, 854e54d0d4).

### 4.3 The local way in a region and in a cell (phases 2 and 3)

**The context.** `StaticContentLayoutManager`'s flow and `TableCellLayoutManager` each keep an exclusion context for
the `fox:wrap` containers their descendants register (`BlockContainerLayoutManager.registerObstacle` looks up the
manager tree for the nearest context, and the page's is the last). The context keeps a running height: the lengths
of the elements its children have returned. A paragraph's top is that height when its line manager begins.

**Two things the code needs first** (read 2026-12-15):
- `registerObstacle` sends every `fox:wrap` container outside static content to the page's registry, a cell's
  included (`BlockContainerLayoutManager` 768-791). A table's boxes carry the table's manager
  (`TableStepper` 226), which `ObstacleRegistry.heldBy` would take for the holder. Inferred, not run: such a
  container is armed against the table's box, not its paragraph. A cell's containers must go to the cell's context
  and not to the page.
- A cell's layout managers are made again (the comment at `BlockContainerLayoutManager` 895), so the context's state
  can't live on them between passes.

**Design conditions from the review** (§11; each checked):
- **One geometry, two drivers.** "The free segments between this top and this foot" is one class that `PageBreaker`
  calls too. Otherwise the 18pt floor, the first word with no room, the fixed-width first box, `clear` and the tab
  origin (`PageBreaker` 1346-1380) are written twice.
- **A block-level rule.** A nested table or a block of fixed width beside a band in a cell fits in the room or goes
  below the foot (float-gap-tables' rule). 689964b1d8's 34 nested tables are this shape. The local way as first
  drafted had lines only.
- **The running height runs through the tree:** nested blocks, list items, nested tables, borders and padding. A
  cell-level sum serves direct children only. It touches `BlockStackingLayoutManager`, which is Apache's.
- **A region's list is collected by `LocalBreaker`** (93-107); `StaticContentLayoutManager.getNextKnuthElements`
  throws (79-81). The region context's owner is the breaker.
- **Segments on both sides are not in phase 2.** The segments are set once for a reading (`setSegments`,
  `WordLineLayoutManager` 4627) and `getLineWidth` indexes that one set (478); per-line segments are a rework of
  phase B's line code. Neither phase 2 document needs them (pictures at the left edge). Sized apart, after probe J.
- **The cell's growth** enters through `RowGroupLayoutManager.computeRowHeights` (141-176), which takes each cell's
  content length. To settle: exact rows, row spans, `display-align`, a row taller than a page (an escape like
  `floatFitsAnEmptyPage`), and a first pass with no side effects (footnotes, ids, the registry), its bands kept off
  the managers and keyed by width.

**The lines.** As CR-087: a line is beside a band where its text crosses it. What CR-087 left out is added:
- every paragraph of the context below the holder, not the holder's block alone (715d3d2b67's picture is 86.6pt
  tall, over five lines of several paragraphs);
- `both` as `largest`, as CR-087 has it; segments apart (the conditions above). A centred line centres in its one
  room (rule 19);
- a band with no room on its side: the line's top is moved to the band's foot (rule 19's rule line; CR-024's rule in
  the body);
- an empty line takes no width (rule 8).

**A band above its holder** (28edf41599 at -35.85pt; 5936's wrapper at -257.45pt). The lines above the holder are
built before the holder is met. Two cases:
- the holder opens the context, or its band is clipped to the holder's top: one pass;
- otherwise the context is laid twice, the first pass only placing the holders. CR-018 already lays a region out once
  per master to measure it, and a cell is laid twice only where it holds such a band. The second pass's bands are
  the first's, placed once (CR-050's rule for a drawing). Where the second pass moves a holder, the band doesn't
  follow; whether Word's does is a probe (§7).

**The cell grows** (rule 17). The cell's content height is at least the foot of each wrapped obstacle in it, the
distance after included where docx4j writes one (mode 15). That replaces `growRowToContain`'s stated row height. A
container with `fox:wrap="none"` adds nothing, and an exact row is unchanged. The alignment of rule 18 then counts
the same extent, and docx4j's empty block (`alignCellsOnAnchoredExtent`) goes under the capability.

**A floating table in a cell** is the same obstacle with a measured height (§4.4): docx4j writes the nested table in
a positioned container, its origin the cell's (rule 15), and the cell's paragraphs wrap beside it. Two in one cell
are two obstacles of one context.

**A row broken inside a band:** the first build keeps a row whole through a band in one of its cells. Word's
behaviour is a probe (item 114's P5).

**The region's extent** is its lines as laid, so a header grows with its wrapped lines and the body follows through
CR-018 (715d3d2b67's 44.7pt). The region context's obstacles are also what CR-093 would seed the body with: one
record, two readers.

**Word mode only.** FOP's own line breaking is Knuth's, and a line's height isn't known as it is built. CR-087 made
the same cut.

### 4.4 A float that holds content: a table, a frame, a box grown to its text (phase 4)

**Measured already.** A positioned container with `fox:wrap` and no `height` is laid out when its holder is met, and
its obstacle takes the content's height, or the stated minimum if greater (`BlockContainerLayoutManager` 556-580,
585; CR-024 §11.18). So a table that fits its page can be written as a both-sided obstacle on the released
capabilities: that part of this phase is docx4j's writing, to be trialled on r151 with no fork change.

**Both sides, at the offset.** The table is then CR-024's anchored obstacle: `fox:wrap-sides="both"`, lines in
segments, the gap above the offset at full width, a negative top above its holder (rule 2; CR-050's placement above a
paragraph, clamped to the body's top except where docx4j marks the page's first paragraph, which Word lets into the
margin). A word with no room goes below the band, which is `line-segments`' rule already. Whether an empty line takes
none is rule 8's open question. docx4j knows only a flow's first block as a page's first paragraph (39c946e1b); a
page top mid-document is layout's to know.

**This page or the next** (rules 25 and 26), decided by the breaker when it arms the obstacle, with the height and
the page in hand:
- it fits below its top on its anchor's page: armed there, CR-081's page-top edge for the lines above (rule 25);
- it doesn't, and it is placed against the page or margin: **this doesn't fit the code as first drafted.** The
  deferral (`PageBreakingAlgorithm` 1087-1116) carries the obstacle to the next page as an obstacle, and gives it up
  where no page holds it; the container stays one box of no height (583) and can't split. Laying it "as flow content"
  would be a new path through `BlockContainerLayoutManager`. The cheaper form: docx4j writes both forms it writes
  today (the obstacle, and `tallToTheNextPage`'s flow table), and the fork chooses at arming, by the measured height
  and the flow's place, which one is laid. That is a design of its own, not sized here.
  **The review's objection, taken:** two forms in the FO duplicate the content: ids (FOP rejects duplicates),
  bookmarks, link targets, footnotes and fields, and the layout time. **Its alternative:** one container that changes
  mode, laid as flow content on the next page with a space of `tblpY` less the body's top. That is new code in
  `BlockContainerLayoutManager` too (its placement is fixed when it is made), but it writes the content once. Phase 4
  is "design open" between the two until probes C, E, F and G are read;
- it doesn't, and it is text-anchored: unchanged in the first build. docx4j goes on writing the `fo:float` that
  `float-table-split` divides (CR-034), one-sided. A both-sided table that splits is left for a later CR (§9,
  decision 5).

**A page position, true to the page** (rule 4): a `fixed` container's `top` is in page coordinates, so the body's
measured top no longer enters (e11fc429b2), and docx4j's opener rule (`openerInTheFlow`) is needed only on Apache
FOP.

**Against a band** (rule 13): a table in the flow that meets a band starts at the band's foot. `TableLayoutManager`
has no restart variant, so the table is treated as one box at the edge: a small rule, and CR-093's finding 7.

### 4.5 Several floats (with phase 4)

- **Different sides of one anchor:** two obstacles in one band, free segments between them. Built for pictures
  (CR-077, CR-079; §6.6 item 63's combination rule is `freeSegments`).
- **Overlap:** the default. Each obstacle is placed at its offset and painted in document order (rules 22 and 23).
- **No overlap:** `docx4j:allow-overlap="0"` from `w:tblOverlap="never"` as from `allowOverlap="0"`, CR-050 §17's
  move (right, left, below). Whether Word moves a table as it moves a drawing is unmeasured (§7).
- **Same side, one anchor:** not designed until rule 24 is settled by a probe.

### 4.6 An outline (phase 6)

`fox:wrap-outline` (proposed): the wrap polygon in the container's coordinates, with `fox:wrap="tight"` or
`"through"`. An obstacle with an outline answers `intrusionsIn` for a line's band from the polygon's least and
greatest x across that band, grown by the side distances (rule 10). Tight and `through` both give the segments inside the
outline's gaps (sa72 was tight). In a local context this is one more lookup per line. On the page's way it doesn't fit: a page obstacle is a
row of one top, one foot and one pair of intrusions (`Obstacle.row`), and each change of width is an edge and a
restart (§4.1). So in the body an outline's band stays its box, or is cut into a few steps at a restart each.
559dcf675c's logo is in the body.

### 4.7 Paint order (phase 5)

`docx4j:layer` (proposed: `behind`, `front`) and XSL's `z-index` on the positioned container, from `behindDoc` and
`relativeHeight`. `z-index` isn't bound on `BlockContainer` today (the field is commented out, `fo/flow/BlockContainer.java`
82), so the phase adds the property. When a page's areas are complete, the areas of its marked containers are moved: `behind` before the
region's other content, `front` after it, each group ordered by `z-index`, then document order. That answers §6.6
item 12 (83a0cec5ca: an in-front box painted under a later cell's shading) and removes docx4j's need to write the
container before the paragraph's text to get its top. A header's shapes are ordered within their region
(42148810f2), which docx4j can also do alone by writing them in `relativeHeight` order (§8).

### 4.8 What doesn't change

- With no new marker, nothing: each phase's control gate is "docx4j writing nothing new: 0 movers, events equal".
- `fo:float`, `fox:float-offset`, `float-table-split` and every released capability keep their behaviour. docx4j
  keeps writing them for Apache FOP (`-Papache-fop`) and for the cases §4.4 leaves.
- FOP's own layout mode, but for the page's way where CR-024 already serves it.

## 5. Phases

Restated after the review (§11). The order and the splits are recommendations; the decisions are Jason's (§9). The
days are estimates from the fork's like work, and the review found phases 2 and 3 under-sized as first drafted.

| phase | what | waits on | fork days | points credited to the fork |
|---|---|---|---|---|
| 0a | the probes of §7: **done 2026-12-15**, floats0 and floats1 read on both Words (§12) | - | docx4j's | 0 |
| 0b | the cost profiled (which term dominates): **done 2026-12-15, the re-read (§13)**; the registry indexed by holder: not built, Jason's (§13) | nothing | 2 to 3 | 0 |
| 0c | the windowed re-read, as a CR of its own (§6.1) | 0b | unsizable before 0b | 0 |
| 1 | a box at its offset (§4.2), capability `obstacle-keep-on-page` | probe A; item 124's fault 2; 0b; docx4j's r151 trial | 2 to 4 | up to 124, none before probe A |
| 2 | the local way in a region, lines only, one side (§4.3), `region-lines-wrap` | probes 6, I, J; not the bound | 6 to 9, with the tree-wide top | 45 |
| 3 | the local way in a cell; block-level placement; the cell grows (§4.3), `cell-wrap` | probes 3, B, C, D, I; phase 2's code; not the bound | 8 to 12 | 8, and 689964b1d8's share of 62 |
| CR-093 | a header's or footer's shape over the body (its own CR) | 0c; phase 2's record of shapes, or it makes the record | its own: 6 to 9 | ndb 2319b00645, outside the 108 |
| 4 | a float holding content (§4.4, §4.5): **design open** | probes 4 with G, 5, 7, 9 with F, C, E; 0c | unsized | none |
| 5 | paint order (§4.7), `paint-layers` | probe H | 3 to 5 | 34, with a second cause |
| 6 | an outline (§4.6), `wrap-outline` | probe 8 | 5 to 8 | 49, uncertain: the document is in the body |

**The points, by the ledgers' fix layers:**
- **Phase 1** (124): 49fe5bd42a, 63db0bebfc and 854e54d0d4 are all "docx4j" in the ledgers, and all three hang on the
  foot rule (§2.1, rule 6). 49fe5bd42a has a second cause. docx4j's trial on r151 says how much needs the fork.
- **Phase 2:** 715d3d2b67 (44.8, "both") needs the fork: a picture over several paragraphs and a line below it.
  28edf41599 (42.6, "docx4j") is docx4j's marking on released `static-content-wrap` first; it is credited to the fork
  only if its lines turn out to be in more than the holder's block.
- **Phase 3:** 1d80defeab (42.8, "docx4j") is docx4j's: 11pt of room beside the nested table, so only its offset and
  its order in the cell. 689964b1d8 and 3cccdeb956 (8) are the fork's. 1fac2eb255, which shared the 62 with
  689964b1d8, is moved by 39c946e1b.
- **Phase 4** (119 + 65, none credited): e11fc429b2 (37.6) is moved by 39c946e1b (median dy 2.41 to 0.01pt).
  95505e5cea (39.7, "both") has a docx4j-only fix: the zero-height wrapper for empties whatever their indents.
  1587a40694 (41.4) is unexplained. The 65 (0354a8143c, d94268aa8a, 3cb3ce78a0) are docx4j's writing on released
  capabilities.
- **Fork total:** about 120 to 150 points firm (phases 2, 3 and 5), 124 more on probe A, 49 uncertain. The first
  draft's 560 counted docx4j's work and unmeasured rules.

**Order, recommended:** 0a and 0b now; phases 2 and 3 as soon as their probes are read, since they stay off the
restart path; phase 1 when its four preconditions are met, or earlier only with a cap on the body obstacles docx4j
writes; 0c, then CR-093 and phase 4; phases 5 and 6 when a second document asks.

**CR-093 and this design** (decision 7):
- Both put obstacles on the body's restart path, so CR-093 waits on the same bound (0c).
- The record of a header's or footer's shapes is one record with two readers. Its start exists: `fop/CR-048`'s
  `RegionShapes`, filled while a region is measured (`PageSequenceLayoutManager` 113-211;
  `BlockContainerLayoutManager.recordRegionShape`, 920-930). CR-093 keeps the rectangles `addBands` discards, in page
  coordinates; phase 2 needs the same shapes from their holders, while the region's lines are built. Whichever is
  built first extends the record with both, and the other reads it.
- Word treats a header's shape over the body exactly as a body-anchored one (regionobst2, Mac), so the margin rule,
  the foot rule and the table's one-block rule are the body's. The last is rule 13, a shape's rule (§2.1).
- Recommended: CR-093 stays its own CR and document, and is a phase of this design, after 0c.

**Item 114's decision.** Jason, 2026-12-11: "item 114: neither for now": no fork CR for a cell's wrap, neither the
full nor the cut-down version, 5936 keeping docx4j's workaround. Phase 3 reopens it. What has changed since:
- the bench: 689964b1d8 (34 nested floating tables, a pair side by side in one cell) and 3cccdeb956 (8 points), where
  the census of 2026-12-11 valued the item at 5936's one page;
- the design: the local way, with no restart in the cell, in place of the small CR-024 inside the cell that was
  sized at 8 to 12 days; and it shares phase 2's code;
- a fault to close either way: a cell's `fox:wrap` container goes to the page's registry today (§4.3).

It is still Jason's to reopen; this CR only names it.

**Each phase** is a CR of its own when ordered, on its own branch, with the fork's tests in both modes where the mode
applies, and docx4j's gate on a drop: the control (0 movers, on documents with obstacles too), then the candidate
with each mover read.

## 6. Risks

### 6.1 Cost

- **Measured** (`fop/CR-093` §10, docx4j on r147): a body obstacle on every page costs 0.13 to 0.29 ms times the
  pages squared. 300 pages: 3.15s plain, 14.64s with a wide shape a page, 29.47s with a narrow one. Each edge
  restarts and reads the rest of the flow again (`PageBreaker.handleFloatLayout`, `getNextBlockList`), and
  `ObstacleRegistry`'s `register`, `hasPending` and `firstHeldBy` are linear in the obstacles (CR-093 §9, finding 2;
  the review is `~/claude-scratch-archive/docx4j/rf06-20261214/cr093-fable-review.md`).
- **This CR adds obstacles to the body:** every floating table and wide box that is in the flow today (phases 1 and
  4). A report of 200 floating tables would pay 400 edges. So the bound is phase 0, before any of it.
- **Where it comes from** (read 2026-12-15): each edge ends the breaking pass (`AbstractBreaker.doLayout` 457-458),
  and `handleFloatLayout` (`PageBreaker` 1677-1805) reads the flow again from the edge. `FlowLayoutManager`
  (143-146) resets every following block and collects to the next forced break or the flow's end, breaking every
  paragraph's lines again. A band takes a start edge, an end edge and one for each event between
  (`continueBesideObstacles`). Besides, `armObstacleHeldBy` runs for every box (`PageBreakingAlgorithm` 760) and scans
  the registry (`hasPending`, `firstHeldBy`).
- **Inherent or not:** the restart is inherent to the page's way. Its reach, to the end of the flow, is not: it is
  Apache's loop, which has no bound.
- **The bound:** (i) a windowed read: end the list read after an edge once it is a page or two past the page in
  hand, and go on from the last decided break; (ii) index the registry by holder, with a count of pending obstacles.
  - **(i) is new machinery, with no precedent in the code** (the review's correction, checked): the restart after a
    change of column width (`AbstractBreaker` 459-487) also calls `getNextBlockList` and reads to the flow's end.
  - **(i) isn't sound yet.** It must handle a list end that isn't the flow's end (the last-page master, the footnote
    flush, column balancing), keeps longer than the window, a decided break inside a table, and total-fit's moves
    (page breaking has no first-fit path, so a windowed list may break pages differently). So it is phase 0c, a CR
    of its own, gated at 0 movers on documents with obstacles.
  - **(ii) is cheap** and is phase 0b, with the profile that says which term dominates. Acceptance: CR-093 §10's 100, 200 and 300 pages grow linearly, within
  1.5 times the plain run.
- **The local way costs nothing of this kind.** A cell or region laid twice (§4.3) is twice that cell or region.

### 6.2 The restart path

Items 90, 91, 98, 99, 110, 113 and 124 of §6.6 all came from edges and restarts, several of them silent losses in
released renderers. Phases 1 and 4 go through that path. For each: the control gate first, CR-075's content-loss
check on the candidate, and a Fable review of the design as CR-050, CR-081 and CR-093 had.

### 6.3 The running height in a cell

A paragraph's top in its cell is taken from the elements before it. Spaces between blocks are resolved over the list
afterwards (`SpaceResolver`; Word mode's larger-of rule), so a band may be placed a space out. To be tested against
Word's probes at phase 3, to 0.5pt.

### 6.4 Divergence from Apache FOP

- **Where the code goes:** `TableCellLayoutManager`, `StaticContentLayoutManager`, `BlockContainerLayoutManager`,
  `PageBreaker`, `PageBreakingAlgorithm`, and the area tree for phase 5. The first two are Apache's and little
  touched by the fork so far; every merge from Apache's main (CR-009, CR-027, CR-030) will meet them.
- **Kept small:** the context and its rules in new classes; `WordLineLayoutManager`, which is the fork's own, does
  the asking; Apache's classes get a lookup and a registration each.
- **Nothing to offer upstream:** Apache has no obstacles. `fo:float` under `fo:table` stays unimplemented there.

### 6.5 Two mechanisms for one float

A narrow text-anchored table may be an `fo:float` (when it must split) or an obstacle (when it fits). docx4j can't
know which at writing time. Until the fork can split a both-sided table, either docx4j keeps a guard, or the fork
chooses between two forms docx4j writes (§9, decision 5). This is the design's weakest point.

### 6.6 Word's rules where they are thin

Rules 6 and 24 are each read from one document or contradicted, and `w:tblOverlap`, a row split in a band and a band
moved by its own wrap are unmeasured. Phase 0 exists for them. The fork has twice built a rule Word then contradicted
(CR-050 §16; the register's lesson of 2026-11-07).

### 6.7 Risks the review found missing

- **The oracle is mixed:** the bench documents are Word for Mac's; the table probes of October are Windows'.
- **`fo:float` and obstacles on one page:** one intrusion state and one `handlingFloat`; `armObstacleHeldBy` marks an
  obstacle started while a float is on (`PageBreakingAlgorithm` 998-1002). Phase 4 keeps both alive.
- **Several columns and changing page widths:** docx4j must keep today's forms there. Who enforces "single-column
  first" isn't said: docx4j's writer, or a guard in the fork.
- **CR-018's measuring pass:** a wrapped header's height depends on line breaks that can differ by page (a page
  number's width; first, odd and even headers).
- **Paint layers:** moving areas out of a cell changes their clip and the reading order. 83a0cec5ca's second cause is
  the exact row's clip.
- **Until phase 3:** a cell's `fox:wrap` container adds an entry to the page's registry at each re-read of its row
  group (`register` dedups on the manager, and a cell's managers are made again, `RowGroupLayoutManager` 106-107).
- **Right-to-left cells:** `Obstacle` is left-based.

## 7. Not measured

The review's map of probes to phases replaces the first list. The numbers are the first draft's groups, run as
round floats0; A to J are the review's additions, run as round floats1. A4, 72pt margins, mode 15, 12pt single
filler, both Words unless stated. **Both rounds are read on both Words; §12 has what they show.**

| phase | probes |
|---|---|
| 1 | A |
| 2 | 6, I, J |
| 3 | 3, B, C (the cell variant), D, I |
| 4 | 4 with G, 5, 7, 9 with F, C, E |
| 5 | H |
| 6 | 8 |

**Not needed for phases 1 to 4:** group 2 (a page-anchored frame taller than its room) and group 5's two-column
variants.

**floats0's groups:**
1. A full-width square box at a paragraph offset, its foot short of, at and past the body's foot. Replaced by A.
2. A page-anchored frame taller than the room below it. Not needed for phases 1 to 4.
3. Item 114's P1 to P5: a square picture in a cell's first paragraph, left and right, its text longer and shorter;
   the same as a floating table; anchored in the third paragraph at positive and negative offsets; `layoutInCell` 0
   and 1 at modes 14 and 15; a row split inside the band.
4. Two floating tables in one cell and in the body, same side and opposite, `w:tblOverlap` absent and `never`.
5. A negative `tblpY` at -30 and -90pt, on a page's first paragraph and mid-page, narrow and full-width. Its
   two-column variants aren't needed for phases 1 to 4.
6. A header whose square picture spans several of its paragraphs, with a line that has no room, and one starting
   above its paragraph; a VML picture with `w10:wrap` in a header's cell.
7. Empty paragraphs, indented and not, beside a table leaving 5, 20 and 40pt. Extended by D.
8. Diamond and L-shaped wrap polygons, tight and through, both sides and one, beside exact-pitch lines.
9. A tall, unsplit page-anchored table at `tblpY` 114pt on a landscape page (1587a40694's 23.4pt). Extended by F.

**The additions:**
- **A. The foot rule.** The anchor's top 300pt above the body's foot.
  - Objects, each 140pt tall: a full-width `wrapSquare` both-sides text box; the same 150pt wide at the left; a 150pt
    square picture; a `w:tblpPr` text-anchored table; a `w:framePr` with wrap around.
  - Placed from the paragraph so that the foot overshoots by 46pt, at offsets 0, 20, 100 and 266pt.
  - The full-width box again with a 72pt bottom margin and a one-line footer, then 14pt and a four-line footer.
  - Read: the anchor's page, the object's top and foot, and what stops it: the stated margin, the measured foot or
    the paper's edge.
- **B. A nested floating table's origin.** A one-row table with a 250pt cell holding P1, P2, a nested table (100pt,
  three rows, `horzAnchor="margin"`, `tblpY` 780) and P3 of five lines. `vertAnchor` page, margin and text. Again
  with the nested table first in the cell, and at 239pt wide. Read its top from the cell's top and from P3's, the
  lines beside it, the row's height.
- **C. A table beside a band.** An in-flow table of 100 and of 200pt right after: a 150 by 100 square picture at the
  left; a floating table leaving 144pt (the control); the same pair inside a cell. Read the table's x and top.
- **D. The empty line's threshold.** Beside a floating table and beside a square picture leaving 0, 1, 6.7, 10,
  13.45, 18, 20 and 40pt: ten empties plain, with a first-line indent of 720 and a right indent of 352, and with a
  24pt mark; then a one-word paragraph. Read the y of the text after.
- **E. `tblpY` above the measured body top.** A three-line header (the body's top about 100pt); a page-anchored table
  at `tblpY` 46 and 120pt, and with `vertAnchor` unstated; first in its section, and after a break-only paragraph.
  Read the row's top.
- **F. For group 9:** no header against a header; tracked rows against none; both Words.
- **G. For group 4:** 100pt against full width; tracked-inserted rows against plain; adjacent against an empty
  paragraph between; equal against different `tblpY`.
- **H. Paint order.** A `behindDoc` picture and an in-front white-filled text box over a shaded paragraph, a later
  shaded cell and header text; two overlapping shapes whose `relativeHeight` reverses document order. Read from
  rasters.
- **I. A band moved by its own wrap.** In a cell and in a header: a square picture anchored in P3 at -40pt, at the
  left, where narrowing P2 adds a line. Read the picture's top against P3's.
- **J. Both sides in a region.** A header picture centred, 150pt each side. Are the header's lines set in two
  segments?

Not in any phase:
- d9b54326f3 (51 points): a row's last empty line at the foot, a break-only paragraph, then a page-anchored table.
  Two readings, not separated (register, ndb1 D, L).
- A text box's own text round a float anchored in it (the fourth context of §4.1). No document in the triage.
- A footnote beside a band (CR-094 §6).
- Framed table rows (register framed-row-positioned-table, 61e3967518).

## 8. What stays docx4j's

- **Reading Word's markup into a rectangle:** the anchor, the cell's origin (rule 15), the mode's rules (`tblpX`
  below mode 15, the distance below in mode 15, `layoutInCell`), the effect extent, the distances, the side rule,
  `behindDoc`, `relativeHeight`, the wrap polygon.
- **Choosing the form** per capability, and every form it writes today for Apache FOP.
- **Dropping what Word ignores:** a shape wholly in a side margin takes no room (rule 12; 3cb3ce78a0, d94268aa8a);
  from mode 15 docx4j still reserves a margin-only header shape (CR-093 §10).
- **docx4j alone, no fork work.** Done today, docx4j 39c946e1b (gate x808/x809 on r151, three movers, all toward
  Word): a negative `tblpY` on a table opening the flow (9696c5a86b, median dy 59.21 to -0.04pt; 1fac2eb255, 39.65 to
  3.75pt) and a page-anchored opener's offset from a measured header's foot (e11fc429b2). Still to do, about 310
  points by the ledgers' fix layers:
  - 1d80defeab (42.8): a nested floating table's offset from its cell's top and its order in the cell;
  - 95505e5cea (39.7): the zero-height wrapper for empties beside a float, whatever their indents;
  - 0354a8143c, d94268aa8a, 3cb3ce78a0 (65): the obstacle form in place of the float spacer, and no room for a
    picture outside the column;
  - picture-line-height-on-wrapped-line (d5f6c20be1, 54): the block's line height raised for an inline picture's
    line applies to every line of the paragraph. Not a float;
  - frame-leading-empty-paragraphs-left-in-flow (584d80b6b1, 47): a frame's leading empty paragraphs left out of its
    group, and its border drawn per paragraph;
  - header-behinddoc-shapes-z-order-reversed (42148810f2, 18): the header's anchors written in reverse order;
  - marking a header's wrapped picture for `static-content-wrap` as its frames are (28edf41599's first step, on the
    released capability);
  - VML pictures' `w10:wrap` read as a wrap (3cccdeb956's first step).
- **The probes, the goldens, the gates, the register's entries and §6.6's items.**

## 9. Decisions for Jason

The recommendations are this draft's and the review's (§11); none is decided.

1. **Whether to file this, and as what.** Recommended: file it as PROPOSED, as the design, with each phase a CR of
   its own when ordered. The review agrees it can be filed so.
2. **The order and the splits** (§5). Recommended: 0a and 0b now; phases 2 and 3 without waiting for the bound;
   phase 1 on its four preconditions (probe A read and rule 6 reconciled with the deferral; item 124's fault 2 fixed,
   or bands ending at the foot left out; the cost profiled and the registry indexed; docx4j's r151 trial); 0c as its
   own CR; then CR-093 and phase 4.
3. **The probe rounds** (§7). Done: floats0 and floats1, both Words, read 2026-12-15 (§12).
4. **A review of each phase's design before its build,** as CR-050, CR-081 and CR-093 had. The design as a whole has
   had one (§11).
5. **A text-anchored table that must split** (§4.4, §6.5). (a) docx4j keeps writing `fo:float` for all text-anchored
   tables until a split obstacle exists; (b) the obstacle form, falling back to the flow; (c) the fork learns to
   split a both-sided table. **Recommended now: (a).** The first draft recommended (b); the review showed it would
   lose the anchor beside the table's continuation, which `fo:float` with CR-034 gives today (float-foot-crossing,
   cases 1 and 2).
6. **The local way in Word mode only** (§4.3). Recommended: yes, as CR-087.
7. **CR-093.** Recommended: it stays its own CR and document, and is treated as a phase of this design, after the
   bound (0c), sharing the record of a region's shapes with phase 2 (§5, "CR-093 and this design"). One adjustment
   to the coordinator's wording: the record isn't made by whichever comes first; CR-048's `RegionShapes` is its
   start, and both extend it.
8. **Paint order** (§4.7): the fork's layers, or docx4j's ordering alone where it reaches. Recommended: docx4j's
   ordering now, the layers when a second document asks.
9. **Which line it goes to.** Recommended: release `2.12-docx4j.4` first, and build this on the next line.
10. **Item 114** ("neither for now", 2026-12-11): whether phase 3 reopens it (§5).
11. **Phase 4's form:** one container that changes mode, or two forms chosen at arming (§4.4). Recommended: neither
    yet; decide after probes C, E, F and G.
12. **The docx4j-only list** of §8: order it apart from this CR; it needs no fork drop.

## 10. Sources read for this draft

- Fork: `docs/developer/change-requests/` CR-023, CR-024, CR-034, CR-050, CR-072, CR-077, CR-079, CR-081, CR-087,
  CR-093, CR-094 (heads, and the sections cited); `layoutmgr/Obstacle.java`, `ObstacleRegistry.java`,
  `PageBreaker.java`, `PageBreakingAlgorithm.java`, `PageSequenceLayoutManager.java`,
  `BlockContainerLayoutManager.java`, `BlockLayoutManager.java`, `FlowLayoutManager.java`, `AbstractBreaker.java`,
  `inline/WordLineLayoutManager.java`, `fo/flow/Float.java`, at `2.12-docx4j.4` 6fe9f9467. The bodies cited by line
  were read on 2026-12-15. Not traced: the area tree (phase 5), `TableCellLayoutManager`'s element list (the cell's
  growth), `MeasuredExtents.reach`, and how an empty line is measured beside a band.
- The fork session's sizing of item 114: `~/fop-session-tools/2026-12-11-cell-wrap/README.txt`.
- Enterprise: the register's causes named in §2; CR-001 §6.6 items 8, 10, 11, 12, 63, 114, 124.
- docx4j: CR-032 §0, §4.1, §4.6; `docx4j-export-fo/docs/word-layout-rules.md` §6.8 and its FOP limits.
- The bench: `bench-r151/merged-causes.tsv`, `look/clean-gap.tsv`, `triage52/ledger*.tsv`;
  `bench-c48cc4dec/triage168/ledger*.tsv`, `rules-pass/rules*.tsv`.
- Nothing was rendered, built or run for this draft.

## 11. Independent review, 2026-12-15

A fresh Fable 5.2 agent, started by docx4j-76 at Jason's request ("a review by an agent that didn't write it"), read
the draft as revised at 05:40, the fork's tree at 6fe9f9467, the register, Enterprise §6.6 items 114, 123 and 124,
CR-093 §9 and §10, docx4j CR-032 §3, the rules' §6.8 and §9.1, and the ledgers. It ran nothing. The full text is
`~/claude-scratch-archive/docx4j/floats-cr-20261215/review-independent.md`. Its verdict: **the hybrid holds, and the
draft can be filed as Proposed** after the corrections below. Each point was checked here before it was taken.

**Code claims that don't hold:**

| finding | checked against | response |
|---|---|---|
| `FLOAT_MIN_ROOM` is already off on the fork | docx4j `TableWriter` 372-390, 663: `WORD_MIN_ROOM` (1pt) under `floatsOnAnyRoom` | accepted: §3's rule-7 row, §4.4 |
| the cost bound's precedent isn't there | `AbstractBreaker` 486: the column-width restart calls `getNextBlockList` too | accepted: §6.1; the bound is phase 0c |
| §1's cell row contradicts §4.3 | `TableStepper` 226, `RowGroupLayoutManager` 106-107 | accepted: §1, §6.7 |
| `z-index` isn't bound on `BlockContainer` | `fo/flow/BlockContainer.java` 82, commented out | accepted: §4.7 |
| a region's list is `LocalBreaker`'s | `StaticContentLayoutManager` 79-81 throws; `LocalBreaker` 93-107 | accepted: §4.3 |

**Word's behaviour** (the review's section 2):

| finding | response |
|---|---|
| rule 6 contradicted by rule 5's own document (blocking for phase 1) | accepted: the register's 2b479f55f8 entry has the box ending at 770, past the foot. §2.1; probe A; phase 1's preconditions |
| rule 8 contradicted (44b94a5161) | accepted: §2.1; probe D; §4.4 |
| rule 13 over-read; conflicts with float-gap-tables | **accepted in part.** The rule is what rq12 to rq15 measured for a shape, and it stays. float-gap-tables is a table beside a floating table, and the fork has that rule for obstacles already (`PageBreaker` 1362-1369; rules §6.8). What changes is the scope: it isn't a floating table's rule, and phase 4 must keep fits-beside. §2.1; probe C |
| rule 24 misses float-gap-tables | accepted: overlap restated as measured twice. §2.1 |
| rule 4 contradicted in e11fc429b2 | accepted: its ledger row has the other tables at 67.7 to 68.2. §2.1; probe E |
| rules 15, 16, 18, 7, 10 rest on one document, one object or one probe | accepted: §2.1; §4.6 for tight's gaps |
| which Word: rules 12, 13, 14, 20 Mac only; rules 6, 15, 19 on Mac bench documents | accepted, with one correction: rule 20's rf06 and rf09 and the 20 regionobst probes are both Words (CR-093 §1); regionobst2 is Mac only. §2.1; §6.7 |
| rule 15 omits mode 14 | accepted: §2.1 |

**The design:**

| finding | response |
|---|---|
| one geometry class for two drivers | accepted as a condition: §4.3 |
| the local way has no block-level rule | accepted: §4.3; phase 3's scope and days |
| per-line segments exist nowhere; take them out of phase 2 | accepted (`WordLineLayoutManager` 4627, 478): §4.3, §5; probe J |
| the running height must run through the tree | accepted: §4.3; phase 2's days raised to 6 to 9 |
| cell growth works through `computeRowHeights`; five things to settle | accepted (`RowGroupLayoutManager` 141-176): §4.3 |
| the restart bound isn't sound yet | accepted: §6.1; phase 0 split into 0a, 0b, 0c |
| two forms duplicate content (blocking for phase 4); evaluate one container that changes mode | accepted as an open choice: §4.4; decision 11. Kept from the trace: the mode change is new code in `BlockContainerLayoutManager` as well |
| decision 5 (b) regresses float-foot-crossing cases 1 and 2 | accepted: the recommendation is now (a) |
| a page's first paragraph is layout's to know | accepted: §4.4 |

**The phases:**

| finding | response |
|---|---|
| the fork's points are about twice what the sources support (blocking) | accepted: the ledgers' fix layers read again (1d80defeab, 28edf41599, 49fe5bd42a, 854e54d0d4, e11fc429b2 and 1fac2eb255 are "docx4j"), and 39c946e1b's gate. §5: about 120 to 150 firm |
| split phase 0; phases 2 and 3 needn't wait for the bound; phase 1's preconditions | carried into §5 and decision 2 as recommendations |
| phase 3 reopens item 114's "neither for now" | accepted: §5 names the decision and what has changed; decision 10 |
| phase 3's days assume work phase 2's didn't include | accepted: both raised in §5 |
| phase 4 "design open", none of its points credited | accepted: §5 |

**Risks missed:** all seven taken into §6.7.

**Probes:** the review's map and its additions A to J replace §7's list.

**Disputed:** nothing outright. Two points are taken with a difference, both above: rule 13 is scoped, not withdrawn;
and rule 20 is not Mac only.

**Left to a phase:** the sizes of the tree-wide top, block-level placement and the segment rework (before phases 2
and 3 are ordered); the windowed bound's design (0c); phase 4's form.

## 12. Phase 0a's readings, 2026-12-15

docx4j-76's amendment. Rounds floats0 (79 probes, §7's groups 1 to 9) and floats1 (61 probes: the review's A to J,
and floats0's open items) were run on Jason's word and read the same day, on Word for Mac 16.115.3 and on Word for
Windows 16.0.20326.20440 (the C2255). The readings, probe by probe, are in docx4j's
`docx4j-layout-fidelity/tools/word_float_probes.py` docstring at db278ef1c (VERSION_17_3_9, unpushed). The PDFs and
readers are in `~/claude-scratch-archive/docx4j/floats0-20261215/` and `floats1-20261215/`
(`{mac-pdf,win-pdf}/read.txt`; each round's `mac-vs-win.txt`). Nothing here is ordered to build.

**The two Words agree on every probe.**
- floats0: 3030 reader lines a side, each on the same page. Baselines are within 0.30pt (fz01), starts within 0.21pt
  (fz60), shapes within 0.24pt (fz14) and line ends within 0.57pt (fz62).
- floats1: the page counts, line texts and shape counts are equal, with baselines within 0.30pt, starts within 0.26pt
  and shapes within 0.24pt.
- So §2.1's "a Mac difference" for 1587a40694 is not borne out. Three things stay unexplained on either Word:
  1587a40694's raised table, e11fc429b2's tables below the body's top, and 6705's empties in 13.45pt.
- Windows's re-saves add a VML fallback to each shape and drop `tblpPr` defaults. Two adjacent floating tables with
  one `tblpPr` are joined into one `w:tbl` on open (fz34, fz127; and fz130, where the second's rows are tracked
  insertions, which stay tracked). fz131 and fz132 (`tblpY` 0 against 20) stay two tables. floats1-inline (fz125,
  fz126 and fz130 with the markup inline) places every word as the save does.

**The findings, by §7's group.**

1. **The foot rule (rule 6; probe A).** A wrapped shape or picture pushed past the body's foot is moved up to end on
   the body's foot. If the moved box then meets its own anchor's line, the anchor takes the next page and the box is
   placed from it there (fz69, fz09, fz80, fz81).
   - The foot is the measured one: under a four-line footer, 747.9 (fz89).
   - Not moved:
     - unwrapped boxes (fz10);
     - page-placed boxes (fz12);
     - everything in mode 14 (fz11), except fz72, which goes to the paper's foot;
     - text-anchored tables, which split at the foot (fz86);
     - text-anchored frames (fz87).
2. **Frames.** A page-anchored frame that runs past the paper is moved up to end on the paper's foot (fz15). One past
   the body's foot isn't moved (fz14).
3. **In a cell (rules 15 to 17; probe B).** Shapes and nested tables wrap the cell's text.
   - `layoutInCell` 0 is still placed in the cell in mode 15. In mode 14 it is placed on the page (fz26 to fz29).
   - A shape across the foot moves the whole row to the next page in mode 15 (fz30, fz32), and in mode 14 too for
     fz30's shape and fz31's nested table (fz115, fz116). Only fz32 at mode 14 (fz117: a shape 80pt below its anchor)
     splits the row, with the shape moved up to end on the foot (689.4 to 769.4).
   - A nested table's page or margin `vertAnchor` counts from the cell's top (fz90 to fz95).
4. **Pairs of floating tables (rules 21 to 24; probe G).** They may overlap, unless `tblOverlap` is `never` on either,
   which moves the second clear (fz36, fz110, fz111). In a cell they never overlap (fz41).
5. **A negative `tblpY` (rule 2)** goes into the top margin, as far as the paper's top (fz43 to fz48).
6. **Headers (rules 4, 19; probe E).**
   - A header's shape narrows only the lines beside it (fz49, fz50, fz112).
   - A table's `tblpY` with `vertAnchor` unstated counts from the stated top margin, not from the body's top as the
     header moved it (fz121, fz122). With `vertAnchor` page it counts from the page (fz119, fz120).
7. **Empty paragraphs (rule 8; probe D)** need 18pt beside an object, as a word does, whatever their size (fz106 to
   fz109; fz54 to fz59).
8. **Polygons (rule 10).** The wrap takes the polygon's widest point over each line's band, plus 9pt (fz60 to fz64,
   fz113, fz114).
9. **Page-anchored tables (probe F).** A table from `tblpY` 114 on Letter landscape splits at the body's foot and
   continues at the top of page 2 (fz65 to fz67, fz123, fz124).

**The review's other additions:**
- **C. In-flow tables after a band (rule 13):** set beside a picture or a floating table where they fit (fz98 to
  fz105).
- **H. Paint order:**
  - a later paragraph's or cell's shading covers a `behindDoc` picture;
  - front shapes cover the header's text;
  - among front shapes the higher `relativeHeight` is on top, and the same holds `behindDoc` in a header (fz133 to
    fz137).
- **I. Self-moved bands:** a picture placed 40pt above its paragraph stays 40pt above where that paragraph would be
  without it, in a cell and in a header (fz138, fz139).
- **J. Both sides in a region:** a header picture mid-column splits the lines into two segments (fz140).

**The fork session's reading of what this changes.** These are notes for the phases' designs; nothing is decided.
- **Phase 1:** probe A is read, which was one of its four preconditions.
  - Word takes the move up first. Its second branch, the anchor and the box together to the next page, fires only
    where the anchor's own line falls in the moved box's band (fz69, fz09, fz80, fz81).
  - Where the anchor's line stays above the moved box, the anchor keeps its page and only the box moves up to the
    measured foot: fz68 (the anchor at 648.6, its line at 660.0, the box at 669.9), fz07, fz08, fz82 and fz83.
  - The fork's paragraph-anchored deferral (`PageBreakingAlgorithm` 1115-1140, from float-foot-crossing) fires
    whenever the band would cross the page's foot, provided the box isn't at the page's top and the band fits a page.
    It never asks about the anchor's line, so it defers those cases where Word doesn't.
  - So phase 1 adds the move up (branch 1) and narrows the deferral to branch 2's trigger: a line, the anchor's
    included, that meets the moved band goes below it as any line does. §4.2's conflict is a missing case and an
    over-wide trigger, not a contradiction. (Read with docx4j-76, 2026-12-15.)
- **Phase 2:** J shows Word sets a header's lines in two segments. §4.3 took segments out of phase 2 pending J, so
  their sizing is now wanted before phase 2 is ordered. I answers §4.3's open question: the band doesn't follow its
  holder when the wrap moves it.
- **Phase 3:** §4.3's "a row broken inside a band" is answered for a shape across the foot, in mode 15: the whole
  row goes to the next page. Mode 14 mostly does the same (fz115, fz116). Only fz117 splits the row, with its shape
  moved up.
  - docx4j-76's guess, not measured: mode 14 moves the shape up where it still lies within its row once moved.
    fz115's 200pt shape would start at 569.9, above its row's top at 634, so that row goes whole.
  - One probe would settle it: fz117 with the shape taller than the room between the row's top and the foot.
- **Rule 4:** a page-anchored table counts from the page, as rule 4 has it (fz119: 45.8, over the header's lines;
  fz120: 120.0). Word reads an absent `vertAnchor` as margin, so it counts from the stated top margin, 72, not from
  the body's top as a header left it (fz121: 117.8; fz122: 192.0). e11fc429b2's other tables (§2.1) stay unexplained.

## 13. Phase 0b's profile, 2026-12-15

Run by the fork session on Jason's word ("do CR-096 phase 0b"). Tools, FOs, logs and recordings:
`~/fop-session-tools/2026-12-15-cr096-0b/` (`gen.py` the FOs, `TimeFo` the timer, `CountFo` the element counts,
`jfrcat.py` and `jfrsum.py` the profile's readers). Nothing built.

**The reproducer** is plain XSL through FOP's own layout, so the profile needs no docx4j. It is CR-093 §10's documents
(docx4j-76's `a1_docs.py`) written as FO: A4, 72pt margins, Helvetica 12pt on 16pt lines, one-line paragraphs, no
forced breaks, widows and orphans 1. In each page's fifth paragraph a fixed `fo:block-container` with
`fox:wrap="square"` at page y 400 to 450, 451pt wide (wide) or 100pt at the left (narrow), in a zero-height wrapper as
docx4j writes it. The plain runs are the same text without the containers. Every page has its band (the shape's label
on each page; wide's lines go below the band, narrow's four lines beside it from x 172). Renderer r152, the `.4` head's
core (ae646549d); JDK 21.0.12.1, this machine; the median of three in one JVM after a warm-up, 600 pages one run.

**The square law holds in FOP's own layout:**

| pages | plain (wide's text) | wide | plain (narrow's text) | narrow |
|---|---|---|---|---|
| 100 | 0.16s | 0.57s | 0.11s | 1.10s |
| 200 | 0.21s | 1.95s | 0.24s | 3.91s |
| 300 | 0.30s | 4.27s | 0.38s | 8.86s |
| 600 | 0.65s | 15.96s | 0.76s | 35.88s |

The extra is 0.043 to 0.044 ms times the pages squared with a wide shape and 0.094 to 0.098 ms with a narrow one, the
same at 300 and 600 pages. docx4j's (CR-093 §10) are 0.13 and 0.29 ms: the same law and the same ratio between the
shapes, with Word mode's dearer line breaking.

**The re-read, counted** (an element-list observer, `CountFo`; the breaker's lists are one a pass):

| document | page-breaking passes | elements in the breaker's lists | block-container lists |
|---|---|---|---|
| plain, 300 pages (narrow's text) | 1 | 25,802 | 0 |
| narrow, 300 | 601 | 7,946,402 | 180,000 |
| wide, 300 | 301 | 3,714,902 | 90,300 |

- Narrow takes two edges a page (the band's top and its foot), wide one. Each pass after an edge reads the flow to its
  end: on average half the flow, 308 times the plain run's elements in all for narrow.
- The inline elements are not collected again: the line manager keeps them (13,200 paragraph lists: the 12,900
  paragraphs and the 300 shapes' labels, once each). But every paragraph's lines are broken again, and every
  `fox:wrap` container in the rest of the flow is laid out again in each pass (300 containers times 600 passes).

**The profile** (JFR, settings `profile`, the main thread's samples, each sample in one category by its stack):

| run | the re-read | the first read | page breaking | areas | other | the registry, across them |
|---|---|---|---|---|---|---|
| narrow-100 | 82.7% | 8.1% | 3.0% | 4.1% | 2.0% | 5.1% |
| narrow-200 | 92.0% | 2.2% | 1.2% | 4.0% | 0.6% | 3.7% |
| narrow-300 | 92.0% | 1.6% | 1.3% | 4.5% | 0.6% | 5.0% |
| narrow-600 | 93.2% | 0.6% | 1.1% | 4.7% | 0.3% | 5.8% |
| wide-300 | 92.4% | 3.4% | 1.3% | 1.1% | 1.7% | 1.4% |
| wide-600 | 95.2% | 1.5% | 2.1% | 0.5% | 0.7% | 2.1% |
| docx4j narrow-300.docx, docx to PDF | 78.1% | 0.4% | 0.5% | 3.1% | 18.0% | 1.7% |

- "The re-read" is everything under `PageBreaker.handleFloatLayout`'s `getNextBlockList`: the flow read again after
  an edge. Its largest parts are the lines broken again (`LineLayoutManager.createLineBreaks` about 48%; under docx4j
  `WordLineLayoutManager.findOptimalBreakingPoints` 46%), the layout managers' child walk and `reset`, and the
  break-before check of each block.
- The page-breaking passes themselves cost about 1%: each ends at its edge. The waste is the elements collected past
  the next edge, which the next restart throws away.
- docx4j's run is docx-to-PDF through fs9's harness on r152 (docx4j-76's `a1-in/narrow-300.docx`); its "other" is
  docx4j's conversion to FO. FOP's layout is 82% of the run, and the re-read 95% of that.

**Where the registry's time goes** (narrow-300; narrow-600 alike):
- `deferUnreadAnchoredBands` → `startedHolderOf`, 3.6% (4.3% at 600): at each foot's edge it walks the list from the
  edge to its end, so its length is the re-read's. `startedHolderOf` returns at once for a box that is not a
  block-container's, so the walk, not the registry's size, is the cost. It is bounded with the re-read, not by an
  index.
- `armObstacleHeldBy` → `firstHeldBy` and `hasPending`, 0.6 to 1.5%: the registry's own linear scan, every box of
  every pass against every obstacle not yet started. This is what an index by holder removes.
- `registerObstacle` → `register`, 0.1 to 0.7%.

**What it settles (§6.1's acceptance):**
- The re-read dominates at every size, with both shapes and under docx4j. The index alone, (ii), can take at most
  the registry's share, 1.4 to 5.8%, and the larger part of that is the re-read's reach again. narrow-300 would go
  from about 8.9s to about 8.4s at best, where 1.5 times the plain run is 0.56s. **The index cannot meet the
  acceptance; the bound is 0c, the windowed re-read.**
- The index still matters after 0c. With the reach bounded, the registry's linear scans (each box of a pass against
  the obstacles not yet started, each registration against the registry) are the terms of this profile left growing
  with the square, small but not bounded by a window. So it goes with 0c or after it.
- **An estimate, not measured:** a window of two pages after each edge would collect about 600 times 172 elements,
  about 103,000 against 7.9 million, for narrow-300. At the measured cost, about 1.1 µs an element read again (8.5s
  over 7.9 million), that is about 0.1s over the plain run's 0.38s, within the 1.5 times. 0c's open questions (§6.1,
  (i)) are untouched by this: the list's end that isn't the flow's, keeps longer than the window, a decided break
  inside a table, and total-fit's moves.
- **For 0c's sizing:** the line breaking and the containers are what a pass redoes; the inline collection is already
  kept; a pass's page breaking is cheap. So the window's saving is the collection past the next page or two. Whether
  a list may end there without moving a break is the question to size.

**Not done:** the index (§5's 0b, second half) is not built, and `fop/CR-098` is not opened. Building it now, alone,
with 0c, or after 0c, is Jason's (§9).

## 14. docx4j's phase-1 trial, 2026-12-15

docx4j-76's amendment, from its message of 2026-12-15, run on Jason's word in its session ("start the phase-1 trial
for CR-096"). These are local renders on r152's three jars with the vm-common faces, so they are indicative, not a
gate. Files: `~/claude-scratch-archive/docx4j/cr096-phase1-trial-20261215/` (`probes-summary.txt` and
`bench-summary.txt`, Word against the switch off and on; the renders with their FOs and readings). docx4j's switch is a
worktree commit, 792cd138b, not merged: the property `docx4j.convert.out.fo.floats.wideBoxAsObstacle`, off by
default. With it on, a wide square-wrapped box at a paragraph offset is written as an anchored `fox:wrap` obstacle, with
nothing reserved. It needs `obstacles-in-the-line` and `anchored-drawing-band`.

It confirms §12's reading, with two additions. The fork session checked the three code references against
`PageBreakingAlgorithm` at the `.4` version commit 2935a3b75: line 998 (`first`), 1073 (the band wholly past the foot)
and 1114 to 1124 (the deferral's three terms), and `deferredObstacle` (260) is a single field.

**(a) The move-up is missing, in three situations:**
1. **The band crosses the foot, and its offset plus height is at least a page** (fz04, fz05, fz70, fz71). The
   deferral's third term (1123-1124) fails, so the band starts in place across the foot (699.9 to 799.9), and the lines
   below it go to page 2. Word moves it up to 669.9 to 769.9.
2. **The band is wholly past the foot** (fz06, fz07, fz08, fz72; bench 854e54d0d4). Line 1073 returns before
   anything, so the band is ignored and the box is painted where it lands, off the body (fz07: 818 to 947). §12 didn't
   name this case.
3. **The band crosses the foot and fits a page.** The deferral takes these instead: (b).

**(b) The deferral is too wide.** 1114 to 1124 never ask where the anchor's line is.
- In fz68, fz82, fz83, fz84, fz85, fz88 and fz89, Word keeps the anchor on its page and moves only the box up; r152
  sends both to page 2. fz89's foot is the measured one, 747.9.
- Where Word does send the anchor over (fz09, fz69, fz80, fz81), r152 already matches.

**Mode 14: docx4j must mark the box, so `obstacle-keep-on-page` is needed.**
- fz11 (mode 14) is not moved. With the switch on, r152 already gives Word's layout, so a fork that moved every
  anchored band up would break it.
- fz72 (mode 14) is moved up to the paper's foot, and only when the box would pass the paper.
- So the marker needs a value per mode, or names the foot.

**What the move-up must mean** (mode 15, a wrapped, paragraph-placed drawing):
1. Where the band's foot would pass the measured body foot, the band is placed to end there. This covers a top already
   past the foot (1073) and any offset plus height (the third term).
2. Lines that meet the moved band go below it, as now.
3. The holder and the box go to the next page together only where the holder's own line falls in the moved band.

docx4j would write the marker only where Word moves the box. Unwrapped, page-placed, table and frame boxes are right
today without it (fz10, fz12, fz86, fz87).

**More than one box in a paragraph** (docx4j-76's own probes, not Word's):
- `first` (998) is false once one obstacle is armed, so a second box crossing the foot is never deferred, and it is
  drawn across the foot (to 815.9).
- `deferredObstacle` is a single field.
- Four boxes under a low anchor drew to y 1245.9, off the paper.

**The bench documents** (Word for Mac, target=mac):
- **63db0bebfc:** the switch takes it from 8 pages to Word's 7, every page's line count Word's (16 to 198 of 206
  lines within 1.5pt). The box is 20pt high, its anchor's space-before: docx4j's, or the measured foot; unresolved.
- **854e54d0d4:** needs the wholly-past-foot move-up, with the measured foot at 662.4. The switch gives 3 pages but
  leaves the box at 678.7 to 819.2, off the 792pt page.
- **49fe5bd42a:** the switch takes it from 9 pages to 4, where Word has 5. The boxes are right on pages 2 and 3, but
  page 3's next paragraph and table are laid over the four bands, where Word starts page 4. Not traced: the single
  deferred obstacle, or the table ignoring bands (§3, rule 13).
- **2b479f55f8:** unaffected.

**docx4j's own,** found on the way:
- A narrow square text box carries no `fox:wrap` (`w < 0.6 * col` gives none), unlike shapes and pictures.
- fz87's text-anchored frame ignores `w:y`.
- 854e54d0d4's 793pt box is drawn from x 72, where Word draws it from 0.

**Phase 1's preconditions** (§5), read here:
- probe A: read (§12);
- docx4j's trial: this section;
- item 124's fault 2: open (plutext/xmlgraphics-fop issue 1);
- 0b: profiled (§13), but the bound it names is 0c, not built, and the index isn't built either.

§5's order is phase 1 once all four are met, or earlier only with a cap on the body obstacles docx4j writes. The
switch adds body obstacles. Nothing is ordered.

## 15. Round phase1's readings, 2026-12-15

docx4j-76's amendment. Round phase1 (45 probes, fz141 to fz185), asked for by the fork session for phase 1 on Jason's
word ("any probe measurements you think necessary today, just do them"), run and read the same day on Word for Mac
16.115.3 and Word for Windows 16.0.20326.20440 (the C2255). The readings, probe by probe, are in docx4j's
`docx4j-layout-fidelity/tools/word_float_probes.py` docstring at f8727bd09 (VERSION_17_3_9, unpushed), with
`phase1.tsv` beside it. PDFs and readers: `~/claude-scratch-archive/docx4j/phase1-20261215/`
(`{mac-pdf,win-pdf}/read.txt` and `shapes.txt`, `mac-vs-win.txt`). docx4j's render of each with its switch
`wideBoxAsObstacle` on, on r153, FO beside PDF: `docx4j-on-r153/` (`obstacles.txt` lists every `fox:wrap` container).

**The two Words agree on all 45:** page counts, line texts, shape counts and colours equal; baselines within 0.30pt
(fz143), starts within 0.22pt, shapes and table shading within 0.22pt; line ends within 0.72pt (fz184), reported, not
held. Windows's re-saves keep every offset as written (a moved box's move isn't saved back) and add a VML fallback; in
mode 12 the Compatibility Checker stored the shapes as VML only, at the written offsets.

**The findings** (a paragraph-placed, wrapped box, mode 15 unless named; A4, the body's foot at 769.9):
- **P1, several boxes in a paragraph** (fz141 to fz146): every box whose foot would pass the body's foot is moved up
  to end on it, each on its own: boxes that fit stay, though a moved box then overlaps one (fz141); side-by-side boxes
  both end there, lines between them (fz143); a box crossing the foot, one crossing the paper and one wholly past the
  paper all go to 709.9 to 769.9, stacked (fz144). Run order makes no difference. The anchor stays on page 1 in all six.
- **P2, the anchor's spacing** (fz147 to fz158): a moved box ends on the foot whatever the space-before (0, 20, 40)
  and the space-after before it (0, 12). A box that fits counts its offset from the top of the anchor's space-before,
  not from its line. So 63db0bebfc's 20pt (§14) is not Word's foot. Where both spacings are set, the gap is the
  space-before alone, but every such probe has the before larger, so "the larger of the two" and "the before wins"
  are not told apart.
- **P3, what follows a moved band** (fz159 to fz161): the band is the page's foot for a table: one that doesn't fit
  above it goes whole to the next page (fz159), the rows that fit stay and the rest open the next page (fz160), and
  beside a narrow band all five rows are beside it (fz161; the next paragraph goes whole to page 2 by its own widow
  control).
- **P4, modes 12 and 14** (fz162 to fz173, both alike): the trigger is the paper's edge. A box past the body's foot
  but short of the paper isn't moved: it's drawn across the foot and the lines stop above its top (674.6, 703.9,
  733.2 for 10, 40 and 70 past). A box past the paper by 10 or 40 is moved up to end at the paper's foot, 741.9 to
  841.9. A box wholly between the body's foot and the paper's edge isn't moved, and the lines run as if it weren't
  there (to 762.5).
- **P5, keepLines beside a band at the foot** (fz174 to fz180, both modes): the band is page-placed, so never moved.
  The kept paragraph goes whole to page 2 at full width, never broken beside the band; a keepNext heading goes with
  it. A box anchored in the kept paragraph itself goes to page 2 with it, placed from it there, not moved up on page
  1 first, even in mode 15 (fz178, fz179). Without keepLines the paragraph breaks beside the band (fz180).
- **P6, footnotes** (fz181 to fz185): the body's lines stop at the note area's separator (711.3 for a three-line
  note, 608.8 for ten). The note's text doesn't wrap the body's shape; it runs through it at x 72. fz182: the last
  paragraph's three lines need 0.8pt more than the room, so with widow control it goes whole to page 2. fz184 (the
  shape raised to cross the note-reduced foot): one narrowed line beside it, the paragraph broken two and two.
- **Not read:** allowOverlap="0" (every shape says 1).

**r153 through docx4j** (switch on), against Word: 1947 of 2531 reader lines on Word's page within 1.5pt
(`~/fop-session-tools/2026-12-15-cr100/cmpround.py`). Its losses are the move-up's absence (fz143, fz147 to fz152,
fz159 to fz161: the anchor and box sent to page 2 by the deferral, or the band past the foot), mode 12 and 14's
deferral where Word keeps the box in place (fz162, fz168) and its band left past the paper (fz165, fz166, fz171,
fz172), P5's kept paragraph broken beside the band (fz174 to fz177, CR-098's open limit) and the notes (fz182 to
fz185). P2's fits group (fz154, fz155, fz157, fz158) is docx4j's reading of the anchor's spacing, its to check.

**For phase 1** (agreed with docx4j-76): a marker on the box, `docx4j:keep-on-page`, `body` for mode 15 and `paper`
for modes 12 and 14, written on paragraph-placed boxes only; no marker, no change; page-placed boxes never moved. It
takes P1, P3, P4 and P5's own-box rule (the holder placed first, the move-up on the page the holder lands on). P5's
kept paragraph beside a page-placed band and P6 stay CR-098's open limits. The design is `fop/CR-100`.
