# CR-079: Two obstacles anchored in one paragraph, each measured against the whole column and armed in turn

- **Status:** RELEASED in `2.12-docx4j.4` (Maven Central 2026-12-15, version commit 2935a3b75). MERGED to
  `2.12-docx4j.4` by fast-forward at 5750272f7 on 2026-12-09, on Jason's word ("Merge CR-079"), after docx4j-76's gate
  on drop r125 (x646, §7). Built on branch `CR-079-obstacle-pair-column`, cut from `2.12-docx4j.4` at afa98a513 (with
  its CLAUDE.md state).
  - Ordered: by Jason here on 2026-12-09 ("Item 110's fault 1: build the fix"), after Word's round gold-w12, which he
    ordered at fop/CR-077's merge.
- **Serves:** Enterprise CR-001 §6.6 item 110's fault (1), which fop/CR-077 left open: the second of two obstacles in
  one paragraph measured in the column the first narrowed; and the first-page scan's order, which that fault hid.
- **Capability:** none. docx4j writes nothing new.
- **Upstream:** none; the fork's own (fop/CR-024 §11.8, fop/CR-050).
- **Registry:** `fop/CR-079`, done.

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

On r125 (§7):
- **CI's command:** 4392 tests, 0 failures; checkstyle 0; spotbugs 0.
- **gold-w12's probe** through the fs9 harness: 162 of 162 lines at Word's position (1.5pt); r123 140.
- **The corpus, r125 against r123 on r7910** (fs9, mutool 1.23.10): every render exits 0; 549 of 556 the same; 5361
  and 11875 in their time fields, 719 a date document's bytes (its layout the same). Four moved, read against Word's
  goldens:
  - real2 5604: the right logo drawn at Word's y (70.8, where r123 drew it at 46.6); lines at Word's position 198 as
    before; lines on Word's page 319 to 317, the heading's line 1 breaking before "de" (§6's preserved spaces);
  - real3 3411: a picture drawn at Word's place (r123 28.8pt off); its lines as before;
  - real2 9255: a picture at Word's place (r123 13.7pt off); its lines as before;
  - real3 4253: a picture 8.9pt from where r123 drew it, toward Word's (22.8pt off, was 31.7); its lines as before.
- **Bytecode against r123:** core differs in `PageBreakingAlgorithm` (with its inner classes, line numbers) alone;
  util and events are r119's files.

## 6. Not addressed

- **Preserved spaces at a line's end in the room beside an obstacle** (5604's heading): Word hangs them; Word mode
  counts them. Untraced.
- **An obstacle met beside an `fo:float`'s band** (fop/CR-077 §6).

## 7. Drop and gate

**Drop r125:** `~/fop-renderers/r125-CR-079-ebf5bfe46/`, built from branch `CR-079-obstacle-pair-column` at
ebf5bfe46; on r7910 at `~/cp/r125/`, its classpath `~/fork/fs9/cp-fs9-r125.txt`; core sha256
915f8b15c9ef92d2028b6c2059bc4df61e4867db8c4a8ba0b77ad1e1987d9d07; util and events r119's files.
- **On r7910:** `~/fork/fs9/r125/`, `cmp-r123-r125.txt`. gold-w12's renders:
  `~/fop-session-tools/2026-12-09-square-pair/w12/`.

A pass would be:
- gold-w12's probe at Word's lines (162 of 162);
- 5604, 3411, 9255 and 4253's pictures where §5 has them, every other document and probe unchanged against x645;
  5604's two heading lines read as §6's cause, not this CR's; events equal.

Handed to docx4j-76 for the gate against x645 on r123.

**GATED PASS 2026-12-09** by docx4j-76 on r7910: x646 (fs15, docx4j d1db5dc9e, on r125) against x645 (the same
classes on r123), the full run, long documents included.
- **The four corpora:** only real2 5604 moved, −2 lines, §6's preserved spaces; 3411, 9255 and 4253 have no line change
  (their pictures, §5, are not scored). **The 366 probes:** 0 movers. **Events:** equal but real3 719, a date
  document ("line" 20 to 18).
- **The ndb cut** (n646 against n645): two movers, both reproduced alone on r123 and r125:
  - **a4a4ad540d, 57 to 58 matched lines,** but its heading "Augsburg-Munich International Doctoral Program", one
    line in Word, is set as three narrow lines between two pictures. Read here: the two pictures (`wrapSquare
    bothSides`, a 133pt gap between their sides) are anchored in an empty, centred paragraph at the page's top, drawn
    where Word draws them on r123 and r125 alike. Word lays that empty paragraph's line below both pictures, and the
    following paragraphs with it ("Call for Applications" at y 170.7: the band's foot 146.6, a 11.5pt line, 12pt
    space-after); r123 set them in the band beside the right picture only (the left one unarmed, the scan's order),
    r125 in the gap between both, as gold-w12's A and B cases have Word do where the anchor paragraph holds text.
    Word's rule for an empty anchor paragraph is unmeasured; its redline twin (the heading on page 4) was already
    three narrow lines on r123.
  - **e1047ee31c, 138 to 136:** a redline whose two documents' texts overprint; its one picture is drawn where Word
    draws it on both; read as the overprint's line order, not this change's.
- **x646 on r125 is the fork's baseline.** The merge is Jason's.

**a4a4ad540d resolved** (Word's round gold-w16, docx4j-76): Word uses the gap after an empty anchor paragraph as well
(cases E1 to E3), so this CR's gap is Word's rule. The document's anchor paragraph ends with `<w:br
w:type="textWrapping" w:clear="all"/>`, which sends what follows below both pictures; docx4j writes it as a plain
break. That is docx4j's to carry (`clear` on the block after such a break). The fork's side, first read from the code
as honoured, is not: with docx4j writing `clear="both"` (fs17, uncommitted there) r125 still lays the block in the gap,
since the band's event at the left picture's top takes its edge right before it, and the list read again beside the
bands begins with it, where `clearsFloatAtNextBox` does not look. A fix (`continueBesideObstacles`) is proposed to Jason
as its own CR; not this CR's.

**Merged** to `2.12-docx4j.4` by fast-forward at 5750272f7 on 2026-12-09, on Jason's word ("Merge CR-079"). The merged
head's unsigned release build (`-Prelease clean verify -DskipTests -Dgpg.skip=true`) has jars equal to r125's, entry
for entry.
