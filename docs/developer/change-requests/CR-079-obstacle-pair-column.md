# CR-079: Two obstacles anchored in one paragraph, each measured against the whole column and armed in turn

- **Status:** BUILT on branch `CR-079-obstacle-pair-column`, cut from `2.12-docx4j.4` at afa98a513 (with its CLAUDE.md
  state); not gated, not merged.
  - Ordered: by Jason here on 2026-12-09 ("Item 110's fault 1: build the fix"), after Word's round gold-w12, which he
    ordered at fop/CR-077's merge.
- **Serves:** Enterprise CR-001 §6.6 item 110's fault (1), which fop/CR-077 left open: the second of two obstacles in
  one paragraph measured in the column the first narrowed; and the first-page scan's order, which that fault hid.
- **Capability:** none. docx4j writes nothing new.
- **Upstream:** none; the fork's own (fop/CR-024 §11.8, fop/CR-050).
- **Registry:** `fop/CR-079`, in_progress.

## 1. The failure

Two faults on one path, both in every 2.12 release:
1. **Fault (1)** (fop/CR-077 §2): on a page after its element list's first, the first of two obstacles anchored in
   one paragraph is armed at its box and its edge taken before the holder; the list read again from there arms the
   second against `getCurrentColumnWidth()`, the column less the first's intrusions. Where the two leave a segment
   between them, the band's lines run over the first (the cut's segment case: nine words a line where three fit).
2. **The first page's scan:** `scanObstaclesOfFirstPage`, run before the list's first box is armed, arms the
   obstacles of the page's later boxes first. Where the first box holds an obstacle too, and a later one's band takes
   the edge at the page's top, the first box's holder is passed, and its obstacle is matched only further on, through
   its paragraph's own position, at the wrong height. Corpus real2 5604: the right logo, first in its paragraph, was
   never armed before fop/CR-077 (its room lay beyond the narrowed column, fault (1)), and armed 47 to 72pt down with
   fault (1) fixed (r122): drawn 48pt below Word's, a heading line 32pt off.

## 2. Word

Word's round gold-w12 (docx4j-76, Word 20440, 2026-12-09, probe `wrap-square-pair-paragraph`, ordered by Jason):
- **A1 to A6:** a centred heading paragraph at the page's top holding two pictures 100 × 120pt, `wrapSquare
  bothSides`, at column x 386.4 and −19.6, both −25pt from the paragraph (clamped to the body's top). Word wraps the
  paragraph's own lines, its first included, around both: line 1 x 164.2 to 446.2 in the gap 161.4 to 449.4. The
  anchoring order (A2) and the clamp (A3) make no difference; each picture alone (A4, A5) narrows only its side.
- **B1 and B2:** a paragraph holding a 100 × 40pt and a 222 × 40pt picture leaving 114.8pt between them, on page 2's
  13th line (B1) and page 1's (B2): Word draws B1 exactly as B2, the band's lines in the gap.

## 3. The fix

- **`PageBreakingAlgorithm.armObstacleHeldBy`:** an obstacle anchored in its paragraph is measured against its
  column's own width, `getCurrentPV().getCurrentSpan().getColumnWidth()`, as `continueBesideObstacles` measures the
  page's set (fault (1)).
- **`PageBreakingAlgorithm.scanObstaclesOfFirstPage`:** the box in hand is armed first, at the height the walk gives
  it, before the scan arms the boxes after it; where that takes the edge, the scan stops.

## 4. Tests

`ObstaclePairBesideBandTestCase` (Word mode; A4, Courier 10pt on 12pt lines):
- `aPairLeavingASegmentOnALaterPage`: page 2's band lines three words each in the segment, as page 1's (was nine);
- `twoPicturesAtThePagesTopRightFirst` and `...LeftFirst`: a paragraph at the page's top holding two word-band
  pictures 120pt tall at −25pt; its first ten lines seven words each in the 281.65pt gap, then twelve (was ten: the
  right one never armed).

Without the fix the three fail; fop/CR-077's three pass either way.

## 5. Measurements

- **gold-w12's probe** through the fs9 harness, an overlay of the same two changes on r123
  (`~/fop-session-tools/2026-12-09-square-pair/fix3`, `-Dfix.scan=true`): all 9 pages as Word's PDF, every line within
  1.5pt; r123 misses A1 (10 of 11 lines) and B1 (12 of 26).
- **real2 5604**, that overlay: both logos where Word draws them (y 70.85); lines on Word's page 319 against r121's 321.
  Its heading's line 1 breaks before "de" where Word's holds it: 17 preserved spaces follow "de", which Word lets hang
  past the gap (Word's line 1 centred at 192.3, its spaces to 520.2). A separate cause, not this CR's (§6).

To come with the drop (§7): CI's command, the corpus on r7910 against r123.

## 6. Not addressed

- **Preserved spaces at a line's end in the room beside an obstacle** (5604's heading): Word hangs them; Word mode
  counts them. Untraced.
- **An obstacle met beside an `fo:float`'s band** (fop/CR-077 §6).

## 7. Drop and gate

To come.
