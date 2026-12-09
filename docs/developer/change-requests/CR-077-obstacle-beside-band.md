# CR-077: Two obstacles anchored in one paragraph, on a page after their element list's first

- **Status:** BUILT on branch `CR-077-obstacle-beside-band`, stacked on `CR-076-lb15-quote-bracket` at 34cf936f9
  (fop/CR-076's gated head); not gated, not merged.
  - Ordered: by Jason here on 2026-12-09 ("trace cause 6 and record it, then fix item 110 (the square obstacles)"),
    after the trace he ordered first ("cut down shape (1) and trace it here").
- **Serves:** Enterprise CR-001 §6.6 item 110: ndb 008e54e6e2's two square-wrapped rules narrow every later line, its
  last three pages at half width and a page more than Word's.
- **Capability:** none. docx4j writes nothing new.
- **Upstream:** none; the fault is the fork's own (fop/CR-024 §11.8).
- **Registry:** `fop/CR-077`, in_progress.

## 1. The failure

docx4j-76's ndb2 triage (rank 16, cause 11; `~/fidelity-ndb/triage/ndb2-part-A.md`): ndb 008e54e6e2, mode 15.
- **Word:** one paragraph anchors two line shapes, `wp:extent cy="0"`, `wrapSquare bothSides`, side by side, their
  9pt sides covering 0 to 463.8pt of the 468pt measure. Nothing after them moves.
- **The fork:** from the rules on, every line through pp 5 to 7 is set between x 72 and 295.8, beside the right-hand
  shape's room: 47 lines and a page.

The cut (`~/fop-session-tools/2026-12-09-square-pair/`, README.txt; `cut/gen2.py`) reaches it in Word mode only, and
only where the pair leaves no 18pt segment, the band's top lies inside the anchor paragraph's line box, and the anchor
is on a page after its element list's first. The height does not matter (0.01, 6 and 40pt alike). r70 (`.1`), r103
(`.2`), r111 (`.3`) and r119 all have it.

## 2. The cause

The fork's own, fop/CR-024 §11.8 (several obstacles on a page), traced with a print overlay (`-Dtrace.sq=true`):
1. **On the list's first page** `scanObstaclesOfFirstPage` arms both obstacles before the walk. They clear the column
   together, and the lines go below the band. Right.
2. **On a later page** each obstacle is armed only when the walk reaches its box. The right one, first in the FO, is
   armed against the 468pt column (intrusions 0 and 244.2pt). Its band begins inside its holder's line, so the edge is
   taken before the holder; `startObstacle` sets the intrusion adjustments to 0 and 244.2pt and handles the band as a
   float.
3. **Fault (1):** the list read again from that edge begins at the anchor paragraph, and its first box holds the left
   obstacle. That list's algorithm handles no float of its own (it knows only the band's foot), so it arms the
   obstacle as a fresh first one, its column `pslm.getCurrentColumnWidth()`: 468 less the adjustments, 223.8pt. Its row
   in the page's set carries that width, and `activeObstaclesAt` measures the segments with the last row's width.
4. **Fault (2):** at its edge `continueBesideObstacles` finds both rows clearing, clears to the band's foot 0.01pt
   below, and finds nothing active there. It calls `handleEndOfFloat` without setting the adjustments back; only the
   end-edge path in `handleFloatLayout` does that, before it comes here, and this is a start edge. So 0 and 244.2pt stay
   on for every later list, until a forced break (`endFloatAtForcedBreak`).

Fault (1) shows on its own where the pair leaves a segment: a left obstacle 100pt wide and 40pt tall leaves 114.5pt
between them. On page 1 the band's lines go in it; on page 2 they ran from the left obstacle's room to the column's
end, over the right obstacle, its row dropped from the segments the narrowed width computed.

## 3. The fix

- **`PageBreakingAlgorithm.armObstacleHeldBy`:** an obstacle anchored in its paragraph is measured against its
  column's own width, `getCurrentPV().getCurrentSpan().getColumnWidth()`, as `continueBesideObstacles` measures the
  page's set, not the column less the intrusions of a band or float being handled. Where nothing is handled the two
  are the same.
- **`PageBreaker.continueBesideObstacles`:** where a start edge's clearance ends with nothing beside the lines, the
  intrusion adjustments and the band's segments are set back before the band ends, as the end-edge path sets them
  back before it comes there. Where something is still beside the lines, the adjustments are set to it as before.

Both are needed. (2) alone, measured as an overlay, gives the pair full width after its band but leaves the segment
case's lines over the first obstacle. (1) alone, by the code (not measured), still ends a clearing band through the
path that leaves the adjustments on.

## 4. Tests

**`ObstaclePairBesideBandTestCase`** (Word mode; A4, Courier 10pt on 12pt lines, twelve words a full line; seventy
one-line paragraphs put the anchor on page 2's thirteenth line, and 600 words follow it, to page 3):
- a pair leaving no room, on the list's first page and on page 2: every line after the band twelve words (was six on
  page 2, to the flow's end);
- a pair leaving a 110pt segment, 40pt tall, on page 1 and page 2: the band's first three lines three words each in
  the segment, then twelve (was nine on page 2, over the right obstacle).

Without the fix the two page-2 tests fail; the page-1 controls pass either way.

## 5. Measurements

- **The cut** (`cut/gen2.py`) through docx4j's path, an overlay of the fix on r119: the pair on page 2 full width after
  the band, as on page 1; the segment variant in the segment on page 2, as on page 1; each obstacle alone, and both on
  page 1, unchanged.
- **ndb 008e54e6e2**, the same overlay: 7 pages to 6, Word's; lines on Word's page 143 to 197 of Word's 231.

- **CI's command:** 4390 tests, 0 failures; checkstyle 0; spotbugs 0.
- **Bytecode against r121:** core differs in `PageBreaker` and `PageBreakingAlgorithm` (with their inner classes, line
  numbers) alone; util and events are r119's files.

To come with the drop (§7): the corpus on r7910 against r121.

## 6. Not addressed

- **An obstacle met beside an `fo:float`'s band.** The page's set holds obstacles only; a side float's intrusion,
  where a list read beside it meets an obstacle, is replaced by the obstacles' as before this change. Not measured in
  the corpus.
- **The rest of 008e54e6e2:** "Rick Dunne" after the tab at x 288 against Word's 305.4 (docx4j-76's to read), and its
  right-aligned list labels (`lvlJc-right`, docx4j's).

## 7. Drop and gate

To come.
