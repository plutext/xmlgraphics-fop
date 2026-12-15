# CR-077: Two obstacles anchored in one paragraph, on a page after their element list's first

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 6cc0ccd85 on 2026-12-09, with fop/CR-076, on Jason's word ("merge CR-076 and CR-077
  into 2.12-docx4j.4"), after docx4j-76's gate on drop r123 (x645, §7). Built on branch `CR-077-obstacle-beside-band`,
  stacked on `CR-076-lb15-quote-bracket` at 34cf936f9.
  - Ordered: by Jason here on 2026-12-09 ("trace cause 6 and record it, then fix item 110 (the square obstacles)"),
    after the trace he ordered first ("cut down shape (1) and trace it here").
- **Serves:** Enterprise CR-001 §6.6 item 110: ndb 008e54e6e2's two square-wrapped rules narrow every later line, its
  last three pages at half width and a page more than Word's. Fault (2) is fixed; fault (1) is open, waiting on a
  Word round Jason ordered at the merge (§6).
- **Capability:** none. docx4j writes nothing new.
- **Upstream:** none; the fault is the fork's own (fop/CR-024 §11.8).
- **Registry:** `fop/CR-077`, done.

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

**`PageBreaker.continueBesideObstacles`:** where a start edge's clearance ends with nothing beside the lines, the
intrusion adjustments and the band's segments are set back before the band ends, as the end-edge path sets them back
before it comes there. Where something is still beside the lines, the adjustments are set to it as before. That is
fault (2); fault (1) is not fixed (§6).

**Why not (1) as well.** r122 (d7f702a4a) fixed both: `armObstacleHeldBy` measured a paragraph-anchored obstacle
against its column's own width. Its corpus run against r121 moved one document, real2 5604, away from Word, and the
reason is a further fault the narrowed width had been hiding:
- 5604's first paragraph holds two logos 120pt tall, the right one's holder first. `scanObstaclesOfFirstPage` arms
  the obstacles of the page's later boxes before the box in hand, so the left logo was armed first; its band at the
  page's top took the edge there, and the right logo was never armed at its own holder. It was matched later through
  the paragraph's own position, 47 to 72pt down, measured from there.
- Against the narrowed column its room lay outside, so before r122 it narrowed nothing and was drawn unclamped,
  24.2pt above Word's. r122 armed it at the wrong height: drawn 48.3pt below Word's, its band reaching "Laboratorio
  de Principios de", which moved 32.2pt left of Word's.
- An overlay arming the box in hand first put both logos where Word draws them, but the band's first line then broke
  where Word's does not: Word leaves its first line beside the right logo full, for a reason not read. 5604's lines on
  Word's page: r121 321, r122 321 (one 32pt off), that overlay 319.

So (1) waits on Word's rule for that first line; fault (2) alone gives 008e54e6e2 everything both did (§5). r122 was
not handed to the gate.

## 4. Tests

**`ObstaclePairBesideBandTestCase`** (Word mode; A4, Courier 10pt on 12pt lines, twelve words a full line; seventy
one-line paragraphs put the anchor on page 2's thirteenth line, and 600 words follow it, to page 3):
- a pair leaving no room, on the list's first page and on page 2: every line after the band twelve words (was six on
  page 2, to the flow's end);
- a pair leaving a 110pt segment, 40pt tall, on page 1: the band's first three lines three words each in the segment,
  then twelve. A guard; page 2's segment case is fault (1)'s and is not tested.

Without the fix the page-2 test fails; the page-1 tests pass either way.

## 5. Measurements

- **The cut** (`cut/gen2.py`) through docx4j's path, overlays on r119: the pair on page 2 full width after the band,
  as on page 1, with fault (2)'s fix alone; the segment variant on page 2 still over the first obstacle (fault (1));
  each obstacle alone, and both on page 1, unchanged.
- **ndb 008e54e6e2:** 7 pages to 6, Word's; lines on Word's page 143 to 197 of Word's 231, with (2) alone as with both.
- **r122** (both, superseded), on r7910 against r121: 552 of 556 the same, three the known date and time documents,
  and 5604 (§3).

- **r123** (§7) on r7910: 008e54e6e2 6 pages, 197 lines on Word's page, as r122. The corpus against r121 (fs9,
  mutool 1.23.10): every render exits 0; 554 of 556 the same, the other two 5361 and 11875 in their time fields alone
  (the runs an hour apart). No corpus document has item 110's shape.
- **Bytecode against r121:** core differs in `PageBreaker` alone (with its inner class, line numbers); util and events
  are r119's files.
- **CI's command:** 4389 tests, 0 failures; checkstyle 0; spotbugs 0.

## 6. Not addressed

- **Fault (1):** a paragraph-anchored obstacle met in a list read beside another's band is measured against the
  column less that band's intrusions. Fixing it needs the scan's order (§3) and Word's rule for 5604's first line,
  for which a Word probe is the next step: two side-by-side square-wrapped pictures in one paragraph, at the page's
  top, offsets that clamp to the margin, a centred heading of two lines beside them.
- **An obstacle met beside an `fo:float`'s band.** The page's set holds obstacles only; a side float's intrusion,
  where a list read beside it meets an obstacle, is replaced by the obstacles' as before this change. Not measured in
  the corpus.
- **The rest of 008e54e6e2:** "Rick Dunne" after the tab at x 288 against Word's 305.4 (docx4j-76's to read), and its
  right-aligned list labels (`lvlJc-right`, docx4j's).

## 7. Drop and gate

**Drop r123:** `~/fop-renderers/r123-CR-077-8295f51fc/`, built from branch `CR-077-obstacle-beside-band` at 8295f51fc
(stacked on fop/CR-076's gated r121); on r7910 at `~/cp/r123/`, its classpath `~/fork/fs9/cp-fs9-r123.txt`.
- **The jars:** core sha256 2fff363e3824c5bccb19a0dacf421a9695ff7737fdab2a54ce57bc57f2547bd2; util and events r119's
  files (603585da..., 2addc6e9...).
- **Measured:** §5. On r7910: `~/fork/fs9/r123/`, `cmp-r121-r123.txt`, `one-008e/`.

A pass would be:
- ndb 008e54e6e2 at Word's 6 pages, its lines after the rules full width;
- every corpus document and probe unchanged against r121; event counts equal.

Handed to docx4j-76 for the gate against x644 on r121.

**GATED PASS 2026-12-09** by docx4j-76 on r7910: x645 (fs15, docx4j d1db5dc9e, on r123) against x644 (the same
classes on r121), the full run, long documents included.
- **The four corpora and the 366 probes:** 0 movers, 0 page changes, no new error. **FOP events:** equal per document
  in every corpus.
- **The ndb cut** (n645 against n644): only 008e54e6e2 moved: 7 pages to 6, as Word; matched lines 110 to 157 of Word's
  159, parity 0.6918 to 0.9874; candidate lines 214 to 165, the lines after the rules full width.
- **x645 on r123 is the fork's baseline.** The merge, a fast-forward of `2.12-docx4j.4` (after or with CR-076's), is
  Jason's.

**Merged** to `2.12-docx4j.4` by fast-forward at 6cc0ccd85 on 2026-12-09, with fop/CR-076, on Jason's word ("merge
CR-076 and CR-077 into 2.12-docx4j.4"). The merged head's unsigned release build (`-Prelease clean verify -DskipTests
-Dgpg.skip=true`) has jars equal to r123's, entry for entry. At the merge Jason also ordered the Word round for fault
(1) (§6), which docx4j-76 builds.

**r122** (d7f702a4a, `~/fop-renderers/r122-CR-077-d7f702a4a/`, both parts) was not handed over (§3).
